package com.example.urcast.data.remote

/**
 * A structured, user-facing error produced when a network or API call fails.
 *
 * [message] is safe to show directly in the UI. [technicalDetails] carries the
 * raw underlying information (exception name, HTTP status, response body, ...)
 * so users can troubleshoot or report the problem.
 */
data class AppError(
    val kind: ErrorKind,
    val message: String,
    val technicalDetails: String? = null
)

enum class ErrorKind {
    /** The device has no usable internet connection. */
    NO_CONNECTION,

    /** The request timed out before the server responded. */
    TIMEOUT,

    /** The API could not be reached, or is down / unreachable. */
    SERVER_UNAVAILABLE,

    /** The server rejected the request because authentication failed (401). */
    UNAUTHORIZED,

    /** The user is authenticated but not allowed to perform the action (403). */
    FORBIDDEN,

    /** The requested resource was not found (404). */
    NOT_FOUND,

    /** The server rejected the submitted data (400/422 validation). */
    VALIDATION,

    /** The server returned an unexpected 5xx error. */
    SERVER_ERROR,

    /** Anything else (parsing, unexpected exceptions). */
    UNKNOWN
}
