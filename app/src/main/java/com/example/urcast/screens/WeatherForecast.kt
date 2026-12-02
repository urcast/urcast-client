package com.example.urcast.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.urcast.components.conditionLabel
import com.example.urcast.components.getConditionIcon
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
fun WeatherForecast(
    page: Int,
    temperatureUnit: String,
    hourlyItems: List<HourlyForecastItemDto>,
    dailyItems: List<DailyForecastItemDto>
) {
    val isHourly = page == 0

    val title = if (isHourly) "7-Hour Forecast" else "7-Day Forecast"
    val subtitle = if (isHourly) {
        "Conditions for the next few hours"
    } else {
        "Conditions for the coming days"
    }

    val hasItems = if (isHourly) hourlyItems.isNotEmpty() else dailyItems.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (!hasItems) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Forecast unavailable",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isHourly) {
                    items(hourlyItems) { item ->
                        HourlyForecastItem(item, temperatureUnit)
                    }
                } else {
                    items(dailyItems) { item ->
                        DailyForecastItem(item, temperatureUnit)
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun HourlyForecastItem(
    item: HourlyForecastItemDto,
    temperatureUnit: String
) {
    Column(
        modifier = Modifier.width(68.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatHourlyTime(item.time),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Image(
            painter = painterResource(
                id = getConditionIcon(item.condition, item.is_day)
            ),
            contentDescription = "${conditionLabel(item.condition)} weather icon",
            modifier = Modifier.size(32.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = formatTemperature(item.temperature, temperatureUnit),
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = conditionLabel(item.condition),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun DailyForecastItem(
    item: DailyForecastItemDto,
    temperatureUnit: String
) {
    Column(
        modifier = Modifier.width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatDailyDate(item.date),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Image(
            painter = painterResource(
                id = getConditionIcon(item.condition, isDay = true)
            ),
            contentDescription = "${conditionLabel(item.condition)} weather icon",
            modifier = Modifier.size(32.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = formatTemperature(item.temperature_max, temperatureUnit),
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "min ${formatTemperature(item.temperature_min, temperatureUnit)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )

        Text(
            text = conditionLabel(item.condition),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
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
