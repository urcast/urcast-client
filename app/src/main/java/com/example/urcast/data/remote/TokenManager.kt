package com.example.urcast.data.remote

import android.util.Base64
import org.json.JSONObject

object TokenManager {
    var accessToken: String? = null
        set(value) {
            field = value
            currentUserId = value?.let { parseUserIdFromToken(it) }
        }

    var currentUserId: Int? = null

    /** Email of the signed-in user, kept so the UI can show it across recompositions. */
    var currentEmail: String? = null

    fun clear() {
        accessToken = null
        currentUserId = null
        currentEmail = null
    }

    private fun parseUserIdFromToken(token: String): Int? {
        return try {
            val parts = token.split(".")
            if (parts.size >= 2) {
                val payloadJson = String(
                    Base64.decode(parts[1], Base64.URL_SAFE or Base64.DEFAULT),
                    Charsets.UTF_8
                )
                val jsonObject = JSONObject(payloadJson)
                when {
                    jsonObject.has("user_id") -> jsonObject.getInt("user_id")
                    jsonObject.has("id") -> jsonObject.getInt("id")
                    jsonObject.has("sub") -> jsonObject.optString("sub").toIntOrNull()
                    else -> null
                }
            } else null
        } catch (e: Exception) {
            null
        }
    }
}