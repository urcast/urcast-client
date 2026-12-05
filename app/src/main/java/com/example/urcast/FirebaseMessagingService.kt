package com.example.urcast

import android.util.Log
import com.example.urcast.data.remote.RetrofitClient
import com.example.urcast.data.remote.dto.FcmTokenRequest
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        Log.d("UrCastFCM", "New FCM token: $token")

        // Send token to FastAPI backend asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            try {
                RetrofitClient.api.updateFcmToken(FcmTokenRequest(token))
                Log.d("UrCastFCM", "FCM token sent to backend successfully")
            } catch (e: Exception) {
                Log.e("UrCastFCM", "Failed to send FCM token to backend", e)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.data["title"] ?: "UrCast"
        val body = message.data["body"] ?: "You have a new update."
        val key = message.data["key"] ?: "weather_warnings"
        val notificationId = message.data["notificationId"]?.toIntOrNull() ?: 1001

        NotificationHelper.showAlert(
            context = applicationContext,
            key = key,
            title = title,
            message = body,
            notificationId = notificationId
        )
    }
}