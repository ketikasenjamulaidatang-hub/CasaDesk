package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CasaAppUi
import com.example.data.model.ServerProfile
import com.example.ui.AppFilterMode
import com.example.ui.CasaMonitorMainState
import com.example.ui.TelemetryUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCasaColors

@Composable
fun AppsScreen(
  state: CasaMonitorMainState,
  onSearchQueryChange: (String) -> Unit,
  onFilterModeChange: (AppFilterMode) -> Unit,
  onControlApp: (CasaAppUi, String) -> Unit,
  onAddServer: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appsAndServer: Pair<List<CasaAppUi>, ServerProfile?> = when (val t = state.telemetryState) {
    is TelemetryUiState.Connected -> t.apps to t.server
    is TelemetryUiState.Error -> t.cachedApps to t.server
    else -> emptyList<CasaAppUi>() to null
  }
  val allApps = appsAndServer.first
  val activeServer = appsAndServer.second

  if (state.telemetryState is TelemetryUiState.NoServerConfigured) {
    EmptyFeaturePrompt(
      icon = Icons.Rounded.Apps,
      title = "No CasaOS Server Connected",
      message = "Connect a CasaOS server to view your installed Docker & Compose containers and manage their status.",
      ctaLabel = "Connect Server",
      onCtaClick = onAddServer,
      modifier = modifier,
    )
    return
  }

  val filteredApps = remember(allApps, state.appSearchQuery, state.appFilterMode) {
    allApps.filter { app ->
      val matchesQuery = state.appSearchQuery.isBlank() ||
        app.title.contains(state.appSearchQuery, ignoreCase = true) ||
        app.id.contains(state.appSearchQuery, ignoreCase = true)
      val matchesFilter = when (state.appFilterMode) {
        AppFilterMode.ALL -> true
        AppFilterMode.RUNNING -> app.isRunning
        AppFilterMode.STOPPED -> !app.isRunning
      }
      matchesQuery && matchesFilter
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Docker & Apps",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "${allApps.count { it.isRunning }} running of ${allApps.size} installed",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("apps_refresh_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_refresh),
          )
        }
      }

      OutlinedTextField(
        value = state.appSearchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search containers...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (state.appSearchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("apps_search_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFilterMode.entries.forEach { mode ->
          FilterChip(
            selected = state.appFilterMode == mode,
            onClick = { onFilterModeChange(mode) },
            label = { Text(mode.label) },
            modifier = Modifier.testTag("filter_chip_${mode.name.lowercase()}"),
          )
        }
      }
    }

    if (state.telemetryState is TelemetryUiState.Connecting && allApps.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    } else if (filteredApps.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (allApps.isEmpty()) {
            "No apps returned by this CasaOS node."
          } else {
            "No containers match your filter."
          },
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredApps, key = { it.id }) { app ->
          CasaAppCard(
            app = app,
            serverBaseUrl = activeServer?.baseUrl.orEmpty(),
            isBusy = state.busyAppIds.contains(app.id),
            onStart = { onControlApp(app, "start") },
            onStop = { onControlApp(app, "stop") },
            onRestart = { onControlApp(app, "restart") },
          )
        }
      }
    }
  }
}

@Composable
private fun CasaAppCard(
  app: CasaAppUi,
  serverBaseUrl: String,
  isBusy: Boolean,
  onStart: () -> Unit,
  onStop: () -> Unit,
  onRestart: () -> Unit,
) {
  val casaColors = LocalCasaColors.current
  val uriHandler = LocalUriHandler.current
  val launchUrl = remember(app, serverBaseUrl) {
    if (serverBaseUrl.isNotBlank()) app.launchUrl(serverBaseUrl) else null
  }
  val statusColor = when {
    app.isRunning -> casaColors.online
    app.isTransitioning -> casaColors.warning
    else -> casaColors.critical
  }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, casaColors.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("app_card_${app.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.size(52.dp),
      ) {
        if (app.iconUrl.isNotBlank()) {
          AsyncImage(
            model = app.iconUrl,
            contentDescription = stringResource(R.string.cd_app_icon),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
              imageVector = Icons.Rounded.Apps,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = app.title,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = statusColor.copy(alpha = 0.14f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(statusColor),
              )
              Text(
                text = app.status.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = statusColor,
              )
            }
          }

          if (app.port.isNotBlank()) {
            Text(
              text = ":${app.port}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (isBusy) {
        Box(
          modifier = Modifier.size(48.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        }
      } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (launchUrl != null && app.isRunning) {
            IconButton(
              onClick = { runCatching { uriHandler.openUri(launchUrl) } },
              modifier = Modifier.testTag("open_app_${app.id}"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open ${app.title} web UI",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
          if (app.isRunning) {
            IconButton(
              onClick = onRestart,
              modifier = Modifier.testTag("restart_app_${app.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = "Restart ${app.title}",
              )
            }
            IconButton(
              onClick = onStop,
              modifier = Modifier.testTag("stop_app_${app.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = "Stop ${app.title}",
                tint = casaColors.critical,
              )
            }
          } else {
            IconButton(
              onClick = onStart,
              modifier = Modifier.testTag("start_app_${app.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Start ${app.title}",
                tint = casaColors.online,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun EmptyFeaturePrompt(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  message: String,
  ctaLabel: String,
  onCtaClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      shape = MaterialTheme.shapes.extraLarge,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onCtaClick) {
          Text(ctaLabel)
        }
      }
    }
  }
}
