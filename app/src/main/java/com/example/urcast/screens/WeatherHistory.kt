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
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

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

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(periods) { period ->

                val latestReading = filteredReadings
                    .filter { (_, timestamp) ->
                        if (isDaily) {
                            timestamp.toLocalDate() == period
                        } else {
                            timestamp.truncatedTo(ChronoUnit.HOURS) == period
                        }
                    }
                    .maxByOrNull { it.second }

                if (latestReading == null) {
                    Text(
                        text = "${period}  |  No reading",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    val (reading, timestamp) = latestReading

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

                    val formattedTime = if (isDaily) {
                        timestamp.format(
                            DateTimeFormatter.ofPattern("dd MMM")
                        )
                    } else {
                        timestamp.format(
                            DateTimeFormatter.ofPattern("HH:mm")
                        )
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