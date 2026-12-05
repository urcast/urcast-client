package com.example.urcast.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.example.urcast.data.remote.dto.DailyForecastItemDto
import com.example.urcast.data.remote.dto.HourlyForecastItemDto
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HourlyForecastRow(
    items: List<HourlyForecastItemDto>,
    temperatureUnit: String
) {
    ScrollableRow(
        empty = items.isEmpty(),
        emptyLabel = "Hourly forecast unavailable"
    ) {
        items(items, key = { it.time ?: it.hashCode() }) { item ->
            ForecastCell(
                headline = formatHourlyTime(item.time),
                condition = item.condition,
                isDay = item.is_day,
                primaryValue = formatTemperature(item.temperature, temperatureUnit),
                secondaryValue = item.humidity?.toDoubleOrNull()?.let { "${it.toInt()}%" }
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun DailyForecastRow(
    items: List<DailyForecastItemDto>,
    temperatureUnit: String
) {
    ScrollableRow(
        empty = items.isEmpty(),
        emptyLabel = "Daily forecast unavailable"
    ) {
        items(items, key = { it.date ?: it.hashCode() }) { item ->
            ForecastCell(
                headline = formatDailyDate(item.date),
                condition = item.condition,
                isDay = true,
                primaryValue = formatTemperature(item.temperature_max, temperatureUnit),
                secondaryValue = "min " + formatTemperature(item.temperature_min, temperatureUnit)
            )
        }
    }
}

private fun formatTemperature(rawValue: String?, temperatureUnit: String): String {
    val value = rawValue?.toDoubleOrNull() ?: return "--"

    val converted = if (temperatureUnit == "°F") {
        (value * 9 / 5) + 32
    } else {
        value
    }

    return "%.0f°".format(converted)
}

@RequiresApi(Build.VERSION_CODES.O)
private fun formatHourlyTime(rawValue: String?): String {
    if (rawValue == null) return "--"

    return try {
        val localTime = LocalDateTime.parse(rawValue)
            .atZone(ZoneOffset.UTC)
            .withZoneSameInstant(ZoneId.systemDefault())
            .toLocalTime()

        localTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    } catch (e: Exception) {
        rawValue.takeLast(5)
    }
}

@RequiresApi(Build.VERSION_CODES.O)
private fun formatDailyDate(rawValue: String?): String {
    if (rawValue == null) return "--"

    return try {
        LocalDate.parse(rawValue).format(
            DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        )
    } catch (e: Exception) {
        rawValue
    }
}
