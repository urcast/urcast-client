package com.example.urcast

/**
 * Single source of truth for how a push notification maps to an Android
 * notification channel and to an in-app navigation target.
 *
 * The backend sends a combined payload with a `notification` block (shown by
 * the OS when the app is not in the foreground) and a `data` block carrying the
 * routing fields:
 *
 *   data.key            -> the setting key / event type (see [eventKeys])
 *   data.notificationId -> an int (as a string) identifying the event
 *   data.title          -> notification title
 *   data.body           -> notification body
 *
 * Only the foreground path can choose the channel: the OS does not read
 * `data.key` for app-off notifications, so those land in the default channel
 * (see [NotificationHelper.DEFAULT_CHANNEL_ID]). If per-key channels are wanted
 * while the app is closed, the backend must set `android.notification.channel_id`
 * to the channel id for the event key.
 */
object NotificationRouter {

    // Event keys sent by the backend in `data.key`.
    const val KEY_TEMPERATURE_ALERTS = "temperature_alerts"
    const val KEY_RAIN_ALERTS = "rain_alerts"
    const val KEY_SENSOR_PROBLEMS = "sensor_problems"
    const val KEY_NODE_OFFLINE = "node_offline"

    /** All keys the app knows about, in a stable order. */
    val eventKeys = listOf(
        KEY_RAIN_ALERTS,
        KEY_TEMPERATURE_ALERTS,
        KEY_NODE_OFFLINE,
        KEY_SENSOR_PROBLEMS
    )

    /** Extras keys used to carry routing data through a PendingIntent. */
    const val EXTRA_KEY = "urcast_key"
    const val EXTRA_NOTIFICATION_ID = "urcast_notification_id"
    const val EXTRA_TITLE = "urcast_title"
    const val EXTRA_BODY = "urcast_body"

    /** Where a tapped notification should take the user. */
    enum class Target {
        /** A node/station screen (offline, back online, temperature, rain). */
        NODE,

        /** Node hardware diagnostics (sensor problems). */
        NODE_DIAGNOSTICS
    }

    /**
     * The channel an event should be posted to in the foreground. Each event
     * type gets its own channel so the user can mute it individually, matching
     * the toggles in [com.example.urcast.screens.NotificationSettings].
     */
    fun channelIdFor(key: String?): String = when (key) {
        KEY_TEMPERATURE_ALERTS -> NotificationHelper.CHANNEL_TEMPERATURE
        KEY_RAIN_ALERTS -> NotificationHelper.CHANNEL_RAIN
        KEY_SENSOR_PROBLEMS -> NotificationHelper.CHANNEL_SENSOR
        KEY_NODE_OFFLINE -> NotificationHelper.CHANNEL_CONNECTIVITY
        else -> NotificationHelper.DEFAULT_CHANNEL_ID
    }

    /** Human-readable channel name shown in Android's per-app settings. */
    fun channelNameFor(key: String?): String = when (key) {
        KEY_TEMPERATURE_ALERTS -> "Temperature alerts"
        KEY_RAIN_ALERTS -> "Rain alerts"
        KEY_SENSOR_PROBLEMS -> "Sensor problems"
        KEY_NODE_OFFLINE -> "Station connectivity"
        else -> "Alerts"
    }

    fun channelDescriptionFor(key: String?): String = when (key) {
        KEY_TEMPERATURE_ALERTS -> "High and freezing temperature alerts"
        KEY_RAIN_ALERTS -> "Rain expected alerts"
        KEY_SENSOR_PROBLEMS -> "Hardware sensor issue alerts"
        KEY_NODE_OFFLINE -> "Station offline and back online alerts"
        else -> "Weather and station alerts"
    }

    /**
     * Maps an event key to the in-app destination a tap should open.
     * [node_offline] covers both going offline and coming back online; both go
     * to the station screen.
     */
    fun targetFor(key: String?): Target = when (key) {
        KEY_SENSOR_PROBLEMS -> Target.NODE_DIAGNOSTICS
        else -> Target.NODE
    }

    /** The setting key used by [NotificationPreferences]; defaults to the key. */
    fun preferenceKeyFor(key: String?): String = key ?: KEY_NODE_OFFLINE
}
