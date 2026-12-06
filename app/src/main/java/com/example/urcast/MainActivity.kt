
package com.example.urcast

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import com.example.urcast.RequestNotificationPermission
import com.example.urcast.screens.MainLayout
import com.example.urcast.ui.theme.UrcastTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create notification channels
        NotificationHelper.createChannels(this)

        // Handle a tap that cold-started the app (killed/backgrounded).
        NotificationNavigator.handleIntent(intent)

        setContent {
            // Default to the device's dark-mode setting; the user can override it.
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) }
            var fontSize by remember { mutableStateOf("Medium") }
            var highContrast by remember { mutableStateOf(false) }
            var temperatureUnit by remember { mutableStateOf("°C") }

            // Keep the system bar icons legible against the app's chosen theme.
            val isDark = isDarkTheme
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            UrcastTheme(
                darkTheme = isDarkTheme,
                fontSize = fontSize,
                highContrast = highContrast
            ) {
                // Request notification permission
                RequestNotificationPermission()

                // Main application
                MainLayout(
                    isDarkTheme = isDarkTheme,
                    onThemeChange = { isDarkTheme = it },
                    fontSize = fontSize,
                    onFontSizeChange = { fontSize = it },
                    highContrast = highContrast,
                    onHighContrastChange = { highContrast = it },
                    temperatureUnit = temperatureUnit,
                    onTemperatureUnitChange = { temperatureUnit = it }
                )
            }
        }
    }

    /**
     * A tap on an existing task's notification is delivered here (launchMode is
     * singleTop), so route it through the same navigator the cold-start path uses.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NotificationNavigator.handleIntent(intent)
    }
}
