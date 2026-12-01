
package com.example.urcast

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.urcast.RequestNotificationPermission
import com.example.urcast.screens.MainLayout
import com.example.urcast.ui.theme.UrcastTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create notification channel
        NotificationHelper.createChannel(this)

        setContent {
            var isDarkTheme by remember { mutableStateOf(false) }
            var fontSize by remember { mutableStateOf("Medium") }
            var highContrast by remember { mutableStateOf(false) }
            var temperatureUnit by remember { mutableStateOf("°C") }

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
}
