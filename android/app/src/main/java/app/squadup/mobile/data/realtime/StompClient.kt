package app.squadup.mobile.data.realtime

import android.util.Log
import app.squadup.mobile.data.api.ApiConfig
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.models.RealtimePayload
import com.fasterxml.jackson.databind.ObjectMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Minimal STOMP 1.2 client over a raw WebSocket to the backend's `/ws` endpoint.
 * Subscribes to one workspace topic at a time and reconnects with backoff while a subscription is wanted.
 */
@Singleton
class StompClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val userPreferences: UserPreferences,
    private val mapper: ObjectMapper,
) {
    enum class State { DISCONNECTED, CONNECTING, CONNECTED }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _events = MutableSharedFlow<RealtimePayload>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimePayload> = _events.asSharedFlow()

    private val _state = MutableStateFlow(State.DISCONNECTED)
    val state: StateFlow<State> = _state.asStateFlow()

    private var socket: WebSocket? = null
    private var wantedWorkspace: String? = null
    private var reconnectJob: Job? = null
    private var attempts = 0

    private val wsUrl: String
        get() = ApiConfig.webSocketUrl

    fun watchWorkspace(workspaceId: String) {
        if (wantedWorkspace == workspaceId && _state.value != State.DISCONNECTED) return
        wantedWorkspace = workspaceId
        reconnect(immediate = true)
    }

    fun stop() {
        wantedWorkspace = null
        reconnectJob?.cancel()
        socket?.close(1000, "bye")
        socket = null
        _state.value = State.DISCONNECTED
    }

    private fun reconnect(immediate: Boolean) {
        reconnectJob?.cancel()
        socket?.cancel()
        socket = null
        reconnectJob = scope.launch {
            if (!immediate) {
                val backoff = (1000L shl attempts.coerceAtMost(5)).coerceAtMost(30_000L)
                delay(backoff)
            }
            val workspace = wantedWorkspace ?: return@launch
            val token = userPreferences.tokenFlow.first() ?: return@launch
            _state.value = State.CONNECTING
            socket = okHttpClient.newWebSocket(
                Request.Builder().url(wsUrl).build(),
                Listener(workspace, token),
            )
        }
    }

    private inner class Listener(private val workspaceId: String, private val token: String) : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(frame("CONNECT", "accept-version" to "1.2", "heart-beat" to "0,0", "Authorization" to "Bearer $token"))
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val command = text.substringBefore('\n').trim()
            when (command) {
                "CONNECTED" -> {
                    attempts = 0
                    _state.value = State.CONNECTED
                    webSocket.send(frame("SUBSCRIBE", "id" to "ws-$workspaceId", "destination" to "/topic/workspace.$workspaceId"))
                }
                "MESSAGE" -> {
                    val body = text.substringAfter("\n\n", "").trimEnd('\u0000', '\n')
                    runCatching { mapper.readValue(body, RealtimePayload::class.java) }
                        .onSuccess { _events.tryEmit(it) }
                }
                "ERROR" -> {
                    Log.w(TAG, "STOMP error: ${text.take(200)}")
                    webSocket.close(1000, "stomp error")
                }
            }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = scheduleRetry(webSocket)

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.d(TAG, "Realtime connection failed: ${t.message}")
            scheduleRetry(webSocket)
        }

        private fun scheduleRetry(webSocket: WebSocket) {
            if (webSocket !== socket) return // superseded by a newer connection
            _state.value = State.DISCONNECTED
            if (wantedWorkspace != null) {
                attempts++
                reconnect(immediate = false)
            }
        }
    }

    private fun frame(command: String, vararg headers: Pair<String, String>): String = buildString {
        append(command).append('\n')
        headers.forEach { (k, v) -> append(k).append(':').append(v).append('\n') }
        append('\n').append('\u0000')
    }

    private companion object {
        const val TAG = "StompClient"
    }
}
