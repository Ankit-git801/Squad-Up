package app.squadup.config

import com.fasterxml.jackson.annotation.JsonInclude
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

class AppException(
    val status: HttpStatus,
    val code: String,
    override val message: String,
    val details: List<FieldErrorDetail>? = null,
) : RuntimeException(message) {
    companion object {
        fun badRequest(message: String, details: List<FieldErrorDetail>? = null) =
            AppException(HttpStatus.BAD_REQUEST, "bad_request", message, details)

        fun unauthorized(message: String = "Sign in required") =
            AppException(HttpStatus.UNAUTHORIZED, "unauthorized", message)

        fun forbidden(message: String = "Not allowed") =
            AppException(HttpStatus.FORBIDDEN, "forbidden", message)

        fun notFound(what: String = "Resource") =
            AppException(HttpStatus.NOT_FOUND, "not_found", "$what not found")

        fun conflict(message: String) =
            AppException(HttpStatus.CONFLICT, "conflict", message)

        fun rateLimited(message: String) =
            AppException(HttpStatus.TOO_MANY_REQUESTS, "rate_limited", message)
    }
}

data class FieldErrorDetail(val field: String, val message: String)

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ErrorBody(
    val code: String,
    val message: String,
    val details: List<FieldErrorDetail>? = null,
)

data class ErrorEnvelope(val error: ErrorBody)

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(AppException::class)
    fun handleApp(ex: AppException): ResponseEntity<ErrorEnvelope> =
        ResponseEntity.status(ex.status).body(ErrorEnvelope(ErrorBody(ex.code, ex.message, ex.details)))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorEnvelope> {
        val details = ex.bindingResult.fieldErrors.map {
            FieldErrorDetail(it.field, it.defaultMessage ?: "Invalid value")
        }
        return ResponseEntity.badRequest().body(ErrorEnvelope(ErrorBody("bad_request", "Invalid request", details)))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException): ResponseEntity<ErrorEnvelope> =
        ResponseEntity.badRequest().body(ErrorEnvelope(ErrorBody("bad_request", "Malformed JSON body")))

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(ex: MethodArgumentTypeMismatchException): ResponseEntity<ErrorEnvelope> =
        ResponseEntity.badRequest().body(
            ErrorEnvelope(ErrorBody("bad_request", "Invalid parameter: ${ex.name}"))
        )

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNotFound(ex: NoResourceFoundException): ResponseEntity<ErrorEnvelope> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorEnvelope(ErrorBody("not_found", "Route not found")))

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<ErrorEnvelope> {
        log.error("unhandled_error: {}", ex.message, ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorEnvelope(ErrorBody("internal", "Something went wrong")))
    }
}
