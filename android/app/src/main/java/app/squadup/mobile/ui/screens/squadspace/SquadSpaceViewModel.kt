package app.squadup.mobile.ui.screens.squadspace

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.AddReactionRequest
import app.squadup.mobile.data.models.ChannelDto
import app.squadup.mobile.data.models.ChannelMessageDto
import app.squadup.mobile.data.models.CreateChannelRequest
import app.squadup.mobile.data.models.EditChannelMessageRequest
import app.squadup.mobile.data.models.SendChannelMessageRequest
import app.squadup.mobile.data.models.WorkspaceDto
import app.squadup.mobile.data.realtime.StompClient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SquadSpaceState(
    val workspaces: List<WorkspaceDto> = emptyList(),
    val workspace: WorkspaceDto? = null,
    val channelId: String? = null,
    /** Newest first, matching the API and a reversed LazyColumn. */
    val messages: List<ChannelMessageDto> = emptyList(),
    val myId: String = "",
    val loading: Boolean = true,
    val loadingMessages: Boolean = false,
    val loadingOlder: Boolean = false,
    val hasOlder: Boolean = true,
    val error: String? = null,
    val sendError: String? = null,
    val draft: String = "",
    val sending: Boolean = false,
    val editing: ChannelMessageDto? = null,
) {
    val channel: ChannelDto? get() = workspace?.channels?.firstOrNull { it.id == channelId }
}

@HiltViewModel
class SquadSpaceViewModel @Inject constructor(
    private val api: ApiService,
    private val stomp: StompClient,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(SquadSpaceState())
    val state: StateFlow<SquadSpaceState> = _state.asStateFlow()
    val connection: StateFlow<StompClient.State> = stomp.state

    private var messagesJob: Job? = null

    init {
        load(savedState.get<String>("workspaceId"))
        viewModelScope.launch { stomp.events.collect(::onRealtime) }
    }

    fun load(preferredWorkspace: String? = _state.value.workspace?.id) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            if (_state.value.myId.isEmpty()) {
                (apiCall { api.getMe() } as? ApiResult.Ok)?.let { _state.value = _state.value.copy(myId = it.value.id) }
            }
            when (val res = apiCall { api.getWorkspaces() }) {
                is ApiResult.Ok -> {
                    val list = res.value
                    _state.value = _state.value.copy(workspaces = list, loading = false)
                    val target = list.firstOrNull { it.id == preferredWorkspace } ?: list.firstOrNull()
                    if (target != null) openWorkspace(target.id)
                }
                is ApiResult.Err -> _state.value = _state.value.copy(loading = false, error = res.message)
            }
        }
    }

    fun openWorkspace(id: String) {
        viewModelScope.launch {
            when (val res = apiCall { api.getWorkspace(id) }) {
                is ApiResult.Ok -> {
                    val ws = res.value
                    val channel = ws.channels.firstOrNull { it.id == _state.value.channelId }
                        ?: ws.channels.firstOrNull { it.isDefault } ?: ws.channels.firstOrNull()
                    _state.value = _state.value.copy(workspace = ws)
                    stomp.watchWorkspace(ws.id)
                    channel?.let { openChannel(it.id) }
                }
                is ApiResult.Err -> _state.value = _state.value.copy(error = res.message)
            }
        }
    }

    fun openChannel(channelId: String) {
        messagesJob?.cancel()
        _state.value = _state.value.copy(
            channelId = channelId, messages = emptyList(), loadingMessages = true, hasOlder = true, editing = null, sendError = null,
        )
        messagesJob = viewModelScope.launch {
            when (val res = apiCall { api.getChannelMessages(channelId, limit = PAGE) }) {
                is ApiResult.Ok -> _state.value = _state.value.copy(
                    messages = res.value, loadingMessages = false, hasOlder = res.value.size >= PAGE,
                )
                is ApiResult.Err -> _state.value = _state.value.copy(loadingMessages = false, sendError = res.message)
            }
            markRead(channelId)
        }
    }

    fun loadOlder() {
        val s = _state.value
        val channelId = s.channelId ?: return
        val oldest = s.messages.lastOrNull() ?: return
        if (s.loadingOlder || !s.hasOlder) return
        _state.value = s.copy(loadingOlder = true)
        viewModelScope.launch {
            val res = apiCall { api.getChannelMessages(channelId, limit = PAGE, before = oldest.createdAt) }
            _state.value = when (res) {
                is ApiResult.Ok -> _state.value.copy(
                    messages = (_state.value.messages + res.value).distinctBy { it.id },
                    hasOlder = res.value.size >= PAGE, loadingOlder = false,
                )
                is ApiResult.Err -> _state.value.copy(loadingOlder = false)
            }
        }
    }

    fun onDraftChange(text: String) { _state.value = _state.value.copy(draft = text.take(4000), sendError = null) }

    fun send() {
        val s = _state.value
        val channelId = s.channelId ?: return
        val body = s.draft.trim()
        if (body.isEmpty() || s.sending) return
        if (s.editing != null && body == s.editing.body.trim()) { cancelEdit(); return } // nothing changed
        _state.value = s.copy(sending = true, sendError = null)
        viewModelScope.launch {
            val editing = s.editing
            val res = if (editing != null) apiCall { api.editChannelMessage(editing.id, EditChannelMessageRequest(body)) }
            else apiCall { api.sendChannelMessage(channelId, SendChannelMessageRequest(body)) }
            _state.value = when (res) {
                is ApiResult.Ok -> _state.value.copy(
                    sending = false, draft = "", editing = null,
                    messages = upsert(_state.value.messages, res.value),
                )
                is ApiResult.Err -> _state.value.copy(sending = false, sendError = res.message)
            }
        }
    }

    fun startEdit(m: ChannelMessageDto) { _state.value = _state.value.copy(editing = m, draft = m.body) }
    fun cancelEdit() { _state.value = _state.value.copy(editing = null, draft = "") }

    fun delete(m: ChannelMessageDto) {
        viewModelScope.launch {
            if (apiCall { api.deleteChannelMessage(m.id) } is ApiResult.Ok) {
                _state.value = _state.value.copy(messages = _state.value.messages.filterNot { it.id == m.id })
            }
        }
    }

    fun react(m: ChannelMessageDto, emoji: String) {
        viewModelScope.launch {
            val res = apiCall { api.toggleReaction(m.id, AddReactionRequest(emoji)) }
            if (res is ApiResult.Ok) _state.value = _state.value.copy(messages = upsert(_state.value.messages, res.value))
        }
    }

    fun createChannel(name: String, onDone: (String?) -> Unit) {
        val ws = _state.value.workspace ?: return
        viewModelScope.launch {
            when (val res = apiCall { api.createChannel(ws.id, CreateChannelRequest(name.trim().lowercase().replace(Regex("\\s+"), "-"))) }) {
                is ApiResult.Ok -> {
                    _state.value = _state.value.copy(workspace = ws.copy(channels = ws.channels + res.value))
                    openChannel(res.value.id)
                    onDone(null)
                }
                is ApiResult.Err -> onDone(res.message)
            }
        }
    }

    private fun markRead(channelId: String) {
        viewModelScope.launch { apiCall { api.markChannelRead(channelId) } }
        val ws = _state.value.workspace ?: return
        _state.value = _state.value.copy(
            workspace = ws.copy(channels = ws.channels.map { if (it.id == channelId) it.copy(unreadCount = 0) else it }),
        )
    }

    private fun onRealtime(p: app.squadup.mobile.data.models.RealtimePayload) {
        val s = _state.value
        if (p.workspaceId != s.workspace?.id) return
        val msg = p.message
        when (p.type) {
            "CHAT" -> if (msg != null) {
                if (p.channelId == s.channelId) {
                    _state.value = s.copy(messages = upsert(s.messages, msg))
                    if (msg.senderId != s.myId) markRead(msg.channelId)
                } else if (msg.senderId != s.myId) {
                    val ws = s.workspace ?: return
                    _state.value = s.copy(
                        workspace = ws.copy(channels = ws.channels.map { if (it.id == p.channelId) it.copy(unreadCount = it.unreadCount + 1) else it }),
                    )
                }
            }
            "EDIT", "REACTION" -> if (msg != null && p.channelId == s.channelId) {
                _state.value = s.copy(messages = s.messages.map { if (it.id == msg.id) msg else it })
            }
            "DELETE" -> if (msg != null) _state.value = s.copy(messages = s.messages.filterNot { it.id == msg.id })
        }
    }

    /** Replace in place, or put a new message at the front (newest first). */
    private fun upsert(list: List<ChannelMessageDto>, m: ChannelMessageDto): List<ChannelMessageDto> =
        if (list.any { it.id == m.id }) list.map { if (it.id == m.id) m else it } else listOf(m) + list

    override fun onCleared() {
        stomp.stop()
    }

    private companion object { const val PAGE = 50 }
}
