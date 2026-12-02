package com.example.urcast.data.remote.dto

data class ConditionsResponseDto(
    val node_id: Int? = null,
    val history_hours: Int? = null,
    val count: Int? = null,
    val readings: List<ConditionReadingDto> = emptyList()
)

data class ConditionReadingDto(
    val reading_id: Int? = null,
    val recorded_at: String? = null,
    val condition: String,
    val condition_source: String,
    val node_condition: String? = null,
    val api_condition: String? = null,
    val matches: Boolean? = null,
    val node: NodeMeasurementDto? = null,
    val api: ApiMeasurementDto? = null,
    val differences: List<String> = emptyList(),
    val api_filled: List<String> = emptyList(),
    val notes: List<String> = emptyList()
)

data class NodeMeasurementDto(
    val temperature: String? = null,
    val humidity: String? = null,
    val pressure: String? = null,
    val light_level: String? = null
)

data class ApiMeasurementDto(
    val temperature: String? = null,
    val humidity: String? = null,
    val pressure: String? = null,
    val cloud_cover: String? = null,
    val precipitation: String? = null,
    val weather_code: Int? = null,
    val is_day: Boolean? = null,
    val wind_speed: String? = null
)
