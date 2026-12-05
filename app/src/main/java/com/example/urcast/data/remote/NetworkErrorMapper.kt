package com.example.urcast.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Translates low-level exceptions thrown by the networking stack into [AppError]s
 * that can be shown to the user as friendly, plain-language messages.
 *
 * Raw technical details (status codes, response bodies, stack traces) are never
 * included in the resulting message. If a response body cannot be parsed we fall
 * back to a sensible generic message.
 */
object NetworkErrorMapper {

    fun map(throwable: Throwable): AppError = when (throwable) {
        is HttpException -> mapHttpException(throwable)
        is UnknownHostException,
        is ConnectException -> AppError(
            kind = ErrorKind.NO_CONNECTION,
            message = "Cannot reach the urcast server. Check your internet connection."
        )
        is SocketTimeoutException -> AppError(
            kind = ErrorKind.TIMEOUT,
            message = "The server took too long to respond. Please try again."
        )
        is IOException -> AppError(
            kind = ErrorKind.SERVER_UNAVAILABLE,
            message = "The urcast service is currently unavailable. Please try again shortly."
        )
        else -> AppError(
            kind = ErrorKind.UNKNOWN,
            message = "Something went wrong. Please try again."
        )
    }

    private fun mapHttpException(exception: HttpException): AppError {
        val code = exception.code()
        val detail = extractDetail(errorBody(exception))

        return when (code) {
            400, 422 -> AppError(
                kind = ErrorKind.VALIDATION,
                message = detail ?: "The server rejected the submitted information."
            )
            401 -> AppError(
                kind = ErrorKind.UNAUTHORIZED,
                message = detail ?: "Incorrect email or password. Please try again."
            )
            403 -> AppError(
                kind = ErrorKind.FORBIDDEN,
                message = detail ?: "You do not have permission to do that."
            )
            404 -> AppError(
                kind = ErrorKind.NOT_FOUND,
                message = detail ?: "The requested item could not be found."
            )
            502, 503, 504 -> AppError(
                kind = ErrorKind.SERVER_UNAVAILABLE,
                message = detail
                    ?: "The urcast service is currently unavailable. Please try again shortly."
            )
            in 500..599 -> AppError(
                kind = ErrorKind.SERVER_ERROR,
                message = detail ?: "The urcast server ran into a problem. Please try again later."
            )
            else -> AppError(
                kind = ErrorKind.UNKNOWN,
                message = detail ?: "Unexpected response from the server. Please try again."
            )
        }
    }

    private fun errorBody(exception: HttpException): String? = try {
        exception.response()?.errorBody()?.string()
    } catch (e: Exception) {
        null
    }

    /**
     * FastAPI reports errors as `{"detail": "..."}`. Validation errors use a list
     * of objects. This extracts a readable string from either shape. Server-provided
     * detail strings are validated messages meant for users (e.g. "Email already
     * registered"), not raw logs.
     */
    private fun extractDetail(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            val root = JsonParser.parseString(body)
            if (!root.isJsonObject) return null
            val detail = root.asJsonObject.get("detail") ?: return null
            when {
                detail.isJsonPrimitive -> detail.asString
                detail.isJsonArray -> detail.asJsonArray
                    .mapNotNull { element ->
                        if (!element.isJsonObject) return@mapNotNull null
                        element.asJsonObject.get("msg")?.asString
                    }
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n")
                detail.isJsonObject -> {
                    val obj: JsonObject = detail.asJsonObject
                    obj.get("msg")?.asString
                }
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
}
