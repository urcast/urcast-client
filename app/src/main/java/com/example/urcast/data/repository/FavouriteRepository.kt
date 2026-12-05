package com.example.urcast.data.repository

import com.example.urcast.data.remote.RetrofitClient
import com.example.urcast.data.remote.UrCastApiService
import com.example.urcast.data.remote.dto.CreateFavouriteRequest

class FavouriteRepository(
    private val api: UrCastApiService = RetrofitClient.api
) {
    suspend fun getFavouriteNodeIds(userId: Int): Set<Int> {
        return api.getFavourites(userId).map { it.node_id }.toSet()
    }

    suspend fun addFavourite(userId: Int, nodeId: Int) {
        api.createFavourite(userId, CreateFavouriteRequest(node_id = nodeId))
    }

    suspend fun removeFavourite(userId: Int, nodeId: Int) {
        api.deleteFavourite(userId, nodeId)
    }
}
