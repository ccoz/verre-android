package dev.verre.mobile.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.verre.mobile.data.AudioRecorder
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ffi.FfiImageAttachment
import dev.verre.mobile.ffi.FfiMentionTarget
import dev.verre.mobile.ffi.FfiMessageEditAction
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiRawEntry
import dev.verre.mobile.ffi.FfiRestoredDraft
import dev.verre.mobile.ffi.FfiSearchHit
import dev.verre.mobile.ffi.FfiSlashCommand
import dev.verre.mobile.ffi.FfiThreadFindMatch
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ffi.extractSideQuestion
import dev.verre.mobile.ui.components.InspectorTab
import dev.verre.mobile.ui.components.NewThreadView
import dev.verre.mobile.ui.components.TimelineView
import dev.verre.mobile.ui.components.VerreAlert
import dev.verre.mobile.ui.components.VerreAlertTone
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonVariant
import dev.verre.mobile.ui.components.VerreComposer
import dev.verre.mobile.ui.components.VerreEmptyState
import dev.verre.mobile.ui.components.VerreInspectorDrawer
import dev.verre.mobile.ui.components.VerreSidebar
import dev.verre.mobile.ui.components.VerreSpinner
import dev.verre.mobile.ui.components.WorkspaceHeader
import dev.verre.mobile.ui.components.extractTrailingAt
import dev.verre.mobile.ui.components.normalizePath
import dev.verre.mobile.ui.components.replaceTrailingAt
import dev.verre.mobile.ui.dialogs.DeleteThreadDialog
import dev.verre.mobile.ui.dialogs.EditMessageDialog
import dev.verre.mobile.ui.dialogs.FolderBrowserDialog
import dev.verre.mobile.ui.dialogs.HostsDialog
import dev.verre.mobile.ui.dialogs.PendingEditMessage
import dev.verre.mobile.ui.dialogs.RemoveProjectDialog
import dev.verre.mobile.ui.dialogs.RewindFilesDialog
import dev.verre.mobile.ui.dialogs.SettingsDialog
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class FolderBrowserTarget { Sidebar, NewThread, Settings }

/**
 * Exact 1:1 responsive shell of `verre-remote/apps/desktop/src/app.rs`:
 * - Wide tablet (>= 960dp): [Collapsible Sidebar 268dp] | [Header + Main] | [Docked Inspector 360dp]
 * - Medium tablet (600..959dp): [Collapsible Sidebar 256dp] | [Header + Main] + [Overlay Inspector 380dp]
 * - Phone (< 600dp): [ModalNavigationDrawer Sidebar 304dp] + [Header + Main] + [Full-width Overlay Inspector]
 */
@Composable
fun VerreWorkspaceApp(
    sessionManager: VerreSessionManager,
    pendingThreadId: String?,
    onConsumePendingThread: () -> Unit,
    pendingPairingLink: String?,
    onConsumePendingPairing: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val uiState by sessionManager.state.collectAsStateWithLifecycle()
    val connected = uiState.connectionState is FfiConnectionState.Connected
    val canManageHost = uiState.appInfo?.manageHost == true
    val quickChatDirs = uiState.appInfo?.quickChatDirs.orEmpty()
    val homeDir = uiState.appInfo?.homeDir

    fun showToast(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
        }
    }

    // Core workspace state (mirrors VerreRemoteApp fields 1:1)
    var tabletSidebarOpen by remember { mutableStateOf(true) }
    var collapsedProjects by remember { mutableStateOf(setOf<String>()) }
    var activeThreadId by remember { mutableStateOf<String?>(null) }
    var creatingNewThread by remember { mutableStateOf(false) }

    // Sidebar search & archive filter
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<FfiSearchHit>?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    // New thread form state
    var newAgentId by remember { mutableStateOf("") }
    var newCwd by remember { mutableStateOf("") }
    var newOptions by remember { mutableStateOf<List<FfiConfigOption>>(emptyList()) }
    var newCommands by remember { mutableStateOf<List<FfiSlashCommand>>(emptyList()) }
    var newSelectedOptions by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var newNeedsSession by remember { mutableStateOf(false) }

    // Composer state
    var draft by remember { mutableStateOf("") }
    var fileMentions by remember { mutableStateOf<List<String>>(emptyList()) }
    var images by remember { mutableStateOf<List<FfiImageAttachment>>(emptyList()) }
    var activeAtQuery by remember { mutableStateOf<String?>(null) }
    var fileSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var agentMentions by remember { mutableStateOf<List<FfiMentionTarget>>(emptyList()) }
    var sending by remember { mutableStateOf(false) }

    // Voice recorder
    val audioRecorder = remember(scope) { AudioRecorder(scope) }
    var voiceRecording by remember { mutableStateOf(false) }
    var voiceTranscribing by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { audioRecorder.stop() }
    }

    // Header inline rename
    var renamingThreadId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    // Timeline pagination & in-thread find
    var loadingOlder by remember { mutableStateOf(false) }
    var loadOlderError by remember { mutableStateOf<String?>(null) }
    var findOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findMatches by remember { mutableStateOf<List<FfiThreadFindMatch>>(emptyList()) }
    var findActiveIndex by remember { mutableIntStateOf(0) }
    var findLoading by remember { mutableStateOf(false) }
    var findError by remember { mutableStateOf<String?>(null) }

    // Inspector drawer state
    var drawerOpen by remember { mutableStateOf(false) }
    var drawerTab by remember { mutableStateOf(InspectorTab.Git) }
    var gitCwd by remember { mutableStateOf<String?>(null) }
    var gitStatus by remember { mutableStateOf<Result<FfiGitStatus>?>(null) }
    var gitStatusError by remember { mutableStateOf<String?>(null) }
    var selectedDiffPath by remember { mutableStateOf<String?>(null) }
    var gitDiff by remember { mutableStateOf<Result<FfiGitDiff>?>(null) }
    var fileQuery by remember { mutableStateOf("") }
    var filePreview by remember { mutableStateOf<Result<FfiFilePreview>?>(null) }
    var rawEntries by remember { mutableStateOf<Result<List<FfiRawEntry>>?>(null) }

    // Dialog states
    var hostsDialogOpen by remember { mutableStateOf(false) }
    var hostsInitialLink by remember { mutableStateOf<String?>(null) }
    var settingsDialogOpen by remember { mutableStateOf(false) }
    var folderBrowserTarget by remember { mutableStateOf<FolderBrowserTarget?>(null) }
    var pendingEdit by remember { mutableStateOf<PendingEditMessage?>(null) }
    var pendingRewind by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingDelete by remember { mutableStateOf<FfiThreadSummary?>(null) }
    var pendingRemoveProject by remember { mutableStateOf<FfiProject?>(null) }

    // Active timeline & side questions flows
    val timelineFlow = remember(activeThreadId) {
        activeThreadId?.let { sessionManager.timelineFlow(it) } ?: flowOf(null)
    }
    val activeTimeline by timelineFlow.collectAsStateWithLifecycle(initialValue = null)

    val sideFlow = remember(activeThreadId) {
        activeThreadId?.let { sessionManager.sideQuestionsFlow(it) } ?: flowOf(emptyList())
    }
    val sideQuestions by sideFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val activeSummary = remember(activeThreadId, activeTimeline, uiState.threads) {
        val tid = activeThreadId ?: return@remember null
        activeTimeline?.thread ?: uiState.threads.firstOrNull { it.id == tid }
    }
    val activeAgent = remember(activeSummary, uiState.agents) {
        activeSummary?.let { th -> uiState.agents.firstOrNull { it.id == th.agentId } }
    }
    val currentCwd: String? = if (creatingNewThread) {
        newCwd.trim().takeIf { it.isNotEmpty() }
    } else {
        activeSummary?.cwd?.trim()?.takeIf { it.isNotEmpty() }
    }

    // Ensure default agent is selected for New Thread
    LaunchedEffect(uiState.agents) {
        if (newAgentId.isBlank() || uiState.agents.none { it.id == newAgentId && it.installed }) {
            val best = uiState.agents.firstOrNull { it.installed && it.error == null }
                ?: uiState.agents.firstOrNull { it.installed }
                ?: uiState.agents.firstOrNull()
            if (best != null) newAgentId = best.id
        }
    }

    fun loadNewThreadOptions(agentId: String, cwd: String, selected: Map<String, String>, prepare: Boolean) {
        if (agentId.isBlank()) return
        scope.launch {
            sessionManager.agentOptions(
                agentId = agentId,
                cwd = cwd.trim().ifEmpty { null },
                selected = selected,
                prepare = prepare,
            ).onSuccess { res ->
                newOptions = res.options
                newCommands = res.commands
                newNeedsSession = res.needsSession
            }
        }
    }

    fun startNewThreadFlow(projectPath: String?) {
        creatingNewThread = true
        activeThreadId = null
        renamingThreadId = null
        findOpen = false
        drawerOpen = false
        newCwd = projectPath.orEmpty()
        draft = ""
        fileMentions = emptyList()
        images = emptyList()
        activeAtQuery = null
        fileSuggestions = emptyList()
        val chosenAgent = newAgentId.ifBlank {
            uiState.agents.firstOrNull { it.installed && it.error == null }?.id
                ?: uiState.agents.firstOrNull()?.id.orEmpty()
        }
        newAgentId = chosenAgent
        loadNewThreadOptions(chosenAgent, newCwd, newSelectedOptions, prepare = false)
    }

    fun applyGitStatus(cwd: String, result: Result<FfiGitStatus>) {
        val sameCwd = gitCwd == cwd
        gitCwd = cwd
        result.fold(
            onSuccess = {
                gitStatusError = null
                gitStatus = result
            },
            onFailure = { err ->
                gitStatusError = err.message ?: "Git error"
                if (!sameCwd || gitStatus == null || gitStatus?.isFailure == true) {
                    gitStatus = result
                }
            },
        )
    }

    fun refreshGitFor(cwd: String) {
        if (gitCwd != cwd) {
            gitStatus = null
            gitStatusError = null
        }
        scope.launch { applyGitStatus(cwd, sessionManager.gitStatus(cwd)) }
    }

    fun restoreQueuedDraft(restored: FfiRestoredDraft) {
        if (restored.text.isEmpty() && restored.files.isEmpty()) return
        if (draft.isBlank() && fileMentions.isEmpty() && images.isEmpty()) {
            draft = restored.text
            fileMentions = restored.files
        } else {
            if (restored.text.isNotEmpty()) {
                draft = if (draft.isEmpty()) restored.text else "$draft\n${restored.text}"
            }
            if (restored.files.isNotEmpty()) {
                val merged = fileMentions.toMutableList()
                for (f in restored.files) {
                    if (f !in merged) merged.add(f)
                }
                fileMentions = merged
            }
        }
        activeThreadId?.let { tid -> sessionManager.saveDraft(tid, draft, fileMentions) }
    }

    fun selectThread(tid: String) {
        if (activeThreadId == tid && !creatingNewThread) return
        // Save outgoing draft
        activeThreadId?.let { prevId ->
            sessionManager.saveDraft(prevId, draft, fileMentions)
        }
        sessionManager.markThreadRead(tid)
        creatingNewThread = false
        activeThreadId = tid
        renamingThreadId = null
        findOpen = false
        findQuery = ""
        findMatches = emptyList()
        loadingOlder = false
        loadOlderError = null
        selectedDiffPath = null
        gitDiff = null
        gitCwd = null
        gitStatus = null
        gitStatusError = null
        rawEntries = null

        val saved = sessionManager.getDraft(tid)
        draft = saved.text
        fileMentions = saved.files
        images = emptyList()
        activeAtQuery = null
        fileSuggestions = emptyList()

        scope.launch {
            sessionManager.openThread(tid).onSuccess { tl ->
                val cwd = tl.thread.cwd
                val ag = uiState.agents.firstOrNull { it.id == tl.thread.agentId }
                if (!cwd.isNullOrBlank() && ag?.mentionTargets == true) {
                    sessionManager.agentMentions(tl.thread.agentId, cwd)
                        .onSuccess { agentMentions = it }
                }
            }.onFailure { err ->
                showToast(err.message ?: "Failed to open conversation")
            }
        }
    }

    fun openInspectorTab(tab: InspectorTab, toggleIfSame: Boolean) {
        if (toggleIfSame && drawerOpen && drawerTab == tab) {
            drawerOpen = false
            return
        }
        drawerOpen = true
        drawerTab = tab
        when (tab) {
            InspectorTab.Git -> currentCwd?.let { cwd -> refreshGitFor(cwd) }
            InspectorTab.Raw -> activeThreadId?.let { tid ->
                rawEntries = null
                scope.launch { rawEntries = sessionManager.rawLog(tid) }
            }
            InspectorTab.File, InspectorTab.Side -> Unit
        }
    }

    // Handle deep links (notification thread jump / pairing URL)
    LaunchedEffect(pendingThreadId) {
        if (!pendingThreadId.isNullOrBlank()) {
            selectThread(pendingThreadId)
            onConsumePendingThread()
        }
    }
    LaunchedEffect(pendingPairingLink) {
        if (!pendingPairingLink.isNullOrBlank()) {
            hostsInitialLink = pendingPairingLink
            hostsDialogOpen = true
            onConsumePendingPairing()
        }
    }

    // Reset session UI when switching/removing active host
    LaunchedEffect(uiState.activeHost?.origin) {
        activeThreadId = null
        creatingNewThread = false
        drawerOpen = false
        searchOpen = false
        searchQuery = ""
        searchHits = null
        findOpen = false
        renamingThreadId = null
        gitCwd = null
        gitStatus = null
        gitStatusError = null
    }

    // Image picker launcher
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val added = mutableListOf<FfiImageAttachment>()
            for (uri in uris) {
                runCatching {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching
                    if (bytes.size <= 8 * 1024 * 1024) {
                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        added.add(FfiImageAttachment(mimeType = mime, base64Data = b64))
                    }
                }
            }
            if (added.isNotEmpty()) {
                withContext(Dispatchers.Main) { images = images + added }
            }
        }
    }

    // Mic permission launcher for voice input
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            if (audioRecorder.start()) {
                voiceRecording = true
            }
        }
    }

    fun toggleVoiceInput() {
        if (voiceRecording) {
            voiceRecording = false
            val pcm = audioRecorder.stop()
            if (pcm.isEmpty()) return
            voiceTranscribing = true
            scope.launch {
                val res = sessionManager.voiceTranscribe(pcm)
                voiceTranscribing = false
                res.onSuccess { text ->
                    if (text.isNotBlank()) {
                        draft = if (draft.isBlank()) text else "$draft $text"
                    }
                }
            }
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                if (audioRecorder.start()) voiceRecording = true
            } else {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun handleDraftChange(next: String) {
        draft = next
        activeThreadId?.let { tid -> sessionManager.saveDraft(tid, next, fileMentions) }
        val cwd = currentCwd
        if (cwd != null) {
            val q = extractTrailingAt(next)
            if (q != activeAtQuery) {
                activeAtQuery = q
                if (q != null) {
                    scope.launch {
                        sessionManager.findFiles(cwd, q)
                            .onSuccess { fileSuggestions = it }
                    }
                } else {
                    fileSuggestions = emptyList()
                }
            }
        }
    }

    fun shareText(title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
    ) {
        val isWideTablet = maxWidth >= 960.dp
        val isTablet = maxWidth >= 600.dp
        val horizontalPad = if (isTablet) 24.dp else 14.dp
        val inPhoneWorkspace = !isTablet && (creatingNewThread || activeThreadId != null)

        fun returnToSidebarHome() {
            activeThreadId?.let { prevId ->
                sessionManager.saveDraft(prevId, draft, fileMentions)
            }
            drawerOpen = false
            findOpen = false
            renamingThreadId = null
            creatingNewThread = false
            activeThreadId = null
        }

        // On tablets, skip the empty "Select a conversation" placeholder once connected and land directly on NewThreadView.
        LaunchedEffect(isTablet, uiState.activeHost?.origin, connected, activeThreadId, creatingNewThread) {
            if (isTablet && uiState.activeHost != null && activeThreadId == null && !creatingNewThread) {
                startNewThreadFlow(null)
            }
        }

        // Back key hierarchy: close inspector -> close find bar -> return to sidebar home on phone
        BackHandler(enabled = drawerOpen || findOpen || inPhoneWorkspace) {
            when {
                drawerOpen -> drawerOpen = false
                findOpen -> findOpen = false
                inPhoneWorkspace -> returnToSidebarHome()
            }
        }

        val sidebarContent: @Composable () -> Unit = {
            VerreSidebar(
                hosts = uiState.savedHosts,
                activeHost = uiState.activeHost,
                connection = uiState.connectionState,
                canManageHost = canManageHost,
                agents = uiState.agents,
                projects = uiState.projects,
                quickChatDirs = quickChatDirs,
                collapsedProjects = collapsedProjects,
                threads = uiState.threads,
                unreadThreads = uiState.unreadThreads,
                attachingThreads = uiState.attachingThreads,
                activeThreadId = activeThreadId,
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchHits = searchHits,
                showArchived = showArchived,
                showCollapseButton = isTablet,
                onCollapseSidebar = {
                    if (isTablet) tabletSidebarOpen = false
                },
                onSearchOpenChange = { searchOpen = it },
                onSearchQueryChange = { searchQuery = it },
                onSearchSubmit = { q ->
                    scope.launch {
                        sessionManager.searchThreads(q).onSuccess { searchHits = it }
                    }
                },
                onSearchClear = {
                    searchQuery = ""
                    searchHits = null
                },
                onToggleShowArchived = { showArchived = !showArchived },
                onToggleProjectCollapsed = { key ->
                    collapsedProjects = if (key in collapsedProjects) collapsedProjects - key else collapsedProjects + key
                },
                onNewThread = { projPath ->
                    startNewThreadFlow(projPath)
                },
                onSelectThread = { tid ->
                    selectThread(tid)
                },
                onTogglePinThread = { tid, pinned ->
                    scope.launch { sessionManager.updateThread(tid, pinned = pinned) }
                },
                onToggleArchiveThread = { tid, archived ->
                    scope.launch { sessionManager.updateThread(tid, archived = archived) }
                },
                onToggleUnreadThread = { tid, unread ->
                    sessionManager.setThreadUnread(tid, unread)
                },
                onAttachThread = { tid ->
                    scope.launch {
                        sessionManager.attachThread(tid)
                            .onSuccess { showToast(s.threadSessionResumed) }
                            .onFailure { err -> showToast("Could not resume session: ${err.message}") }
                    }
                },
                onCopyThreadMarkdown = { th ->
                    val agentName = uiState.agents.firstOrNull { it.id == th.agentId }?.name ?: th.agentId
                    scope.launch {
                        sessionManager.exportThreadMarkdownFull(th.id, agentName)
                            .onSuccess { md ->
                                clipboard.setText(AnnotatedString(md))
                                showToast(s.threadCopiedMarkdown)
                            }
                    }
                },
                onCopySessionId = { nativeId ->
                    clipboard.setText(AnnotatedString(nativeId))
                    showToast(s.threadCopiedId)
                },
                onDeleteThread = { th -> pendingDelete = th },
                onTogglePinProject = { path, pinned ->
                    scope.launch { sessionManager.updateProject(path, pinned = pinned) }
                },
                onArchiveProjectThreads = { path ->
                    scope.launch { sessionManager.archiveProjectThreads(path) }
                },
                onRemoveProject = { proj -> pendingRemoveProject = proj },
                onAddProject = { folderBrowserTarget = FolderBrowserTarget.Sidebar },
                onOpenSettings = {
                    settingsDialogOpen = true
                },
                onOpenHosts = {
                    hostsInitialLink = null
                    hostsDialogOpen = true
                },
                onSwitchHost = { host ->
                    sessionManager.connectToHost(host)
                },
                onReconnect = {
                    uiState.activeHost?.let { sessionManager.connectToHost(it) }
                },
                onRefresh = {
                    scope.launch { sessionManager.refreshAll() }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        val inspectorContent: @Composable () -> Unit = {
            val canSide = activeSummary?.resumable == true && activeAgent?.sideQuestion == true
            val sideHistory = activeAgent?.sideQuestionHistory == true
            VerreInspectorDrawer(
                activeTab = drawerTab,
                cwd = currentCwd,
                threadId = activeThreadId,
                canSideQuestion = canSide,
                sideQuestionHistory = sideHistory,
                gitStatus = gitStatus,
                gitStatusError = gitStatusError,
                selectedDiffPath = selectedDiffPath,
                gitDiff = gitDiff,
                fileQuery = fileQuery,
                filePreview = filePreview,
                rawEntries = rawEntries,
                persistedSideAnswers = activeTimeline?.sideAnswers.orEmpty(),
                sideQuestions = sideQuestions,
                onSwitchTab = { tab -> openInspectorTab(tab, toggleIfSame = false) },
                onClose = { drawerOpen = false },
                onRefreshGit = {
                    currentCwd?.let { cwd -> refreshGitFor(cwd) }
                },
                onSelectDiffFile = { path ->
                    selectedDiffPath = path
                    gitDiff = null
                    currentCwd?.let { cwd ->
                        scope.launch { gitDiff = sessionManager.gitDiff(cwd, path) }
                    }
                },
                onCollapseDiffFile = {
                    selectedDiffPath = null
                    gitDiff = null
                },
                onMentionFile = { path ->
                    val prefix = if (draft.isNotEmpty() && !draft.endsWith(' ')) " " else ""
                    draft = "$draft$prefix@$path "
                    if (path !in fileMentions) fileMentions = fileMentions + path
                    if (!isWideTablet) drawerOpen = false
                },
                onFileQueryChange = { fileQuery = it },
                onReadFile = { path ->
                    drawerOpen = true
                    drawerTab = InspectorTab.File
                    fileQuery = path
                    filePreview = null
                    currentCwd?.let { cwd ->
                        scope.launch { filePreview = sessionManager.readWorkspaceFile(cwd, path) }
                    }
                },
                onDownloadPdf = { path ->
                    currentCwd?.let { cwd ->
                        scope.launch {
                            sessionManager.fetchWorkspacePdf(cwd, path).onSuccess { bytes ->
                                val fname = path.substringAfterLast('/').ifBlank { "document.pdf" }
                                val outFile = File(context.cacheDir, fname)
                                withContext(Dispatchers.IO) { outFile.writeBytes(bytes) }
                                showToast("Saved $fname (${bytes.size} B)")
                            }.onFailure { err ->
                                showToast(err.message ?: "PDF download failed")
                            }
                        }
                    }
                },
                onRefreshRaw = {
                    activeThreadId?.let { tid ->
                        rawEntries = null
                        scope.launch { rawEntries = sessionManager.rawLog(tid) }
                    }
                },
                onAskSideQuestion = { q ->
                    activeThreadId?.let { tid -> sessionManager.askSideQuestion(tid, q) }
                },
                onClearSideQuestions = {
                    activeThreadId?.let { tid -> sessionManager.clearSideQuestions(tid) }
                },
                onToast = ::showToast,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val otherWaitingCount = remember(uiState.threads, activeSummary?.id) {
            val currentId = activeSummary?.id
            uiState.threads.count { th ->
                !th.internal &&
                    th.parentThreadId == null &&
                    !th.archived &&
                    th.id != currentId &&
                    (th.status == FfiThreadStatus.AWAITING_INPUT || th.openQuestion)
            }
        }

        val mainWorkspaceContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background),
            ) {
                WorkspaceHeader(
                    sidebarOpen = isTablet && tabletSidebarOpen,
                    showBackToHome = !isTablet,
                    otherWaitingCount = otherWaitingCount,
                    connected = connected,
                    creatingNewThread = creatingNewThread,
                    activeThread = activeSummary,
                    threadAgent = activeAgent,
                    isUnread = activeSummary?.id?.let { it in uiState.unreadThreads } == true,
                    isAttaching = activeSummary?.id?.let { it in uiState.attachingThreads } == true,
                    hasTimelineItems = activeTimeline?.items?.isNotEmpty() == true,
                    quickChatDirs = quickChatDirs,
                    canManageHost = canManageHost,
                    drawerOpen = drawerOpen,
                    activeDrawerTab = drawerTab,
                    renaming = renamingThreadId != null && renamingThreadId == activeSummary?.id,
                    renameDraft = renameDraft,
                    onExpandSidebar = {
                        if (isTablet) tabletSidebarOpen = true
                        else returnToSidebarHome()
                    },
                    onNewChat = { startNewThreadFlow(null) },
                    onOpenHosts = {
                        hostsInitialLink = null
                        hostsDialogOpen = true
                    },
                    onRenameDraftChange = { renameDraft = it },
                    onRenameSave = {
                        val tid = activeSummary?.id ?: return@WorkspaceHeader
                        val title = renameDraft.trim()
                        renamingThreadId = null
                        scope.launch { sessionManager.updateThread(tid, title = title) }
                    },
                    onRenameCancel = { renamingThreadId = null },
                    onStartRename = {
                        activeSummary?.let {
                            renamingThreadId = it.id
                            renameDraft = it.title
                        }
                    },
                    onToggleUnread = {
                        activeSummary?.let { th ->
                            sessionManager.setThreadUnread(th.id, th.id !in uiState.unreadThreads)
                        }
                    },
                    onTogglePin = {
                        activeSummary?.let { th ->
                            scope.launch { sessionManager.updateThread(th.id, pinned = !th.pinned) }
                        }
                    },
                    onToggleArchive = {
                        activeSummary?.let { th ->
                            scope.launch { sessionManager.updateThread(th.id, archived = !th.archived) }
                        }
                    },
                    onOpenFind = { findOpen = true },
                    onCopyResume = { cmd ->
                        clipboard.setText(AnnotatedString(cmd))
                        showToast(s.threadCopiedResume)
                    },
                    onForkWhole = {
                        activeSummary?.let { th ->
                            scope.launch {
                                sessionManager.forkThread(th.id, null).onSuccess { forked ->
                                    showToast(s.threadForked)
                                    selectThread(forked.id)
                                }
                            }
                        }
                    },
                    onToggleDrawerTab = { tab -> openInspectorTab(tab, toggleIfSame = true) },
                    onOpenParent = { pid -> selectThread(pid) },
                    onCopyMarkdown = {
                        val th = activeSummary ?: return@WorkspaceHeader
                        val md = sessionManager.exportThreadMarkdown(th.id, activeAgent?.name ?: th.agentId)
                        if (md != null) {
                            clipboard.setText(AnnotatedString(md))
                            showToast(s.threadCopiedMarkdown)
                        }
                    },
                    onExportMarkdown = {
                        val th = activeSummary ?: return@WorkspaceHeader
                        val md = sessionManager.exportThreadMarkdown(th.id, activeAgent?.name ?: th.agentId)
                        if (md != null) {
                            shareText(th.title.ifBlank { s.sidebarUntitled }, md)
                        }
                    },
                    onCopySessionId = {
                        activeSummary?.let { th ->
                            clipboard.setText(AnnotatedString(th.nativeId))
                            showToast(s.threadCopiedId)
                        }
                    },
                    onReleaseSession = {
                        activeSummary?.let { th ->
                            scope.launch { sessionManager.detachThread(th.id, force = false) }
                        }
                    },
                    onAttachSession = {
                        activeSummary?.let { th ->
                            scope.launch {
                                sessionManager.attachThread(th.id)
                                    .onSuccess { showToast(s.threadSessionResumed) }
                                    .onFailure { err -> showToast("Could not resume session: ${err.message}") }
                            }
                        }
                    },
                    onClearError = { failId ->
                        activeSummary?.let { th ->
                            scope.launch { sessionManager.acknowledgeFailure(th.id, failId) }
                        }
                    },
                    onDeleteThread = {
                        activeSummary?.let { pendingDelete = it }
                    },
                )

                // Connection / Index / Error banners
                when (val conn = uiState.connectionState) {
                    is FfiConnectionState.Reconnecting -> Box(modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp)) {
                        VerreAlert(
                            text = s.bannerReconnecting(conn.attempt.toLong(), conn.reason),
                            tone = VerreAlertTone.Warning,
                        )
                    }
                    is FfiConnectionState.Unauthorized -> Box(modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp)) {
                        VerreAlert(
                            text = s.bannerAuthRequired(conn.message),
                            tone = VerreAlertTone.Danger,
                            trailing = {
                                VerreButton(
                                    text = s.bannerRepair,
                                    onClick = {
                                        hostsInitialLink = null
                                        hostsDialogOpen = true
                                    },
                                    variant = VerreButtonVariant.Primary,
                                    small = true,
                                )
                            },
                        )
                    }
                    else -> Unit
                }

                uiState.appInfo?.indexError?.takeIf { it.isNotBlank() }?.let { idxErr ->
                    Box(modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp)) {
                        VerreAlert(text = s.bannerIndexMemory(idxErr), tone = VerreAlertTone.Warning)
                    }
                }

                uiState.bannerError?.takeIf { it.isNotBlank() }?.let { err ->
                    Box(modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp)) {
                        VerreAlert(
                            text = err,
                            tone = VerreAlertTone.Danger,
                            trailing = {
                                VerreButton(
                                    text = s.composerDismiss,
                                    onClick = { sessionManager.clearBannerError() },
                                    variant = VerreButtonVariant.Ghost,
                                    small = true,
                                )
                            },
                        )
                    }
                }

                // Center body
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        uiState.activeHost == null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            VerreEmptyState(
                                icon = Icons.Outlined.Dns,
                                title = s.welcomeTitle,
                                description = s.welcomeDesc,
                                action = {
                                    VerreButton(
                                        text = s.welcomeCta,
                                        onClick = {
                                            hostsInitialLink = null
                                            hostsDialogOpen = true
                                        },
                                        icon = Icons.Outlined.Link,
                                        variant = VerreButtonVariant.Primary,
                                    )
                                },
                            )
                        }

                        creatingNewThread -> NewThreadView(
                            agents = uiState.agents,
                            selectedAgentId = newAgentId,
                            projects = uiState.projects,
                            quickChatDirs = quickChatDirs,
                            selectedCwd = newCwd,
                            homeDir = homeDir,
                            canManageHost = canManageHost,
                            connected = connected,
                            options = newOptions,
                            selectedOverrides = newSelectedOptions,
                            needsSessionForOptions = newNeedsSession,
                            commands = newCommands,
                            draft = draft,
                            fileMentions = fileMentions,
                            images = images,
                            activeAtQuery = activeAtQuery,
                            fileSuggestions = fileSuggestions,
                            agentMentions = agentMentions,
                            sending = sending,
                            inFlightMessageId = uiState.inFlightMessageId,
                            pendingRecovery = uiState.pendingSend,
                            voiceReady = uiState.voiceStatus?.ready == true,
                            voiceRecording = voiceRecording,
                            voiceTranscribing = voiceTranscribing,
                            horizontalPadding = horizontalPad,
                            onSelectAgent = { agId ->
                                if (newAgentId != agId) {
                                    newAgentId = agId
                                    newSelectedOptions = emptyMap()
                                    newOptions = emptyList()
                                    newCommands = emptyList()
                                    loadNewThreadOptions(agId, newCwd, emptyMap(), prepare = false)
                                }
                            },
                            onRefreshAgents = { scope.launch { sessionManager.refreshAgents() } },
                            onSelectProject = { path ->
                                newCwd = path.orEmpty()
                                loadNewThreadOptions(newAgentId, newCwd, newSelectedOptions, prepare = false)
                            },
                            onAddFolder = { folderBrowserTarget = FolderBrowserTarget.NewThread },
                            onDraftChange = ::handleDraftChange,
                            onRemoveFileMention = { idx -> fileMentions = fileMentions.filterIndexed { i, _ -> i != idx } },
                            onRemoveImage = { idx -> images = images.filterIndexed { i, _ -> i != idx } },
                            onPickImages = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onDismissAtQuery = { activeAtQuery = null },
                            onPickAgentMention = { t ->
                                draft = replaceTrailingAt(draft, t.insert)
                                activeAtQuery = null
                            },
                            onPickFileSuggestion = { path ->
                                draft = replaceTrailingAt(draft, "@$path")
                                if (path !in fileMentions) fileMentions = fileMentions + path
                                activeAtQuery = null
                            },
                            onSetOption = { optId, value ->
                                val next = newSelectedOptions + (optId to value)
                                newSelectedOptions = next
                                loadNewThreadOptions(newAgentId, newCwd, next, prepare = false)
                            },
                            onPrepareNewOptions = {
                                loadNewThreadOptions(newAgentId, newCwd, newSelectedOptions, prepare = true)
                            },
                            onSend = {
                                val textToSend = draft
                                val filesToSend = fileMentions
                                val imagesToSend = images
                                sending = true
                                scope.launch {
                                    val res = sessionManager.startThread(
                                        agentId = newAgentId,
                                        cwd = newCwd,
                                        text = textToSend,
                                        files = filesToSend,
                                        images = imagesToSend,
                                        options = newSelectedOptions,
                                    )
                                    sending = false
                                    res.onSuccess { summary ->
                                        draft = ""
                                        fileMentions = emptyList()
                                        images = emptyList()
                                        creatingNewThread = false
                                        selectThread(summary.id)
                                    }
                                }
                            },
                            onCancelSend = {
                                uiState.inFlightMessageId?.let { msgId ->
                                    scope.launch { sessionManager.cancelSend(msgId) }
                                }
                            },
                            onDismissRecovery = { sessionManager.dismissPendingSend() },
                            onToggleVoice = ::toggleVoiceInput,
                        )

                        activeThreadId != null -> {
                            val tid = activeThreadId!!
                            val tl = activeTimeline
                            if (tl == null) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        VerreSpinner(size = 22.dp)
                                        Text(s.loadingConversation, style = VerreType.sm, color = c.mutedForeground)
                                    }
                                }
                            } else {
                                val canRollback = tl.thread.resumable && activeAgent?.historyRollback == true
                                val canForkAtTurn = tl.thread.resumable && activeAgent?.forkAtTurn == true
                                val editActionMap = remember(tid, tl.seq, canRollback, canForkAtTurn) {
                                    sessionManager.resolveMessageEdits(tid, canRollback, canForkAtTurn)
                                        .associate { it.itemId to it.action }
                                }
                                val externalLimits = activeAgent?.rateLimitsExternal == true
                                val rateLimits = when {
                                    !externalLimits && tl.usage.rateLimits.isNotEmpty() -> tl.usage.rateLimits
                                    activeAgent != null -> activeAgent.rateLimits
                                    else -> emptyList()
                                }
                                val canSideCmd = tl.thread.resumable &&
                                    activeAgent?.sideQuestion == true &&
                                    tl.commands.none { it.name == "btw" }
                                val effectiveCommands = remember(tl.commands, canSideCmd, s.sideCommand) {
                                    if (canSideCmd) {
                                        tl.commands + FfiSlashCommand(
                                            name = "btw",
                                            description = s.sideCommand,
                                            inputHint = null,
                                            native = false,
                                            leavesThread = false,
                                        )
                                    } else {
                                        tl.commands
                                    }
                                }

                                Column(modifier = Modifier.fillMaxSize()) {
                                    TimelineView(
                                        timeline = tl,
                                        threads = uiState.threads,
                                        agents = uiState.agents,
                                        editActions = editActionMap,
                                        loadingOlder = loadingOlder,
                                        loadOlderError = loadOlderError,
                                        findOpen = findOpen,
                                        findQuery = findQuery,
                                        findMatches = findMatches,
                                        findActiveIndex = findActiveIndex,
                                        findLoading = findLoading,
                                        findError = findError,
                                        horizontalPadding = horizontalPad,
                                        onFindQueryChange = { q ->
                                            findQuery = q
                                            findActiveIndex = 0
                                            findError = null
                                            val trimmed = q.trim()
                                            if (trimmed.isEmpty()) {
                                                findMatches = emptyList()
                                                findLoading = false
                                            } else {
                                                findLoading = true
                                                scope.launch {
                                                    val res = sessionManager.findInThread(tid, trimmed)
                                                    if (findQuery.trim() == trimmed) {
                                                        findLoading = false
                                                        res.onSuccess { findMatches = it }
                                                            .onFailure {
                                                                findMatches = emptyList()
                                                                findError = it.message ?: "Find error"
                                                            }
                                                    }
                                                }
                                            }
                                        },
                                        onFindPrev = {
                                            if (findMatches.isNotEmpty()) {
                                                findActiveIndex = if (findActiveIndex == 0) findMatches.size - 1 else findActiveIndex - 1
                                            }
                                        },
                                        onFindNext = {
                                            if (findMatches.isNotEmpty()) {
                                                findActiveIndex = (findActiveIndex + 1) % findMatches.size
                                            }
                                        },
                                        onFindClose = { findOpen = false },
                                        onLoadOlder = {
                                            if (!loadingOlder) {
                                                loadingOlder = true
                                                loadOlderError = null
                                                scope.launch {
                                                    val res = sessionManager.loadOlderItems(tid)
                                                    loadingOlder = false
                                                    res.onFailure { loadOlderError = it.message ?: "Load failed" }
                                                }
                                            }
                                        },
                                        onLoadToolItem = { itemId ->
                                            sessionManager.fetchThreadItem(tid, itemId).map { }
                                        },
                                        onRespondPermission = { reqId, optId ->
                                            scope.launch { sessionManager.respondPermission(tid, reqId, optId) }
                                        },
                                        onRespondQuestions = { reqId, ans ->
                                            scope.launch { sessionManager.respondQuestions(tid, reqId, ans) }
                                        },
                                        onCancelRequest = { reqId ->
                                            scope.launch { sessionManager.cancelRequest(tid, reqId) }
                                        },
                                        onOpenChildThread = { childId -> selectThread(childId) },
                                        onPreviewFile = { path ->
                                            drawerOpen = true
                                            drawerTab = InspectorTab.File
                                            fileQuery = path
                                            filePreview = null
                                            tl.thread.cwd?.let { cwd ->
                                                scope.launch { filePreview = sessionManager.readWorkspaceFile(cwd, path) }
                                            }
                                        },
                                        onForkThread = { turnId ->
                                            scope.launch {
                                                sessionManager.forkThread(tid, turnId).onSuccess { forked ->
                                                    showToast(s.threadForked)
                                                    selectThread(forked.id)
                                                }
                                            }
                                        },
                                        onRequestEditMessage = { act, text, files, imgCount, lastUserId ->
                                            pendingEdit = PendingEditMessage(
                                                threadId = tid,
                                                action = act,
                                                text = text,
                                                files = files,
                                                imageCount = imgCount,
                                                lastUserMessageId = lastUserId,
                                            )
                                        },
                                        onRequestRewindFiles = { msgId ->
                                            pendingRewind = tid to msgId
                                        },
                                        onToast = ::showToast,
                                        modifier = Modifier.weight(1f),
                                    )

                                    VerreComposer(
                                        draft = draft,
                                        fileMentions = fileMentions,
                                        images = images,
                                        activeAtQuery = activeAtQuery,
                                        fileSuggestions = fileSuggestions,
                                        agentMentions = agentMentions,
                                        sending = sending,
                                        inFlightMessageId = uiState.inFlightMessageId,
                                        pendingRecovery = uiState.pendingSend,
                                        agent = activeAgent,
                                        status = activeSummary?.status ?: tl.thread.status,
                                        resumable = tl.thread.resumable,
                                        connected = connected,
                                        options = tl.options,
                                        selectedOverrides = null,
                                        needsSessionForOptions = false,
                                        commands = effectiveCommands,
                                        queue = tl.queue,
                                        usage = tl.usage,
                                        timelineItems = tl.items,
                                        threadModel = activeSummary?.model ?: tl.thread.model,
                                        rateLimits = rateLimits,
                                        hasCwd = tl.thread.cwd != null,
                                        voiceReady = uiState.voiceStatus?.ready == true,
                                        voiceRecording = voiceRecording,
                                        voiceTranscribing = voiceTranscribing,
                                        horizontalPadding = horizontalPad,
                                        onDraftChange = ::handleDraftChange,
                                        onRemoveFileMention = { idx ->
                                            fileMentions = fileMentions.filterIndexed { i, _ -> i != idx }
                                            sessionManager.saveDraft(tid, draft, fileMentions)
                                        },
                                        onRemoveImage = { idx ->
                                            images = images.filterIndexed { i, _ -> i != idx }
                                        },
                                        onPickImages = {
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        onDismissAtQuery = { activeAtQuery = null },
                                        onPickAgentMention = { t ->
                                            draft = replaceTrailingAt(draft, t.insert)
                                            activeAtQuery = null
                                        },
                                        onPickFileSuggestion = { path ->
                                            draft = replaceTrailingAt(draft, "@$path")
                                            if (path !in fileMentions) fileMentions = fileMentions + path
                                            activeAtQuery = null
                                        },
                                        onSetOption = { optId, value ->
                                            scope.launch { sessionManager.setThreadOption(tid, optId, value) }
                                        },
                                        onPrepareNewOptions = {},
                                        onSend = {
                                            // Intercept `/btw` side question just like verre-remote desktop
                                            val sideQ = if (canSideCmd) extractSideQuestion(draft) else null
                                            if (sideQ != null) {
                                                if (images.isNotEmpty()) {
                                                    showToast(s.sideTextOnly)
                                                    return@VerreComposer
                                                }
                                                draft = ""
                                                fileMentions = emptyList()
                                                sessionManager.clearDraft(tid)
                                                openInspectorTab(InspectorTab.Side, toggleIfSame = false)
                                                if (sideQ.isNotEmpty()) {
                                                    sessionManager.askSideQuestion(tid, sideQ)
                                                }
                                                return@VerreComposer
                                            }
                                            val textToSend = draft
                                            val filesToSend = fileMentions
                                            val imagesToSend = images
                                            sending = true
                                            scope.launch {
                                                val res = sessionManager.sendMessage(tid, textToSend, filesToSend, imagesToSend)
                                                sending = false
                                                res.onSuccess {
                                                    draft = ""
                                                    fileMentions = emptyList()
                                                    images = emptyList()
                                                    sessionManager.clearDraft(tid)
                                                }
                                            }
                                        },
                                        onCancelSend = {
                                            uiState.inFlightMessageId?.let { msgId ->
                                                scope.launch { sessionManager.cancelSend(msgId) }
                                            }
                                        },
                                        onInterrupt = {
                                            val queuedIds = tl.queue.map { it.id }
                                            scope.launch {
                                                sessionManager.interruptThread(tid, queuedIds)
                                                    .onSuccess { restored -> restoreQueuedDraft(restored) }
                                            }
                                        },
                                        onCancelQueued = { qid ->
                                            scope.launch {
                                                sessionManager.cancelQueued(tid, qid)
                                                    .onSuccess { restored -> restoreQueuedDraft(restored) }
                                            }
                                        },
                                        onDismissRecovery = { sessionManager.dismissPendingSend() },
                                        onToggleVoice = ::toggleVoiceInput,
                                    )
                                }
                            }
                        }

                        else -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            VerreEmptyState(
                                icon = Icons.Outlined.Forum,
                                title = s.emptySelectTitle,
                                description = s.emptySelectDesc,
                                action = {
                                    VerreButton(
                                        text = s.sidebarNewChat,
                                        onClick = { startNewThreadFlow(null) },
                                        icon = Icons.Rounded.Add,
                                        variant = VerreButtonVariant.Primary,
                                        enabled = connected,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        // Responsive shell layout
        if (isTablet) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (tabletSidebarOpen) {
                    Box(modifier = Modifier.width(if (isWideTablet) 268.dp else 252.dp).fillMaxHeight()) {
                        sidebarContent()
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.border))
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainWorkspaceContent()

                    // Medium tablet overlay inspector (doesn't crush timeline column)
                    if (drawerOpen && !isWideTablet) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.28f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { drawerOpen = false },
                                ),
                        )
                        Row(modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()) {
                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.border))
                            Box(modifier = Modifier.width(380.dp).fillMaxHeight()) {
                                inspectorContent()
                            }
                        }
                    }
                }
                // Wide tablet docked inspector (exact 3-pane desktop layout)
                if (drawerOpen && isWideTablet) {
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.border))
                    Box(modifier = Modifier.width(360.dp).fillMaxHeight()) {
                        inspectorContent()
                    }
                }
            }
        } else {
            // Phone layout: Sidebar is the home screen; selecting a thread or New Chat opens the workspace.
            Box(modifier = Modifier.fillMaxSize()) {
                if (inPhoneWorkspace) {
                    mainWorkspaceContent()
                    if (drawerOpen) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(c.surface),
                        ) {
                            inspectorContent()
                        }
                    }
                } else {
                    sidebarContent()
                }
            }
        }

        // Toast / Snackbar host
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp),
        )
    }

    // Modal dialogs (1:1 port of verre-remote desktop dialogs)
    if (hostsDialogOpen) {
        HostsDialog(
            hosts = uiState.savedHosts,
            activeHost = uiState.activeHost,
            manageHostActive = canManageHost,
            initialPairingLink = hostsInitialLink,
            sessionManager = sessionManager,
            onDismiss = {
                hostsDialogOpen = false
                hostsInitialLink = null
            },
            onPaired = { showToast(s.hostsPairedToast) },
        )
    }

    if (settingsDialogOpen) {
        SettingsDialog(
            appearanceMode = uiState.appearanceMode,
            appLanguage = uiState.appLanguage,
            bgMonitorEnabled = uiState.backgroundMonitorEnabled,
            activeHost = uiState.activeHost,
            appInfo = uiState.appInfo,
            projects = uiState.projects,
            sessionManager = sessionManager,
            onOpenFolderBrowser = { folderBrowserTarget = FolderBrowserTarget.Settings },
            onToast = ::showToast,
            onDismiss = { settingsDialogOpen = false },
        )
    }

    folderBrowserTarget?.let { target ->
        FolderBrowserDialog(
            canManageHost = canManageHost,
            sessionManager = sessionManager,
            onAdded = { proj ->
                collapsedProjects = collapsedProjects - normalizePath(proj.path)
                showToast(s.projectAddedToast(proj.name))
                when (target) {
                    FolderBrowserTarget.Sidebar -> startNewThreadFlow(proj.path)
                    FolderBrowserTarget.NewThread -> {
                        newCwd = proj.path
                        loadNewThreadOptions(newAgentId, newCwd, newSelectedOptions, prepare = false)
                    }
                    FolderBrowserTarget.Settings -> Unit
                }
            },
            onDismiss = { folderBrowserTarget = null },
        )
    }

    pendingEdit?.let { edit ->
        EditMessageDialog(
            pending = edit,
            sessionManager = sessionManager,
            onRolledBack = { text, files, imgCount ->
                draft = text
                fileMentions = files
                images = emptyList()
                if (imgCount > 0) showToast(s.historyImagesNotRestored)
                if (drawerOpen && drawerTab == InspectorTab.Git) {
                    currentCwd?.let { cwd -> refreshGitFor(cwd) }
                }
            },
            onForked = { forkedId, text, files, imgCount ->
                selectThread(forkedId)
                draft = text
                fileMentions = files
                images = emptyList()
                if (imgCount > 0) showToast(s.historyImagesNotRestored)
            },
            onNewChat = { text, files, imgCount ->
                activeSummary?.let { th ->
                    newAgentId = th.agentId
                    startNewThreadFlow(th.cwd)
                }
                draft = text
                fileMentions = files
                images = emptyList()
                if (imgCount > 0) showToast(s.historyImagesNotRestored)
            },
            onDismiss = { pendingEdit = null },
        )
    }

    pendingRewind?.let { (tid, msgId) ->
        RewindFilesDialog(
            threadId = tid,
            userMessageId = msgId,
            canPreview = activeAgent?.historyPreviewRewindFiles == true,
            sessionManager = sessionManager,
            onRewound = {
                showToast(s.historyRewound)
                if (drawerOpen && drawerTab == InspectorTab.Git) {
                    currentCwd?.let { cwd -> refreshGitFor(cwd) }
                }
            },
            onDismiss = { pendingRewind = null },
        )
    }

    pendingDelete?.let { th ->
        val agentName = uiState.agents.firstOrNull { it.id == th.agentId }?.name ?: th.agentId
        DeleteThreadDialog(
            thread = th,
            agentName = agentName,
            sessionManager = sessionManager,
            onDeleted = {
                if (activeThreadId == th.id) activeThreadId = null
                showToast(s.threadDeleted)
            },
            onDismiss = { pendingDelete = null },
        )
    }

    pendingRemoveProject?.let { proj ->
        RemoveProjectDialog(
            project = proj,
            sessionManager = sessionManager,
            onRemoved = {
                val removedKey = normalizePath(proj.path)
                if (activeSummary?.cwd?.let(::normalizePath) == removedKey) {
                    activeThreadId = null
                }
                if (newCwd.isNotBlank() && normalizePath(newCwd) == removedKey) {
                    newCwd = ""
                }
                showToast(s.projectRemovedToast(proj.name))
            },
            onDismiss = { pendingRemoveProject = null },
        )
    }
}
