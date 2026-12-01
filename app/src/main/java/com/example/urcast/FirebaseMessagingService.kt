
package com.example.urcast

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        Log.d("UrCastFCM", "New FCM token: $token")

        // Later, send this token to your FastAPI backend
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.data["title"] ?: "UrCast"
        val body = message.data["body"] ?: "You have a new update."

        val key = message.data["key"] ?: "weather_warnings"

        val notificationId = message.data["notificationId"]?.toIntOrNull()
            ?: 1001

        NotificationHelper.showAlert(
            context = applicationContext,
            key = key,
            title = title,
            message = body,
            notificationId = notificationId
        )
    }
}
