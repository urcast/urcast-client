package com.example.urcast

data class WeatherNode(
    val name: String,
    val temperature: Double?,
    val humidity: Int?,
    val pressure: Double?,
    val lightLevel: Double?,
    val lastRecorded: String,
    val iconFileName: String,
    val latitude: Double,
    val longitude: Double,
    val locationName: String? = null,
    val hardwareComponents: List<HardwareComponent> = emptyList()
)
