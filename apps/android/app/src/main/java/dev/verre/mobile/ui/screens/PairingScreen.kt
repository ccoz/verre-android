package dev.verre.mobile.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import dev.verre.mobile.data.SavedHost
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.generateProposedSession
import dev.verre.mobile.ffi.parsePairingLink
import dev.verre.mobile.ui.components.VerreBrandMark
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreGhostIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreTopBar
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.launch

@Composable
fun PairingScreen(
    sessionManager: VerreSessionManager,
    savedHosts: List<SavedHost>,
    bannerError: String?,
    prefilledLink: String?,
    canNavigateBack: Boolean,
    onPaired: () -> Unit,
    onBack: () -> Unit,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()
    var serverInput by rememberSaveable { mutableStateOf("") }
    var serverNameInput by rememberSaveable { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    var deviceName by rememberSaveable { mutableStateOf(Build.MODEL ?: "Android") }
    var proposedSession by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var healthStatus by remember { mutableStateOf<String?>(null) }
    var renamingHost by remember { mutableStateOf<SavedHost?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    fun applyLink(raw: String) {
        runCatching { parsePairingLink(raw) }.onSuccess { parsed ->
            serverInput = parsed.origin
            parsed.code?.takeIf { it.isNotBlank() }?.let { codeInput = it }
            proposedSession = null
            localError = null
        }.onFailure {
            serverInput = raw.trim()
        }
    }

    LaunchedEffect(prefilledLink) {
        if (!prefilledLink.isNullOrBlank()) {
            applyLink(prefilledLink)
        }
    }

    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@rememberLauncherForActivityResult
        applyLink(contents)
    }

    Scaffold(
        containerColor = c.desk,
        topBar = {
            if (canNavigateBack) {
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
                            text = "Add Host",
                            style = VerreType.navTitle,
                            color = c.ink,
                        )
                    },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!canNavigateBack) {
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.card),
                        contentAlignment = Alignment.Center,
                    ) {
                        VerreBrandMark(size = 24.dp, tint = c.ink)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Connect to Verre",
                        style = VerreType.pageTitle,
                        color = c.ink,
                    )
                    Text(
                        text = "Pair directly with your computer over LAN, WireGuard, or HTTPS.",
                        style = VerreType.facts,
                        color = c.ink2,
                    )
                }
            }

            val shownError = localError ?: bannerError
            if (!shownError.isNullOrBlank()) {
                VerreCard(
                    backgroundColor = c.dangerTint,
                    borderColor = c.dangerBorder,
                    cornerRadius = 14.dp,
                    padding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = shownError,
                        style = VerreType.facts,
                        color = c.danger,
                    )
                }
            }

            VerreCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(16.dp),
            ) {
                VerreButton(
                    text = "Scan Pairing QR Code",
                    icon = Icons.Default.QrCodeScanner,
                    style = VerreButtonStyle.InkFill,
                    enabled = !busy,
                    onClick = {
                        val opts = ScanOptions().apply {
                            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            setPrompt("Scan pairing QR in Verre Settings -> Remote access")
                            setBeepEnabled(false)
                            setOrientationLocked(false)
                        }
                        qrLauncher.launch(opts)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VerreHairlineDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = "or enter address",
                        style = VerreType.caption,
                        color = c.faint,
                    )
                    VerreHairlineDivider(modifier = Modifier.weight(1f))
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    VerreInputField(
                        value = serverInput,
                        onValueChange = {
                            serverInput = it
                            healthStatus = null
                            proposedSession = null
                        },
                        label = "Server address or pairing link",
                        placeholder = "192.168.1.50:47600 or https://verre.example.net",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                        ),
                    )

                    VerreInputField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it
                            proposedSession = null
                        },
                        label = "One-time pairing code",
                        placeholder = "Auto-filled from #pair= link or QR",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )

                    VerreInputField(
                        value = serverNameInput,
                        onValueChange = { serverNameInput = it },
                        label = "Server name (optional)",
                        placeholder = "e.g. Home Mac, Dev VPS",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )

                    VerreInputField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        label = "Device name",
                        placeholder = "Android",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    )
                }

                if (healthStatus != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = healthStatus!!,
                        style = VerreType.caption,
                        color = c.online,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VerreButton(
                        text = "Test",
                        style = VerreButtonStyle.Subtle,
                        enabled = !busy && serverInput.isNotBlank(),
                        onClick = {
                            scope.launch {
                                busy = true
                                localError = null
                                healthStatus = null
                                sessionManager.checkHealth(serverInput)
                                    .onSuccess { version -> healthStatus = "Reachable · Verre v$version" }
                                    .onFailure { err -> localError = err.message ?: "Host unreachable" }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )

                    VerreButton(
                        text = "Pair & Connect",
                        style = VerreButtonStyle.InkFill,
                        enabled = !busy && serverInput.isNotBlank(),
                        loading = busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                localError = null
                                sessionManager.clearBannerError()
                                val proposal = proposedSession ?: runCatching {
                                    generateProposedSession()
                                }.getOrNull().also { proposedSession = it }
                                sessionManager.pairAndConnect(
                                    rawUrl = serverInput,
                                    code = codeInput,
                                    deviceName = deviceName,
                                    proposedSession = proposal,
                                    customName = serverNameInput.trim().ifEmpty { null },
                                ).onSuccess {
                                    proposedSession = null
                                    onPaired()
                                }.onFailure { err ->
                                    localError = err.message ?: "Pairing failed"
                                }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(2f),
                    )
                }
            }

            if (savedHosts.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Saved hosts",
                    style = VerreType.section,
                    color = c.ink2,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                VerreCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(0.dp),
                ) {
                    savedHosts.forEachIndexed { idx, host ->
                        if (idx > 0) VerreHairlineDivider(modifier = Modifier.padding(start = 52.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sessionManager.connectToHost(host)
                                    onPaired()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.subtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (host.isHttps) Icons.Default.Lock else Icons.Default.Public,
                                    contentDescription = null,
                                    tint = c.ink2,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = host.displayName,
                                    style = VerreType.rowTitle,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = host.origin,
                                    style = VerreType.monoSmall,
                                    color = c.faint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        renamingHost = host
                                        renameDraft = host.customName ?: host.displayName
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Rename host",
                                    tint = c.faint,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { sessionManager.disconnectAndForget(host.origin) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Forget host",
                                    tint = c.faint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renamingHost?.let { host ->
        AlertDialog(
            onDismissRequest = { renamingHost = null },
            containerColor = c.raised,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Rename server", style = VerreType.navTitle, color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = host.origin,
                        style = VerreType.monoSmall,
                        color = c.faint,
                    )
                    VerreInputField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        placeholder = host.label,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sessionManager.renameHost(host.origin, renameDraft)
                        renamingHost = null
                    },
                ) {
                    Text("Save", style = VerreType.button, color = c.control)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingHost = null }) {
                    Text("Cancel", style = VerreType.button, color = c.ink2)
                }
            },
        )
    }
}
