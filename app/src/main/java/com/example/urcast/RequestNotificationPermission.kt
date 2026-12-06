package com.example.urcast

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Requests POST_NOTIFICATIONS on Android 13+ the first time the UI is shown.
 *
 * Denial is handled gracefully: the app keeps working, notifications simply are
 * not posted (see [NotificationHelper.canPostNotifications]). The user can
 * re-enable them from Settings or the "Test notification" button there.
 */
@Composable
fun RequestNotificationPermission(
    onResult: (granted: Boolean) -> Unit = {}
) {

    val context = LocalContext.current

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            onResult(isGranted)
        }

        LaunchedEffect(Unit) {

            val permissionStatus = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )

            if (permissionStatus != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            } else {
                onResult(true)
            }
        }
    } else {
        // Below Android 13 the permission is granted at install time.
        LaunchedEffect(Unit) { onResult(true) }
    }
}
