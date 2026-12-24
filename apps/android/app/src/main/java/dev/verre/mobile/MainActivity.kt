package dev.verre.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.verre.mobile.data.AppearanceMode
import dev.verre.mobile.ui.VerreWorkspaceApp
import dev.verre.mobile.ui.theme.LocalVerreStrings
import dev.verre.mobile.ui.theme.VerreTheme
import dev.verre.mobile.ui.theme.resolveStrings

class MainActivity : ComponentActivity() {
    private val deepLinkThreadId = mutableStateOf<String?>(null)
    private val deepLinkPairingUrl = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val sessionManager = (application as VerreApp).sessionManager
        setContent {
            val uiState by sessionManager.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (uiState.appearanceMode) {
                AppearanceMode.SYSTEM -> systemDark
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
            }
            val strings = remember(uiState.appLanguage) { resolveStrings(uiState.appLanguage) }
            CompositionLocalProvider(LocalVerreStrings provides strings) {
                VerreTheme(
                    darkTheme = darkTheme,
                    fontScaleMode = uiState.fontScaleMode,
                    hapticsEnabled = uiState.hapticsEnabled,
                ) {
                    VerreWorkspaceApp(
                        sessionManager = sessionManager,
                        pendingThreadId = deepLinkThreadId.value,
                        onConsumePendingThread = { deepLinkThreadId.value = null },
                        pendingPairingLink = deepLinkPairingUrl.value,
                        onConsumePendingPairing = { deepLinkPairingUrl.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(EXTRA_THREAD_ID)?.let { threadId ->
            deepLinkThreadId.value = threadId
        }
        intent.dataString?.let { uri ->
            if (uri.contains("pair=")) {
                deepLinkPairingUrl.value = uri.replaceFirst("verre://", "https://")
            }
        }
    }

    companion object {
        const val EXTRA_THREAD_ID = "extra_thread_id"
    }
}
