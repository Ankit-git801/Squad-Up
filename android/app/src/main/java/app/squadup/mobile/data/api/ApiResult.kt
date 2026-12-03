package app.squadup.mobile.data.api

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Minimal result type so screens can show a real message instead of a raw JSON body or a silent failure. */
sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>
    data class Err(val message: String, val code: Int? = null) : ApiResult<Nothing>
}

private val errorMapper: ObjectMapper = jacksonObjectMapper()

/** Executes a Retrofit call and normalises HTTP and network failures into [ApiResult.Err]. */
suspend fun <T> apiCall(block: suspend () -> Response<T>): ApiResult<T> {
    return try {
        val res = block()
        if (res.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            ApiResult.Ok(res.body() ?: Unit as T)
        } else {
            ApiResult.Err(parseError(res.errorBody()?.string(), res.code()), res.code())
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        ApiResult.Err(networkMessage(e))
    }
}

internal fun parseError(body: String?, code: Int): String {
    val parsed = runCatching {
        val root = errorMapper.readTree(body ?: "")
        val err = root.path("error")
        val details = err.path("details")
        if (details.isArray && details.size() > 0) {
            details.joinToString("\n") { d ->
                "${d.path("field").asText().replaceFirstChar { it.uppercase() }}: ${d.path("message").asText()}"
            }
        } else {
            err.path("message").asText().takeIf { it.isNotBlank() }
        }
    }.getOrNull()
    return parsed ?: when (code) {
        401 -> "Your session has expired. Please sign in again."
        403 -> "You don't have access to that."
        404 -> "Not found."
        429 -> "Too many requests. Try again in a minute."
        in 500..599 -> "The server had a problem. Try again shortly."
        else -> "Something went wrong ($code)."
    }
}

internal fun networkMessage(e: Exception): String = when (e) {
    is UnknownHostException, is ConnectException -> "Can't reach the SquadUp server. Check your connection."
    is SocketTimeoutException -> "The server took too long to respond. Try again."
    is IOException -> "Network error. Check your connection."
    else -> e.message ?: "Unexpected error"
}

inline fun <T> ApiResult<T>.onOk(action: (T) -> Unit): ApiResult<T> {
    if (this is ApiResult.Ok) action(value)
    return this
}

inline fun <T> ApiResult<T>.onErr(action: (String) -> Unit): ApiResult<T> {
    if (this is ApiResult.Err) action(message)
    return this
}
