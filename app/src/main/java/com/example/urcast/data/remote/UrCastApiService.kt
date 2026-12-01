package com.example.urcast.data.remote

import retrofit2.http.GET
import com.example.urcast.data.remote.dto.LoginRequest
import com.example.urcast.data.remote.dto.NodeDto
import com.example.urcast.data.remote.dto.TokenResponse
import retrofit2.http.Body
import retrofit2.http.POST
import com.example.urcast.data.remote.dto.RegisterRequest
import com.example.urcast.data.remote.dto.RegisterResponse
import com.example.urcast.data.remote.dto.ReadingDto
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.DELETE
import com.example.urcast.data.remote.dto.CreateNodeRequest
import com.example.urcast.data.remote.dto.UpdateNodeRequest

interface UrCastApiService {

    @GET("api/nodes")
    suspend fun getNodes(): List<NodeDto>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): TokenResponse

    @POST("api/user")
    suspend fun register(
        @Body request: RegisterRequest
    ): RegisterResponse

    @GET("api/readings")
    suspend fun getReadings(): List<ReadingDto>

    @GET("api/reading/{reading_id}")
    suspend fun getReading(
        @Path("reading_id") readingId: Int
    ): ReadingDto

    @GET("api/node/{node_id}/conditions")
    suspend fun getConditions(
        @Path("node_id") nodeId: Int,
        @Query("hours") hours: Int = 24,
        @Query("limit") limit: Int = 500
    ): ConditionsResponseDto

    @POST("api/node")
    suspend fun createNode(
        @Body request: CreateNodeRequest
    ): NodeDto
    @PATCH("api/node/{node_id}")
    suspend fun updateNode(
        @Path("node_id") nodeId: Int,
        @Body request: UpdateNodeRequest
    ): NodeDto
    @DELETE("api/node/{node_id}")
    suspend fun deleteNode(
        @Path("node_id") nodeId: Int
    ): retrofit2.Response<Unit>
}