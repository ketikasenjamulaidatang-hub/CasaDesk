package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServerPreferencesRepository
import com.example.data.model.CasaAppUi
import com.example.data.model.ServerProfile
import com.example.data.model.StorageDriveUi
import com.example.data.model.SystemTelemetryUi
import com.example.data.model.TelemetrySample
import com.example.data.model.ThemeMode
import com.example.data.remote.CasaOsClientFactory
import com.example.data.remote.CasaOsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface TelemetryUiState {
  data object NoServerConfigured : TelemetryUiState
  data object Connecting : TelemetryUiState
  data class Connected(
    val server: ServerProfile,
    val telemetry: SystemTelemetryUi,
    val drives: List<StorageDriveUi>,
    val apps: List<CasaAppUi>,
    val history: List<TelemetrySample>,
  ) : TelemetryUiState

  data class Error(
    val server: ServerProfile,
    val message: String,
    val cachedTelemetry: SystemTelemetryUi? = null,
    val cachedDrives: List<StorageDriveUi> = emptyList(),
    val cachedApps: List<CasaAppUi> = emptyList(),
    val history: List<TelemetrySample> = emptyList(),
  ) : TelemetryUiState
}

enum class AppFilterMode(val label: String) {
  ALL("All"),
  RUNNING("Running"),
  STOPPED("Stopped"),
}

data class ConnectionEditorState(
  val isOpen: Boolean = false,
  val editingServerId: String? = null,
  val name: String = "",
  val baseUrl: String = "",
  val username: String = "",
  val password: String = "",
  val isTesting: Boolean = false,
  val testStatusMessage: String? = null,
  val testSuccess: Boolean? = null,
  val isSaving: Boolean = false,
)

data class CasaMonitorMainState(
  val servers: List<ServerProfile> = emptyList(),
  val activeServerId: String? = null,
  val pollingIntervalSec: Int = 3,
  val isPollingPaused: Boolean = false,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val telemetryState: TelemetryUiState = TelemetryUiState.NoServerConfigured,
  val isManualRefreshing: Boolean = false,
  val appSearchQuery: String = "",
  val appFilterMode: AppFilterMode = AppFilterMode.ALL,
  val busyAppIds: Set<String> = emptySet(),
  val snackbarMessage: String? = null,
  val editorState: ConnectionEditorState = ConnectionEditorState(),
)

class CasaMonitorViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepo = ServerPreferencesRepository(application.applicationContext)
  private val casaRepo = CasaOsRepository(prefsRepo)

  private val _uiState = MutableStateFlow(CasaMonitorMainState())
  val uiState: StateFlow<CasaMonitorMainState> = _uiState.asStateFlow()

  private val historyByServer = mutableMapOf<String, MutableList<TelemetrySample>>()
  private var pollingJob: Job? = null
  private var lastPolledServerKey: String? = null

  init {
    viewModelScope.launch {
      prefsRepo.preferencesFlow.collect { prefs ->
        val activeServer = prefs.activeServer
        val serverKey = activeServer?.let { "${it.id}:${it.baseUrl}:${it.username}:${prefs.pollingIntervalSec}" }

        _uiState.update { state ->
          state.copy(
            servers = prefs.servers,
            activeServerId = activeServer?.id,
            pollingIntervalSec = prefs.pollingIntervalSec,
            themeMode = prefs.themeMode,
            telemetryState = if (activeServer == null) {
              TelemetryUiState.NoServerConfigured
            } else if (state.telemetryState is TelemetryUiState.NoServerConfigured) {
              TelemetryUiState.Connecting
            } else {
              state.telemetryState
            },
          )
        }

        if (activeServer == null) {
          pollingJob?.cancel()
          pollingJob = null
          lastPolledServerKey = null
        } else if (serverKey != lastPolledServerKey) {
          lastPolledServerKey = serverKey
          restartPolling(activeServer, prefs.pollingIntervalSec)
        }
      }
    }
  }

  private fun restartPolling(server: ServerProfile, intervalSec: Int) {
    pollingJob?.cancel()
    _uiState.update { state ->
      if (state.telemetryState !is TelemetryUiState.Connected ||
        (state.telemetryState as? TelemetryUiState.Connected)?.server?.id != server.id
      ) {
        state.copy(telemetryState = TelemetryUiState.Connecting)
      } else {
        state
      }
    }

    pollingJob = viewModelScope.launch {
      while (isActive) {
        if (!_uiState.value.isPollingPaused) {
          pollOnce(server)
        }
        delay(intervalSec * 1000L)
      }
    }
  }

  private suspend fun pollOnce(server: ServerProfile) {
    val latestProfile = _uiState.value.servers.firstOrNull { it.id == server.id } ?: server
    val result = casaRepo.fetchServerSnapshot(latestProfile)
    result.onSuccess { snapshot ->
      val sample = TelemetrySample(
        timestampMillis = snapshot.telemetry.lastUpdatedMillis,
        cpuPercent = snapshot.telemetry.cpuPercent,
        memoryPercent = snapshot.telemetry.memPercent,
        downloadBytesPerSec = snapshot.telemetry.downloadBytesPerSec,
        uploadBytesPerSec = snapshot.telemetry.uploadBytesPerSec,
      )
      val historyList = historyByServer.getOrPut(latestProfile.id) { mutableListOf() }
      historyList.add(sample)
      if (historyList.size > 30) {
        historyList.removeAt(0)
      }
      val snapshotHistory = historyList.toList()

      _uiState.update { state ->
        // Only apply if active server hasn't switched mid-request
        if (state.activeServerId != latestProfile.id) return@update state
        state.copy(
          isManualRefreshing = false,
          telemetryState = TelemetryUiState.Connected(
            server = latestProfile,
            telemetry = snapshot.telemetry,
            drives = snapshot.drives,
            apps = snapshot.apps,
            history = snapshotHistory,
          ),
        )
      }
    }.onFailure { error ->
      _uiState.update { state ->
        if (state.activeServerId != latestProfile.id) return@update state
        val previousConnected = state.telemetryState as? TelemetryUiState.Connected
        val previousError = state.telemetryState as? TelemetryUiState.Error
        state.copy(
          isManualRefreshing = false,
          telemetryState = TelemetryUiState.Error(
            server = latestProfile,
            message = error.message ?: "Unable to reach CasaOS node.",
            cachedTelemetry = previousConnected?.telemetry ?: previousError?.cachedTelemetry,
            cachedDrives = previousConnected?.drives ?: previousError?.cachedDrives.orEmpty(),
            cachedApps = previousConnected?.apps ?: previousError?.cachedApps.orEmpty(),
            history = previousConnected?.history ?: previousError?.history.orEmpty(),
          ),
        )
      }
    }
  }

  fun refreshNow() {
    val active = _uiState.value.servers.firstOrNull { it.id == _uiState.value.activeServerId } ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isManualRefreshing = true) }
      pollOnce(active)
    }
  }

  fun togglePollingPaused() {
    _uiState.update { it.copy(isPollingPaused = !it.isPollingPaused) }
  }

  fun selectServer(serverId: String) {
    viewModelScope.launch {
      prefsRepo.setActiveServer(serverId)
    }
  }

  fun setPollingInterval(seconds: Int) {
    viewModelScope.launch {
      prefsRepo.setPollingInterval(seconds)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      prefsRepo.setThemeMode(mode)
    }
  }

  fun updateAppSearchQuery(query: String) {
    _uiState.update { it.copy(appSearchQuery = query) }
  }

  fun updateAppFilterMode(mode: AppFilterMode) {
    _uiState.update { it.copy(appFilterMode = mode) }
  }

  fun controlApp(app: CasaAppUi, action: String) {
    val active = _uiState.value.servers.firstOrNull { it.id == _uiState.value.activeServerId } ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(busyAppIds = it.busyAppIds + app.id) }
      val result = casaRepo.controlComposeApp(active, app.id, action)
      result.onSuccess {
        _uiState.update {
          it.copy(snackbarMessage = "${app.title}: $action command sent")
        }
        delay(800L)
        pollOnce(active)
      }.onFailure { err ->
        _uiState.update {
          it.copy(snackbarMessage = err.message ?: "Failed to $action ${app.title}")
        }
      }
      _uiState.update { it.copy(busyAppIds = it.busyAppIds - app.id) }
    }
  }

  fun openAddServerEditor() {
    _uiState.update {
      it.copy(
        editorState = ConnectionEditorState(
          isOpen = true,
          name = "",
          baseUrl = "http://",
          username = "",
          password = "",
        ),
      )
    }
  }

  fun openEditServerEditor(server: ServerProfile) {
    _uiState.update {
      it.copy(
        editorState = ConnectionEditorState(
          isOpen = true,
          editingServerId = server.id,
          name = server.name,
          baseUrl = server.baseUrl,
          username = server.username,
          password = server.password,
        ),
      )
    }
  }

  fun closeServerEditor() {
    _uiState.update { it.copy(editorState = ConnectionEditorState()) }
  }

  fun updateEditorFields(
    name: String? = null,
    baseUrl: String? = null,
    username: String? = null,
    password: String? = null,
  ) {
    _uiState.update { state ->
      val ed = state.editorState
      state.copy(
        editorState = ed.copy(
          name = name ?: ed.name,
          baseUrl = baseUrl ?: ed.baseUrl,
          username = username ?: ed.username,
          password = password ?: ed.password,
          testStatusMessage = null,
          testSuccess = null,
        ),
      )
    }
  }

  fun testEditorConnection() {
    val ed = _uiState.value.editorState
    viewModelScope.launch {
      _uiState.update {
        it.copy(editorState = ed.copy(isTesting = true, testStatusMessage = null, testSuccess = null))
      }
      val check = casaRepo.testAndAuthenticate(ed.baseUrl, ed.username, ed.password)
      _uiState.update { state ->
        val current = state.editorState
        check.fold(
          onSuccess = { res ->
            state.copy(
              editorState = current.copy(
                isTesting = false,
                testSuccess = true,
                testStatusMessage = "Connected to ${res.version} (${res.cpuModel})",
              ),
            )
          },
          onFailure = { err ->
            state.copy(
              editorState = current.copy(
                isTesting = false,
                testSuccess = false,
                testStatusMessage = err.message ?: "Connection check failed.",
              ),
            )
          },
        )
      }
    }
  }

  fun saveEditorServer() {
    val ed = _uiState.value.editorState
    val cleanUrl = CasaOsClientFactory.normalizeBaseUrl(ed.baseUrl).trimEnd('/')
    if (!CasaOsClientFactory.isValidUrl(cleanUrl)) {
      _uiState.update {
        it.copy(
          editorState = ed.copy(
            testSuccess = false,
            testStatusMessage = "Enter a valid CasaOS URL (e.g. http://192.168.1.50).",
          ),
        )
      }
      return
    }
    if (ed.username.isBlank() || ed.password.isBlank()) {
      _uiState.update {
        it.copy(
          editorState = ed.copy(
            testSuccess = false,
            testStatusMessage = "Username and password are required.",
          ),
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(editorState = ed.copy(isSaving = true, testStatusMessage = null)) }
      val authResult = casaRepo.testAndAuthenticate(cleanUrl, ed.username, ed.password)
      val existing = ed.editingServerId?.let { id ->
        _uiState.value.servers.firstOrNull { it.id == id }
      }
      val profileId = existing?.id ?: UUID.randomUUID().toString()
      val displayName = ed.name.trim().ifBlank {
        cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
      }

      val authData = authResult.getOrNull()
      if (authData == null) {
        val msg = authResult.exceptionOrNull()?.message ?: "Could not authenticate with CasaOS."
        _uiState.update { state ->
          state.copy(
            editorState = state.editorState.copy(
              isSaving = false,
              testSuccess = false,
              testStatusMessage = msg,
            ),
          )
        }
        return@launch
      }

      val profile = ServerProfile(
        id = profileId,
        name = displayName,
        baseUrl = cleanUrl,
        username = ed.username.trim(),
        password = ed.password,
        accessToken = authData.accessToken,
        refreshToken = authData.refreshToken,
        lastKnownVersion = authData.version,
      )
      prefsRepo.saveServer(profile, setAsActive = true)
      historyByServer.remove(profileId)
      _uiState.update {
        it.copy(
          editorState = ConnectionEditorState(),
          snackbarMessage = "Connected to ${profile.name}",
        )
      }
    }
  }

  fun deleteServer(serverId: String) {
    viewModelScope.launch {
      historyByServer.remove(serverId)
      prefsRepo.deleteServer(serverId)
      _uiState.update { it.copy(snackbarMessage = "Server removed") }
    }
  }

  fun clearSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }
}
