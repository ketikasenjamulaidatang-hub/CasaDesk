package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ServerProfile
import com.example.data.model.ThemeMode
import com.example.ui.CasaMonitorMainState
import com.example.ui.ConnectionEditorState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCasaColors

@Composable
fun ServersScreen(
  state: CasaMonitorMainState,
  onSelectServer: (String) -> Unit,
  onAddServer: () -> Unit,
  onEditServer: (ServerProfile) -> Unit,
  onDeleteServer: (String) -> Unit,
  onPollingIntervalChange: (Int) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  var pendingDeleteServer by remember { mutableStateOf<ServerProfile?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "CasaOS Nodes",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "Manage saved servers and telemetry refresh",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = onAddServer,
          modifier = Modifier.testTag("add_server_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_server),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add")
        }
      }
    }

    if (state.servers.isEmpty()) {
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Dns,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = "No saved servers",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Tap Add to connect your first CasaOS host.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(state.servers, key = { it.id }) { server ->
        val isActive = server.id == state.activeServerId
        ServerProfileCard(
          server = server,
          isActive = isActive,
          onSelect = { onSelectServer(server.id) },
          onEdit = { onEditServer(server) },
          onDelete = { pendingDeleteServer = server },
        )
      }
    }

    item {
      MonitorSettingsCard(
        pollingIntervalSec = state.pollingIntervalSec,
        themeMode = state.themeMode,
        onPollingIntervalChange = onPollingIntervalChange,
        onThemeModeChange = onThemeModeChange,
      )
    }

    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "v1 by EwinthRevenge",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  pendingDeleteServer?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteServer = null },
      title = { Text("Remove ${target.name}?") },
      text = {
        Text("This removes the saved server address and credentials from this device.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteServer(target.id)
            pendingDeleteServer = null
          },
        ) {
          Text("Remove", color = LocalCasaColors.current.critical)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteServer = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun ServerProfileCard(
  server: ServerProfile,
  isActive: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val casaColors = LocalCasaColors.current
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(
      containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
      } else {
        MaterialTheme.colorScheme.surface
      },
    ),
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) MaterialTheme.colorScheme.primary else casaColors.cardBorder,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onSelect)
      .testTag("server_card_${server.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RadioButton(
        selected = isActive,
        onClick = onSelect,
      )
      Spacer(modifier = Modifier.width(6.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = server.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (server.lastKnownVersion.isNotBlank()) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Text(
                text = server.lastKnownVersion,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
        Text(
          text = server.baseUrl,
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "User: ${server.username}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onEdit,
        modifier = Modifier.testTag("edit_server_${server.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Edit,
          contentDescription = "Edit ${server.name}",
        )
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_server_${server.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Delete ${server.name}",
          tint = casaColors.critical,
        )
      }
    }
  }
}

@Composable
private fun MonitorSettingsCard(
  pollingIntervalSec: Int,
  themeMode: ThemeMode,
  onPollingIntervalChange: (Int) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, LocalCasaColors.current.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(text = "Monitor Preferences", style = MaterialTheme.typography.titleMedium)

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Telemetry Polling Interval",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(2, 3, 5, 10).forEach { sec ->
            FilterChip(
              selected = pollingIntervalSec == sec,
              onClick = { onPollingIntervalChange(sec) },
              label = { Text("${sec}s") },
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Appearance",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = themeMode == mode,
              onClick = { onThemeModeChange(mode) },
              label = { Text(mode.label) },
            )
          }
        }
      }
    }
  }
}

@Composable
fun ServerConnectionDialog(
  editor: ConnectionEditorState,
  onDismiss: () -> Unit,
  onFieldChange: (name: String?, baseUrl: String?, username: String?, password: String?) -> Unit,
  onTestConnection: () -> Unit,
  onSave: () -> Unit,
) {
  if (!editor.isOpen) return

  var showPassword by remember { mutableStateOf(false) }
  val casaColors = LocalCasaColors.current

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (editor.editingServerId == null) "Connect CasaOS Server" else "Edit CasaOS Server",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = editor.name,
          onValueChange = { onFieldChange(it, null, null, null) },
          label = { Text("Server Nickname") },
          placeholder = { Text("Home Lab NAS") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("server_name_input"),
        )
        OutlinedTextField(
          value = editor.baseUrl,
          onValueChange = { onFieldChange(null, it, null, null) },
          label = { Text("CasaOS URL") },
          placeholder = { Text("http://192.168.1.50") },
          supportingText = { Text("Include http:// or https:// and custom port if needed") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("server_url_input"),
        )
        OutlinedTextField(
          value = editor.username,
          onValueChange = { onFieldChange(null, null, it, null) },
          label = { Text("Username") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("server_username_input"),
        )
        OutlinedTextField(
          value = editor.password,
          onValueChange = { onFieldChange(null, null, null, it) },
          label = { Text("Password") },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = stringResource(R.string.cd_toggle_password),
              )
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("server_password_input"),
        )

        editor.testStatusMessage?.let { msg ->
          val isOk = editor.testSuccess == true
          Surface(
            shape = MaterialTheme.shapes.small,
            color = (if (isOk) casaColors.online else casaColors.critical).copy(alpha = 0.14f),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (isOk) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = casaColors.online,
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        OutlinedButton(
          onClick = onTestConnection,
          enabled = !editor.isTesting && !editor.isSaving,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("test_connection_button"),
        ) {
          if (editor.isTesting) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
          }
          Text("Test Connection")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onSave,
        enabled = !editor.isSaving && !editor.isTesting,
        modifier = Modifier.testTag("save_server_button"),
      ) {
        if (editor.isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text("Save & Connect")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !editor.isSaving,
      ) {
        Text("Cancel")
      }
    },
  )
}
