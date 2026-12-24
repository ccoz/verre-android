package dev.verre.mobile.ui.dialogs

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import dev.verre.mobile.data.SavedHost
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.generateProposedSession
import dev.verre.mobile.ffi.parsePairingLink
import dev.verre.mobile.ui.components.VerreAlert
import dev.verre.mobile.ui.components.VerreAlertTone
import dev.verre.mobile.ui.components.VerreBadge
import dev.verre.mobile.ui.components.VerreBadgeTone
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonVariant
import dev.verre.mobile.ui.components.VerreDialog
import dev.verre.mobile.ui.components.VerreDivider
import dev.verre.mobile.ui.components.VerreIconButton
import dev.verre.mobile.ui.components.VerreTextField
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.launch

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/hosts_dialog.rs`,
 * enhanced with mobile QR scanner trigger that prefills the `#pair=` link.
 */
@Composable
fun HostsDialog(
    hosts: List<SavedHost>,
    activeHost: SavedHost?,
    manageHostActive: Boolean,
    initialPairingLink: String?,
    sessionManager: VerreSessionManager,
    onDismiss: () -> Unit,
    onPaired: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()

    var address by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var deviceName by remember { mutableStateOf(Build.MODEL ?: "Android") }
    var proposedSession by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun applyLink(raw: String) {
        address = raw.trim()
        runCatching { parsePairingLink(raw) }.onSuccess { parsed ->
            val parsedCode = parsed.code
            if (!parsedCode.isNullOrBlank()) {
                code = parsedCode
                address = parsed.origin
            }
        }
        proposedSession = null
        error = null
    }

    LaunchedEffect(initialPairingLink) {
        if (!initialPairingLink.isNullOrBlank()) {
            applyLink(initialPairingLink)
        }
    }

    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents ?: return@rememberLauncherForActivityResult
        applyLink(raw)
    }

    VerreDialog(
        title = s.hostsDialogTitle,
        onDismiss = onDismiss,
        maxWidth = 540.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hosts.isNotEmpty()) {
                Text(s.hostsPaired, style = VerreType.smMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (host in hosts) {
                        val isActive = activeHost?.origin == host.origin
                        val shape = RoundedCornerShape(VerreRadius.md)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(c.surface)
                                .border(1.dp, c.border, shape)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (host.isHttps) Icons.Outlined.Lock else Icons.Outlined.Dns,
                                contentDescription = null,
                                tint = c.mutedForeground,
                                modifier = Modifier.size(16.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = host.displayName,
                                        style = VerreType.bodyMedium,
                                        color = c.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isActive) VerreBadge(text = s.hostsActive, tone = VerreBadgeTone.Primary)
                                    if (isActive && manageHostActive) VerreBadge(text = s.hostsAdmin, tone = VerreBadgeTone.Warning)
                                }
                                Text(
                                    text = host.origin,
                                    style = VerreType.monoSm,
                                    color = c.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!isActive) {
                                VerreButton(
                                    text = s.actionConnect,
                                    onClick = {
                                        sessionManager.connectToHost(host)
                                        onDismiss()
                                    },
                                    variant = VerreButtonVariant.Primary,
                                    small = true,
                                )
                            }
                            VerreIconButton(
                                icon = Icons.Outlined.Delete,
                                contentDescription = s.hostsRemoveTooltip,
                                onClick = { sessionManager.disconnectAndForget(host.origin) },
                                size = 28.dp,
                                iconSize = 15.dp,
                            )
                        }
                    }
                }
                VerreDivider()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = s.hostsPairNew,
                    style = VerreType.smMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.foreground,
                    modifier = Modifier.weight(1f),
                )
                VerreButton(
                    text = s.hostsScanQr,
                    onClick = {
                        val opts = ScanOptions().apply {
                            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            setPrompt(s.hostsPairHint)
                            setBeepEnabled(false)
                            setOrientationLocked(false)
                        }
                        qrLauncher.launch(opts)
                    },
                    icon = Icons.Outlined.QrCodeScanner,
                    variant = VerreButtonVariant.Outline,
                    small = true,
                )
            }

            Text(s.hostsPairHint, style = VerreType.sm, color = c.mutedForeground)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.hostsAddressLabel, style = VerreType.smMedium, color = c.foreground)
                VerreTextField(
                    value = address,
                    onValueChange = { next ->
                        address = next
                        if (next.contains("#pair=")) {
                            runCatching { parsePairingLink(next) }.onSuccess { parsed ->
                                val parsedCode = parsed.code
                                if (!parsedCode.isNullOrBlank()) {
                                    code = parsedCode
                                    address = parsed.origin
                                }
                            }
                        }
                        proposedSession = null
                    },
                    placeholder = s.hostsAddressPlaceholder,
                    clearable = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.hostsCodeLabel, style = VerreType.smMedium, color = c.foreground)
                    VerreTextField(
                        value = code,
                        onValueChange = {
                            code = it
                            proposedSession = null
                        },
                        placeholder = s.hostsCodePlaceholder,
                        mono = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.hostsDeviceLabel, style = VerreType.smMedium, color = c.foreground)
                    VerreTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        placeholder = s.hostsDevicePlaceholder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            error?.let { VerreAlert(text = it, tone = VerreAlertTone.Danger) }
            if (proposedSession != null && error != null) {
                Text(s.hostsRetryTip, style = VerreType.xs, color = c.mutedForeground)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VerreButton(
                    text = s.actionClose,
                    onClick = onDismiss,
                    variant = VerreButtonVariant.Outline,
                )
                Spacer(Modifier.size(8.dp))
                val canSubmit = !busy &&
                    address.isNotBlank() &&
                    (code.isNotBlank() || address.contains("#pair=")) &&
                    deviceName.isNotBlank()
                VerreButton(
                    text = if (busy) s.hostsPairing else s.hostsPairConnect,
                    onClick = {
                        val proposal = proposedSession ?: runCatching { generateProposedSession() }.getOrNull()
                        proposedSession = proposal
                        error = null
                        busy = true
                        scope.launch {
                            val res = sessionManager.pairAndConnect(
                                rawUrl = address,
                                code = code,
                                deviceName = deviceName,
                                proposedSession = proposal,
                            )
                            busy = false
                            res.onSuccess {
                                onPaired()
                                onDismiss()
                            }.onFailure { err ->
                                error = err.message ?: "Pairing failed"
                            }
                        }
                    },
                    icon = Icons.Outlined.Link,
                    variant = VerreButtonVariant.Primary,
                    enabled = canSubmit,
                    loading = busy,
                )
            }
        }
    }
}
