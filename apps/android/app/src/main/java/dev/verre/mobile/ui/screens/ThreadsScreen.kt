package dev.verre.mobile.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.data.SessionUiState
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiSearchHit
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreCircleIconButton
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreOptionPickerSheet
import dev.verre.mobile.ui.components.VerrePill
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

@Composable
fun ThreadsScreen(
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onOpenThread: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }

    var selectedProjectPath by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<FfiSearchHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var showNewThreadSheet by remember { mutableStateOf(false) }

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
    val hiddenPaths = remember(uiState.projects) {
        uiState.projects.filter { it.hidden }.map { it.path }.toSet()
    }
    val filteredThreads = remember(uiState.threads, selectedProjectPath, hiddenPaths) {
        uiState.threads.filter { thread ->
            !thread.archived &&
                !thread.internal &&
                thread.parentThreadId == null &&
                (thread.cwd == null || thread.cwd !in hiddenPaths) &&
                (selectedProjectPath == null || thread.cwd == selectedProjectPath)
        }
    }
    val attentionThreads = remember(filteredThreads) {
        filteredThreads.filter {
            it.status == FfiThreadStatus.AWAITING_INPUT || it.unseenFailureId != null
        }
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
                title = {
                    if (searchOpen) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.card)
                                .border(0.5.dp, c.line, RoundedCornerShape(999.dp))
                                .padding(horizontal = 14.dp, vertical = 9.dp),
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
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                },
                actions = {
                    if (searchOpen) {
                        VerreCircleIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Close search",
                            onClick = {
                                searchOpen = false
                                searchQuery = ""
                            },
                        )
                    } else {
                        VerreCircleIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = "Search",
                            onClick = { searchOpen = true },
                        )
                        VerreCircleIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            onClick = { scope.launch { sessionManager.refreshAll() } },
                        )
                        VerreCircleIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState.connectionState is FfiConnectionState.Connected && !searchOpen) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .size(54.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(c.inkFill)
                        .clickable { showNewThreadSheet = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New conversation",
                        tint = c.onFill,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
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
                        .padding(horizontal = 14.dp, vertical = 4.dp),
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
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clickable { sessionManager.clearBannerError() },
                ) {
                    Text(
                        text = "$err · Tap to dismiss",
                        style = VerreType.facts,
                        color = c.danger,
                    )
                }
            }

            if (!searchOpen && visibleProjects.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VerrePill(
                        label = "All",
                        selected = selectedProjectPath == null,
                        onClick = { selectedProjectPath = null },
                    )
                    visibleProjects.forEach { project ->
                        VerrePill(
                            label = project.name,
                            selected = selectedProjectPath == project.path,
                            onClick = {
                                selectedProjectPath =
                                    if (selectedProjectPath == project.path) null else project.path
                            },
                        )
                    }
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
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(searchHits, key = { it.thread.id }) { hit ->
                            ThreadCard(
                                thread = hit.thread,
                                snippetOverride = hit.snippet
                                    .replace("<mark>", "")
                                    .replace("</mark>", ""),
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
            } else if (filteredThreads.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    VerreCard(
                        cornerRadius = 22.dp,
                        padding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                    ) {
                        Text(
                            text = if (uiState.connectionState is FfiConnectionState.Connecting) {
                                "Loading conversations…"
                            } else {
                                "No conversations yet"
                            },
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Warm rounded attention card when any session awaits approval or failed
                    if (attentionThreads.isNotEmpty()) {
                        item(key = "needs_you") {
                            VerreCard(
                                backgroundColor = c.attentionTint,
                                borderColor = c.attentionBorder,
                                cornerRadius = 20.dp,
                                padding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(c.attentionDot),
                                    )
                                    Text(
                                        text = "Needs attention (${attentionThreads.size})",
                                        style = VerreType.section,
                                        color = c.attention,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    attentionThreads.forEach { item ->
                                        Surface(
                                            color = c.card,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(0.5.dp, c.attentionBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onOpenThread(item.id) },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = item.title.ifBlank { "Untitled conversation" },
                                                        style = VerreType.rowTitle,
                                                        color = c.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = if (item.status == FfiThreadStatus.AWAITING_INPUT) {
                                                            "Waiting for approval or reply"
                                                        } else {
                                                            "Run failed · tap to inspect"
                                                        },
                                                        style = VerreType.caption,
                                                        color = c.attention,
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(c.subtle)
                                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                                ) {
                                                    Text(
                                                        text = item.agentId,
                                                        style = VerreType.monoSmall,
                                                        color = c.ink2,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pinned section when present
                    if (pinnedThreads.isNotEmpty()) {
                        item(key = "hdr_pinned") {
                            SectionLabel(text = "Pinned")
                        }
                        items(pinnedThreads, key = { it.id }) { thread ->
                            ThreadCard(
                                thread = thread,
                                snippetOverride = null,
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
                            item(key = "hdr_recent") {
                                SectionLabel(text = "Recent", topPadding = 4.dp)
                            }
                        }
                    }

                    // Individual rounded cards for each conversation
                    items(recentThreads, key = { it.id }) { thread ->
                        ThreadCard(
                            thread = thread,
                            snippetOverride = null,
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

    if (showNewThreadSheet) {
        NewThreadSheet(
            agents = uiState.agents.filter { it.installed },
            projects = visibleProjects,
            initialProjectPath = selectedProjectPath,
            sessionManager = sessionManager,
            onDismiss = { showNewThreadSheet = false },
            onStarted = { threadId ->
                showNewThreadSheet = false
                onOpenThread(threadId)
            },
        )
    }
}

@Composable
private fun SectionLabel(
    text: String,
    topPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    Text(
        text = text,
        style = VerreType.section,
        color = VerrePalette.colors.ink3,
        modifier = Modifier.padding(start = 6.dp, top = topPadding, bottom = 2.dp),
    )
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
private fun ThreadCard(
    thread: FfiThreadSummary,
    snippetOverride: String?,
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
        label = "threadCardScale",
    )

    val cardShape = RoundedCornerShape(20.dp)
    val dotColor = when (thread.status) {
        FfiThreadStatus.RUNNING -> c.control
        FfiThreadStatus.AWAITING_INPUT -> c.attentionDot
        FfiThreadStatus.ERROR -> c.danger
        FfiThreadStatus.IDLE -> if (thread.live) c.online else Color.Transparent
    }
    val cardBorder = when (thread.status) {
        FfiThreadStatus.AWAITING_INPUT -> c.attentionBorder
        FfiThreadStatus.ERROR -> c.dangerBorder
        else -> c.lineSubtle
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(cardShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                ),
            shape = cardShape,
            color = c.card,
            border = BorderStroke(0.5.dp, cardBorder),
            shadowElevation = if (c.isDark) 0.dp else 0.75.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // Rounded-square agent monogram badge with status dot overlay
                Box(modifier = Modifier.size(38.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.subtle)
                            .border(0.5.dp, c.lineSubtle, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = agentMonogram(thread.agentId),
                            color = c.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (dotColor != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(c.card)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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
                            style = VerreType.rowTitle,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatRelativeTime(thread.updatedAt),
                            style = VerreType.caption.tabular,
                            color = c.faint,
                        )
                    }

                    val secondary = snippetOverride ?: thread.preview
                    if (!secondary.isNullOrBlank()) {
                        Text(
                            text = secondary,
                            style = VerreType.facts,
                            color = c.ink2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Rounded metadata pill strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.subtle)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = thread.agentId,
                                style = VerreType.monoSmall,
                                color = c.ink2,
                            )
                        }

                        thread.cwd?.substringAfterLast('/')?.substringAfterLast('\\')?.let { folder ->
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(c.subtle)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = c.faint,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = folder,
                                    style = VerreType.caption,
                                    color = c.ink2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        when (thread.status) {
                            FfiThreadStatus.RUNNING -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.controlTint)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "Running",
                                        style = VerreType.caption,
                                        color = c.control,
                                    )
                                }
                            }
                            FfiThreadStatus.AWAITING_INPUT -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.attentionTint)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "Needs input",
                                        style = VerreType.caption,
                                        color = c.attention,
                                    )
                                }
                            }
                            FfiThreadStatus.ERROR -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.dangerTint)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "Failed",
                                        style = VerreType.caption,
                                        color = c.danger,
                                    )
                                }
                            }
                            FfiThreadStatus.IDLE -> Unit
                        }
                    }
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = c.card,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (thread.pinned) "Unpin" else "Pin",
                        style = VerreType.body,
                        color = c.ink,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Archive",
                        style = VerreType.body,
                        color = c.ink2,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onArchive()
                },
            )
        }
    }
}

private fun agentMonogram(agentId: String): String {
    val clean = agentId.trim()
    if (clean.isEmpty()) return "A"
    return when (clean.lowercase()) {
        "claude" -> "C"
        "codex" -> "X"
        "antigravity" -> "A"
        "devin" -> "D"
        "kiro" -> "K"
        else -> clean.first().uppercaseChar().toString()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewThreadSheet(
    agents: List<FfiAgentInfo>,
    projects: List<FfiProject>,
    initialProjectPath: String?,
    sessionManager: VerreSessionManager,
    onDismiss: () -> Unit,
    onStarted: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var selectedAgentId by remember(agents) { mutableStateOf(agents.firstOrNull()?.id.orEmpty()) }
    var selectedCwd by remember(initialProjectPath) { mutableStateOf(initialProjectPath.orEmpty()) }
    var promptText by remember { mutableStateOf("") }
    var options by remember { mutableStateOf<List<FfiConfigOption>>(emptyList()) }
    val selectedOptionValues = remember { mutableStateMapOf<String, String>() }
    var activePickerOption by remember { mutableStateOf<FfiConfigOption?>(null) }
    var starting by remember { mutableStateOf(false) }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.card,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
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
                        VerrePill(
                            label = agent.name,
                            selected = selectedAgentId == agent.id,
                            onClick = { selectedAgentId = agent.id },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                VerrePill(
                    label = "Quick chat",
                    selected = selectedCwd.isEmpty(),
                    onClick = { selectedCwd = "" },
                )
                projects.forEach { proj ->
                    VerrePill(
                        label = proj.name,
                        selected = selectedCwd == proj.path,
                        onClick = { selectedCwd = proj.path },
                    )
                }
            }

            if (options.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                maxLines = 6,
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
}

internal fun optionSlotRank(category: FfiConfigCategory): Int = when (category) {
    FfiConfigCategory.MODEL -> 0
    FfiConfigCategory.THOUGHT_LEVEL -> 1
    FfiConfigCategory.MODE -> 2
    FfiConfigCategory.OTHER -> 3
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "now"
        diffSec < 3600 -> "${diffSec / 60}m"
        diffSec < 86400 -> "${diffSec / 3600}h"
        else -> "${diffSec / 86400}d"
    }
}
