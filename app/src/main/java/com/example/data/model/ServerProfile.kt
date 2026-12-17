package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ServerProfile(
  val id: String,
  val name: String,
  val baseUrl: String,
  val username: String,
  val password: String,
  val accessToken: String = "",
  val refreshToken: String = "",
  val lastKnownVersion: String = "",
)

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  DARK("Dark"),
  LIGHT("Light"),
}

data class TelemetrySample(
  val timestampMillis: Long,
  val cpuPercent: Float,
  val memoryPercent: Float,
  val downloadBytesPerSec: Double,
  val uploadBytesPerSec: Double,
)

data class NetworkInterfaceUi(
  val name: String,
  val downloadBytesPerSec: Double,
  val uploadBytesPerSec: Double,
  val totalRecvBytes: Long,
  val totalSentBytes: Long,
  val errors: Long,
)

data class SystemTelemetryUi(
  val cpuModel: String,
  val cpuCores: Int,
  val cpuPercent: Float,
  val cpuTempCelsius: Float?,
  val cpuPowerWatts: String?,
  val memTotalBytes: Long,
  val memUsedBytes: Long,
  val memAvailableBytes: Long,
  val memPercent: Float,
  val sysDiskTotalBytes: Long,
  val sysDiskUsedBytes: Long,
  val sysDiskAvailBytes: Long,
  val sysDiskPercent: Float,
  val sysDiskHealthy: Boolean,
  val downloadBytesPerSec: Double,
  val uploadBytesPerSec: Double,
  val networks: List<NetworkInterfaceUi>,
  val casaVersion: String,
  val updateAvailable: Boolean,
  val architecture: String,
  val lastUpdatedMillis: Long,
)

data class StorageDriveUi(
  val id: String,
  val name: String,
  val path: String,
  val model: String,
  val mountPoint: String,
  val transport: String,
  val totalBytes: Long,
  val usedBytes: Long,
  val availBytes: Long,
  val usedPercent: Float,
  val temperatureCelsius: Int?,
  val healthy: Boolean,
  val isSystem: Boolean,
)

data class CasaAppUi(
  val id: String,
  val title: String,
  val iconUrl: String,
  val status: String,
  val scheme: String,
  val host: String,
  val port: String,
  val indexPath: String,
  val appType: String,
  val storeAppId: String,
) {
  val isRunning: Boolean
    get() = status.equals("running", ignoreCase = true)

  val isTransitioning: Boolean
    get() = status.equals("restarting", ignoreCase = true) ||
      status.equals("starting", ignoreCase = true) ||
      status.equals("stopping", ignoreCase = true)

  fun launchUrl(serverBaseUrl: String): String? {
    val cleanBase = serverBaseUrl.trimEnd('/')
    val schemePrefix = scheme.ifBlank {
      if (cleanBase.startsWith("https://", ignoreCase = true)) "https" else "http"
    }
    val hostPart = if (host.isNotBlank()) {
      host
    } else {
      cleanBase.removePrefix("https://").removePrefix("http://").substringBefore(':').substringBefore('/')
    }
    if (hostPart.isBlank()) return null
    val portPart = if (port.isNotBlank()) ":$port" else ""
    val indexSuffix = if (indexPath.isNotBlank()) {
      if (indexPath.startsWith("/")) indexPath else "/$indexPath"
    } else ""
    return "$schemePrefix://$hostPart$portPart$indexSuffix"
  }
}
