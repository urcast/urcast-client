package com.example.urcast

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A deep-link request parsed from a tapped notification. The UI observes
 * [requests] and navigates accordingly, then the request is consumed.
 */
data class NotificationNavRequest(
    val key: String,
    val notificationId: Int,
    val target: NotificationRouter.Target
)

/**
 * Bridges notification taps (which arrive on [android.app.Activity] intents,
 * possibly before the Compose UI is ready) to the running UI.
 *
 * Uses a replay buffer so a tap that cold-starts the app is not lost before
 * [com.example.urcast.screens.MainLayout] starts collecting.
 */
object NotificationNavigator {

    private val _requests = MutableSharedFlow<NotificationNavRequest>(
        replay = 1,
        extraBufferCapacity = 8
    )
    val requests: SharedFlow<NotificationNavRequest> = _requests.asSharedFlow()

    /** Parses routing data from a notification intent and emits a request. */
    fun handleIntent(intent: android.content.Intent?) {
        val key = intent?.getStringExtra(NotificationRouter.EXTRA_KEY) ?: return
        val notificationId =
            intent.getIntExtra(NotificationRouter.EXTRA_NOTIFICATION_ID, 0)

        _requests.tryEmit(
            NotificationNavRequest(
                key = key,
                notificationId = notificationId,
                target = NotificationRouter.targetFor(key)
            )
        )
    }
}
