package com.example.urcast.data.remote.dto

data class HourlyForecastResponseDto(
    val node_id: Int? = null,
    val hours: Int? = null,
    val count: Int? = null,
    val items: List<HourlyForecastItemDto>? = null
)

data class HourlyForecastItemDto(
    val time: String? = null,
    val condition: String? = null,
    val weather_code: Int? = null,
    val temperature: String? = null,
    val humidity: String? = null,
    val pressure: String? = null,
    val precipitation: String? = null,
    val cloud_cover: String? = null,
    val wind_speed: String? = null,
    val is_day: Boolean? = null
)

data class DailyForecastResponseDto(
    val node_id: Int? = null,
    val days: Int? = null,
    val count: Int? = null,
    val items: List<DailyForecastItemDto>? = null
)

data class DailyForecastItemDto(
    val date: String? = null,
    val condition: String? = null,
    val weather_code: Int? = null,
    val temperature_max: String? = null,
    val temperature_min: String? = null,
    val precipitation: String? = null,
    val wind_speed: String? = null
)
