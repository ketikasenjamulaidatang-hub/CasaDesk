package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface CasaOsApiService {

  @POST("v1/users/login")
  suspend fun login(@Body request: LoginRequest): Response<CasaResponse<LoginDataDto>>

  @POST("v1/users/refresh")
  suspend fun refreshToken(
    @Body request: RefreshTokenRequest,
  ): Response<CasaResponse<TokenPairDto>>

  @GET("v1/sys/utilization")
  suspend fun getUtilization(
    @Header("Authorization") token: String,
  ): Response<CasaResponse<UtilizationDataDto>>

  @GET("v1/sys/version")
  suspend fun getVersion(
    @Header("Authorization") token: String,
  ): Response<CasaResponse<VersionDataDto>>

  @GET("v1/sys/hardware")
  suspend fun getHardware(
    @Header("Authorization") token: String,
  ): Response<CasaResponse<HardwareInfoDto>>

  @GET("v1/disks")
  suspend fun getDisks(
    @Header("Authorization") token: String,
  ): Response<CasaResponse<DisksDataDto>>

  @GET("v1/storage")
  suspend fun getStorage(
    @Header("Authorization") token: String,
  ): Response<CasaResponse<List<StorageMountDto>>>

  @GET("v2/app_management/web/appgrid")
  suspend fun getAppGrid(
    @Header("Authorization") token: String,
  ): Response<CasaResponse<List<AppGridItemDto>>>

  @PUT("v2/app_management/compose/{id}/status")
  suspend fun setComposeAppStatus(
    @Header("Authorization") token: String,
    @Path("id") appId: String,
    @Body request: AppStatusRequest,
  ): Response<CasaResponse<Unit>>
}
