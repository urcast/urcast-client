package com.example.urcast

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationHelper {

    /**
     * Fallback channel. This is where the OS posts app-off (background/killed)
     * notifications, because the backend does not yet set
     * `android.notification.channel_id`. The foreground path routes by
     * [NotificationRouter.channelIdFor] instead.
     */
    const val DEFAULT_CHANNEL_ID = "urcast_alerts"

    const val CHANNEL_RAIN = "urcast_rain_alerts"
    const val CHANNEL_TEMPERATURE = "urcast_temperature_alerts"
    const val CHANNEL_SENSOR = "urcast_sensor_problems"
    const val CHANNEL_CONNECTIVITY = "urcast_node_offline"

    private val channelIds = listOf(
        DEFAULT_CHANNEL_ID,
        CHANNEL_RAIN,
        CHANNEL_TEMPERATURE,
        CHANNEL_SENSOR,
        CHANNEL_CONNECTIVITY
    )

    /** Creates every notification channel. Safe to call repeatedly. */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

        // Default channel used by the OS for app-off notifications.
        manager.createNotificationChannel(
            NotificationChannel(
                DEFAULT_CHANNEL_ID,
                "UrCast alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Weather and weather station alerts"
            }
        )

        // One channel per event type so users can mute them individually.
        NotificationRouter.eventKeys.forEach { key ->
            manager.createNotificationChannel(
                NotificationChannel(
                    NotificationRouter.channelIdFor(key),
                    NotificationRouter.channelNameFor(key),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = NotificationRouter.channelDescriptionFor(key)
                }
            )
        }
    }

    /** True when the app is allowed to post notifications. */
    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Builds and posts a notification for a push event.
     *
     * Foreground-only: the OS never auto-shows a combined payload while the app
     * is in the foreground, so the app must post it. Respects the per-key
     * toggle from [NotificationPreferences].
     */
    fun showAlert(
        context: Context,
        key: String,
        title: String,
        message: String,
        notificationId: Int,
        defaultValue: Boolean = true
    ) {
        if (!isNotificationEnabled(context, key, defaultValue)) return
        if (!canPostNotifications(context)) return

        createChannels(context)

        val channelId = NotificationRouter.channelIdFor(key)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationRouter.EXTRA_KEY, key)
            putExtra(NotificationRouter.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(NotificationRouter.EXTRA_TITLE, title)
            putExtra(NotificationRouter.EXTRA_BODY, message)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: SecurityException) {
            // Permission was revoked between the check above and notify().
        }
    }

    fun isNotificationEnabled(
        context: Context,
        key: String,
        defaultValue: Boolean = true
    ): Boolean {
        return NotificationPreferences(context).isEnabled(key, defaultValue)
    }

    // --- Test helpers (Settings screen) ------------------------------------

    fun showTestNotifications(context: Context) {
        if (!canPostNotifications(context)) {
            Toast.makeText(
                context,
                "Notifications are disabled for UrCast.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val preferences = NotificationPreferences(context)
        val messages = mutableListOf<String>()

        if (preferences.isEnabled(NotificationRouter.KEY_RAIN_ALERTS, true)) {
            messages.add("Rain expected in 30 minutes. Consider bringing an umbrella.")
        }
        if (preferences.isEnabled(NotificationRouter.KEY_TEMPERATURE_ALERTS, false)) {
            messages.add("Unusual temperature detected in your area.")
        }
        if (preferences.isEnabled(NotificationRouter.KEY_NODE_OFFLINE, true)) {
            messages.add("Your weather station has gone offline.")
        }
        if (preferences.isEnabled(NotificationRouter.KEY_SENSOR_PROBLEMS, true)) {
            messages.add("A sensor is not responding. Please check the hardware.")
        }

        if (messages.isEmpty()) {
            Toast.makeText(
                context,
                "Please enable at least one notification.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        createChannels(context)

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("UrCast notifications")
        messages.forEach { inboxStyle.addLine(it) }
        inboxStyle.setSummaryText("${messages.size} alerts")

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, DEFAULT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("UrCast notifications")
            .setContentText("${messages.size} new alerts")
            .setStyle(inboxStyle)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(2000, notification)
        } catch (e: SecurityException) {
            // Ignore: permission revoked between check and notify.
        }
    }

    /** @deprecated Use [createChannels]; kept for existing call sites. */
    fun createChannel(context: Context) = createChannels(context)
}
