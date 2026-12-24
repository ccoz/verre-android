package dev.verre.mobile.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ui.components.VerreBrandMark
import dev.verre.mobile.ui.components.VerreGhostIconButton
import dev.verre.mobile.ui.components.VerreTopBar
import dev.verre.mobile.ui.screens.ConversationScreen
import dev.verre.mobile.ui.screens.InspectorModalSheet
import dev.verre.mobile.ui.screens.InspectorPanelContent
import dev.verre.mobile.ui.screens.InspectorTab
import dev.verre.mobile.ui.screens.PairingScreen
import dev.verre.mobile.ui.screens.SettingsScreen
import dev.verre.mobile.ui.screens.ThreadsScreen
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType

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
    val uiState by sessionManager.state.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val isExpandedTablet = maxWidth >= 1024.dp

        if (isTablet) {
            TabletAdaptiveWorkspace(
                sessionManager = sessionManager,
                uiState = uiState,
                isExpandedTablet = isExpandedTablet,
                pendingThreadId = pendingThreadId,
                onConsumePendingThread = onConsumePendingThread,
                pendingPairingLink = pendingPairingLink,
                onConsumePendingPairing = onConsumePendingPairing,
            )
        } else {
            PhoneNavWorkspace(
                sessionManager = sessionManager,
                uiState = uiState,
                pendingThreadId = pendingThreadId,
                onConsumePendingThread = onConsumePendingThread,
                pendingPairingLink = pendingPairingLink,
                onConsumePendingPairing = onConsumePendingPairing,
            )
        }
    }
}

@Composable
private fun PhoneNavWorkspace(
    sessionManager: VerreSessionManager,
    uiState: dev.verre.mobile.data.SessionUiState,
    pendingThreadId: String?,
    onConsumePendingThread: () -> Unit,
    pendingPairingLink: String?,
    onConsumePendingPairing: () -> Unit,
) {
    val navController = rememberNavController()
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

/**
 * Adaptive 2-pane / 3-pane Verre Desktop-parity layout for Android Tablets & Foldables:
 * - Left collapsible Sidebar (`300dp`, matching verre-remote `sidebar_bg`)
 * - Center Conversation pane (max content width `780dp`, matching verre-remote `max_w(760)`)
 * - Right docked Inspector panel (`360dp` on wide tablets `>= 1024dp`, sheet on `600..1023dp`)
 */
@Composable
private fun TabletAdaptiveWorkspace(
    sessionManager: VerreSessionManager,
    uiState: dev.verre.mobile.data.SessionUiState,
    isExpandedTablet: Boolean,
    pendingThreadId: String?,
    onConsumePendingThread: () -> Unit,
    pendingPairingLink: String?,
    onConsumePendingPairing: () -> Unit,
) {
    val c = VerrePalette.colors
    val l10n = VerreL10n.strings
    var activeThreadId by rememberSaveable { mutableStateOf<String?>(null) }
    var sidebarOpen by rememberSaveable { mutableStateOf(true) }
    var showSettingsModal by rememberSaveable { mutableStateOf(false) }
    var showPairingModal by rememberSaveable { mutableStateOf(false) }
    var activeInspectorTab by rememberSaveable { mutableStateOf<InspectorTab?>(null) }

    val needsPairing = uiState.activeHost == null || uiState.connectionState is FfiConnectionState.Unauthorized

    LaunchedEffect(pendingThreadId, uiState.activeHost) {
        if (!pendingThreadId.isNullOrBlank() && uiState.activeHost != null) {
            activeThreadId = pendingThreadId
            onConsumePendingThread()
        }
    }

    LaunchedEffect(pendingPairingLink) {
        if (!pendingPairingLink.isNullOrBlank()) {
            showPairingModal = true
        }
    }

    if (needsPairing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.desk),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(),
            ) {
                PairingScreen(
                    sessionManager = sessionManager,
                    savedHosts = uiState.savedHosts,
                    bannerError = uiState.bannerError,
                    prefilledLink = pendingPairingLink,
                    canNavigateBack = false,
                    onPaired = {
                        onConsumePendingPairing()
                        showPairingModal = false
                    },
                    onBack = {},
                )
            }
        }
        return
    }

    val activeThread = remember(uiState.threads, activeThreadId) {
        activeThreadId?.let { id -> uiState.threads.firstOrNull { it.id == id } }
    }
    val activeAgent = remember(uiState.agents, activeThread?.agentId) {
        activeThread?.agentId?.let { aid -> uiState.agents.firstOrNull { it.id == aid } }
    }
    val canSideQuestion = activeThread?.resumable == true && activeAgent?.sideQuestion == true

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
    ) {
        if (sidebarOpen) {
            Box(
                modifier = Modifier
                    .width(if (isExpandedTablet) 304.dp else 276.dp)
                    .fillMaxHeight()
                    .background(c.desk),
            ) {
                ThreadsScreen(
                    uiState = uiState,
                    sessionManager = sessionManager,
                    selectedThreadId = activeThreadId,
                    isSidebarPane = true,
                    onOpenThread = { tid -> activeThreadId = tid },
                    onOpenSettings = { showSettingsModal = true },
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(c.line),
            )
        }

        // Center Main Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            val tid = activeThreadId
            if (tid != null) {
                ConversationScreen(
                    threadId = tid,
                    uiState = uiState,
                    sessionManager = sessionManager,
                    isTabletPane = true,
                    sidebarOpen = sidebarOpen,
                    onToggleSidebar = { sidebarOpen = !sidebarOpen },
                    activeInspectorTab = activeInspectorTab,
                    onToggleInspectorTab = { tab ->
                        activeInspectorTab = if (activeInspectorTab == tab) null else tab
                    },
                    onBack = { activeThreadId = null },
                    onOpenThread = { nextId -> activeThreadId = nextId },
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.canvas),
                ) {
                    VerreTopBar(
                        backgroundColor = c.canvas,
                        showDivider = true,
                        leading = {
                            if (!sidebarOpen) {
                                VerreGhostIconButton(
                                    icon = Icons.Default.Menu,
                                    contentDescription = "Open sidebar",
                                    tint = c.ink,
                                    onClick = { sidebarOpen = true },
                                )
                            }
                        },
                        title = {
                            Text(
                                text = uiState.activeHost?.displayName ?: "Verre",
                                style = VerreType.navTitle,
                                color = c.ink,
                            )
                        },
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            VerreBrandMark(size = 36.dp, tint = c.ink3)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = l10n.selectConversationTitle,
                                style = VerreType.pageTitle,
                                color = c.ink,
                            )
                            Text(
                                text = l10n.selectConversationDesc,
                                style = VerreType.body,
                                color = c.ink2,
                            )
                        }
                    }
                }
            }
        }

        // Right Docked Inspector on wide tablets (>= 1024dp)
        if (isExpandedTablet && activeInspectorTab != null && activeThreadId != null) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(c.line),
            )
            InspectorPanelContent(
                activeTab = activeInspectorTab!!,
                onSelectTab = { activeInspectorTab = it },
                cwd = activeThread?.cwd,
                threadId = activeThreadId,
                canSideQuestion = canSideQuestion,
                sessionManager = sessionManager,
                onClose = { activeInspectorTab = null },
                modifier = Modifier
                    .width(360.dp)
                    .fillMaxHeight(),
            )
        }
    }

    // Medium tablet (600..1023dp): show Inspector as modal sheet so center stays spacious
    if (!isExpandedTablet && activeInspectorTab != null && activeThreadId != null) {
        InspectorModalSheet(
            initialTab = activeInspectorTab!!,
            cwd = activeThread?.cwd,
            threadId = activeThreadId,
            canSideQuestion = canSideQuestion,
            sessionManager = sessionManager,
            onDismiss = { activeInspectorTab = null },
        )
    }

    if (showSettingsModal) {
        Dialog(
            onDismissRequest = { showSettingsModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = c.desk,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.86f)
                    .padding(16.dp),
            ) {
                SettingsScreen(
                    uiState = uiState,
                    sessionManager = sessionManager,
                    onSwitchHost = {
                        showSettingsModal = false
                        showPairingModal = true
                    },
                    onBack = { showSettingsModal = false },
                )
            }
        }
    }

    if (showPairingModal) {
        Dialog(
            onDismissRequest = { showPairingModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = c.desk,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.86f)
                    .padding(16.dp),
            ) {
                PairingScreen(
                    sessionManager = sessionManager,
                    savedHosts = uiState.savedHosts,
                    bannerError = uiState.bannerError,
                    prefilledLink = pendingPairingLink,
                    canNavigateBack = true,
                    onPaired = {
                        onConsumePendingPairing()
                        showPairingModal = false
                    },
                    onBack = { showPairingModal = false },
                )
            }
        }
    }
}
