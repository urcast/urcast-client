package com.example.urcast.viewmodel

import com.google.gson.JsonParser
import retrofit2.HttpException

/**
 * Turns the change-password endpoint's documented error responses into friendly,
 * field-scoped messages. It is deliberately pure (no Android dependencies) so it
 * can be unit tested directly.
 *
 * Raw server details are never logged or persisted; only a plain-language message
 * is produced.
 */
object ChangePasswordErrorMapper {

    const val INCORRECT_CURRENT = "Current password is incorrect"
    const val SAME_AS_CURRENT = "New password must be different from the current password"
    const val TOO_SHORT = "New password must be at least 8 characters"
    const val GENERIC = "Something went wrong, try again"
    const val CHECK_INPUT = "Please check the information you entered."

    fun extractDetail(exception: HttpException): String? = try {
        val body = exception.response()?.errorBody()?.string()
        if (body.isNullOrBlank()) {
            null
        } else {
            val root = JsonParser.parseString(body)
            if (!root.isJsonObject) {
                null
            } else {
                val detail = root.asJsonObject.get("detail") ?: return null
                when {
                    detail.isJsonPrimitive -> detail.asString
                    detail.isJsonArray -> detail.asJsonArray
                        .mapNotNull { element ->
                            if (!element.isJsonObject) {
                                null
                            } else {
                                element.asJsonObject.get("msg")?.asString
                            }
                        }
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(" ")
                    else -> null
                }
            }
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Returns the message and the field it belongs to for a failed attempt.
     * 401 is signalled separately via [ChangePasswordUiState.sessionExpired].
     */
    fun map(exception: HttpException): ChangePasswordUiState {
        val detail = extractDetail(exception)

        return when (exception.code()) {
            401 -> ChangePasswordUiState(sessionExpired = true)

            400 -> when {
                detail?.contains("incorrect", ignoreCase = true) == true ->
                    ChangePasswordUiState(
                        errorMessage = INCORRECT_CURRENT,
                        errorField = ChangePasswordField.CURRENT
                    )
                detail?.contains("different", ignoreCase = true) == true ->
                    ChangePasswordUiState(
                        errorMessage = SAME_AS_CURRENT,
                        errorField = ChangePasswordField.NEW
                    )
                else -> ChangePasswordUiState(errorMessage = CHECK_INPUT)
            }

            422 -> {
                val lower = detail?.lowercase().orEmpty()
                val mentionsNewPassword =
                    lower.contains("new_password") || lower.contains("at least") ||
                        lower.contains("short")
                ChangePasswordUiState(
                    errorMessage = if (mentionsNewPassword || lower.contains("8")) {
                        TOO_SHORT
                    } else {
                        CHECK_INPUT
                    },
                    errorField = ChangePasswordField.NEW
                )
            }

            else -> ChangePasswordUiState(errorMessage = GENERIC)
        }
    }
}
