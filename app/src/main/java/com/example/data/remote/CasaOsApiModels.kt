package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(
  val username: String,
  val password: String,
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
  @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class CasaResponse<T>(
  val success: Int? = null,
  val message: String? = null,
  val data: T? = null,
) {
  val isSuccess: Boolean
    get() = success == null || success in 200..299
}

@JsonClass(generateAdapter = true)
data class LoginDataDto(
  val token: TokenPairDto? = null,
  val user: UserDto? = null,
)

@JsonClass(generateAdapter = true)
data class TokenPairDto(
  @Json(name = "access_token") val accessToken: String = "",
  @Json(name = "refresh_token") val refreshToken: String = "",
  @Json(name = "expires_at") val expiresAt: Long? = null,
)

@JsonClass(generateAdapter = true)
data class UserDto(
  val id: Int? = null,
  val username: String? = null,
  val role: String? = null,
  val nickname: String? = null,
)

@JsonClass(generateAdapter = true)
data class UtilizationDataDto(
  val cpu: CpuUtilizationDto? = null,
  val mem: MemUtilizationDto? = null,
  @Json(name = "sys_disk") val sysDisk: SysDiskUtilizationDto? = null,
  val net: List<NetInterfaceDto>? = null,
)

@JsonClass(generateAdapter = true)
data class CpuUtilizationDto(
  val model: String? = null,
  val num: Int? = null,
  val percent: Double? = null,
  val temperature: Double? = null,
  val power: PowerMetricDto? = null,
)

@JsonClass(generateAdapter = true)
data class PowerMetricDto(
  val timestamp: String? = null,
  val value: String? = null,
)

@JsonClass(generateAdapter = true)
data class MemUtilizationDto(
  val total: Long? = null,
  val used: Long? = null,
  val free: Long? = null,
  val available: Long? = null,
  val usedPercent: Double? = null,
)

@JsonClass(generateAdapter = true)
data class SysDiskUtilizationDto(
  val size: Long? = null,
  val used: Long? = null,
  val avail: Long? = null,
  val usedPercent: Double? = null,
  val health: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class NetInterfaceDto(
  val name: String? = null,
  val bytesSent: Long? = null,
  val bytesRecv: Long? = null,
  val packetsSent: Long? = null,
  val packetsRecv: Long? = null,
  val errin: Long? = null,
  val errout: Long? = null,
  val dropin: Long? = null,
  val dropout: Long? = null,
)

@JsonClass(generateAdapter = true)
data class VersionDataDto(
  @Json(name = "current_version") val currentVersion: String? = null,
  @Json(name = "need_update") val needUpdate: Boolean? = null,
  val version: VersionDetailDto? = null,
)

@JsonClass(generateAdapter = true)
data class VersionDetailDto(
  val version: String? = null,
)

@JsonClass(generateAdapter = true)
data class HardwareInfoDto(
  @Json(name = "drive_type") val driveType: String? = null,
  @Json(name = "device_model") val deviceModel: String? = null,
  val arch: String? = null,
)

@JsonClass(generateAdapter = true)
data class DisksDataDto(
  val disks: List<DiskBlockDto>? = null,
  val drive: List<DiskBlockDto>? = null,
)

@JsonClass(generateAdapter = true)
data class DiskBlockDto(
  val name: String? = null,
  val path: String? = null,
  val size: Long? = null,
  val model: String? = null,
  val serial: String? = null,
  val tran: String? = null,
  val temperature: Int? = null,
  val health: String? = null,
  @Json(name = "mount_point") val mountPoint: String? = null,
  val children: List<DiskPartitionDto>? = null,
)

@JsonClass(generateAdapter = true)
data class DiskPartitionDto(
  val name: String? = null,
  val path: String? = null,
  val size: Long? = null,
  val used: Long? = null,
  val avail: Long? = null,
  @Json(name = "mount_point") val mountPoint: String? = null,
  val type: String? = null,
)

@JsonClass(generateAdapter = true)
data class StorageMountDto(
  val uuid: String? = null,
  val name: String? = null,
  val label: String? = null,
  @Json(name = "mount_point") val mountPoint: String? = null,
  val type: String? = null,
  val size: Long? = null,
  val used: Long? = null,
  val avail: Long? = null,
  val path: String? = null,
  val children: List<StorageMountDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AppGridItemDto(
  val name: String? = null,
  val title: Map<String, String>? = null,
  val icon: String? = null,
  val status: String? = null,
  val scheme: String? = null,
  val host: String? = null,
  val port: String? = null,
  val index: String? = null,
  @Json(name = "app_type") val appType: String? = null,
  @Json(name = "store_app_id") val storeAppId: String? = null,
)

@JsonClass(generateAdapter = true)
data class AppStatusRequest(
  val status: String,
)
