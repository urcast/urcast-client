package com.example.urcast.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.urcast.components.getWeatherIcon
import com.example.urcast.components.selectWeatherIcon
import com.example.urcast.data.remote.dto.ReadingDto
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun WeatherHistory(
    page: Int,
    readings: List<ReadingDto>,
    nodeId: Int?,
    temperatureUnit: String
) {
    val isDaily = page == 0

    val now = LocalDateTime.now()

    val filteredReadings = readings
        .filter { it.node_id == nodeId }
        .mapNotNull { reading ->
            try {
                val timestamp = try {
                    OffsetDateTime.parse(reading.recorded_at)
                        .atZoneSameInstant(ZoneId.systemDefault())
                        .toLocalDateTime()
                } catch (e: Exception) {
                    LocalDateTime.parse(reading.recorded_at)
                }

                reading to timestamp
            } catch (e: Exception) {
                null
            }
        }

    val periods = if (isDaily) {
        (6 downTo 0).map {
            now.toLocalDate().minusDays(it.toLong())
        }
    } else {
        val currentHour = now.truncatedTo(ChronoUnit.HOURS)

        (6 downTo 0).map {
            currentHour.minusHours(it.toLong())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp, horizontal = 12.dp)
    ) {
        Text(
            text = if (isDaily) "7 Days History" else "7 Hours History",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = if (isDaily)
                "Historical weather readings"
            else
                "Recent weather readings",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            periods.forEach { period ->

                val latestReading = filteredReadings
                    .filter { (_, timestamp) ->
                        if (isDaily) {
                            timestamp.toLocalDate() == period
                        } else {
                            timestamp.truncatedTo(ChronoUnit.HOURS) == period
                        }
                    }
                    .maxByOrNull { it.second }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val label = if (isDaily) {
                        (period as LocalDate).format(
                            DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
                        )
                    } else {
                        (period as LocalDateTime).format(
                            DateTimeFormatter.ofPattern("HH:mm")
                        )
                    }

                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (latestReading != null) {
                        val (reading, timestamp) = latestReading

                        val previousReading = filteredReadings
                            .filter { it.second < timestamp }
                            .maxByOrNull { it.second }
                            ?.first

                        val icon = selectWeatherIcon(
                            temperature = reading.temperature,
                            humidity = reading.humidity,
                            pressure = reading.pressure,
                            previousPressure = previousReading?.pressure,
                            lightLevel = reading.light_level,
                            previousLightLevel = previousReading?.light_level
                        )

                        Image(
                            painter = painterResource(
                                id = getWeatherIcon(icon)
                            ),
                            contentDescription = "Weather condition",
                            modifier = Modifier.size(32.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val temperature = reading.temperature?.let {
                            val converted = if (temperatureUnit == "°F") {
                                (it * 9 / 5) + 32
                            } else {
                                it
                            }

                            "%.0f°".format(converted)
                        } ?: "--"

                        Text(
                            text = temperature,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            text = reading.humidity?.let {
                                "${it.toInt()}%"
                            } ?: "--",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "--",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            text = "--",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}