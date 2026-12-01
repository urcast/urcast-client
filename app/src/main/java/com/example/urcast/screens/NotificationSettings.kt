package com.example.urcast.screens

import android.R.attr.enabled
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.urcast.NotificationPreferences
import android.widget.Toast

@Composable
fun NotificationSettings() {
    val context = LocalContext.current
    val preferences = remember {
        NotificationPreferences(context)
    }

    var rainAlerts by remember {
        mutableStateOf(preferences.isEnabled("rain_alerts", true))
    }
    var weatherWarnings by remember {
        mutableStateOf(preferences.isEnabled("weather_warnings", true))
    }
    var temperatureAlerts by remember {
        mutableStateOf(preferences.isEnabled("temperature_alerts", false))
    }
    var nodeOffline by remember {
        mutableStateOf(preferences.isEnabled("node_offline", true))
    }
    var sensorProblems by remember {
        mutableStateOf(preferences.isEnabled("sensor_problems", true))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Notification Settings",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Weather notifications",
            style = MaterialTheme.typography.titleMedium
        )

        NotificationSwitch(
            title = "Rain alerts",
            description = "Notify me when rain is expected.",
            checked = rainAlerts,
            onCheckedChange = { enabled ->
                rainAlerts = enabled
                preferences.setEnabled("rain_alerts", enabled)

                Toast.makeText(
                    context,
                    if (enabled) "Rain alerts enabled" else "Rain alerts disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        NotificationSwitch(
            title = "Weather warnings",
            description = "Receive severe weather alerts.",
            checked = weatherWarnings,
            onCheckedChange = {enabled ->
                weatherWarnings = enabled
                preferences.setEnabled("weather_warnings", enabled)
                Toast.makeText(
                    context,
                    if (enabled) "Weather warnings enabled" else "Weather warnings disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        NotificationSwitch(
            title = "Temperature alerts",
            description = "Notify me about unusual temperatures.",
            checked = temperatureAlerts,
            onCheckedChange = {enabled ->
                temperatureAlerts = enabled
                preferences.setEnabled("temperature_alerts", enabled)
                Toast.makeText(
                    context,
                    if (enabled) "Temperature alerts enabled" else "Temperature alerts disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        HorizontalDivider()

        Text(
            text = "Contributor notifications",
            style = MaterialTheme.typography.titleMedium
        )

        NotificationSwitch(
            title = "Node offline",
            description = "When my weather station disconnects.",
            checked = nodeOffline,
            onCheckedChange = {enabled ->
                nodeOffline = enabled
                preferences.setEnabled("node_offline", enabled)
                Toast.makeText(
                    context,
                    if (enabled) "Node offline notifications enabled" else "Node offline notifications disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        NotificationSwitch(
            title = "Sensor problems",
            description = "When a hardware component stops responding.",
            checked = sensorProblems,
            onCheckedChange = { enabled ->
                sensorProblems = enabled
                preferences.setEnabled("sensor_problems", enabled)
                Toast.makeText(
                    context,
                    if (enabled) "Sensor problems notifications enabled" else "Sensor problems notifications disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
fun NotificationSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
