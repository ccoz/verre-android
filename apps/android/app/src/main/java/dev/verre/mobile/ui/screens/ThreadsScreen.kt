package dev.verre.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.data.SessionUiState
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ffi.FfiFsList
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiSearchHit
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ui.components.ComposerUsageBar
import dev.verre.mobile.ui.components.UsageDetailsSheet
import dev.verre.mobile.ui.components.VerreAgentBadge
import dev.verre.mobile.ui.components.VerreBottomSheet
import dev.verre.mobile.ui.components.VerreBrandMark
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreDropdownMenu
import dev.verre.mobile.ui.components.VerreGhostIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreMenuDivider
import dev.verre.mobile.ui.components.VerreMenuItem
import dev.verre.mobile.ui.components.VerreOptionPickerSheet
import dev.verre.mobile.ui.components.VerrePill
import dev.verre.mobile.ui.components.VerreProjectMonogram
import dev.verre.mobile.ui.components.VerreTopBar
import dev.verre.mobile.ui.components.formatChoiceLabel
import dev.verre.mobile.ui.components.isDangerChoice
import dev.verre.mobile.ui.components.optionCategoryIcon
import dev.verre.mobile.ui.components.partitionConfigOptions
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class ProjectRowSummary(
    val project: FfiProject,
    val threads: List<FfiThreadSummary>,
    val latestThread: FfiThreadSummary?,
    val latestTs: Long,
    val hasRunning: Boolean,
    val hasAttention: Boolean,
)

@Composable
fun ThreadsScreen(
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onOpenThread: (String) -> Unit,
    onOpenSettings: () -> Unit,
    selectedThreadId: String? = null,
    isSidebarPane: Boolean = false,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }

    var selectedProjectPath by remember { mutableStateOf<String?>(null) }
    var newThreadInitialPath by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<FfiSearchHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var showNewThreadSheet by remember { mutableStateOf(false) }
    var showProjectsMenu by remember { mutableStateOf(false) }
    var showQuickFolderPicker by remember { mutableStateOf(false) }
    var pendingDeleteProject by remember { mutableStateOf<FfiProject?>(null) }
    var deletingProject by remember { mutableStateOf(false) }
    var showHiddenProjectsSheet by remember { mutableStateOf(false) }
    val collapsedProjects = remember { mutableStateMapOf<String, Boolean>() }
    val expandedCounts = remember { mutableStateMapOf<String, Int>() }

    BackHandler(enabled = selectedProjectPath != null || searchOpen) {
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        } else {
            selectedProjectPath = null
        }
    }

    LaunchedEffect(searchOpen, searchQuery) {
        if (!searchOpen || searchQuery.isBlank()) {
            searchHits = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(220)
        sessionManager.searchThreads(searchQuery)
            .onSuccess { searchHits = it }
        searching = false
    }

    val visibleProjects = remember(uiState.projects) {
        uiState.projects.filterNot { it.hidden }
    }
    val hiddenProjects = remember(uiState.projects) {
        uiState.projects.filter { it.hidden }
    }
    val visibleProjectPaths = remember(visibleProjects) {
        visibleProjects.map { it.path }.toSet()
    }
    val hiddenPaths = remember(hiddenProjects) {
        hiddenProjects.map { it.path }.toSet()
    }
    val allRootThreads = remember(uiState.threads, hiddenPaths) {
        uiState.threads.filter { thread ->
            !thread.archived &&
                !thread.internal &&
                thread.parentThreadId == null &&
                (thread.cwd == null || thread.cwd !in hiddenPaths)
        }
    }
    val projectSummaries = remember(visibleProjects, allRootThreads) {
        val byPath = allRootThreads.groupBy { it.cwd }
        visibleProjects.map { proj ->
            val list = byPath[proj.path].orEmpty().sortedByDescending { it.updatedAt }
            val latest = list.firstOrNull()
            ProjectRowSummary(
                project = proj,
                threads = list,
                latestThread = latest,
                latestTs = latest?.updatedAt ?: proj.lastActivityAt ?: 0L,
                hasRunning = list.any { it.status == FfiThreadStatus.RUNNING },
                hasAttention = list.any {
                    it.status == FfiThreadStatus.AWAITING_INPUT || it.unseenFailureId != null
                },
            )
        }.sortedWith(
            compareByDescending<ProjectRowSummary> { it.project.pinned }
                .thenByDescending { it.latestTs },
        )
    }
    val quickChatThreads = remember(allRootThreads, visibleProjectPaths) {
        allRootThreads.filter { it.cwd == null || it.cwd !in visibleProjectPaths }
            .sortedWith(
                compareByDescending<FfiThreadSummary> { it.pinned }
                    .thenByDescending { it.updatedAt },
            )
    }
    val activeProject = remember(selectedProjectPath, visibleProjects) {
        selectedProjectPath?.let { path -> visibleProjects.firstOrNull { it.path == path } }
    }
    val filteredThreads = remember(allRootThreads, selectedProjectPath) {
        if (selectedProjectPath == null) {
            allRootThreads
        } else {
            allRootThreads.filter { it.cwd == selectedProjectPath }
        }
    }
    val activeThreads = remember(filteredThreads) {
        filteredThreads.filter {
            it.status == FfiThreadStatus.RUNNING ||
                it.status == FfiThreadStatus.AWAITING_INPUT ||
                it.unseenFailureId != null
        }.sortedWith(
            compareByDescending<FfiThreadSummary> { it.status == FfiThreadStatus.AWAITING_INPUT }
                .thenByDescending { it.status == FfiThreadStatus.RUNNING }
                .thenByDescending { it.updatedAt },
        )
    }
    val projectNameByPath = remember(visibleProjects) {
        visibleProjects.associate { it.path to it.name }
    }
    val pinnedThreads = remember(filteredThreads) {
        filteredThreads.filter { it.pinned }
    }
    val recentThreads = remember(filteredThreads) {
        filteredThreads.filterNot { it.pinned }
    }

    Scaffold(
        containerColor = c.desk,
        topBar = {
            VerreTopBar(
                backgroundColor = c.desk,
                showDivider = scrolled,
                leading = if (selectedProjectPath != null && !searchOpen) {
                    {
                        VerreGhostIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back to projects",
                            tint = c.ink,
                            iconSize = 22.dp,
                            onClick = { selectedProjectPath = null },
                        )
                    }
                } else {
                    null
                },
                title = {
                    if (searchOpen) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.subtle)
                                .border(0.5.dp, c.line, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search conversations…",
                                    style = VerreType.body,
                                    color = c.faint,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = VerreType.body.copy(color = c.ink),
                                cursorBrush = SolidColor(c.ink),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else if (activeProject != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VerreProjectMonogram(name = activeProject.name, size = 20.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = activeProject.name,
                                    style = VerreType.navTitle,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${filteredThreads.size} conversations",
                                    style = VerreType.caption,
                                    color = c.ink3,
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            VerreBrandMark(size = 19.dp, tint = c.ink)
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                val serverTitle = uiState.activeHost?.displayName
                                    ?: uiState.appInfo?.hostname?.takeUnless { it.equals("localhost", ignoreCase = true) }
                                    ?: "Verre"
                                Text(
                                    text = serverTitle,
                                    style = VerreType.navTitle,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                ConnectionSubtitle(uiState.connectionState)
                            }
                        }
                    }
                },
                actions = {
                    if (searchOpen) {
                        VerreGhostIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Close search",
                            onClick = {
                                searchOpen = false
                                searchQuery = ""
                            },
                        )
                    } else if (activeProject != null) {
                        VerreGhostIconButton(
                            icon = Icons.Default.Add,
                            contentDescription = "New conversation in ${activeProject.name}",
                            onClick = {
                                newThreadInitialPath = activeProject.path
                                showNewThreadSheet = true
                            },
                        )
                    } else {
                        if (uiState.connectionState is FfiConnectionState.Connected) {
                            VerreGhostIconButton(
                                icon = Icons.Default.Add,
                                contentDescription = "New conversation",
                                onClick = {
                                    newThreadInitialPath = null
                                    showNewThreadSheet = true
                                },
                            )
                        }
                        VerreGhostIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = "Search",
                            onClick = { searchOpen = true },
                        )
                        VerreGhostIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            uiState.appInfo?.indexError?.let { idxErr ->
                VerreCard(
                    backgroundColor = c.attentionTint,
                    borderColor = c.attentionBorder,
                    cornerRadius = 16.dp,
                    padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Host index in memory: $idxErr",
                        style = VerreType.caption,
                        color = c.attention,
                    )
                }
            }

            uiState.bannerError?.let { err ->
                VerreCard(
                    backgroundColor = c.dangerTint,
                    borderColor = c.dangerBorder,
                    cornerRadius = 16.dp,
                    padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { sessionManager.clearBannerError() },
                ) {
                    Text(
                        text = "$err · Tap to dismiss",
                        style = VerreType.facts,
                        color = c.danger,
                    )
                }
            }

            if (searchOpen) {
                if (searching) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = c.ink,
                        )
                    }
                } else if (searchQuery.isNotBlank() && searchHits.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        Text("No matching conversations", style = VerreType.facts, color = c.faint)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(
                            items = searchHits,
                            key = { it.thread.id },
                            contentType = { "search_hit" },
                        ) { hit ->
                            val cleanSnippet = remember(hit.snippet) {
                                hit.snippet.replace("<mark>", "").replace("</mark>", "")
                            }
                            MinimalThreadRow(
                                thread = hit.thread,
                                snippetOverride = cleanSnippet,
                                selected = selectedThreadId == hit.thread.id,
                                onClick = { onOpenThread(hit.thread.id) },
                                onTogglePin = {
                                    scope.launch {
                                        sessionManager.updateThread(hit.thread.id, pinned = !hit.thread.pinned)
                                    }
                                },
                                onArchive = {
                                    scope.launch {
                                        sessionManager.updateThread(hit.thread.id, archived = true)
                                    }
                                },
                            )
                        }
                    }
                }
            } else if (activeProject != null) {
                // Inside a selected project: clean list of its conversations
                if (filteredThreads.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "No conversations in ${activeProject.name} yet",
                                style = VerreType.facts,
                                color = c.ink3,
                            )
                            VerreButton(
                                text = "New Conversation",
                                icon = Icons.Default.Add,
                                style = VerreButtonStyle.InkFill,
                                compact = true,
                                onClick = { showNewThreadSheet = true },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 48.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (pinnedThreads.isNotEmpty()) {
                            item(key = "proj_hdr_pinned", contentType = "section_header") {
                                SectionHeaderRow(title = "Pinned", count = pinnedThreads.size)
                            }
                            items(
                                items = pinnedThreads,
                                key = { it.id },
                                contentType = { "minimal_thread" },
                            ) { thread ->
                                MinimalThreadRow(
                                    thread = thread,
                                    snippetOverride = null,
                                    selected = selectedThreadId == thread.id,
                                    onClick = { onOpenThread(thread.id) },
                                    onTogglePin = {
                                        scope.launch {
                                            sessionManager.updateThread(thread.id, pinned = !thread.pinned)
                                        }
                                    },
                                    onArchive = {
                                        scope.launch {
                                            sessionManager.updateThread(thread.id, archived = true)
                                        }
                                    },
                                )
                            }
                            if (recentThreads.isNotEmpty()) {
                                item(key = "proj_hdr_recent", contentType = "section_header") {
                                    SectionHeaderRow(
                                        title = "Recent",
                                        count = recentThreads.size,
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                }
                            }
                        }
                        items(
                            items = recentThreads,
                            key = { it.id },
                            contentType = { "minimal_thread" },
                        ) { thread ->
                            MinimalThreadRow(
                                thread = thread,
                                snippetOverride = null,
                                selected = selectedThreadId == thread.id,
                                onClick = { onOpenThread(thread.id) },
                                onTogglePin = {
                                    scope.launch {
                                        sessionManager.updateThread(thread.id, pinned = !thread.pinned)
                                    }
                                },
                                onArchive = {
                                    scope.launch {
                                        sessionManager.updateThread(thread.id, archived = true)
                                    }
                                },
                            )
                        }
                    }
                }
            } else if (projectSummaries.isEmpty() && quickChatThreads.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (uiState.connectionState is FfiConnectionState.Connecting) {
                                "Loading conversations…"
                            } else {
                                "No projects or conversations yet"
                            },
                            style = VerreType.facts,
                            color = c.ink3,
                        )
                        if (hiddenProjects.isNotEmpty()) {
                            VerreButton(
                                text = "Hidden projects (${hiddenProjects.size})",
                                style = VerreButtonStyle.Subtle,
                                compact = true,
                                onClick = { showHiddenProjectsSheet = true },
                            )
                        }
                    }
                }
            } else {
                // Home root: Verre Desktop sidebar layout adapted for mobile touch
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 6.dp,
                        bottom = 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Active section (running / awaiting input / failed threads) — matches Desktop's top "Active" list
                    if (activeThreads.isNotEmpty()) {
                        item(key = "hdr_active", contentType = "section_header") {
                            SectionHeaderRow(
                                title = "Active",
                                count = activeThreads.size,
                            )
                        }
                        items(
                            items = activeThreads,
                            key = { "active:${it.id}" },
                            contentType = { "active_thread" },
                        ) { item ->
                            ActiveThreadRow(
                                thread = item,
                                projectName = item.cwd?.let { projectNameByPath[it] },
                                onClick = { onOpenThread(item.id) },
                            )
                        }
                        item(key = "sp_active", contentType = "spacer") {
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    // Projects section — collapsible project groups with Verre ProjectMonogram + inline threads
                    if (projectSummaries.isNotEmpty()) {
                        item(key = "hdr_projects", contentType = "section_header") {
                            SectionHeaderRow(
                                title = "Projects",
                                count = projectSummaries.size,
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        VerreGhostIconButton(
                                            icon = Icons.Default.CreateNewFolder,
                                            contentDescription = if (uiState.appInfo?.manageHost == true) {
                                                "Add host folder"
                                            } else {
                                                "Browse project folder"
                                            },
                                            tint = c.ink3,
                                            size = 30.dp,
                                            iconSize = 17.dp,
                                            onClick = { showQuickFolderPicker = true },
                                        )
                                        Box {
                                            VerreGhostIconButton(
                                                icon = Icons.Default.MoreHoriz,
                                                contentDescription = "Project actions",
                                                tint = c.ink3,
                                                size = 30.dp,
                                                iconSize = 18.dp,
                                                onClick = { showProjectsMenu = true },
                                            )
                                            VerreDropdownMenu(
                                                expanded = showProjectsMenu,
                                                onDismissRequest = { showProjectsMenu = false },
                                            ) {
                                                VerreMenuItem(
                                                    text = "New conversation",
                                                    icon = Icons.Default.Add,
                                                    onClick = {
                                                        showProjectsMenu = false
                                                        newThreadInitialPath = null
                                                        showNewThreadSheet = true
                                                    },
                                                )
                                                VerreMenuItem(
                                                    text = if (uiState.appInfo?.manageHost == true) {
                                                        "Add host folder"
                                                    } else {
                                                        "Browse project folder"
                                                    },
                                                    icon = Icons.Default.CreateNewFolder,
                                                    onClick = {
                                                        showProjectsMenu = false
                                                        showQuickFolderPicker = true
                                                    },
                                                )
                                                if (hiddenProjects.isNotEmpty()) {
                                                    VerreMenuItem(
                                                        text = "Hidden projects (${hiddenProjects.size})",
                                                        icon = Icons.Default.VisibilityOff,
                                                        onClick = {
                                                            showProjectsMenu = false
                                                            showHiddenProjectsSheet = true
                                                        },
                                                    )
                                                }
                                                VerreMenuDivider()
                                                VerreMenuItem(
                                                    text = "Refresh",
                                                    icon = Icons.Default.Refresh,
                                                    muted = true,
                                                    onClick = {
                                                        showProjectsMenu = false
                                                        scope.launch { sessionManager.refreshAll() }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }

                        projectSummaries.forEachIndexed { projIndex, summary ->
                            val projPath = summary.project.path
                            val defaultCollapsed = !summary.project.pinned &&
                                !summary.hasAttention &&
                                !summary.hasRunning &&
                                projIndex >= 3
                            val isCollapsed = collapsedProjects[projPath] ?: defaultCollapsed

                            item(key = "proj_hdr:$projPath", contentType = "project_header") {
                                ProjectGroupHeaderRow(
                                    summary = summary,
                                    collapsed = isCollapsed,
                                    topPadding = if (projIndex > 0) 6.dp else 0.dp,
                                    onToggleCollapse = { collapsedProjects[projPath] = !isCollapsed },
                                    onOpenProject = { selectedProjectPath = projPath },
                                    onNewThread = {
                                        newThreadInitialPath = projPath
                                        showNewThreadSheet = true
                                    },
                                    onTogglePin = {
                                        scope.launch {
                                            sessionManager.updateProject(
                                                path = projPath,
                                                pinned = !summary.project.pinned,
                                            )
                                        }
                                    },
                                    onRequestDelete = { pendingDeleteProject = summary.project },
                                )
                            }

                            if (!isCollapsed) {
                                val limit = expandedCounts[projPath] ?: 4
                                val shownThreads = summary.threads.take(limit)
                                val remaining = (summary.threads.size - shownThreads.size).coerceAtLeast(0)

                                if (shownThreads.isEmpty()) {
                                    item(key = "proj_empty:$projPath", contentType = "project_empty") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    newThreadInitialPath = projPath
                                                    showNewThreadSheet = true
                                                }
                                                .padding(start = 30.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "No conversations · Tap to start",
                                                style = VerreType.facts,
                                                color = c.faint,
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = shownThreads,
                                        key = { "proj_thread:$projPath:${it.id}" },
                                        contentType = { "sidebar_thread" },
                                    ) { thread ->
                                        SidebarThreadRow(
                                            thread = thread,
                                            indented = true,
                                            onClick = { onOpenThread(thread.id) },
                                            onTogglePin = {
                                                scope.launch {
                                                    sessionManager.updateThread(thread.id, pinned = !thread.pinned)
                                                }
                                            },
                                            onArchive = {
                                                scope.launch {
                                                    sessionManager.updateThread(thread.id, archived = true)
                                                }
                                            },
                                        )
                                    }
                                    if (remaining > 0) {
                                        item(key = "proj_more:$projPath", contentType = "load_more") {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        if (remaining <= 6) {
                                                            expandedCounts[projPath] = limit + remaining
                                                        } else {
                                                            selectedProjectPath = projPath
                                                        }
                                                    }
                                                    .padding(start = 32.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = if (remaining <= 6) {
                                                        "Load $remaining more"
                                                    } else {
                                                        "View all ${summary.threads.size} conversations"
                                                    },
                                                    style = VerreType.facts,
                                                    color = c.ink3,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Chats / Unassigned conversations section below projects
                    if (quickChatThreads.isNotEmpty() || uiState.connectionState is FfiConnectionState.Connected) {
                        item(key = "hdr_quick", contentType = "section_header") {
                            SectionHeaderRow(
                                title = "Quick chats",
                                count = quickChatThreads.size,
                                modifier = Modifier.padding(top = if (projectSummaries.isNotEmpty()) 14.dp else 0.dp),
                                trailing = if (uiState.connectionState is FfiConnectionState.Connected) {
                                    {
                                        VerreGhostIconButton(
                                            icon = Icons.Default.Add,
                                            contentDescription = "New quick chat",
                                            tint = c.ink3,
                                            size = 30.dp,
                                            iconSize = 18.dp,
                                            onClick = {
                                                newThreadInitialPath = ""
                                                showNewThreadSheet = true
                                            },
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                        items(
                            items = quickChatThreads,
                            key = { "quick:${it.id}" },
                            contentType = { "sidebar_thread" },
                        ) { thread ->
                            SidebarThreadRow(
                                thread = thread,
                                indented = false,
                                onClick = { onOpenThread(thread.id) },
                                onTogglePin = {
                                    scope.launch {
                                        sessionManager.updateThread(thread.id, pinned = !thread.pinned)
                                    }
                                },
                                onArchive = {
                                    scope.launch {
                                        sessionManager.updateThread(thread.id, archived = true)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickFolderPicker) {
        HostFolderPickerSheet(
            projects = visibleProjects,
            initialPath = if (uiState.appInfo?.manageHost == true) null else visibleProjects.firstOrNull()?.path,
            canManageHost = uiState.appInfo?.manageHost == true,
            sessionManager = sessionManager,
            onChoose = { path ->
                newThreadInitialPath = path
                showQuickFolderPicker = false
                showNewThreadSheet = true
            },
            onDismiss = { showQuickFolderPicker = false },
        )
    }

    if (showNewThreadSheet) {
        val installedAgents = remember(uiState.agents) { uiState.agents.filter { it.installed } }
        NewThreadSheet(
            agents = installedAgents,
            projects = visibleProjects,
            initialProjectPath = newThreadInitialPath ?: selectedProjectPath,
            canManageHost = uiState.appInfo?.manageHost == true,
            sessionManager = sessionManager,
            onDismiss = { showNewThreadSheet = false },
            onStarted = { threadId ->
                showNewThreadSheet = false
                onOpenThread(threadId)
            },
        )
    }

    pendingDeleteProject?.let { project ->
        val removable = project.added && project.rootThreadCount == 0u
        AlertDialog(
            onDismissRequest = { if (!deletingProject) pendingDeleteProject = null },
            containerColor = c.raised,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = if (removable) "Remove project?" else "Remove project from Home?",
                    style = VerreType.navTitle,
                    color = c.ink,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (removable) {
                            "Remove \"${project.name}\" from the projects list? Files on the host will not be deleted."
                        } else {
                            "Remove \"${project.name}\" from Home? Files and conversation history on the host stay intact, and you can restore it anytime from Projects ··· → Hidden projects."
                        },
                        style = VerreType.body,
                        color = c.ink2,
                    )
                    Text(
                        text = project.path,
                        style = VerreType.monoSmall,
                        color = c.ink3,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !deletingProject,
                    onClick = {
                        deletingProject = true
                        scope.launch {
                            sessionManager.removeOrHideProject(project).onSuccess {
                                if (selectedProjectPath == project.path) {
                                    selectedProjectPath = null
                                }
                            }
                            deletingProject = false
                            pendingDeleteProject = null
                        }
                    },
                ) {
                    Text(
                        text = if (deletingProject) "Removing…" else "Remove",
                        style = VerreType.button,
                        color = c.danger,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deletingProject,
                    onClick = { pendingDeleteProject = null },
                ) {
                    Text(
                        text = "Cancel",
                        style = VerreType.button,
                        color = c.ink2,
                    )
                }
            },
        )
    }

    if (showHiddenProjectsSheet) {
        HiddenProjectsSheet(
            hiddenProjects = hiddenProjects,
            onRestore = { project ->
                scope.launch {
                    sessionManager.updateProject(path = project.path, hidden = false)
                }
            },
            onDismiss = { showHiddenProjectsSheet = false },
        )
    }
}

@Composable
private fun HiddenProjectsSheet(
    hiddenProjects: List<FfiProject>,
    onRestore: (FfiProject) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    VerreBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Hidden Projects",
                style = VerreType.navTitle,
                color = c.ink,
            )
            if (hiddenProjects.isEmpty()) {
                Text(
                    text = "No hidden projects.",
                    style = VerreType.facts,
                    color = c.ink3,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    hiddenProjects.forEach { project ->
                        Surface(
                            color = c.card,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.5.dp, c.line),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                VerreProjectMonogram(name = project.name, size = 22.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = project.name,
                                        style = VerreType.rowTitle,
                                        color = c.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = project.path,
                                        style = VerreType.monoSmall,
                                        color = c.ink3,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                VerreButton(
                                    text = "Restore",
                                    style = VerreButtonStyle.Subtle,
                                    compact = true,
                                    onClick = { onRestore(project) },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = VerrePalette.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = title,
                style = VerreType.section.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = c.ink3,
            )
            if (count > 0) {
                Text(
                    text = count.toString(),
                    style = VerreType.caption.tabular,
                    color = c.faint,
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * Compact 1-tap row in the top "Active" section matching Verre Desktop's sidebar Active list:
 * [Provider Icon] [Title] [Project Name] [Status Indicator]
 */
@Composable
private fun ActiveThreadRow(
    thread: FfiThreadSummary,
    projectName: String?,
    onClick: () -> Unit,
) {
    val c = VerrePalette.colors
    val isAwaiting = thread.status == FfiThreadStatus.AWAITING_INPUT
    val isRunning = thread.status == FfiThreadStatus.RUNNING
    val isFailed = thread.status == FfiThreadStatus.ERROR || thread.unseenFailureId != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VerreAgentBadge(agentId = thread.agentId, size = 17.dp)
        Text(
            text = thread.title.ifBlank { "Untitled conversation" },
            style = VerreType.body.copy(fontWeight = FontWeight.Medium),
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!projectName.isNullOrBlank()) {
            Text(
                text = projectName,
                style = VerreType.caption,
                color = c.ink3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 96.dp),
            )
        }
        when {
            isAwaiting -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = "Needs input",
                    tint = c.attention,
                    modifier = Modifier.size(16.dp),
                )
            }
            isRunning -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(c.control),
                )
            }
            isFailed -> {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "Run failed",
                    tint = c.danger,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Collapsible project group header matching Verre Desktop's sidebar project folder row:
 * [ProjectMonogram] [Name] [Pin] [Count when collapsed] [Chevron] [Delete]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectGroupHeaderRow(
    summary: ProjectRowSummary,
    collapsed: Boolean,
    topPadding: Dp = 0.dp,
    onToggleCollapse: () -> Unit,
    onOpenProject: () -> Unit,
    onNewThread: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val c = VerrePalette.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = onToggleCollapse,
                    onLongClick = { menuExpanded = true },
                )
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            VerreProjectMonogram(name = summary.project.name, size = 20.dp)
            Text(
                text = summary.project.name,
                style = VerreType.rowTitle.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (summary.project.pinned) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pinned",
                    tint = c.faint,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (collapsed && summary.threads.isNotEmpty()) {
                Text(
                    text = summary.threads.size.toString(),
                    style = VerreType.caption.tabular,
                    color = c.faint,
                )
            }
            Icon(
                imageVector = if (collapsed) Icons.Default.ChevronRight else Icons.Default.KeyboardArrowDown,
                contentDescription = if (collapsed) "Expand project" else "Collapse project",
                tint = c.faint,
                modifier = Modifier.size(17.dp),
            )
        }

        if (menuExpanded) {
            VerreDropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false },
            ) {
                VerreMenuItem(
                    text = "New conversation",
                    icon = Icons.Default.Add,
                    onClick = {
                        menuExpanded = false
                        onNewThread()
                    },
                )
                VerreMenuItem(
                    text = "Open project",
                    icon = Icons.Default.FolderOpen,
                    onClick = {
                        menuExpanded = false
                        onOpenProject()
                    },
                )
                VerreMenuItem(
                    text = if (summary.project.pinned) "Unpin" else "Pin",
                    icon = Icons.Default.PushPin,
                    onClick = {
                        menuExpanded = false
                        onTogglePin()
                    },
                )
                VerreMenuDivider()
                VerreMenuItem(
                    text = "Remove",
                    icon = Icons.Outlined.DeleteOutline,
                    destructive = true,
                    onClick = {
                        menuExpanded = false
                        onRequestDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun ThreadRowContextMenu(
    pinned: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
) {
    VerreDropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
    ) {
        VerreMenuItem(
            text = if (pinned) "Unpin" else "Pin",
            icon = Icons.Default.PushPin,
            onClick = {
                onDismiss()
                onTogglePin()
            },
        )
        VerreMenuDivider()
        VerreMenuItem(
            text = "Archive",
            icon = Icons.Default.Archive,
            muted = true,
            onClick = {
                onDismiss()
                onArchive()
            },
        )
    }
}

/**
 * Sleek inline thread row matching Verre Desktop's sidebar thread item:
 * [Provider Icon] [Title] [Amber "Needs input" | Blue "Running" | Relative time "2h"]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SidebarThreadRow(
    thread: FfiThreadSummary,
    indented: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
) {
    val c = VerrePalette.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val isAwaiting = thread.status == FfiThreadStatus.AWAITING_INPUT
    val isRunning = thread.status == FfiThreadStatus.RUNNING
    val isFailed = thread.status == FfiThreadStatus.ERROR || thread.unseenFailureId != null

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                )
                .padding(
                    start = if (indented) 14.dp else 8.dp,
                    end = 8.dp,
                    top = 9.dp,
                    bottom = 9.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VerreAgentBadge(agentId = thread.agentId, size = 16.dp)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (thread.pinned) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = c.faint,
                        modifier = Modifier.size(11.dp),
                    )
                }
                Text(
                    text = thread.title.ifBlank { "Untitled conversation" },
                    style = VerreType.body,
                    color = if (isAwaiting || isRunning) c.ink else c.prose,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                isAwaiting -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = null,
                            tint = c.attention,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Needs input",
                            style = VerreType.caption.copy(fontWeight = FontWeight.Medium),
                            color = c.attention,
                        )
                    }
                }
                isRunning -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(c.control),
                        )
                        Text(
                            text = "Running",
                            style = VerreType.caption.copy(fontWeight = FontWeight.Medium),
                            color = c.control,
                        )
                    }
                }
                isFailed -> {
                    Text(
                        text = "Failed",
                        style = VerreType.caption.copy(fontWeight = FontWeight.Medium),
                        color = c.danger,
                    )
                }
                else -> {
                    Text(
                        text = remember(thread.updatedAt) { formatSmartTime(thread.updatedAt) },
                        style = VerreType.caption.tabular,
                        color = c.faint,
                    )
                }
            }
        }

        if (menuExpanded) {
            ThreadRowContextMenu(
                pinned = thread.pinned,
                onDismiss = { menuExpanded = false },
                onTogglePin = onTogglePin,
                onArchive = onArchive,
            )
        }
    }
}

@Composable
private fun ConnectionSubtitle(state: FfiConnectionState) {
    val c = VerrePalette.colors
    val (label, dotColor) = when (state) {
        is FfiConnectionState.Connected -> "Connected" to c.online
        FfiConnectionState.Connecting -> "Connecting…" to c.attentionDot
        is FfiConnectionState.Reconnecting -> "Reconnecting (#${state.attempt})…" to c.attentionDot
        is FfiConnectionState.Unauthorized -> "Unauthorized" to c.danger
        FfiConnectionState.Disconnected -> "Offline" to c.faint
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.5.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = VerreType.caption,
            color = c.ink3,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalThreadRow(
    thread: FfiThreadSummary,
    snippetOverride: String?,
    selected: Boolean = false,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
) {
    val c = VerrePalette.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 580f),
        label = "threadRowScale",
    )

    val dotColor = when (thread.status) {
        FfiThreadStatus.RUNNING -> c.control
        FfiThreadStatus.AWAITING_INPUT -> c.attentionDot
        FfiThreadStatus.ERROR -> c.danger
        FfiThreadStatus.IDLE -> if (thread.live) c.online else Color.Transparent
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) c.sidebarRowActive else Color.Transparent)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                )
                .padding(vertical = 10.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(c.card)
                        .border(0.75.dp, c.line, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    VerreAgentBadge(agentId = thread.agentId, size = 21.dp)
                }
                if (dotColor != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(c.canvas)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }

            Spacer(Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (thread.pinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = c.faint,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = thread.title.ifBlank { "Untitled conversation" },
                        style = VerreType.navTitle.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = remember(thread.updatedAt) { formatSmartTime(thread.updatedAt) },
                        style = VerreType.facts.tabular,
                        color = c.faint,
                    )
                }

                val secondary = snippetOverride ?: thread.preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (thread.status) {
                        FfiThreadStatus.RUNNING -> {
                            Text("Running ·", style = VerreType.caption, color = c.control)
                        }
                        FfiThreadStatus.AWAITING_INPUT -> {
                            Text("Needs input ·", style = VerreType.caption, color = c.attention)
                        }
                        FfiThreadStatus.ERROR -> {
                            Text("Failed ·", style = VerreType.caption, color = c.danger)
                        }
                        FfiThreadStatus.IDLE -> Unit
                    }
                    Text(
                        text = secondary?.takeIf { it.isNotBlank() } ?: thread.agentId,
                        style = VerreType.facts,
                        color = c.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (menuExpanded) {
            ThreadRowContextMenu(
                pinned = thread.pinned,
                onDismiss = { menuExpanded = false },
                onTogglePin = onTogglePin,
                onArchive = onArchive,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewThreadSheet(
    agents: List<FfiAgentInfo>,
    projects: List<FfiProject>,
    initialProjectPath: String?,
    canManageHost: Boolean,
    sessionManager: VerreSessionManager,
    onDismiss: () -> Unit,
    onStarted: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()

    var selectedAgentId by remember(agents) { mutableStateOf(agents.firstOrNull()?.id.orEmpty()) }
    var selectedCwd by remember(initialProjectPath) { mutableStateOf(initialProjectPath.orEmpty()) }
    var promptText by remember { mutableStateOf("") }
    var options by remember { mutableStateOf<List<FfiConfigOption>>(emptyList()) }
    val selectedOptionValues = remember { mutableStateMapOf<String, String>() }
    var activePickerOption by remember { mutableStateOf<FfiConfigOption?>(null) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showUsageDetails by remember { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }

    val selectedAgent = remember(agents, selectedAgentId) {
        agents.firstOrNull { it.id == selectedAgentId }
    }
    val selectedIsCustomFolder = remember(selectedCwd, projects) {
        selectedCwd.isNotBlank() && projects.none { it.path == selectedCwd }
    }

    LaunchedEffect(selectedAgentId, selectedCwd) {
        if (selectedAgentId.isBlank()) return@LaunchedEffect
        selectedOptionValues.clear()
        sessionManager.agentOptions(
            agentId = selectedAgentId,
            cwd = selectedCwd.ifBlank { null },
        ).onSuccess { res ->
            val (primary, extra) = partitionConfigOptions(res.options)
            options = primary + extra
        }
    }

    VerreBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "New Conversation",
                style = VerreType.navTitle,
                color = c.ink,
            )

            if (agents.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    agents.forEach { agent ->
                        val isSelected = selectedAgentId == agent.id
                        VerrePill(
                            label = agent.name,
                            selected = isSelected,
                            onClick = { selectedAgentId = agent.id },
                            leadingContent = {
                                VerreAgentBadge(
                                    agentId = agent.id,
                                    size = 15.dp,
                                    mono = isSelected,
                                    tint = if (isSelected) c.onFill else c.ink,
                                )
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VerrePill(
                        label = "Quick chat",
                        selected = selectedCwd.isEmpty(),
                        onClick = { selectedCwd = "" },
                    )
                    if (selectedIsCustomFolder) {
                        VerrePill(
                            label = selectedCwd.substringAfterLast('/').substringAfterLast('\\').ifBlank { selectedCwd },
                            selected = true,
                            onClick = { showFolderPicker = true },
                        )
                    }
                    projects.forEach { proj ->
                        VerrePill(
                            label = proj.name,
                            selected = selectedCwd == proj.path,
                            onClick = { selectedCwd = proj.path },
                        )
                    }
                    VerrePill(
                        label = if (canManageHost) "+ Add folder" else "+ Browse folder",
                        selected = false,
                        trailingIcon = Icons.Default.CreateNewFolder,
                        onClick = { showFolderPicker = true },
                    )
                }
                if (selectedCwd.isNotBlank()) {
                    Text(
                        text = selectedCwd,
                        style = VerreType.monoSmall,
                        color = c.faint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
            }

            if (options.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    options.forEach { opt ->
                        if (opt.choices.isNotEmpty()) {
                            val currentVal = selectedOptionValues[opt.id] ?: opt.currentValue
                            val activeChoice = opt.choices.firstOrNull { it.value == currentVal }
                            val danger = isDangerChoice(opt, activeChoice)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (danger) c.dangerTint else c.subtle)
                                    .border(
                                        0.5.dp,
                                        if (danger) c.dangerBorder else c.lineSubtle,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable { activePickerOption = opt }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = optionCategoryIcon(opt, activeChoice),
                                    contentDescription = null,
                                    tint = if (danger) c.danger else c.ink3,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = activeChoice?.let { formatChoiceLabel(opt, it) }
                                        ?: currentVal.ifBlank { opt.name },
                                    style = VerreType.caption,
                                    color = if (danger) c.danger else c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = if (danger) c.danger else c.faint,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            VerreInputField(
                value = promptText,
                onValueChange = { promptText = it },
                placeholder = "What would you like to work on?",
                singleLine = false,
                minLines = 3,
                maxLines = 7,
            )

            ComposerUsageBar(
                usage = null,
                agent = selectedAgent,
                onOpenDetails = { showUsageDetails = true },
            )

            VerreButton(
                text = "Start Conversation",
                style = VerreButtonStyle.InkFill,
                enabled = !starting && selectedAgentId.isNotBlank() && promptText.isNotBlank(),
                loading = starting,
                onClick = {
                    scope.launch {
                        starting = true
                        sessionManager.startThread(
                            agentId = selectedAgentId,
                            cwd = selectedCwd,
                            text = promptText,
                            files = emptyList(),
                            images = emptyList(),
                            options = selectedOptionValues.toMap(),
                        ).onSuccess { summary ->
                            onStarted(summary.id)
                        }
                        starting = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
            )
        }
    }

    if (showFolderPicker) {
        HostFolderPickerSheet(
            projects = projects,
            initialPath = selectedCwd.ifBlank { if (canManageHost) null else projects.firstOrNull()?.path },
            canManageHost = canManageHost,
            sessionManager = sessionManager,
            onChoose = { path ->
                selectedCwd = path
                showFolderPicker = false
            },
            onDismiss = { showFolderPicker = false },
        )
    }

    activePickerOption?.let { opt ->
        val currentVal = selectedOptionValues[opt.id] ?: opt.currentValue
        VerreOptionPickerSheet(
            option = opt,
            currentValue = currentVal,
            onSelect = { value ->
                selectedOptionValues[opt.id] = value
                activePickerOption = null
            },
            onDismiss = { activePickerOption = null },
        )
    }

    if (showUsageDetails) {
        UsageDetailsSheet(
            usage = null,
            agent = selectedAgent,
            onDismiss = { showUsageDetails = false },
        )
    }
}

/**
 * Host directory browser matching Verre Desktop's FolderBrowser.tsx:
 * - When `canManageHost` is true (HTTPS manager pairing), browses anywhere on the host via `fs.list`
 *   and registers the chosen folder via `projects.add`.
 * - For standard paired devices, browses subdirectories inside any known project root and lets the
 *   user start a conversation in that subdirectory.
 */
@Composable
private fun HostFolderPickerSheet(
    projects: List<FfiProject>,
    initialPath: String?,
    canManageHost: Boolean,
    sessionManager: VerreSessionManager,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()

    var currentPath by remember(initialPath) { mutableStateOf(initialPath) }
    var typedPath by remember(initialPath) { mutableStateOf(initialPath.orEmpty()) }
    var listing by remember { mutableStateOf<FfiFsList?>(null) }
    var loading by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun loadDir(path: String?) {
        if (!canManageHost && path.isNullOrBlank()) {
            listing = null
            error = null
            return
        }
        scope.launch {
            loading = true
            error = null
            sessionManager.listDirectory(path?.takeIf { it.isNotBlank() })
                .onSuccess { res ->
                    listing = res
                    typedPath = res.path
                }
                .onFailure { err ->
                    error = err.message ?: "Failed to list directory"
                }
            loading = false
        }
    }

    LaunchedEffect(currentPath) {
        loadDir(currentPath)
    }

    VerreBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (canManageHost) "Choose or Add Host Folder" else "Browse Project Subfolder",
                    style = VerreType.navTitle,
                    color = c.ink,
                )
                Text(
                    text = if (canManageHost) {
                        "Browse the remote host or enter an existing directory path to add as a project."
                    } else {
                        "Paired devices can browse subfolders inside existing projects. Adding folders outside known projects requires HTTPS host management (or use Quick chat for an auto-created folder)."
                    },
                    style = VerreType.caption,
                    color = c.ink3,
                )
            }

            // Quick jump pills for existing project roots
            if (projects.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (canManageHost) {
                        VerrePill(
                            label = "Home",
                            selected = currentPath == null,
                            onClick = { currentPath = null },
                        )
                    }
                    projects.forEach { proj ->
                        VerrePill(
                            label = proj.name,
                            selected = listing?.path == proj.path,
                            onClick = { currentPath = proj.path },
                        )
                    }
                }
            }

            // Up button + direct path input + Go
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val parentPath = listing?.parent
                VerreGhostIconButton(
                    icon = Icons.Default.ArrowUpward,
                    contentDescription = "Parent folder",
                    size = 36.dp,
                    iconSize = 18.dp,
                    enabled = parentPath != null,
                    onClick = { parentPath?.let { currentPath = it } },
                )
                VerreInputField(
                    value = typedPath,
                    onValueChange = { typedPath = it },
                    placeholder = "/path/to/folder",
                    modifier = Modifier.weight(1f),
                )
                VerreButton(
                    text = "Go",
                    style = VerreButtonStyle.Subtle,
                    compact = true,
                    enabled = typedPath.isNotBlank() && !loading,
                    onClick = { currentPath = typedPath.trim() },
                )
            }

            if (error != null) {
                VerreCard(
                    backgroundColor = c.dangerTint,
                    borderColor = c.dangerBorder,
                    cornerRadius = 12.dp,
                    padding = PaddingValues(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = error!!, style = VerreType.caption, color = c.danger)
                }
            }

            // Directory entries list
            VerreCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                padding = PaddingValues(0.dp),
            ) {
                when {
                    loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = c.ink,
                            )
                        }
                    }
                    listing == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Select a project root above or enter a directory path.",
                                style = VerreType.facts,
                                color = c.faint,
                            )
                        }
                    }
                    listing!!.entries.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "This folder is empty.",
                                style = VerreType.facts,
                                color = c.faint,
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(
                                items = listing!!.entries,
                                key = { it.path },
                                contentType = { if (it.isDir) "dir_entry" else "file_entry" },
                            ) { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (entry.isDir) {
                                                Modifier.clickable { currentPath = entry.path }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (entry.isDir) Icons.Default.Folder else Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (entry.isDir) c.ink2 else c.faint,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = entry.name,
                                        style = VerreType.body,
                                        color = if (entry.isDir) c.ink else c.faint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (entry.isDir) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = c.faint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                VerreHairlineDivider(modifier = Modifier.padding(start = 38.dp))
                            }
                        }
                    }
                }
            }

            val chosenPath = listing?.path?.takeIf { it.isNotBlank() } ?: typedPath.trim()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VerreButton(
                    text = "Cancel",
                    style = VerreButtonStyle.Subtle,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                VerreButton(
                    text = if (canManageHost) "Add & Use Folder" else "Use Folder",
                    style = VerreButtonStyle.InkFill,
                    enabled = chosenPath.isNotBlank() && !adding && !loading,
                    loading = adding,
                    onClick = {
                        scope.launch {
                            adding = true
                            error = null
                            if (canManageHost) {
                                sessionManager.addProject(chosenPath)
                                    .onSuccess { proj -> onChoose(proj.path) }
                                    .onFailure { err ->
                                        error = err.message ?: "Could not add project folder"
                                    }
                            } else {
                                // Verify directory is inside a known project root via fs.list before using.
                                sessionManager.listDirectory(chosenPath)
                                    .onSuccess { res -> onChoose(res.path) }
                                    .onFailure { err ->
                                        error = err.message ?: "Directory is unavailable to this paired device"
                                    }
                            }
                            adding = false
                        }
                    },
                    modifier = Modifier.weight(2f),
                )
            }
        }
    }
}

private val SMART_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd")

private fun formatSmartTime(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    if (mins < 1L) return "now"
    if (mins < 60L) return "${mins}m"
    val hours = mins / 60L
    if (hours < 24L) return "${hours}h"
    val days = hours / 24L
    if (days < 30L) return "${days}d"
    return Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault()).format(SMART_DATE_FORMATTER)
}
