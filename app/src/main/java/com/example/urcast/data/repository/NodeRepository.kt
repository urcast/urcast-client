package com.example.urcast.data.repository

import com.example.urcast.data.remote.RetrofitClient
import com.example.urcast.data.remote.UrCastApiService
import com.example.urcast.data.remote.dto.NodeDto
import com.example.urcast.data.remote.dto.ReadingDto
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import com.example.urcast.data.remote.dto.CreateNodeRequest
import com.example.urcast.data.remote.dto.UpdateNodeRequest

class NodeRepository(
    private val api: UrCastApiService = RetrofitClient.api
) {
    suspend fun getNodes(): List<NodeDto> {
        return api.getNodes()
    }

    suspend fun getReadings(): List<ReadingDto> {
        return api.getReadings()
    }

    suspend fun getConditions(
        nodeId: Int,
        hours: Int = 24,
        limit: Int = 500
    ): ConditionsResponseDto {
        return api.getConditions(nodeId, hours, limit)
    }

    suspend fun createNode(request: CreateNodeRequest): NodeDto {
        return api.createNode(request)
    }

    suspend fun updateNode(nodeId: Int, request: UpdateNodeRequest): NodeDto {
        return api.updateNode(nodeId, request)
    }

    suspend fun deleteNode(nodeId: Int) {
        api.deleteNode(nodeId)
    }
}