
package com.example.urcast.components

import com.example.urcast.R

fun getWeatherIcon(condition: String): Int {
    return when (condition.trim().lowercase()) {
        "clear_day" -> R.drawable.clear_day
        "clear_night" -> R.drawable.clear_night
        "cloudy" -> R.drawable.cloudy
        "cloudy_1_day" -> R.drawable.cloudy_1_day
        "cloudy_1_night" -> R.drawable.cloudy_1_night
        "day" -> R.drawable.day
        "fog" -> R.drawable.fog
        "frost" -> R.drawable.frost
        "haze_day" -> R.drawable.haze_day
        "haze_night" -> R.drawable.haze_night
        "rainy_1" -> R.drawable.rainy_1
        "rainy_1_day" -> R.drawable.rainy_1_day
        "rainy_1_night" -> R.drawable.rainy_1_night
        "rainy_3_day" -> R.drawable.rainy_3_day
        "rainy_3_night" -> R.drawable.rainy_3_night
        else -> R.drawable.clear_day
    }
}

fun getConditionIcon(condition: String?, isDay: Boolean?): Int {
    val day = isDay ?: true

    return when (condition?.trim()?.lowercase()) {
        "sunny" -> if (day) R.drawable.clear_day else R.drawable.clear_night
        "cloudy" -> if (day) R.drawable.cloudy_1_day else R.drawable.cloudy_1_night
        "rainy" -> if (day) R.drawable.rainy_3_day else R.drawable.rainy_3_night
        "snowy" -> R.drawable.frost
        "foggy" -> R.drawable.fog
        "stormy" -> if (day) R.drawable.rainy_3_day else R.drawable.rainy_3_night
        else -> if (day) R.drawable.clear_day else R.drawable.clear_night
    }
}

fun conditionLabel(condition: String?): String {
    return when (condition?.trim()?.lowercase()) {
        "sunny" -> "Sunny"
        "cloudy" -> "Cloudy"
        "rainy" -> "Rainy"
        "snowy" -> "Snowy"
        "foggy" -> "Foggy"
        "stormy" -> "Stormy"
        else -> "Unknown"
    }
}

fun selectWeatherIcon(
    temperature: Double?,
    humidity: Double?,
    pressure: Double?,
    previousPressure: Double?,
    lightLevel: Double?,
    previousLightLevel: Double?
): String {

    val isDay = lightLevel != null && lightLevel >= 100

    val pressureDrop = if (pressure != null && previousPressure != null) {
        previousPressure - pressure
    } else {
        0.0
    }

    val lightDrop = if (
        lightLevel != null &&
        previousLightLevel != null &&
        previousLightLevel > 0
    ) {
        (previousLightLevel - lightLevel) / previousLightLevel
    } else {
        0.0
    }

    val pressureIsFalling = pressureDrop >= 1.0
    val lightIsDropping = lightDrop >= 0.30

    val possibleRain =
        humidity != null &&
                humidity >= 85 &&
                pressureIsFalling &&
                lightIsDropping

    val possibleHeavyRain =
        humidity != null &&
                humidity >= 95 &&
                pressureDrop >= 2.0 &&
                lightDrop >= 0.50

    return when {
        // Very cold conditions
        temperature != null && temperature <= 0 ->
            "frost"

        // Stronger possible rainfall
        possibleHeavyRain ->
            if (isDay) "rainy_3_day" else "rainy_3_night"

        // Possible rainfall
        possibleRain ->
            if (isDay) "rainy_1_day" else "rainy_1_night"

        // Rain indicators, but insufficient light information
        humidity != null && humidity >= 85 && pressureIsFalling ->
            "rainy_1"

        // Very high humidity and low light
        humidity != null && humidity >= 90 && !isDay ->
            "fog"

        // High humidity
        humidity != null && humidity >= 80 ->
            if (isDay) "haze_day" else "haze_night"

        // Falling pressure
        pressureIsFalling ->
            if (isDay) "cloudy_1_day" else "cloudy_1_night"

        // Humid conditions without falling pressure
        humidity != null && humidity >= 70 ->
            "cloudy"

        // Very bright, relatively dry conditions
        lightLevel != null && lightLevel >= 10000 &&
                humidity != null && humidity < 60 ->
            "day"

        isDay -> "clear_day"
        else -> "clear_night"
    }
}