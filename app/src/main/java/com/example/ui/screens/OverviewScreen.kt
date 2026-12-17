package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CasaAppUi
import com.example.data.model.ServerProfile
import com.example.data.model.StorageDriveUi
import com.example.data.model.SystemTelemetryUi
import com.example.data.model.TelemetrySample
import com.example.ui.CasaMonitorMainState
import com.example.ui.TelemetryUiState
import com.example.ui.components.RadialTelemetryGauge
import com.example.ui.components.SparklineSeries
import com.example.ui.components.TelemetrySparklineChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCasaColors
import com.example.util.FormatUtils

@Composable
fun OverviewScreen(
  state: CasaMonitorMainState,
  onAddServer: () -> Unit,
  onRefresh: () -> Unit,
  onTogglePause: () -> Unit,
  onOpenServersTab: () -> Unit,
  onOpenAppsTab: () -> Unit,
  onOpenStorageTab: () -> Unit,
  modifier: Modifier = Modifier,
) {
  when (val telemetryState = state.telemetryState) {
    TelemetryUiState.NoServerConfigured -> {
      OnboardingHeroEmptyState(
        onAddServer = onAddServer,
        modifier = modifier,
      )
    }

    TelemetryUiState.Connecting -> {
      val server = state.servers.firstOrNull { it.id == state.activeServerId }
      Box(
        modifier = modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          CircularProgressIndicator()
          Text(
            text = "Connecting to ${server?.name ?: "CasaOS"}...",
            style = MaterialTheme.typography.titleMedium,
          )
          if (server != null) {
            Text(
              text = server.baseUrl,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    is TelemetryUiState.Error -> {
      val cached = telemetryState.cachedTelemetry
      if (cached != null) {
        TelemetryDashboardContent(
          server = telemetryState.server,
          telemetry = cached,
          drives = telemetryState.cachedDrives,
          apps = telemetryState.cachedApps,
          history = telemetryState.history,
          pollingIntervalSec = state.pollingIntervalSec,
          isPaused = state.isPollingPaused,
          isRefreshing = state.isManualRefreshing,
          errorBanner = telemetryState.message,
          onRefresh = onRefresh,
          onTogglePause = onTogglePause,
          onOpenServersTab = onOpenServersTab,
          onOpenAppsTab = onOpenAppsTab,
          onOpenStorageTab = onOpenStorageTab,
          modifier = modifier,
        )
      } else {
        ConnectionErrorState(
          server = telemetryState.server,
          message = telemetryState.message,
          onRetry = onRefresh,
          onManageServers = onOpenServersTab,
          modifier = modifier,
        )
      }
    }

    is TelemetryUiState.Connected -> {
      TelemetryDashboardContent(
        server = telemetryState.server,
        telemetry = telemetryState.telemetry,
        drives = telemetryState.drives,
        apps = telemetryState.apps,
        history = telemetryState.history,
        pollingIntervalSec = state.pollingIntervalSec,
        isPaused = state.isPollingPaused,
        isRefreshing = state.isManualRefreshing,
        errorBanner = null,
        onRefresh = onRefresh,
        onTogglePause = onTogglePause,
        onOpenServersTab = onOpenServersTab,
        onOpenAppsTab = onOpenAppsTab,
        onOpenStorageTab = onOpenStorageTab,
        modifier = modifier,
      )
    }
  }
}

@Composable
private fun OnboardingHeroEmptyState(
  onAddServer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
      ) {
        Column {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_server_hero),
              contentDescription = stringResource(R.string.cd_server_hero),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      Color.Transparent,
                      MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                    ),
                  ),
                ),
            )
          }

          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
              Text(
                text = stringResource(R.string.app_credits),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
            Text(
              text = "Monitor Your CasaOS Node",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = "Connect directly to your home server over LAN, Tailscale, or reverse proxy to track CPU load, memory, network throughput, disk health, and Docker apps in real time.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
              onClick = onAddServer,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("connect_first_server_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Connect CasaOS Server")
            }
          }
        }
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "What you need to connect",
            style = MaterialTheme.typography.titleMedium,
          )
          RequirementBullet("Server URL", "e.g. http://192.168.1.50 or https://casa.your-tailnet.ts.net")
          RequirementBullet("CasaOS Account", "Your local CasaOS dashboard username and password")
          RequirementBullet("Network Access", "Phone on the same Wi-Fi LAN, VPN, or public tunnel")
        }
      }
    }
  }
}

@Composable
private fun RequirementBullet(title: String, detail: String) {
  Row(
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .padding(top = 6.dp)
        .size(7.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primary),
    )
    Column {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ConnectionErrorState(
  server: ServerProfile,
  message: String,
  onRetry: () -> Unit,
  onManageServers: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      border = BorderStroke(1.dp, LocalCasaColors.current.critical.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint = LocalCasaColors.current.critical,
          modifier = Modifier.size(40.dp),
        )
        Text(
          text = "Unable to reach ${server.name}",
          style = MaterialTheme.typography.titleLarge,
        )
        Text(
          text = server.baseUrl,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onManageServers,
            modifier = Modifier
              .weight(1f)
              .testTag("error_manage_servers_button"),
          ) {
            Text("Edit Server")
          }
          Button(
            onClick = onRetry,
            modifier = Modifier
              .weight(1f)
              .testTag("error_retry_button"),
          ) {
            Text("Retry")
          }
        }
      }
    }
  }
}

@Composable
private fun TelemetryDashboardContent(
  server: ServerProfile,
  telemetry: SystemTelemetryUi,
  drives: List<StorageDriveUi>,
  apps: List<CasaAppUi>,
  history: List<TelemetrySample>,
  pollingIntervalSec: Int,
  isPaused: Boolean,
  isRefreshing: Boolean,
  errorBanner: String?,
  onRefresh: () -> Unit,
  onTogglePause: () -> Unit,
  onOpenServersTab: () -> Unit,
  onOpenAppsTab: () -> Unit,
  onOpenStorageTab: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val casaColors = LocalCasaColors.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      NodeStatusHeaderCard(
        server = server,
        telemetry = telemetry,
        pollingIntervalSec = pollingIntervalSec,
        isPaused = isPaused,
        isRefreshing = isRefreshing,
        isDegraded = errorBanner != null,
        onRefresh = onRefresh,
        onTogglePause = onTogglePause,
        onSwitchServer = onOpenServersTab,
      )
    }

    if (errorBanner != null) {
      item {
        AnimatedVisibility(visible = true) {
          Surface(
            color = casaColors.critical.copy(alpha = 0.14f),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, casaColors.critical.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = casaColors.critical,
              )
              Text(
                text = "Reconnecting: $errorBanner",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }

    // CPU & RAM Radial Gauge Bento Row
    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 560.dp
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            CpuGaugeCard(telemetry = telemetry, modifier = Modifier.weight(1f))
            MemoryGaugeCard(telemetry = telemetry, modifier = Modifier.weight(1f))
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CpuGaugeCard(telemetry = telemetry, modifier = Modifier.weight(1f))
            MemoryGaugeCard(telemetry = telemetry, modifier = Modifier.weight(1f))
          }
        }
      }
    }

    // Live Resource History Sparkline
    item {
      LiveTrendCard(history = history)
    }

    // Live Network Throughput Card
    item {
      NetworkThroughputCard(telemetry = telemetry)
    }

    // Quick Summary Strip (Docker Apps & Storage)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val runningCount = apps.count { it.isRunning }
        QuickSummaryTile(
          title = "Docker Apps",
          headline = "$runningCount / ${apps.size}",
          subtitle = "Running",
          icon = Icons.Rounded.Apps,
          accent = casaColors.online,
          onClick = onOpenAppsTab,
          modifier = Modifier
            .weight(1f)
            .testTag("quick_apps_tile"),
        )
        val totalCap = drives.sumOf { it.totalBytes }.takeIf { it > 0 } ?: telemetry.sysDiskTotalBytes
        val totalUsed = drives.sumOf { it.usedBytes }.takeIf { it > 0 } ?: telemetry.sysDiskUsedBytes
        val diskPct = if (totalCap > 0) (totalUsed.toFloat() / totalCap) * 100f else telemetry.sysDiskPercent
        QuickSummaryTile(
          title = "Storage",
          headline = FormatUtils.formatPercent(diskPct),
          subtitle = "${FormatUtils.formatBytes(totalUsed)} / ${FormatUtils.formatBytes(totalCap)}",
          icon = Icons.Rounded.Storage,
          accent = casaColors.diskAccent,
          onClick = onOpenStorageTab,
          modifier = Modifier
            .weight(1f)
            .testTag("quick_storage_tile"),
        )
      }
    }
  }
}

@Composable
private fun NodeStatusHeaderCard(
  server: ServerProfile,
  telemetry: SystemTelemetryUi,
  pollingIntervalSec: Int,
  isPaused: Boolean,
  isRefreshing: Boolean,
  isDegraded: Boolean,
  onRefresh: () -> Unit,
  onTogglePause: () -> Unit,
  onSwitchServer: () -> Unit,
) {
  val casaColors = LocalCasaColors.current
  val pulseTransition = rememberInfiniteTransition(label = "heartbeat")
  val pulseAlpha by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.35f,
    animationSpec = infiniteRepeatable(
      animation = tween(900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_alpha",
  )

  val statusColor = when {
    isDegraded -> casaColors.critical
    isPaused -> casaColors.warning
    else -> casaColors.online
  }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, casaColors.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = statusColor.copy(alpha = 0.14f),
          modifier = Modifier.clickable(onClick = onSwitchServer),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .alpha(if (isPaused || isDegraded) 1f else pulseAlpha)
                .clip(CircleShape)
                .background(statusColor),
            )
            Text(
              text = when {
                isDegraded -> "OFFLINE"
                isPaused -> "PAUSED"
                else -> "LIVE ${pollingIntervalSec}s"
              },
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = statusColor,
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(
          modifier = Modifier
            .weight(1f)
            .clickable(onClick = onSwitchServer),
        ) {
          Text(
            text = server.name,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = server.baseUrl.removePrefix("http://").removePrefix("https://"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onTogglePause,
          modifier = Modifier.testTag("toggle_polling_button"),
        ) {
          Icon(
            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            contentDescription = if (isPaused) "Resume live polling" else "Pause live polling",
          )
        }

        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("manual_refresh_button"),
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        InfoBadgeChip(
          icon = Icons.Rounded.Dns,
          text = telemetry.casaVersion.ifBlank { "CasaOS" },
        )
        InfoBadgeChip(
          icon = Icons.Rounded.Memory,
          text = "${telemetry.cpuCores} Cores",
        )
        telemetry.cpuTempCelsius?.let { temp ->
          val tempColor = when {
            temp >= 80f -> casaColors.critical
            temp >= 65f -> casaColors.warning
            else -> casaColors.online
          }
          InfoBadgeChip(
            icon = Icons.Rounded.Thermostat,
            text = "${temp.toInt()}°C",
            tint = tempColor,
          )
        }
      }

      Text(
        text = telemetry.cpuModel,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun InfoBadgeChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  text: String,
  tint: Color = MaterialTheme.colorScheme.primary,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun CpuGaugeCard(
  telemetry: SystemTelemetryUi,
  modifier: Modifier = Modifier,
) {
  val casaColors = LocalCasaColors.current
  val accent = when {
    telemetry.cpuPercent >= 85f -> casaColors.critical
    telemetry.cpuPercent >= 65f -> casaColors.warning
    else -> casaColors.cpuAccent
  }
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, casaColors.cardBorder),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RadialTelemetryGauge(
        percent = telemetry.cpuPercent,
        accentColor = accent,
        label = "CPU",
        subtitle = "${telemetry.cpuCores} Threads",
      )
      Text(
        text = telemetry.cpuTempCelsius?.let { "${it.toInt()}°C Core" }
          ?: telemetry.cpuPowerWatts?.let { "${it}W Draw" }
          ?: "Processor Load",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MemoryGaugeCard(
  telemetry: SystemTelemetryUi,
  modifier: Modifier = Modifier,
) {
  val casaColors = LocalCasaColors.current
  val accent = when {
    telemetry.memPercent >= 90f -> casaColors.critical
    telemetry.memPercent >= 75f -> casaColors.warning
    else -> casaColors.memoryAccent
  }
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, casaColors.cardBorder),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RadialTelemetryGauge(
        percent = telemetry.memPercent,
        accentColor = accent,
        label = "RAM",
        subtitle = FormatUtils.formatBytes(telemetry.memUsedBytes),
      )
      Text(
        text = "of ${FormatUtils.formatBytes(telemetry.memTotalBytes)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun LiveTrendCard(history: List<TelemetrySample>) {
  val casaColors = LocalCasaColors.current
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, casaColors.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Live Resource Trend",
          style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LegendDotLabel("CPU", casaColors.cpuAccent)
          LegendDotLabel("RAM", casaColors.memoryAccent)
        }
      }

      TelemetrySparklineChart(
        seriesList = listOf(
          SparklineSeries(
            values = history.map { it.cpuPercent },
            color = casaColors.cpuAccent,
            fillAlpha = 0.22f,
          ),
          SparklineSeries(
            values = history.map { it.memoryPercent },
            color = casaColors.memoryAccent,
            fillAlpha = 0.14f,
          ),
        ),
        maxValue = 100f,
      )
    }
  }
}

@Composable
private fun LegendDotLabel(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun NetworkThroughputCard(telemetry: SystemTelemetryUi) {
  val casaColors = LocalCasaColors.current
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, casaColors.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Network I/O",
        style = MaterialTheme.typography.titleMedium,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = casaColors.networkDown.copy(alpha = 0.12f),
          modifier = Modifier.weight(1f),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowDownward,
              contentDescription = null,
              tint = casaColors.networkDown,
            )
            Column {
              Text(
                text = "Download",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatRate(telemetry.downloadBytesPerSec),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              )
            }
          }
        }
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = casaColors.networkUp.copy(alpha = 0.12f),
          modifier = Modifier.weight(1f),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowUpward,
              contentDescription = null,
              tint = casaColors.networkUp,
            )
            Column {
              Text(
                text = "Upload",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatRate(telemetry.uploadBytesPerSec),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              )
            }
          }
        }
      }

      if (telemetry.networks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          telemetry.networks.take(3).forEach { iface ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = iface.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "RX ${FormatUtils.formatBytes(iface.totalRecvBytes)} • TX ${FormatUtils.formatBytes(iface.totalSentBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickSummaryTile(
  title: String,
  headline: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.clickable(onClick = onClick),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = headline,
        style = MaterialTheme.typography.headlineSmall,
      )
      Text(
        text = "$title • $subtitle",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
