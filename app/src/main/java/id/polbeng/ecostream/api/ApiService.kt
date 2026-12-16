package id.polbeng.ecostream.api

import id.polbeng.ecostream.model.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<AuthResponse>

    @GET("barriers")
    suspend fun getBarriers(@Header("Authorization") auth: String): Response<BarrierListResponse>

    @GET("barriers/{id}")
    suspend fun getBarrier(
        @Path("id") id: String,
        @Header("Authorization") auth: String
    ): Response<BarrierDetailResponse>

    @GET("barriers/{id}/telemetry")
    suspend fun getTelemetry(
        @Path("id") id: String,
        @Query("range") range: String = "24h",
        @Header("Authorization") auth: String
    ): Response<TelemetryResponse>

    @GET("alerts")
    suspend fun getAlerts(
        @Query("status") status: String,
        @Header("Authorization") auth: String
    ): Response<AlertListResponse>

    @GET("alerts")
    suspend fun getAllAlerts(
        @Header("Authorization") auth: String
    ): Response<AlertListResponse>

    @PATCH("alerts/{id}")
    suspend fun patchAlert(
        @Path("id") id: String,
        @Header("Authorization") auth: String,
        @Body body: AlertPatchRequest
    ): Response<AlertPatchResponse>

    @Multipart
    @POST("uploads")
    suspend fun uploadPhoto(
        @Part photo: MultipartBody.Part,
        @Header("Authorization") auth: String
    ): Response<UploadResponse>

    @POST("evacuations")
    suspend fun postEvacuation(
        @Header("Authorization") auth: String,
        @Body body: EvacuationRequest
    ): Response<EvacuationResponse>

    @GET("evacuations")
    suspend fun getEvacuations(@Header("Authorization") auth: String): Response<EvacuationListResponse>

    @POST("barriers/{id}/cmd")
    suspend fun postCommand(
        @Path("id") id: String,
        @Header("Authorization") auth: String,
        @Body body: CommandRequest
    ): Response<CommandResponse>
}
