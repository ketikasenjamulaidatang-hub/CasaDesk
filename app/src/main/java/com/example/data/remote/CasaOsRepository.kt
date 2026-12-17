package com.example.data.remote

import com.example.data.local.ServerPreferencesRepository
import com.example.data.model.CasaAppUi
import com.example.data.model.NetworkInterfaceUi
import com.example.data.model.ServerProfile
import com.example.data.model.StorageDriveUi
import com.example.data.model.SystemTelemetryUi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

data class ServerSnapshot(
  val telemetry: SystemTelemetryUi,
  val drives: List<StorageDriveUi>,
  val apps: List<CasaAppUi>,
)

data class ConnectionCheckResult(
  val version: String,
  val cpuModel: String,
  val accessToken: String,
  val refreshToken: String,
)

private data class NetCountersSnapshot(
  val timestampMillis: Long,
  val interfaces: Map<String, Pair<Long, Long>>,
)

class CasaOsRepository(
  private val preferencesRepository: ServerPreferencesRepository,
) {
  private val previousNetByServer = mutableMapOf<String, NetCountersSnapshot>()

  suspend fun testAndAuthenticate(
    baseUrl: String,
    username: String,
    password: String,
  ): Result<ConnectionCheckResult> {
    if (!CasaOsClientFactory.isValidUrl(baseUrl)) {
      return Result.failure(IllegalArgumentException("Enter a valid http:// or https:// CasaOS address."))
    }
    return runCatching {
      val service = CasaOsClientFactory.getService(baseUrl)
      val loginResp = service.login(LoginRequest(username = username.trim(), password = password))
      if (!loginResp.isSuccessful) {
        val code = loginResp.code()
        val msg = when (code) {
          401, 400 -> "Invalid CasaOS username or password ($code)."
          404 -> "CasaOS API not found at this URL (404). Check host and port."
          else -> "CasaOS login failed (HTTP $code)."
        }
        throw IllegalStateException(msg)
      }
      val body = loginResp.body()
      val tokenPair = body?.data?.token
      val accessToken = tokenPair?.accessToken.orEmpty()
      if (accessToken.isBlank()) {
        throw IllegalStateException(body?.message ?: "Login succeeded without an access token.")
      }

      val utilResp = service.getUtilization(accessToken)
      val versionResp = runCatching { service.getVersion(accessToken) }.getOrNull()
      val version = versionResp?.body()?.data?.currentVersion
        ?: versionResp?.body()?.data?.version?.version
        ?: "CasaOS"
      val cpuModel = utilResp.body()?.data?.cpu?.model?.takeIf { it.isNotBlank() } ?: "CasaOS Host"

      ConnectionCheckResult(
        version = version,
        cpuModel = cpuModel,
        accessToken = accessToken,
        refreshToken = tokenPair?.refreshToken.orEmpty(),
      )
    }.recoverCatching { throwable ->
      throw IllegalStateException(mapReadableError(throwable), throwable)
    }
  }

  suspend fun fetchServerSnapshot(server: ServerProfile): Result<ServerSnapshot> {
    return runCatching {
      val service = CasaOsClientFactory.getService(server.baseUrl)
      var activeToken = ensureToken(server, service)

      val utilResp = executeWithAuthRetry(server, service, activeToken) { token ->
        activeToken = token
        service.getUtilization(token)
      }

      val utilData = utilResp.body()?.data
        ?: throw IllegalStateException("Empty telemetry payload from CasaOS.")

      coroutineScope {
        val versionDeferred = async { runCatching { service.getVersion(activeToken) }.getOrNull() }
        val hardwareDeferred = async { runCatching { service.getHardware(activeToken) }.getOrNull() }
        val disksDeferred = async { runCatching { service.getDisks(activeToken) }.getOrNull() }
        val storageDeferred = async { runCatching { service.getStorage(activeToken) }.getOrNull() }
        val appGridDeferred = async { runCatching { service.getAppGrid(activeToken) }.getOrNull() }

        val versionData = versionDeferred.await()?.body()?.data
        val hardwareData = hardwareDeferred.await()?.body()?.data
        val disksData = disksDeferred.await()?.body()?.data
        val storageData = storageDeferred.await()?.body()?.data
        val appGridData = appGridDeferred.await()?.body()?.data

        val now = System.currentTimeMillis()
        val networks = computeNetworkRates(server.id, now, utilData.net.orEmpty())
        val totalDownRate = networks.sumOf { it.downloadBytesPerSec }
        val totalUpRate = networks.sumOf { it.uploadBytesPerSec }

        val memTotal = utilData.mem?.total ?: 0L
        val memUsed = utilData.mem?.used ?: 0L
        val memAvail = utilData.mem?.available ?: (memTotal - memUsed).coerceAtLeast(0L)
        val memPct = (utilData.mem?.usedPercent?.toFloat()
          ?: if (memTotal > 0) (memUsed.toFloat() / memTotal) * 100f else 0f)
          .coerceIn(0f, 100f)

        val diskTotal = utilData.sysDisk?.size ?: 0L
        val diskUsed = utilData.sysDisk?.used ?: 0L
        val diskAvail = utilData.sysDisk?.avail ?: (diskTotal - diskUsed).coerceAtLeast(0L)
        val diskPct = (utilData.sysDisk?.usedPercent?.toFloat()
          ?: if (diskTotal > 0) (diskUsed.toFloat() / diskTotal) * 100f else 0f)
          .coerceIn(0f, 100f)

        val versionString = versionData?.currentVersion
          ?: versionData?.version?.version
          ?: server.lastKnownVersion.ifBlank { "CasaOS" }

        val telemetry = SystemTelemetryUi(
          cpuModel = utilData.cpu?.model?.takeIf { it.isNotBlank() }
            ?: hardwareData?.deviceModel?.takeIf { it.isNotBlank() }
            ?: "CPU",
          cpuCores = (utilData.cpu?.num ?: 0).coerceAtLeast(1),
          cpuPercent = (utilData.cpu?.percent?.toFloat() ?: 0f).coerceIn(0f, 100f),
          cpuTempCelsius = utilData.cpu?.temperature?.toFloat()?.takeIf { it > 0f },
          cpuPowerWatts = utilData.cpu?.power?.value?.takeIf { it.isNotBlank() && it != "0" },
          memTotalBytes = memTotal,
          memUsedBytes = memUsed,
          memAvailableBytes = memAvail,
          memPercent = memPct,
          sysDiskTotalBytes = diskTotal,
          sysDiskUsedBytes = diskUsed,
          sysDiskAvailBytes = diskAvail,
          sysDiskPercent = diskPct,
          sysDiskHealthy = utilData.sysDisk?.health ?: true,
          downloadBytesPerSec = totalDownRate,
          uploadBytesPerSec = totalUpRate,
          networks = networks,
          casaVersion = versionString,
          updateAvailable = versionData?.needUpdate ?: false,
          architecture = hardwareData?.arch.orEmpty(),
          lastUpdatedMillis = now,
        )

        val drives = mapStorageDrives(
          disksData = disksData,
          storageMounts = storageData.orEmpty(),
          sysDisk = utilData.sysDisk,
        )

        val apps = mapApps(server.baseUrl, appGridData.orEmpty())

        ServerSnapshot(
          telemetry = telemetry,
          drives = drives,
          apps = apps,
        )
      }
    }.recoverCatching { throwable ->
      throw IllegalStateException(mapReadableError(throwable), throwable)
    }
  }

  suspend fun controlComposeApp(
    server: ServerProfile,
    appId: String,
    action: String,
  ): Result<Unit> {
    return runCatching {
      val service = CasaOsClientFactory.getService(server.baseUrl)
      val token = ensureToken(server, service)
      val response = executeWithAuthRetry(server, service, token) { auth ->
        service.setComposeAppStatus(auth, appId, AppStatusRequest(status = action))
      }
      if (!response.isSuccessful) {
        throw IllegalStateException("Action '$action' failed (HTTP ${response.code()}).")
      }
      Unit
    }.recoverCatching { throwable ->
      throw IllegalStateException(mapReadableError(throwable), throwable)
    }
  }

  private suspend fun ensureToken(
    server: ServerProfile,
    service: CasaOsApiService,
  ): String {
    if (server.accessToken.isNotBlank()) return server.accessToken
    return authenticateAndPersist(server, service)
  }

  private suspend fun <T> executeWithAuthRetry(
    server: ServerProfile,
    service: CasaOsApiService,
    initialToken: String,
    call: suspend (String) -> Response<CasaResponse<T>>,
  ): Response<CasaResponse<T>> {
    val first = call(initialToken)
    if (first.code() != 401 && first.code() != 403) {
      if (!first.isSuccessful) {
        throw IllegalStateException("CasaOS returned HTTP ${first.code()}.")
      }
      return first
    }

    val refreshedToken = refreshOrRelogin(server, service)
    val retry = call(refreshedToken)
    if (!retry.isSuccessful) {
      throw IllegalStateException("Authentication rejected by CasaOS (HTTP ${retry.code()}).")
    }
    return retry
  }

  private suspend fun refreshOrRelogin(
    server: ServerProfile,
    service: CasaOsApiService,
  ): String {
    if (server.refreshToken.isNotBlank()) {
      val refreshResp = runCatching {
        service.refreshToken(RefreshTokenRequest(server.refreshToken))
      }.getOrNull()
      val newAccess = refreshResp?.body()?.data?.accessToken.orEmpty()
      val newRefresh = refreshResp?.body()?.data?.refreshToken.orEmpty()
      if (refreshResp?.isSuccessful == true && newAccess.isNotBlank()) {
        preferencesRepository.updateTokens(server.id, newAccess, newRefresh)
        return newAccess
      }
    }
    return authenticateAndPersist(server, service)
  }

  private suspend fun authenticateAndPersist(
    server: ServerProfile,
    service: CasaOsApiService,
  ): String {
    val loginResp = service.login(LoginRequest(server.username.trim(), server.password))
    if (!loginResp.isSuccessful) {
      throw IllegalStateException("Sign-in failed for ${server.name} (HTTP ${loginResp.code()}).")
    }
    val tokenPair = loginResp.body()?.data?.token
    val access = tokenPair?.accessToken.orEmpty()
    if (access.isBlank()) {
      throw IllegalStateException("CasaOS login returned no access token.")
    }
    preferencesRepository.updateTokens(
      serverId = server.id,
      accessToken = access,
      refreshToken = tokenPair?.refreshToken.orEmpty(),
    )
    return access
  }

  private fun computeNetworkRates(
    serverId: String,
    nowMillis: Long,
    netList: List<NetInterfaceDto>,
  ): List<NetworkInterfaceUi> {
    val filtered = netList.filter { dto ->
      val name = dto.name.orEmpty()
      name.isNotBlank() &&
        name != "lo" &&
        !name.startsWith("veth") &&
        !name.startsWith("br-") &&
        !name.startsWith("docker")
    }.ifEmpty {
      netList.filter { it.name?.equals("lo", ignoreCase = true) == false }
    }

    val prev = previousNetByServer[serverId]
    val elapsedSec = if (prev != null) {
      ((nowMillis - prev.timestampMillis).coerceAtLeast(250L)) / 1000.0
    } else {
      0.0
    }

    val currentMap = mutableMapOf<String, Pair<Long, Long>>()
    val uiList = filtered.map { dto ->
      val name = dto.name.orEmpty()
      val rx = dto.bytesRecv ?: 0L
      val tx = dto.bytesSent ?: 0L
      currentMap[name] = rx to tx

      val prevPair = prev?.interfaces?.get(name)
      val downRate = if (prevPair != null && elapsedSec > 0.0 && rx >= prevPair.first) {
        (rx - prevPair.first) / elapsedSec
      } else {
        0.0
      }
      val upRate = if (prevPair != null && elapsedSec > 0.0 && tx >= prevPair.second) {
        (tx - prevPair.second) / elapsedSec
      } else {
        0.0
      }

      NetworkInterfaceUi(
        name = name,
        downloadBytesPerSec = downRate,
        uploadBytesPerSec = upRate,
        totalRecvBytes = rx,
        totalSentBytes = tx,
        errors = (dto.errin ?: 0L) + (dto.errout ?: 0L) + (dto.dropin ?: 0L) + (dto.dropout ?: 0L),
      )
    }

    previousNetByServer[serverId] = NetCountersSnapshot(nowMillis, currentMap)
    return uiList
  }

  private fun mapStorageDrives(
    disksData: DisksDataDto?,
    storageMounts: List<StorageMountDto>,
    sysDisk: SysDiskUtilizationDto?,
  ): List<StorageDriveUi> {
    val result = mutableListOf<StorageDriveUi>()

    val diskBlocks = (disksData?.disks.orEmpty() + disksData?.drive.orEmpty())
      .distinctBy { it.path ?: it.name ?: it.serial }

    diskBlocks.forEachIndexed { index, disk ->
      val children = disk.children.orEmpty()
      val childUsed = children.sumOf { it.used ?: 0L }
      val childAvail = children.sumOf { it.avail ?: 0L }
      val childSize = children.sumOf { it.size ?: 0L }
      val total = (disk.size ?: childSize).coerceAtLeast(0L)
      val mount = disk.mountPoint?.takeIf { it.isNotBlank() }
        ?: children.firstOrNull { !it.mountPoint.isNullOrBlank() }?.mountPoint
        ?: ""
      val used = childUsed
      val avail = if (childAvail > 0L) childAvail else (total - used).coerceAtLeast(0L)
      val pct = if (total > 0L && used > 0L) ((used.toFloat() / total) * 100f).coerceIn(0f, 100f) else 0f
      val isRoot = mount == "/"

      result += StorageDriveUi(
        id = disk.path ?: disk.name ?: "disk-$index",
        name = disk.name?.takeIf { it.isNotBlank() } ?: disk.model?.takeIf { it.isNotBlank() } ?: "Drive ${index + 1}",
        path = disk.path.orEmpty(),
        model = disk.model?.trim().orEmpty(),
        mountPoint = mount,
        transport = disk.tran?.uppercase().orEmpty(),
        totalBytes = total,
        usedBytes = used,
        availBytes = avail,
        usedPercent = pct,
        temperatureCelsius = disk.temperature?.takeIf { it > 0 },
        healthy = disk.health == null || disk.health.equals("true", true) || disk.health.equals("PASSED", true),
        isSystem = isRoot,
      )
    }

    // Merge mount stats if storage mounts provide more accurate used/avail numbers
    storageMounts.forEachIndexed { idx, mount ->
      val mountPath = mount.mountPoint.orEmpty()
      val existingIdx = result.indexOfFirst {
        (mountPath.isNotBlank() && it.mountPoint == mountPath) ||
          (!mount.path.isNullOrBlank() && it.path == mount.path)
      }
      val total = mount.size ?: 0L
      val used = mount.used ?: 0L
      val avail = mount.avail ?: (total - used).coerceAtLeast(0L)
      val pct = if (total > 0L) ((used.toFloat() / total) * 100f).coerceIn(0f, 100f) else 0f

      if (existingIdx >= 0) {
        val prev = result[existingIdx]
        result[existingIdx] = prev.copy(
          totalBytes = if (total > 0L) total else prev.totalBytes,
          usedBytes = if (used > 0L) used else prev.usedBytes,
          availBytes = if (avail > 0L) avail else prev.availBytes,
          usedPercent = if (pct > 0f) pct else prev.usedPercent,
        )
      } else if (total > 0L) {
        result += StorageDriveUi(
          id = mount.uuid ?: mountPath.ifBlank { "mount-$idx" },
          name = mount.label?.takeIf { it.isNotBlank() }
            ?: mount.name?.takeIf { it.isNotBlank() }
            ?: mountPath.ifBlank { "Volume ${idx + 1}" },
          path = mount.path.orEmpty(),
          model = mount.type?.uppercase().orEmpty(),
          mountPoint = mountPath,
          transport = mount.type?.uppercase().orEmpty(),
          totalBytes = total,
          usedBytes = used,
          availBytes = avail,
          usedPercent = pct,
          temperatureCelsius = null,
          healthy = true,
          isSystem = mountPath == "/",
        )
      }
    }

    if (result.isEmpty() && sysDisk != null && (sysDisk.size ?: 0L) > 0L) {
      val total = sysDisk.size ?: 0L
      val used = sysDisk.used ?: 0L
      val avail = sysDisk.avail ?: (total - used).coerceAtLeast(0L)
      result += StorageDriveUi(
        id = "sys_disk",
        name = "System Root Volume",
        path = "/",
        model = "Root Partition",
        mountPoint = "/",
        transport = "SYS",
        totalBytes = total,
        usedBytes = used,
        availBytes = avail,
        usedPercent = (sysDisk.usedPercent?.toFloat() ?: 0f).coerceIn(0f, 100f),
        temperatureCelsius = null,
        healthy = sysDisk.health ?: true,
        isSystem = true,
      )
    }

    return result
  }

  private fun mapApps(serverBaseUrl: String, items: List<AppGridItemDto>): List<CasaAppUi> {
    val cleanBase = CasaOsClientFactory.normalizeBaseUrl(serverBaseUrl).trimEnd('/')
    return items.mapNotNull { dto ->
      val id = dto.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
      val title = dto.title?.get("en_us")
        ?: dto.title?.get("en_US")
        ?: dto.title?.values?.firstOrNull { it.isNotBlank() }
        ?: id
      val rawIcon = dto.icon.orEmpty().trim()
      val iconUrl = when {
        rawIcon.startsWith("http://", true) || rawIcon.startsWith("https://", true) -> rawIcon
        rawIcon.startsWith("/") -> "$cleanBase$rawIcon"
        rawIcon.isNotBlank() -> "$cleanBase/$rawIcon"
        else -> ""
      }
      CasaAppUi(
        id = id,
        title = title,
        iconUrl = iconUrl,
        status = dto.status?.ifBlank { "unknown" } ?: "unknown",
        scheme = dto.scheme.orEmpty(),
        host = dto.host.orEmpty(),
        port = dto.port.orEmpty(),
        indexPath = dto.index.orEmpty(),
        appType = dto.appType.orEmpty(),
        storeAppId = dto.storeAppId.orEmpty(),
      )
    }.sortedWith(compareByDescending<CasaAppUi> { it.isRunning }.thenBy { it.title.lowercase() })
  }

  private fun mapReadableError(throwable: Throwable): String {
    return when (throwable) {
      is UnknownHostException -> "Cannot resolve server host. Check the IP or hostname."
      is ConnectException -> "Connection refused. Make sure CasaOS is running and port is open."
      is SocketTimeoutException -> "Connection timed out. Ensure your phone is on the same LAN or VPN."
      is SSLException -> "TLS/SSL handshake failed. Check HTTPS certificate or try HTTP on LAN."
      is IOException -> "Network error communicating with CasaOS: ${throwable.localizedMessage ?: "I/O failure"}"
      else -> throwable.message ?: "Unexpected error communicating with CasaOS."
    }
  }
}
