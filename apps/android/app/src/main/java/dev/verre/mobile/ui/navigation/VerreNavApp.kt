package dev.verre.mobile.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ui.screens.ConversationScreen
import dev.verre.mobile.ui.screens.PairingScreen
import dev.verre.mobile.ui.screens.SettingsScreen
import dev.verre.mobile.ui.screens.ThreadsScreen

private object Routes {
    const val PAIRING = "pairing"
    const val THREADS = "threads"
    const val SETTINGS = "settings"
    const val CONVERSATION = "thread/{threadId}"

    fun conversation(threadId: String): String = "thread/${Uri.encode(threadId)}"
}

@Composable
fun VerreNavApp(
    sessionManager: VerreSessionManager,
    pendingThreadId: String?,
    onConsumePendingThread: () -> Unit,
    pendingPairingLink: String?,
    onConsumePendingPairing: () -> Unit,
) {
    val navController = rememberNavController()
    val uiState by sessionManager.state.collectAsStateWithLifecycle()

    val startDestination = remember {
        if (sessionManager.state.value.activeHost != null) Routes.THREADS else Routes.PAIRING
    }

    LaunchedEffect(uiState.connectionState, uiState.activeHost) {
        if (uiState.activeHost == null || uiState.connectionState is FfiConnectionState.Unauthorized) {
            if (navController.currentDestination?.route != Routes.PAIRING) {
                navController.navigate(Routes.PAIRING) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    LaunchedEffect(pendingThreadId, uiState.activeHost) {
        if (!pendingThreadId.isNullOrBlank() && uiState.activeHost != null) {
            navController.navigate(Routes.conversation(pendingThreadId))
            onConsumePendingThread()
        }
    }

    LaunchedEffect(pendingPairingLink) {
        if (!pendingPairingLink.isNullOrBlank()) {
            navController.navigate(Routes.PAIRING)
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.PAIRING) {
            PairingScreen(
                sessionManager = sessionManager,
                savedHosts = uiState.savedHosts,
                bannerError = uiState.bannerError,
                prefilledLink = pendingPairingLink,
                canNavigateBack = uiState.activeHost != null && navController.previousBackStackEntry != null,
                onPaired = {
                    onConsumePendingPairing()
                    navController.navigate(Routes.THREADS) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.THREADS) {
            ThreadsScreen(
                uiState = uiState,
                sessionManager = sessionManager,
                onOpenThread = { threadId ->
                    navController.navigate(Routes.conversation(threadId))
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
            )
        }

        composable(
            route = Routes.CONVERSATION,
            arguments = listOf(navArgument("threadId") { type = NavType.StringType }),
        ) { entry ->
            val threadId = Uri.decode(entry.arguments?.getString("threadId").orEmpty())
            ConversationScreen(
                threadId = threadId,
                uiState = uiState,
                sessionManager = sessionManager,
                onBack = { navController.popBackStack() },
                onOpenThread = { nextId ->
                    navController.navigate(Routes.conversation(nextId))
                },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                uiState = uiState,
                sessionManager = sessionManager,
                onSwitchHost = {
                    navController.navigate(Routes.PAIRING)
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
