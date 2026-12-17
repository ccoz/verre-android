package dev.verre.mobile.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.SessionUiState
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiConnectionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onSwitchHost: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var confirmRevoke by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            sessionManager.setBackgroundMonitorEnabled(true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Remote Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Host connection card
            SettingsSection(title = "Host") {
                val host = uiState.activeHost
                val info = uiState.appInfo
                val connLabel = when (val cs = uiState.connectionState) {
                    is FfiConnectionState.Connected -> "Connected"
                    FfiConnectionState.Connecting -> "Connecting…"
                    is FfiConnectionState.Reconnecting -> "Reconnecting (#${cs.attempt})"
                    is FfiConnectionState.Unauthorized -> "Unauthorized"
                    FfiConnectionState.Disconnected -> "Disconnected"
                }
                SettingRow("Server", info?.hostname ?: host?.label ?: "—")
                SettingRow("Origin", host?.origin ?: "—")
                SettingRow("Status", connLabel)
                if (info != null) {
                    SettingRow("Core", "v${info.version} (${info.platform})")
                    SettingRow("Access", if (info.manageHost) "HTTPS Host Manager" else "Paired Remote")
                }
                if (uiState.voiceStatus != null) {
                    val vs = uiState.voiceStatus
                    SettingRow(
                        "Host Voice",
                        if (vs.ready) "${vs.modelName} (${vs.mode})" else "Not installed on host",
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSwitchHost, modifier = Modifier.weight(1f)) {
                        Text("Switch Host")
                    }
                    OutlinedButton(
                        onClick = { confirmRevoke = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Revoke Device")
                    }
                }
            }

            // Notifications section (Android native foreground monitor)
            SettingsSection(title = "Notifications") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background alert monitor", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Keep a lightweight WebSocket connection active to notify you of approval requests and completed turns without FCM or browser push.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = uiState.backgroundMonitorEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                sessionManager.setBackgroundMonitorEnabled(enabled)
                            }
                        },
                    )
                }
            }

            // Agents & rate limits on host
            SettingsSection(
                title = "Agents on Host",
                trailing = {
                    IconButton(
                        onClick = { scope.launch { sessionManager.refreshAgents() } },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh agents", modifier = Modifier.size(18.dp))
                    }
                },
            ) {
                val installed = uiState.agents.filter { it.installed }
                if (installed.isEmpty()) {
                    Text(
                        "No installed agents reported by host.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    installed.forEachIndexed { idx, agent ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(agent.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = buildString {
                                        append(agent.version ?: agent.kind)
                                        if (agent.authState == "required") append(" · sign-in required on host")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            agent.rateLimits.forEach { limit ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${limit.label}: ${limit.usedPercent.toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(90.dp),
                                    )
                                    LinearProgressIndicator(
                                        progress = { (limit.usedPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmRevoke) {
        AlertDialog(
            onDismissRequest = { confirmRevoke = false },
            title = { Text("Revoke this device?") },
            text = { Text("This deletes the device session on the host and removes saved credentials from this phone. You will need a new pairing code to reconnect.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRevoke = false
                        scope.launch {
                            sessionManager.revokeCurrentDevice()
                            onSwitchHost()
                        }
                    },
                ) {
                    Text("Revoke", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            trailing?.invoke()
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
