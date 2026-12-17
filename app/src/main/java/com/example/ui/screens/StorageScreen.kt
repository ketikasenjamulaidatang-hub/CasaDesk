package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StorageDriveUi
import com.example.ui.CasaMonitorMainState
import com.example.ui.TelemetryUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCasaColors
import com.example.util.FormatUtils

@Composable
fun StorageScreen(
  state: CasaMonitorMainState,
  onAddServer: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (state.telemetryState is TelemetryUiState.NoServerConfigured) {
    EmptyFeaturePrompt(
      icon = Icons.Rounded.Storage,
      title = "No Storage Data Yet",
      message = "Connect your CasaOS server to monitor physical disks, NVMe/SATA temperatures, S.M.A.R.T. health, and volume capacity.",
      ctaLabel = "Connect Server",
      onCtaClick = onAddServer,
      modifier = modifier,
    )
    return
  }

  val drives = when (val t = state.telemetryState) {
    is TelemetryUiState.Connected -> t.drives
    is TelemetryUiState.Error -> t.cachedDrives
    else -> emptyList()
  }

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Storage & Drives",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = "${drives.size} volume(s) detected",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onRefresh,
        modifier = Modifier.testTag("storage_refresh_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.cd_refresh),
        )
      }
    }

    if (state.telemetryState is TelemetryUiState.Connecting && drives.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    } else if (drives.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No storage disks reported by this CasaOS node.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      val totalCap = drives.sumOf { it.totalBytes }
      val totalUsed = drives.sumOf { it.usedBytes }
      val overallPercent = if (totalCap > 0L) (totalUsed.toFloat() / totalCap) * 100f else 0f

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          StoragePoolSummaryCard(
            totalBytes = totalCap,
            usedBytes = totalUsed,
            percent = overallPercent,
            healthyCount = drives.count { it.healthy },
            totalDrives = drives.size,
          )
        }

        items(drives, key = { it.id }) { drive ->
          StorageDriveCard(drive = drive)
        }
      }
    }
  }
}

@Composable
private fun StoragePoolSummaryCard(
  totalBytes: Long,
  usedBytes: Long,
  percent: Float,
  healthyCount: Int,
  totalDrives: Int,
) {
  val casaColors = LocalCasaColors.current
  val animatedProgress by animateFloatAsState(
    targetValue = (percent / 100f).coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
    label = "pool_progress",
  )

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
        Text(text = "Combined Capacity", style = MaterialTheme.typography.titleMedium)
        Text(
          text = FormatUtils.formatPercent(percent),
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = casaColors.diskAccent,
        )
      }

      LinearProgressIndicator(
        progress = { animatedProgress },
        color = casaColors.diskAccent,
        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(5.dp)),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${FormatUtils.formatBytes(usedBytes)} used of ${FormatUtils.formatBytes(totalBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "$healthyCount/$totalDrives Healthy",
          style = MaterialTheme.typography.labelSmall,
          color = casaColors.online,
        )
      }
    }
  }
}

@Composable
private fun StorageDriveCard(drive: StorageDriveUi) {
  val casaColors = LocalCasaColors.current
  val barColor = when {
    drive.usedPercent >= 90f -> casaColors.critical
    drive.usedPercent >= 75f -> casaColors.warning
    else -> casaColors.diskAccent
  }
  val animatedProgress by animateFloatAsState(
    targetValue = (drive.usedPercent / 100f).coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
    label = "drive_progress",
  )

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, casaColors.cardBorder),
    modifier = Modifier.fillMaxWidth(),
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = drive.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val meta = buildString {
            if (drive.model.isNotBlank()) append(drive.model)
            if (drive.mountPoint.isNotBlank()) {
              if (isNotEmpty()) append(" • ")
              append(drive.mountPoint)
            } else if (drive.path.isNotBlank()) {
              if (isNotEmpty()) append(" • ")
              append(drive.path)
            }
          }
          if (meta.isNotBlank()) {
            Text(
              text = meta,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (drive.transport.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Text(
                text = drive.transport,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }

          drive.temperatureCelsius?.let { temp ->
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Thermostat,
                  contentDescription = null,
                  modifier = Modifier.size(13.dp),
                  tint = if (temp >= 55) casaColors.warning else casaColors.online,
                )
                Text(
                  text = "${temp}°C",
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }

          Icon(
            imageVector = if (drive.healthy) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = if (drive.healthy) "Drive healthy" else "Drive warning",
            tint = if (drive.healthy) casaColors.online else casaColors.warning,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { animatedProgress },
        color = barColor,
        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(4.dp)),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${FormatUtils.formatBytes(drive.usedBytes)} used",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${FormatUtils.formatBytes(drive.availBytes)} free • ${FormatUtils.formatBytes(drive.totalBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
