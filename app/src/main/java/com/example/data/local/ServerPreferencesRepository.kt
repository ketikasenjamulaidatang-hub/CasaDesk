package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ServerProfile
import com.example.data.model.ThemeMode
import com.example.data.remote.CasaOsClientFactory
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.casaDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "casapulse_preferences",
)

data class AppPreferencesState(
  val servers: List<ServerProfile> = emptyList(),
  val activeServerId: String? = null,
  val pollingIntervalSec: Int = 3,
  val themeMode: ThemeMode = ThemeMode.DARK,
) {
  val activeServer: ServerProfile?
    get() = servers.firstOrNull { it.id == activeServerId } ?: servers.firstOrNull()
}

class ServerPreferencesRepository(private val context: Context) {
  private val serversKey = stringPreferencesKey("servers_json")
  private val activeServerIdKey = stringPreferencesKey("active_server_id")
  private val pollingIntervalKey = intPreferencesKey("polling_interval_sec")
  private val themeModeKey = stringPreferencesKey("theme_mode")

  private val listType = Types.newParameterizedType(List::class.java, ServerProfile::class.java)
  private val serversAdapter = CasaOsClientFactory.moshi.adapter<List<ServerProfile>>(listType)

  val preferencesFlow: Flow<AppPreferencesState> = context.casaDataStore.data.map { prefs ->
    val rawJson = prefs[serversKey]
    val servers = if (rawJson.isNullOrBlank()) {
      emptyList()
    } else {
      runCatching { serversAdapter.fromJson(rawJson) }.getOrNull().orEmpty()
    }
    val activeId = prefs[activeServerIdKey]
    val interval = (prefs[pollingIntervalKey] ?: 3).coerceIn(2, 30)
    val theme = prefs[themeModeKey]?.let { name ->
      ThemeMode.entries.firstOrNull { it.name == name }
    } ?: ThemeMode.DARK
    AppPreferencesState(
      servers = servers,
      activeServerId = activeId,
      pollingIntervalSec = interval,
      themeMode = theme,
    )
  }

  suspend fun saveServer(profile: ServerProfile, setAsActive: Boolean = true) {
    context.casaDataStore.edit { prefs ->
      val current = decodeServers(prefs[serversKey]).toMutableList()
      val existingIndex = current.indexOfFirst { it.id == profile.id }
      if (existingIndex >= 0) {
        current[existingIndex] = profile
      } else {
        current.add(profile)
      }
      prefs[serversKey] = serversAdapter.toJson(current)
      if (setAsActive || prefs[activeServerIdKey].isNullOrBlank()) {
        prefs[activeServerIdKey] = profile.id
      }
    }
  }

  suspend fun updateTokens(
    serverId: String,
    accessToken: String,
    refreshToken: String,
    version: String? = null,
  ) {
    context.casaDataStore.edit { prefs ->
      val current = decodeServers(prefs[serversKey]).map { server ->
        if (server.id == serverId) {
          server.copy(
            accessToken = accessToken,
            refreshToken = refreshToken.ifBlank { server.refreshToken },
            lastKnownVersion = version ?: server.lastKnownVersion,
          )
        } else {
          server
        }
      }
      prefs[serversKey] = serversAdapter.toJson(current)
    }
  }

  suspend fun deleteServer(serverId: String) {
    context.casaDataStore.edit { prefs ->
      val remaining = decodeServers(prefs[serversKey]).filterNot { it.id == serverId }
      prefs[serversKey] = serversAdapter.toJson(remaining)
      if (prefs[activeServerIdKey] == serverId) {
        if (remaining.isNotEmpty()) {
          prefs[activeServerIdKey] = remaining.first().id
        } else {
          prefs.remove(activeServerIdKey)
        }
      }
    }
  }

  suspend fun setActiveServer(serverId: String) {
    context.casaDataStore.edit { prefs ->
      prefs[activeServerIdKey] = serverId
    }
  }

  suspend fun setPollingInterval(seconds: Int) {
    context.casaDataStore.edit { prefs ->
      prefs[pollingIntervalKey] = seconds.coerceIn(2, 30)
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.casaDataStore.edit { prefs ->
      prefs[themeModeKey] = mode.name
    }
  }

  private fun decodeServers(rawJson: String?): List<ServerProfile> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return runCatching { serversAdapter.fromJson(rawJson) }.getOrNull().orEmpty()
  }
}
