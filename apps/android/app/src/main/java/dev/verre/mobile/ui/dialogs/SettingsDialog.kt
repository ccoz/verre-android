package dev.verre.mobile.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.AppLanguage
import dev.verre.mobile.data.AppearanceMode
import dev.verre.mobile.data.SavedHost
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiAppInfo
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonVariant
import dev.verre.mobile.ui.components.VerreDialog
import dev.verre.mobile.ui.components.VerreDivider
import dev.verre.mobile.ui.components.VerreTextField
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.launch

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/settings_dialog.rs`.
 */
@Composable
fun SettingsDialog(
    appearanceMode: AppearanceMode,
    appLanguage: AppLanguage,
    bgMonitorEnabled: Boolean,
    activeHost: SavedHost?,
    appInfo: FfiAppInfo?,
    projects: List<FfiProject>,
    sessionManager: VerreSessionManager,
    onOpenFolderBrowser: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()
    var customProjectPath by remember { mutableStateOf("") }

    VerreDialog(
        title = s.settingsTitle,
        onDismiss = onDismiss,
        maxWidth = 540.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Appearance
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.settingsAppearance, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                SegmentedOptionRow(
                    options = listOf(
                        AppearanceMode.SYSTEM to s.settingsThemeSystem,
                        AppearanceMode.LIGHT to s.settingsThemeLight,
                        AppearanceMode.DARK to s.settingsThemeDark,
                    ),
                    selected = appearanceMode,
                    onSelect = { sessionManager.setAppearanceMode(it) },
                )
            }

            // Language
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.settingsLanguage, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                SegmentedOptionRow(
                    options = listOf(
                        AppLanguage.SYSTEM to s.settingsLangSystem,
                        AppLanguage.ZH_CN to "简体中文",
                        AppLanguage.EN_US to "English",
                    ),
                    selected = appLanguage,
                    onSelect = { sessionManager.setAppLanguage(it) },
                )
            }

            VerreDivider()

            // Notifications & background monitor
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.settingsNotificationsSection, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = s.settingsBgMonitorToggle,
                        style = VerreType.sm,
                        color = c.foreground,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = bgMonitorEnabled,
                        onCheckedChange = { sessionManager.setBackgroundMonitorEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = c.accent,
                            uncheckedThumbColor = c.mutedForeground,
                            uncheckedTrackColor = c.muted,
                            uncheckedBorderColor = c.border,
                        ),
                    )
                }
            }

            // Connected remote host
            if (activeHost != null) {
                VerreDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = s.settingsConnectedHost,
                            style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = c.foreground,
                            modifier = Modifier.weight(1f),
                        )
                        VerreButton(
                            text = s.actionRefresh,
                            onClick = { scope.launch { sessionManager.refreshAll() } },
                            icon = Icons.Outlined.Refresh,
                            variant = VerreButtonVariant.Ghost,
                            small = true,
                        )
                    }

                    val shape = RoundedCornerShape(VerreRadius.md)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(c.surface)
                            .border(1.dp, c.border, shape)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(activeHost.displayName, style = VerreType.bodyMedium, color = c.foreground)
                        Text(activeHost.origin, style = VerreType.monoSm, color = c.mutedForeground)
                        if (appInfo != null) {
                            Text(
                                text = s.settingsHostMeta(
                                    version = appInfo.version,
                                    hostname = appInfo.hostname,
                                    platform = appInfo.platform,
                                    admin = appInfo.manageHost,
                                ),
                                style = VerreType.sm,
                                color = c.mutedForeground,
                            )
                        }
                        Spacer(Modifier.size(2.dp))
                        VerreButton(
                            text = s.settingsRevokeSelf,
                            onClick = {
                                scope.launch {
                                    sessionManager.revokeCurrentDevice()
                                    onDismiss()
                                }
                            },
                            icon = Icons.Outlined.LinkOff,
                            variant = VerreButtonVariant.Danger,
                            small = true,
                        )
                    }
                }

                // Remote host projects
                val canManage = appInfo?.manageHost == true
                VerreDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.settingsHostProjects, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                    if (canManage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            VerreTextField(
                                value = customProjectPath,
                                onValueChange = { customProjectPath = it },
                                placeholder = s.settingsProjectPathPlaceholder,
                                mono = true,
                                modifier = Modifier.weight(1f),
                            )
                            VerreButton(
                                text = s.actionAdd,
                                onClick = {
                                    val p = customProjectPath.trim()
                                    if (p.isNotEmpty()) {
                                        customProjectPath = ""
                                        scope.launch {
                                            sessionManager.addProject(p).onSuccess { proj ->
                                                onToast(s.projectAddedToast(proj.name))
                                            }
                                        }
                                    }
                                },
                                icon = Icons.Outlined.CreateNewFolder,
                                variant = VerreButtonVariant.Primary,
                                small = true,
                                enabled = customProjectPath.isNotBlank(),
                            )
                            VerreButton(
                                text = s.actionBrowse,
                                onClick = onOpenFolderBrowser,
                                icon = Icons.Outlined.FolderOpen,
                                variant = VerreButtonVariant.Outline,
                                small = true,
                            )
                        }
                    } else {
                        Text(s.settingsManageHostHint, style = VerreType.sm, color = c.mutedForeground)
                    }

                    val removable = projects.filter { it.added && it.rootThreadCount == 0u }
                    for (proj in removable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = proj.path,
                                style = VerreType.monoSm,
                                color = c.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            VerreButton(
                                text = s.actionRemove,
                                onClick = { scope.launch { sessionManager.removeOrHideProject(proj) } },
                                variant = VerreButtonVariant.Ghost,
                                small = true,
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VerreButton(
                    text = s.actionDone,
                    onClick = onDismiss,
                    variant = VerreButtonVariant.Primary,
                )
            }
        }
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val c = VerrePalette.colors
    val shape = RoundedCornerShape(VerreRadius.md)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.muted)
            .border(1.dp, c.border, shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for ((value, label) in options) {
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(VerreRadius.sm))
                    .background(if (active) c.surface else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = if (active) VerreType.smMedium else VerreType.sm,
                    color = if (active) c.foreground else c.mutedForeground,
                    maxLines = 1,
                )
            }
        }
    }
}
