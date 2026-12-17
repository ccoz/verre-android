package dev.verre.mobile.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import dev.verre.mobile.data.SavedHost
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.generateProposedSession
import dev.verre.mobile.ffi.parsePairingLink
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
    val scope = rememberCoroutineScope()
    var serverInput by rememberSaveable { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    var deviceName by rememberSaveable { mutableStateOf(Build.MODEL ?: "Android") }
    // Keep proposedSession across retries for idempotent timeout recovery.
    var proposedSession by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var healthStatus by remember { mutableStateOf<String?>(null) }

    fun applyLink(raw: String) {
        runCatching { parsePairingLink(raw) }.onSuccess { parsed ->
            serverInput = parsed.origin
            if (!parsed.code.isNullOrBlank()) {
                codeInput = parsed.code
            }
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
        topBar = {
            TopAppBar(
                title = { Text("Connect to Verre") },
                navigationIcon = {
                    if (canNavigateBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Pair directly with your remote Verre host over LAN, WireGuard, or HTTPS — no browser needed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val shownError = localError ?: bannerError
            if (!shownError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = shownError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val opts = ScanOptions().apply {
                        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        setPrompt("Scan the pairing QR code in Verre Settings -> Remote access")
                        setBeepEnabled(false)
                        setOrientationLocked(false)
                    }
                    qrLauncher.launch(opts)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scan Pairing QR Code")
            }

            OutlinedTextField(
                value = serverInput,
                onValueChange = {
                    serverInput = it
                    healthStatus = null
                    proposedSession = null
                },
                label = { Text("Server address or pairing link") },
                placeholder = { Text("192.168.1.50:47600 or https://verre.example.net") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = codeInput,
                onValueChange = {
                    codeInput = it
                    proposedSession = null
                },
                label = { Text("One-time pairing code") },
                placeholder = { Text("Leave blank if pasted full #pair= link") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = deviceName,
                onValueChange = { deviceName = it },
                label = { Text("Device name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )

            if (healthStatus != null) {
                Text(
                    text = healthStatus!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    enabled = !busy && serverInput.isNotBlank(),
                    onClick = {
                        scope.launch {
                            busy = true
                            localError = null
                            healthStatus = null
                            sessionManager.checkHealth(serverInput)
                                .onSuccess { version -> healthStatus = "Reachable (Verre v$version)" }
                                .onFailure { err -> localError = err.message ?: "Host unreachable" }
                            busy = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Test")
                }

                Button(
                    enabled = !busy && serverInput.isNotBlank(),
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
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Pair & Connect")
                }
            }

            if (savedHosts.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider()
                Text(
                    text = "Saved hosts",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                savedHosts.forEach { host ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                sessionManager.connectToHost(host)
                                onPaired()
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (host.isHttps) Icons.Default.Lock else Icons.Default.Public,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(host.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    host.origin,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { sessionManager.disconnectAndForget(host.origin) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Forget host",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
