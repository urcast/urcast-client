package com.example.urcast.data.remote

import android.util.Base64
import org.json.JSONObject

object TokenManager {
    private var initialized = false
    private var restoring = false

    var accessToken: String? = null
        set(value) {
            field = value
            currentUserId = value?.let { parseUserIdFromToken(it) }
            if (initialized && !restoring) {
                TokenStore.save(value, currentEmail)
            }
        }

    var currentUserId: Int? = null

    /** Email of the signed-in user, kept so the UI can show it across recompositions. */
    var currentEmail: String? = null
        set(value) {
            field = value
            if (initialized && !restoring) {
                TokenStore.save(accessToken, value)
            }
        }

    /**
     * Restores a previously saved session from [TokenStore], discarding it if
     * the token has expired. Must be called once at app startup.
     */
    fun restore() {
        initialized = true
        restoring = true

        val token = TokenStore.storedToken
        if (token == null || isExpired(token)) {
            accessToken = null
            currentUserId = null
            currentEmail = null
            restoring = false
            TokenStore.clear()
            return
        }

        accessToken = token
        currentEmail = TokenStore.storedEmail

        restoring = false
    }

    fun clear() {
        accessToken = null
        currentUserId = null
        currentEmail = null
        if (initialized) {
            TokenStore.clear()
        }
    }

    /** True when the token carries an `exp` claim that is in the past. */
    fun isExpired(token: String): Boolean {
        val exp = parseExpFromToken(token) ?: return false
        return exp * 1000L <= System.currentTimeMillis()
    }

    private fun parseUserIdFromToken(token: String): Int? {
        return try {
            val jsonObject = decodePayload(token) ?: return null
            when {
                jsonObject.has("user_id") -> jsonObject.getInt("user_id")
                jsonObject.has("id") -> jsonObject.getInt("id")
                jsonObject.has("sub") -> jsonObject.optString("sub").toIntOrNull()
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseExpFromToken(token: String): Long? {
        return try {
            val jsonObject = decodePayload(token) ?: return null
            if (jsonObject.has("exp")) jsonObject.getLong("exp") else null
        } catch (e: Exception) {
            null
        }
    }

    private fun decodePayload(token: String): JSONObject? {
        val parts = token.split(".")
        if (parts.size < 2) return null
        val payloadJson = String(
            Base64.decode(parts[1], Base64.URL_SAFE or Base64.DEFAULT),
            Charsets.UTF_8
        )
        return JSONObject(payloadJson)
    }
}
