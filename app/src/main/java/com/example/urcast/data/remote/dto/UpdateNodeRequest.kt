package com.example.urcast.data.remote.dto
data class UpdateNodeRequest(
    val node_name: String,
    val latitude: Double,
    val longitude: Double,
    val location_name: String,
    val status: String? = null
)
