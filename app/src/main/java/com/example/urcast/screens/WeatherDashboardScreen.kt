package com.example.urcast.screens

import com.example.urcast.components.ReadingTile
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.urcast.WeatherNode
import com.example.urcast.components.conditionLabel
import com.example.urcast.components.getConditionIcon
import com.example.urcast.components.getWeatherIcon
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto

private data class DisplayedMetric(
    val value: Double?,
    val fromForecast: Boolean
)

@Composable
fun WeatherDashboardScreen(
    node: WeatherNode,
    temperatureUnit: String,
    conditions: ConditionsResponseDto?,
    hourlyForecast: HourlyForecastResponseDto?,
    dailyForecast: DailyForecastResponseDto?
) {
    val latest = conditions?.readings?.firstOrNull()
    val api = latest?.api
    val apiFilled = latest?.api_filled.orEmpty()

    fun resolveMetric(field: String, rawNodeValue: String?, fallback: Double?): DisplayedMetric {
        val nodeValue = rawNodeValue?.toDoubleOrNull()

        if (nodeValue != null) {
            return DisplayedMetric(nodeValue, false)
        }

        val filledValue = if (apiFilled.contains(field)) {
            when (field) {
                "temperature" -> api?.temperature
                "humidity" -> api?.humidity
                "pressure" -> api?.pressure
                else -> null
            }?.toDoubleOrNull()
        } else {
            null
        }

        return DisplayedMetric(filledValue ?: fallback, filledValue != null)
    }

    val temperature = resolveMetric(
        "temperature",
        latest?.node?.temperature,
        node.temperature
    )
    val humidity = resolveMetric(
        "humidity",
        latest?.node?.humidity,
        node.humidity?.toDouble()
    )
    val pressure = resolveMetric(
        "pressure",
        latest?.node?.pressure,
        node.pressure
    )
    val lightLevel = resolveMetric(
        "light_level",
        latest?.node?.light_level,
        node.lightLevel
    )

    val displayedTemperature = temperature.value?.let {
        if (temperatureUnit == "°F") {
            (it * 9 / 5) + 32
        } else {
            it
        }
    }

    val temperatureText = displayedTemperature
        ?.let { "%.0f%s".format(it, temperatureUnit) }
        ?: "--"
    val temperatureSuffix = if (temperature.fromForecast) " (forecast)" else ""

    val humidityText = humidity.value
        ?.let { "${it.toInt()}%${if (humidity.fromForecast) " (forecast)" else ""}" }
        ?: "--"

    val pressureText = pressure.value
        ?.let { "${it.toInt()} hPa${if (pressure.fromForecast) " (forecast)" else ""}" }
        ?: "--"

    val lightLevelText = lightLevel.value
        ?.let { "${it.toInt()} lux" }
        ?: "--"

    val isDay = api?.is_day
        ?: lightLevel.value?.let { it >= 100.0 }
        ?: true

    val conditionIcon = if (latest != null) {
        getConditionIcon(latest.condition, isDay)
    } else {
        getWeatherIcon(node.iconFileName)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Main weather card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "YOUR LOCAL WEATHER",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = conditionIcon),
                        contentDescription = if (latest != null) {
                            "${conditionLabel(latest.condition)} weather icon"
                        } else {
                            "${node.iconFileName} weather icon"
                        },
                        modifier = Modifier.size(110.dp)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        if (latest != null) {
                            Text(
                                text = conditionLabel(latest.condition),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        Text(
                            text = temperatureText + temperatureSuffix,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Text(
                            text = "Latest temperature",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                val nodeCondition = latest?.node_condition
                val apiCondition = latest?.api_condition

                if (nodeCondition != null && apiCondition != null) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Sensor: ${conditionLabel(nodeCondition)} · " +
                                "Forecast: ${conditionLabel(apiCondition)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                        .copy(alpha = 0.2f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "Last recorded: ${node.lastRecorded}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        if (latest?.matches == false) {
            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )

                    Column {
                        Text(
                            text = "Sensor and forecast disagree",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )

                        if (latest.differences.orEmpty().isNotEmpty()) {
                            Text(
                                text = "Different: ${latest.differences.orEmpty().joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        latest.notes.orEmpty().forEach { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        WeatherOverview(
            temperatureUnit = temperatureUnit,
            readings = conditions?.readings.orEmpty(),
            hourlyForecast = hourlyForecast,
            dailyForecast = dailyForecast
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Current readings",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (conditions != null && conditions.readings.isEmpty()) {
            Text(
                text = "No recent data for this node.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReadingTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Thermostat,
                label = "Temperature",
                value = temperatureText + temperatureSuffix,
                lightContainerColor = Color(0xFFFFEBEE),
                darkContainerColor = Color(0xFF2C1E1A),
                iconTint = Color(0xFFE53935)
            )

            ReadingTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.WaterDrop,
                label = "Humidity",
                value = humidityText,
                lightContainerColor = Color(0xFFE3F2FD),
                darkContainerColor = Color(0xFF1A2332),
                iconTint = Color(0xFF1E88E5)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReadingTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Speed,
                label = "Pressure",
                value = pressureText,
                lightContainerColor = Color(0xFFF3E5F5),
                darkContainerColor = Color(0xFF221A30),
                iconTint = Color(0xFF8E24AA)
            )

            ReadingTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.WbSunny,
                label = "Light level",
                value = lightLevelText,
                lightContainerColor = Color(0xFFFFFDE7),
                darkContainerColor = Color(0xFF2E2A1A),
                iconTint = Color(0xFFFBC02D)
            )
        }

        if (api != null) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Forecast conditions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Cloud cover: ${api.cloud_cover ?: "--"}%")
                    Text("Precipitation: ${api.precipitation ?: "--"} mm")
                    Text("Wind speed: ${api.wind_speed ?: "--"} km/h")
                    api.is_day?.let {
                        Text(if (it) "Daytime" else "Night-time")
                    }
                }
            }
        }
    }
}
