package dev.verre.mobile.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.AppLanguage
import dev.verre.mobile.data.AppearanceMode
import dev.verre.mobile.data.SessionUiState
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ui.components.VerreAgentBadge
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreGhostIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreSwitch
import dev.verre.mobile.ui.components.VerreTopBar
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onSwitchHost: () -> Unit,
    onBack: () -> Unit,
) {
    val c = VerrePalette.colors
    val l10n = VerreL10n.strings
    val scope = rememberCoroutineScope()
    var confirmRevoke by remember { mutableStateOf(false) }
    var renameDialogOpen by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf("") }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            sessionManager.setBackgroundMonitorEnabled(true)
        }
    }

    Scaffold(
        containerColor = c.desk,
        topBar = {
            VerreTopBar(
                backgroundColor = c.desk,
                showDivider = true,
                leading = {
                    VerreGhostIconButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = c.ink,
                        iconSize = 22.dp,
                        onClick = onBack,
                    )
                },
                title = {
                    Text(
                        text = l10n.settingsTitle,
                        style = VerreType.navTitle,
                        color = c.ink,
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Appearance & Language section (1:1 parity with verre-remote Settings)
            SettingsGroup(title = l10n.appearanceSection) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = l10n.appearanceLabel,
                        style = VerreType.facts,
                        color = c.ink2,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val themeChoices = listOf(
                            AppearanceMode.SYSTEM to l10n.themeSystem,
                            AppearanceMode.LIGHT to l10n.themeLight,
                            AppearanceMode.DARK to l10n.themeDark,
                        )
                        themeChoices.forEach { (mode, label) ->
                            val selected = uiState.appearanceMode == mode
                            VerreButton(
                                text = label,
                                style = if (selected) VerreButtonStyle.InkFill else VerreButtonStyle.Subtle,
                                compact = true,
                                onClick = { sessionManager.setAppearanceMode(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    VerreHairlineDivider()
                    Text(
                        text = l10n.languageLabel,
                        style = VerreType.facts,
                        color = c.ink2,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val langChoices = listOf(
                            AppLanguage.SYSTEM to l10n.langSystem,
                            AppLanguage.ZH_CN to "简体中文",
                            AppLanguage.EN_US to "English",
                        )
                        langChoices.forEach { (lang, label) ->
                            val selected = uiState.appLanguage == lang
                            VerreButton(
                                text = label,
                                style = if (selected) VerreButtonStyle.InkFill else VerreButtonStyle.Subtle,
                                compact = true,
                                onClick = { sessionManager.setAppLanguage(lang) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Host section
            SettingsGroup(title = "Host") {
                val host = uiState.activeHost
                val info = uiState.appInfo
                val connLabel = when (val cs = uiState.connectionState) {
                    is FfiConnectionState.Connected -> "Connected"
                    FfiConnectionState.Connecting -> "Connecting…"
                    is FfiConnectionState.Reconnecting -> "Reconnecting (#${cs.attempt})"
                    is FfiConnectionState.Unauthorized -> "Unauthorized"
                    FfiConnectionState.Disconnected -> "Disconnected"
                }
                SettingKvRow(
                    label = "Server",
                    value = host?.displayName ?: "—",
                    editable = host != null,
                    onClick = if (host != null) {
                        {
                            renameDraft = host.customName ?: host.displayName
                            renameDialogOpen = true
                        }
                    } else {
                        null
                    },
                )
                if (info != null && info.hostname.isNotBlank() && info.hostname != host?.displayName) {
                    VerreHairlineDivider()
                    SettingKvRow("Hostname", info.hostname, mono = true)
                }
                VerreHairlineDivider()
                SettingKvRow("Origin", host?.origin ?: "—", mono = true)
                VerreHairlineDivider()
                SettingKvRow("Status", connLabel)
                if (info != null) {
                    VerreHairlineDivider()
                    SettingKvRow("Core", "v${info.version} · ${info.platform}")
                    VerreHairlineDivider()
                    SettingKvRow("Access", if (info.manageHost) "HTTPS Manager" else "Paired Remote")
                }
                uiState.voiceStatus?.let { vs ->
                    VerreHairlineDivider()
                    SettingKvRow(
                        "Host Voice",
                        if (vs.ready) "${vs.modelName} (${vs.mode})" else "Not installed",
                    )
                }
                VerreHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VerreButton(
                        text = "Switch Host",
                        style = VerreButtonStyle.Subtle,
                        compact = true,
                        onClick = onSwitchHost,
                        modifier = Modifier.weight(1f),
                    )
                    VerreButton(
                        text = "Revoke Device",
                        style = VerreButtonStyle.Danger,
                        compact = true,
                        onClick = { confirmRevoke = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Notifications section
            SettingsGroup(title = "Notifications") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Background alert monitor",
                            style = VerreType.rowTitle,
                            color = c.ink,
                        )
                        Text(
                            text = "Keep WebSocket alive in background for approval and completion alerts without FCM.",
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    VerreSwitch(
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

            // Agents section
            SettingsGroup(
                title = "Agents on Host",
                trailing = {
                    VerreGhostIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh agents",
                        tint = c.ink3,
                        size = 30.dp,
                        iconSize = 17.dp,
                        onClick = { scope.launch { sessionManager.refreshAgents() } },
                    )
                },
            ) {
                val installed = remember(uiState.agents) { uiState.agents.filter { it.installed } }
                if (installed.isEmpty()) {
                    Text(
                        text = "No installed agents reported by host.",
                        style = VerreType.facts,
                        color = c.faint,
                        modifier = Modifier.padding(14.dp),
                    )
                } else {
                    installed.forEachIndexed { idx, agent ->
                        if (idx > 0) VerreHairlineDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    VerreAgentBadge(agentId = agent.id, size = 18.dp)
                                    Text(
                                        text = agent.name,
                                        style = VerreType.rowTitle,
                                        color = c.ink,
                                    )
                                }
                                Text(
                                    text = buildString {
                                        append(agent.version ?: agent.kind)
                                        if (agent.authState == "required") append(" · sign-in required")
                                    },
                                    style = VerreType.monoSmall,
                                    color = if (agent.authState == "required") c.attention else c.faint,
                                )
                            }
                            agent.rateLimits.forEach { limit ->
                                val pct = (limit.usedPercent / 100.0).toFloat().coerceIn(0f, 1f)
                                val barColor = when {
                                    pct >= 0.9f -> c.danger
                                    pct >= 0.7f -> c.attentionDot
                                    else -> c.control
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "${limit.label} · ${limit.usedPercent.toInt()}%",
                                        style = VerreType.caption.tabular,
                                        color = c.ink2,
                                        modifier = Modifier.width(88.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(c.subtle),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(barColor),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (renameDialogOpen) {
        val activeHost = uiState.activeHost
        AlertDialog(
            onDismissRequest = { renameDialogOpen = false },
            containerColor = c.raised,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Server name", style = VerreType.navTitle, color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Shown on the home screen and in Settings for ${activeHost?.origin ?: "this host"}.",
                        style = VerreType.facts,
                        color = c.ink2,
                    )
                    VerreInputField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        placeholder = activeHost?.label ?: "My Workstation",
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (activeHost != null) {
                            sessionManager.renameHost(activeHost.origin, renameDraft)
                        }
                        renameDialogOpen = false
                    },
                ) {
                    Text("Save", style = VerreType.button, color = c.control)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (activeHost?.customName != null) {
                        TextButton(
                            onClick = {
                                sessionManager.renameHost(activeHost.origin, null)
                                renameDialogOpen = false
                            },
                        ) {
                            Text("Reset", style = VerreType.button, color = c.ink2)
                        }
                    }
                    TextButton(onClick = { renameDialogOpen = false }) {
                        Text("Cancel", style = VerreType.button, color = c.ink2)
                    }
                }
            },
        )
    }

    if (confirmRevoke) {
        AlertDialog(
            onDismissRequest = { confirmRevoke = false },
            containerColor = c.raised,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Revoke this device?", style = VerreType.navTitle, color = c.ink) },
            text = {
                Text(
                    "Deletes this device session on the host and clears local credentials. You will need a new pairing code to reconnect.",
                    style = VerreType.body,
                    color = c.ink2,
                )
            },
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
                    Text("Revoke", style = VerreType.button, color = c.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = false }) {
                    Text("Cancel", style = VerreType.button, color = c.ink2)
                }
            },
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val c = VerrePalette.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = VerreType.section,
                color = c.ink2,
            )
            trailing?.invoke()
        }
        VerreCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(0.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingKvRow(
    label: String,
    value: String,
    mono: Boolean = false,
    editable: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = VerrePalette.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = VerreType.body,
            color = c.ink2,
        )
        Spacer(Modifier.width(14.dp))
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = value,
                style = if (mono) VerreType.monoSmall else VerreType.body,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (editable) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit $label",
                    tint = c.faint,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
