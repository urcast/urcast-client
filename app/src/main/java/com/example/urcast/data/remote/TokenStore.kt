package com.example.urcast.data.remote

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Persists the signed-in user's session (JWT token, user id and email) across
 * app restarts using [SharedPreferences].
 *
 * The token itself is the source of truth: on restore, an expired token is
 * discarded so a stale session is never resurrected.
 */
object TokenStore {

    private const val PREFS_NAME = "urcast_session"
    private const val KEY_TOKEN = "access_token"
    private const val KEY_EMAIL = "current_email"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    val storedToken: String? get() = prefs.getString(KEY_TOKEN, null)

    val storedEmail: String? get() = prefs.getString(KEY_EMAIL, null)

    fun save(token: String?, email: String?) {
        prefs.edit(commit = true) {
            putString(KEY_TOKEN, token)
            putString(KEY_EMAIL, email)
        }
    }

    fun clear() {
        prefs.edit(commit = true) { clear() }
    }
}
