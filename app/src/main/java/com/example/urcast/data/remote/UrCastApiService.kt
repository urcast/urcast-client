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
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.DELETE
import com.example.urcast.data.remote.dto.CreateNodeRequest
import com.example.urcast.data.remote.dto.FcmTokenRequest
import com.example.urcast.data.remote.dto.UpdateNodeRequest
import com.example.urcast.data.remote.dto.ChangePasswordRequest
import com.example.urcast.data.remote.dto.CreateFavouriteRequest
import com.example.urcast.data.remote.dto.FavouriteDto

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

    @POST("api/auth/password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): retrofit2.Response<Unit>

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

    @GET("api/node/{node_id}/forecast/hourly")
    suspend fun getHourlyForecast(
        @Path("node_id") nodeId: Int,
        @Query("hours") hours: Int = 7
    ): HourlyForecastResponseDto

    @GET("api/node/{node_id}/forecast/daily")
    suspend fun getDailyForecast(
        @Path("node_id") nodeId: Int,
        @Query("days") days: Int = 7
    ): DailyForecastResponseDto

    @POST("api/node")
    suspend fun createNode(
        @Body request: CreateNodeRequest
    ): NodeDto

    @POST("api/user/fcm-token")
    suspend fun updateFcmToken(
        @Body request: FcmTokenRequest
    ): retrofit2.Response<Unit>
    @PATCH("api/node/{node_id}")
    suspend fun updateNode(
        @Path("node_id") nodeId: Int,
        @Body request: UpdateNodeRequest
    ): NodeDto
    @DELETE("api/node/{node_id}")
    suspend fun deleteNode(
        @Path("node_id") nodeId: Int
    ): retrofit2.Response<Unit>

    @GET("api/user/{user_id}/favourites")
    suspend fun getFavourites(
        @Path("user_id") userId: Int
    ): List<FavouriteDto>

    @POST("api/user/{user_id}/favourites")
    suspend fun createFavourite(
        @Path("user_id") userId: Int,
        @Body request: CreateFavouriteRequest
    ): FavouriteDto

    @DELETE("api/user/{user_id}/favourites/{node_id}")
    suspend fun deleteFavourite(
        @Path("user_id") userId: Int,
        @Path("node_id") nodeId: Int
    ): retrofit2.Response<Unit>
}