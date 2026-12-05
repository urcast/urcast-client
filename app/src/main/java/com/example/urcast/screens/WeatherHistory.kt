package com.example.urcast.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.example.urcast.data.remote.dto.ConditionReadingDto
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HourlyHistoryRow(
    readings: List<ConditionReadingDto>,
    temperatureUnit: String
) {
    val now = LocalDateTime.now()
    val currentHour = now.truncatedTo(ChronoUnit.HOURS)
    val periods = (6 downTo 0).map { currentHour.minusHours(it.toLong()) }

    val cells = periods.map { period ->
        val latest = latestReadingFor(readings) { timestamp ->
            timestamp.truncatedTo(ChronoUnit.HOURS) == period
        }
        period.format(DateTimeFormatter.ofPattern("HH:mm")) to latest
    }

    ScrollableRow(empty = false, emptyLabel = "") {
        items(cells, key = { it.first }) { (label, reading) ->
            HistoryCell(
                label = label,
                reading = reading,
                temperatureUnit = temperatureUnit,
                secondarySuffix = "%"
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun DailyHistoryRow(
    readings: List<ConditionReadingDto>,
    temperatureUnit: String
) {
    val now = LocalDateTime.now()
    val periods = (6 downTo 0).map { now.toLocalDate().minusDays(it.toLong()) }

    val cells = periods.map { period ->
        val latest = latestReadingFor(readings) { timestamp ->
            timestamp.toLocalDate() == period
        }
        period.format(
            DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        ) to latest
    }

    ScrollableRow(empty = false, emptyLabel = "") {
        items(cells, key = { it.first }) { (label, reading) ->
            HistoryCell(
                label = label,
                reading = reading,
                temperatureUnit = temperatureUnit,
                secondarySuffix = "%"
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun HistoryCell(
    label: String,
    reading: ConditionReadingDto?,
    temperatureUnit: String,
    secondarySuffix: String
) {
    val temperature = reading?.node?.temperature
        ?.toDoubleOrNull()
        ?.let {
            val converted = if (temperatureUnit == "°F") {
                (it * 9 / 5) + 32
            } else {
                it
            }
            "%.0f°".format(converted)
        } ?: "--"

    val humidity = reading?.node?.humidity
        ?.toDoubleOrNull()
        ?.let { "${it.toInt()}$secondarySuffix" }

    ForecastCell(
        headline = label,
        condition = reading?.condition,
        isDay = reading?.api?.is_day,
        primaryValue = temperature,
        secondaryValue = humidity
    )
}

@RequiresApi(Build.VERSION_CODES.O)
private fun latestReadingFor(
    readings: List<ConditionReadingDto>,
    matches: (LocalDateTime) -> Boolean
): ConditionReadingDto? {
    return readings
        .mapNotNull { reading ->
            val recordedAt = reading.recorded_at ?: return@mapNotNull null
            val timestamp = try {
                OffsetDateTime.parse(recordedAt)
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime()
            } catch (e: Exception) {
                try {
                    LocalDateTime.parse(recordedAt)
                } catch (e2: Exception) {
                    return@mapNotNull null
                }
            }
            reading to timestamp
        }
        .filter { (_, timestamp) -> matches(timestamp) }
        .maxByOrNull { it.second }
        ?.first
}
