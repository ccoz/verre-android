package dev.verre.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import dev.verre.mobile.ui.navigation.VerreNavApp
import dev.verre.mobile.ui.theme.VerreTheme

class MainActivity : ComponentActivity() {
    private val deepLinkThreadId = mutableStateOf<String?>(null)
    private val deepLinkPairingUrl = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val sessionManager = (application as VerreApp).sessionManager
        setContent {
            VerreTheme {
                VerreNavApp(
                    sessionManager = sessionManager,
                    pendingThreadId = deepLinkThreadId.value,
                    onConsumePendingThread = { deepLinkThreadId.value = null },
                    pendingPairingLink = deepLinkPairingUrl.value,
                    onConsumePendingPairing = { deepLinkPairingUrl.value = null },
                )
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
