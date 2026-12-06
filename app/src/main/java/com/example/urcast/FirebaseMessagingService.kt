package com.example.urcast

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FirebaseMessagingService : FirebaseMessagingService() {

    /**
     * Called when FCM issues a new registration token (first run and on
     * rotation). Re-register it against the signed-in user so pushes keep
     * flowing; a stale token means no notifications.
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)

        Log.d(TAG, "New FCM token received")
        FcmTokenRegistrar.register(applicationContext, token)
    }

    /**
     * Called only while the app is in the FOREGROUND for messages that carry a
     * `data` block. When the app is backgrounded or killed, the OS shows the
     * `notification` block itself and this is NOT called.
     *
     * The OS never auto-shows a notification for a foreground message, so we
     * build and post it ourselves, routed by `data.key`.
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val data = message.data
        val notification = message.notification

        val title = data["title"]
            ?: notification?.title
            ?: "UrCast"

        val body = data["body"]
            ?: notification?.body
            ?: "You have a new update."

        val key = data["key"] ?: NotificationRouter.KEY_NODE_OFFLINE
        val notificationId = data["notificationId"]?.toIntOrNull() ?: 1001

        NotificationHelper.showAlert(
            context = applicationContext,
            key = key,
            title = title,
            message = body,
            notificationId = notificationId
        )
    }

    private companion object {
        const val TAG = "UrCastFCM"
    }
}
