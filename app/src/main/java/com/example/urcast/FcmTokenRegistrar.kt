package com.example.urcast

import android.content.Context
import android.util.Log
import com.example.urcast.data.remote.RetrofitClient
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.remote.dto.FcmTokenRequest
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Registers this device's FCM token with the backend for the signed-in user.
 *
 * The backend only pushes to the OWNER of a node, so the token must be
 * registered against the currently logged-in user (the JWT is attached by the
 * OkHttp interceptor in [RetrofitClient]).
 *
 * Tokens rotate, so we:
 *  - re-register whenever [FirebaseMessaging.getToken] changes (onNewToken),
 *  - re-register on app start / after login when the current token differs from
 *    the one we last sent successfully.
 */
object FcmTokenRegistrar {

    private const val TAG = "UrCastFCM"
    private const val PREFS_NAME = "urcast_fcm"
    private const val KEY_REGISTERED_TOKEN = "registered_fcm_token"

    private val scope = CoroutineScope(Dispatchers.IO)

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun lastRegisteredToken(context: Context): String? =
        prefs(context).getString(KEY_REGISTERED_TOKEN, null)

    private fun setLastRegisteredToken(context: Context, token: String?) {
        prefs(context).edit().putString(KEY_REGISTERED_TOKEN, token).apply()
    }

    /**
     * Fetches the current FCM token and, if it differs from the last one we
     * successfully registered, POSTs it to the backend. Call on app start and
     * after a successful login/registration.
     */
    fun syncCurrentToken(context: Context) {
        val appContext = context.applicationContext

        if (TokenManager.accessToken == null) {
            Log.d(TAG, "No session; skipping FCM token sync")
            return
        }

        scope.launch {
            try {
                val currentToken = FirebaseMessaging.getInstance().token.await()
                if (currentToken == null) {
                    Log.w(TAG, "FCM token was null; will retry on next app start")
                    return@launch
                }

                if (currentToken == lastRegisteredToken(appContext)) {
                    Log.d(TAG, "FCM token unchanged; no registration needed")
                    return@launch
                }

                register(appContext, currentToken)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to obtain FCM token", e)
            }
        }
    }

    /**
     * Registers [token] with the backend. Called from
     * [FirebaseMessagingService.onNewToken] and [syncCurrentToken].
     */
    fun register(context: Context, token: String) {
        val appContext = context.applicationContext
        scope.launch {
            doRegister(appContext, token)
        }
    }

    private suspend fun doRegister(context: Context, token: String) {
        if (TokenManager.accessToken == null) {
            // No session yet; syncCurrentToken() will pick it up after login.
            Log.d(TAG, "No session; deferring FCM token registration")
            return
        }

        try {
            val response = RetrofitClient.api.updateFcmToken(FcmTokenRequest(token))
            if (response.isSuccessful) {
                setLastRegisteredToken(context, token)
                Log.d(TAG, "FCM token registered (HTTP ${response.code()})")
            } else {
                Log.w(TAG, "FCM token registration failed (HTTP ${response.code()})")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register FCM token", e)
        }
    }

    /** Clears the cached token so the next login re-registers it. */
    fun clear(context: Context) {
        setLastRegisteredToken(context, null)
    }
}
