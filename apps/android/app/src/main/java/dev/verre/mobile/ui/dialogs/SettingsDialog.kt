package dev.verre.mobile.ui.dialogs

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.verre.mobile.data.AppLanguage
import dev.verre.mobile.data.AppearanceMode
import dev.verre.mobile.data.BackgroundPowerMode
import dev.verre.mobile.data.FontScaleMode
import dev.verre.mobile.data.SavedHost
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiAppInfo
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ui.components.VerreBadge
import dev.verre.mobile.ui.components.VerreBadgeTone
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

private fun checkNotifAllowed(context: Context): Boolean {
    val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun checkIgnoringBatteryOpt(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}

/**
 * Mobile-adapted 1:1 port of `verre-remote/apps/desktop/src/ui/settings_dialog.rs`,
 * extended with system font scaling, haptics, Android battery-saver policy, and
 * Android 13+ notification permissions & channel controls.
 */
@Composable
fun SettingsDialog(
    appearanceMode: AppearanceMode,
    appLanguage: AppLanguage,
    fontScaleMode: FontScaleMode,
    hapticsEnabled: Boolean,
    powerMode: BackgroundPowerMode,
    notificationsEnabled: Boolean,
    notifyApprovals: Boolean,
    notifyCompleted: Boolean,
    notifyFailed: Boolean,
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var customProjectPath by remember { mutableStateOf("") }
    var notifAllowed by remember { mutableStateOf(checkNotifAllowed(context)) }
    var batteryUnrestricted by remember { mutableStateOf(checkIgnoringBatteryOpt(context)) }

    // Re-check Android permission & battery status when returning from system settings
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifAllowed = checkNotifAllowed(context)
                batteryUnrestricted = checkIgnoringBatteryOpt(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifAllowed = granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!notifAllowed) {
            openAppNotificationSettings(context)
        }
    }

    VerreDialog(
        title = s.settingsTitle,
        onDismiss = onDismiss,
        maxWidth = 540.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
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

            // Mobile Text Size & System Font Scale
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.settingsFontSize, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                SegmentedOptionRow(
                    options = listOf(
                        FontScaleMode.SYSTEM to s.settingsFontSystem,
                        FontScaleMode.COMPACT to s.settingsFontCompact,
                        FontScaleMode.STANDARD to s.settingsFontStandard,
                        FontScaleMode.COMFORTABLE to s.settingsFontComfortable,
                        FontScaleMode.LARGE to s.settingsFontLarge,
                    ),
                    selected = fontScaleMode,
                    onSelect = { sessionManager.setFontScaleMode(it) },
                )
            }

            // Haptics toggle
            SettingsSwitchRow(
                label = s.settingsHapticsToggle,
                checked = hapticsEnabled,
                onCheckedChange = { sessionManager.setHapticsEnabled(it) },
            )

            VerreDivider()

            // Android Background & Battery Saver Policy
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.settingsPowerSection, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                SegmentedOptionRow(
                    options = listOf(
                        BackgroundPowerMode.SMART_SAVER to s.settingsPowerSmart,
                        BackgroundPowerMode.ALWAYS_CONNECTED to s.settingsPowerAlways,
                        BackgroundPowerMode.FOREGROUND_ONLY to s.settingsPowerForeground,
                    ),
                    selected = powerMode,
                    onSelect = { mode ->
                        sessionManager.setBackgroundPowerMode(mode)
                        if (mode == BackgroundPowerMode.ALWAYS_CONNECTED && !notifAllowed &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
                val powerDesc = when (powerMode) {
                    BackgroundPowerMode.SMART_SAVER -> s.settingsPowerSmartDesc
                    BackgroundPowerMode.ALWAYS_CONNECTED -> s.settingsPowerAlwaysDesc
                    BackgroundPowerMode.FOREGROUND_ONLY -> s.settingsPowerForegroundDesc
                }
                Text(powerDesc, style = VerreType.sm, color = c.mutedForeground)

                // System battery optimization status card
                val shape = RoundedCornerShape(VerreRadius.md)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.muted)
                        .border(1.dp, c.border, shape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(s.settingsBatteryOptLabel, style = VerreType.smMedium, color = c.foreground)
                        VerreBadge(
                            text = if (batteryUnrestricted) s.settingsBatteryOptUnrestricted else s.settingsBatteryOptRestricted,
                            tone = if (batteryUnrestricted) VerreBadgeTone.Success else VerreBadgeTone.Warning,
                        )
                    }
                    VerreButton(
                        text = s.settingsBatteryOptAction,
                        onClick = { openBatteryOptimizationSettings(context) },
                        icon = Icons.Outlined.BatterySaver,
                        variant = VerreButtonVariant.Outline,
                        small = true,
                    )
                }
            }

            VerreDivider()

            // Android App Notifications
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.settingsNotificationsSection, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)

                val shape = RoundedCornerShape(VerreRadius.md)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.muted)
                        .border(1.dp, c.border, shape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(s.settingsNotifPermissionLabel, style = VerreType.smMedium, color = c.foreground)
                        VerreBadge(
                            text = if (notifAllowed) s.settingsNotifPermissionGranted else s.settingsNotifPermissionDenied,
                            tone = if (notifAllowed) VerreBadgeTone.Success else VerreBadgeTone.Warning,
                        )
                    }
                    VerreButton(
                        text = if (notifAllowed) s.settingsNotifSystemAction else s.settingsNotifGrantAction,
                        onClick = {
                            if (!notifAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openAppNotificationSettings(context)
                            }
                        },
                        icon = Icons.Outlined.NotificationsActive,
                        variant = if (notifAllowed) VerreButtonVariant.Outline else VerreButtonVariant.Primary,
                        small = true,
                    )
                }

                SettingsSwitchRow(
                    label = s.settingsNotifMasterToggle,
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        sessionManager.setNotificationsEnabled(enabled)
                        if (enabled && !notifAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
                if (notificationsEnabled) {
                    SettingsSwitchRow(
                        label = s.settingsNotifApprovalsToggle,
                        checked = notifyApprovals,
                        onCheckedChange = { sessionManager.setNotifyApprovals(it) },
                    )
                    SettingsSwitchRow(
                        label = s.settingsNotifCompletedToggle,
                        checked = notifyCompleted,
                        onCheckedChange = { sessionManager.setNotifyCompleted(it) },
                    )
                    SettingsSwitchRow(
                        label = s.settingsNotifFailedToggle,
                        checked = notifyFailed,
                        onCheckedChange = { sessionManager.setNotifyFailed(it) },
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
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = VerrePalette.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = VerreType.sm,
            color = c.foreground,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(VerreRadius.sm))
                    .background(if (active) c.surface else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = if (active) VerreType.smMedium else VerreType.sm,
                    color = if (active) c.foreground else c.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
