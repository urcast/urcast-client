package com.example.urcast.data.remote.dto

data class FavouriteDto(
    val user_id: Int,
    val node_id: Int
)

data class CreateFavouriteRequest(
    val node_id: Int
)
