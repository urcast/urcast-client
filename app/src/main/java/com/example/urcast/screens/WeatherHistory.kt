package com.example.urcast.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.urcast.data.remote.dto.ReadingDto
import java.time.OffsetDateTime
import java.time.Duration

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun WeatherHistory(
    page: Int,
    readings: List<ReadingDto>,
    nodeId: Int?,
    temperatureUnit: String
) {
    val isDaily = page == 0

    val now = java.time.Instant.now()

    val filteredReadings = readings
        .filter { it.node_id == nodeId }
        .mapNotNull { reading ->
            try {
                val timestamp = OffsetDateTime
                    .parse(reading.recorded_at)
                    .toInstant()

                reading to timestamp
            } catch (e: Exception) {
                null
            }
        }
        .filter { (_, timestamp) ->
            val age = Duration.between(timestamp, now)

            if (isDaily) {
                age.toDays() < 7 && !age.isNegative
            } else {
                age.toHours() < 7 && !age.isNegative
            }
        }
        .sortedByDescending { it.second }
        .take(7)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        Text(
            text = if (isDaily) "7-Day History" else "7-Hour History",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Historical sensor readings",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredReadings.isEmpty()) {
            Text(
                text = "No historical readings available.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredReadings) { (reading, timestamp) ->

                    val temperature = reading.temperature?.let {
                        val converted = if (temperatureUnit == "°F") {
                            (it * 9 / 5) + 32
                        } else {
                            it
                        }

                        "%.1f%s".format(converted, temperatureUnit)
                    } ?: "--"

                    val humidity = reading.humidity?.let {
                        "${it.toInt()}%"
                    } ?: "--"

                    val pressure = reading.pressure?.let {
                        "%.1f hPa".format(it)
                    } ?: "--"

                    val light = reading.light_level?.let {
                        "%.0f lux".format(it)
                    } ?: "--"

                    val formattedTime = timestamp
                        .atZone(java.time.ZoneId.systemDefault())
                        .let {
                            if (isDaily) {
                                it.format(
                                    java.time.format.DateTimeFormatter.ofPattern("dd MMM")
                                )
                            } else {
                                it.format(
                                    java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                                )
                            }
                        }

                    Text(
                        text = "$formattedTime  |  $temperature  |  $humidity  |  $pressure  |  $light",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}