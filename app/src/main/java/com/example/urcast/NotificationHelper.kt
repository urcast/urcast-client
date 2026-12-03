
package com.example.urcast

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationHelper {

    private const val CHANNEL_ID = "urcast_alerts"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "urcast alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Weather and weather station alerts"
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    fun showTestNotifications(context: Context) {

        // Check notification permission
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val preferences = NotificationPreferences(context)
        val messages = mutableListOf<String>()

        // Weather notifications
        if (preferences.isEnabled("rain_alerts", true)) {
            messages.add("Rain expected in 30 minutes. Consider bringing an umbrella.")
        }

        if (preferences.isEnabled("weather_warnings", true)) {
            messages.add("A severe weather warning has been issued.")
        }

        if (preferences.isEnabled("temperature_alerts", false)) {
            messages.add("Unusual temperature detected in your area.")
        }

        // Contributor notifications
        if (preferences.isEnabled("node_offline", true)) {
            messages.add("Your weather station has gone offline.")
        }

        if (preferences.isEnabled("sensor_problems", true)) {
            messages.add("A sensor is not responding. Please check the hardware.")
        }

        // No enabled notifications
        if (messages.isEmpty()) {
            Toast.makeText(
                context,
                "Please enable at least one notification.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        createChannel(context)

        // Combine all enabled alerts into one notification
        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("UrCast notifications")

        messages.forEach { message ->
            inboxStyle.addLine(message)
        }

        inboxStyle.setSummaryText("${messages.size} alerts")

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("UrCast notifications")
            .setContentText("${messages.size} new alerts")
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat
            .from(context)
            .notify(2000, notification)
    }
    fun isNotificationEnabled(
        context: Context,
        key: String,
        defaultValue: Boolean = true
    ): Boolean {
        val preferences = NotificationPreferences(context)
        return preferences.isEnabled(key, defaultValue)
    }
    fun showAlert(
        context: Context,
        key: String,
        title: String,
        message: String,
        notificationId: Int,
        defaultValue: Boolean = true
    ) {
        // Check if alert is enabled
        if (!isNotificationEnabled(context, key, defaultValue)) {
            return
        }

        // Check permission
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        createChannel(context)

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat
            .from(context)
            .notify(notificationId, notification)
    }
}
