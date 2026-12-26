package dev.verre.mobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.SavedHost
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiSearchHit
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlin.math.roundToInt

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/sidebar.rs`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerreSidebar(
    hosts: List<SavedHost>,
    activeHost: SavedHost?,
    connection: FfiConnectionState,
    canManageHost: Boolean,
    agents: List<FfiAgentInfo>,
    projects: List<FfiProject>,
    quickChatDirs: List<String>,
    collapsedProjects: Set<String>,
    threads: List<FfiThreadSummary>,
    unreadThreads: Set<String>,
    attachingThreads: Set<String>,
    activeThreadId: String?,
    searchOpen: Boolean,
    searchQuery: String,
    searchHits: List<FfiSearchHit>?,
    showArchived: Boolean,
    showCollapseButton: Boolean = true,
    onCollapseSidebar: () -> Unit,
    onSearchOpenChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSearchClear: () -> Unit,
    onToggleShowArchived: () -> Unit,
    onToggleProjectCollapsed: (String) -> Unit,
    onNewThread: (String?) -> Unit,
    onSelectThread: (String) -> Unit,
    onTogglePinThread: (String, Boolean) -> Unit,
    onToggleArchiveThread: (String, Boolean) -> Unit,
    onToggleUnreadThread: (String, Boolean) -> Unit,
    onAttachThread: (String) -> Unit,
    onCopyThreadMarkdown: (FfiThreadSummary) -> Unit,
    onCopySessionId: (String) -> Unit,
    onDeleteThread: (FfiThreadSummary) -> Unit,
    onTogglePinProject: (String, Boolean) -> Unit,
    onArchiveProjectThreads: (String) -> Unit,
    onRemoveProject: (FfiProject) -> Unit,
    onAddProject: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHosts: () -> Unit,
    onSwitchHost: (SavedHost) -> Unit,
    onReconnect: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val connected = connection is FfiConnectionState.Connected
    val nowMs = remember(threads.size, activeThreadId) { System.currentTimeMillis() }

    val hiddenKeys = remember(projects) {
        projects.filter { it.hidden }.map { normalizePath(it.path) }.toSet()
    }
    val visibleProjects = remember(projects, quickChatDirs) {
        projects
            .filter { !it.hidden && !isQuickChat(it.path, quickChatDirs) }
            .sortedByDescending { it.pinned }
    }
    val projectKeySet = remember(visibleProjects) {
        visibleProjects.map { normalizePath(it.path) }.toSet()
    }
    val rootThreads = remember(threads, showArchived, hiddenKeys) {
        threads
            .filter { !it.internal && it.parentThreadId == null }
            .filter { showArchived || !it.archived }
            .filter { th -> th.cwd?.let { normalizePath(it) !in hiddenKeys } ?: true }
    }
    val archivedCount = remember(threads) {
        threads.count { !it.internal && it.parentThreadId == null && it.archived }
    }

    val (pinnedThreads, byProject, quickThreads) = remember(rootThreads, quickChatDirs, projectKeySet) {
        val pinned = mutableListOf<FfiThreadSummary>()
        val projMap = HashMap<String, MutableList<FfiThreadSummary>>()
        val quick = mutableListOf<FfiThreadSummary>()
        for (th in rootThreads) {
            if (th.pinned) {
                pinned.add(th)
                continue
            }
            val cwd = th.cwd
            if (isQuickChat(cwd, quickChatDirs)) {
                quick.add(th)
            } else if (cwd != null) {
                val key = normalizePath(cwd)
                if (key in projectKeySet) {
                    projMap.getOrPut(key) { mutableListOf() }.add(th)
                } else {
                    quick.add(th)
                }
            } else {
                quick.add(th)
            }
        }
        Triple(pinned, projMap, quick)
    }

    // Kettu-inspired "Needs you" top attention list & live activity counters
    val needsAttentionThreads = remember(rootThreads) {
        rootThreads
            .filter {
                !it.archived && (
                    it.status == FfiThreadStatus.AWAITING_INPUT ||
                        it.openQuestion ||
                        it.status == FfiThreadStatus.ERROR
                    )
            }
            .sortedByDescending { it.updatedAt }
    }
    val runningCount = remember(rootThreads) {
        rootThreads.count { !it.archived && it.status == FfiThreadStatus.RUNNING }
    }
    val projectNameByKey = remember(visibleProjects) {
        visibleProjects.associate { normalizePath(it.path) to it.name }
    }
    var openedSwipeKey by remember { mutableStateOf<String?>(null) }
    var expandedAllProjects by remember { mutableStateOf<Set<String>>(emptySet()) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && openedSwipeKey != null) {
            openedSwipeKey = null
        }
    }

    val isPhoneHome = !showCollapseButton

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(c.sidebarBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Integrated top bar matching Verre desktop + Manage hosts button (adapts to system font scale)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 14.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VerreLensMark(size = 18.dp)
            Text(
                text = "Verre",
                style = VerreType.title,
                color = c.foreground,
            )
            Spacer(Modifier.weight(1f))
            VerreButton(
                text = s.headerManageHosts,
                onClick = onOpenHosts,
                icon = Icons.Outlined.Dns,
                variant = VerreButtonVariant.Ghost,
                small = true,
            )
            if (showCollapseButton) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(VerreRadius.sm))
                        .clickable(onClick = onCollapseSidebar),
                    contentAlignment = Alignment.Center,
                ) {
                    VerreDrawerIcon(size = 18.dp, tint = c.mutedForeground)
                }
            }
        }

        // Live status summary strip on mobile home (online dot + running / waiting pills)
        if (activeHost != null && (runningCount > 0 || needsAttentionThreads.isNotEmpty() || !connected)) {
            val statusDot = when (connection) {
                is FfiConnectionState.Connected -> c.success
                is FfiConnectionState.Connecting, is FfiConnectionState.Reconnecting -> c.warning
                is FfiConnectionState.Unauthorized -> c.danger
                is FfiConnectionState.Disconnected -> c.mutedForeground
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!connected) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.warningBg)
                            .border(1.dp, c.warningBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onReconnect)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(statusDot))
                        Text(
                            text = when (connection) {
                                is FfiConnectionState.Connecting, is FfiConnectionState.Reconnecting -> s.actionLoading
                                else -> s.actionReconnect
                            },
                            style = VerreType.xs,
                            color = c.warningFg,
                        )
                    }
                }
                if (needsAttentionThreads.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.warningBg)
                            .border(1.dp, c.warningBorder, RoundedCornerShape(999.dp))
                            .clickable {
                                openedSwipeKey = null
                                onSelectThread(needsAttentionThreads.first().id)
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(c.warning))
                        Text(
                            text = s.sidebarWaitingCount(needsAttentionThreads.size),
                            style = VerreType.xs.tabular,
                            color = c.warningFg,
                        )
                    }
                }
                if (runningCount > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.infoBg)
                            .border(1.dp, c.infoBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        VerreSpinner(size = 10.dp, color = c.accent)
                        Text(
                            text = s.sidebarRunningCount(runningCount),
                            style = VerreType.xs.tabular,
                            color = c.accent,
                        )
                    }
                }
            }
        }

        // Calm Search + New chat action row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (searchOpen || searchQuery.isNotEmpty()) {
                VerreTextField(
                    value = searchQuery,
                    onValueChange = { next ->
                        onSearchQueryChange(next)
                        if (next.isBlank()) onSearchClear()
                    },
                    placeholder = s.sidebarSearchPlaceholder,
                    leadingIcon = Icons.Outlined.Search,
                    clearable = true,
                    imeAction = ImeAction.Search,
                    onSubmit = {
                        val q = searchQuery.trim()
                        if (q.isEmpty()) {
                            onSearchOpenChange(false)
                            onSearchClear()
                        } else {
                            onSearchSubmit(q)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                VerreIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = s.actionClose,
                    onClick = {
                        onSearchOpenChange(false)
                        onSearchClear()
                    },
                    size = 38.dp,
                    iconSize = 18.dp,
                )
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface.copy(alpha = if (c.isDark) 0.55f else 0.85f))
                        .border(1.dp, c.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable { onSearchOpenChange(true) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = c.mutedForeground,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = s.sidebarSearch,
                        style = VerreType.body,
                        color = c.mutedForeground,
                    )
                }
                if (!isPhoneHome) {
                    VerreIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = s.sidebarNewChat,
                        onClick = { onNewThread(null) },
                        enabled = connected,
                        size = 38.dp,
                        iconSize = 19.dp,
                    )
                }
            }
        }

        // Scrollable Projects + Quick Chats area with optional mobile thumb-zone New Chat FAB
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
            if (searchHits != null) {
                item(key = "search-header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = s.sidebarSearchResults(searchHits.size),
                            style = VerreType.sm,
                            color = c.mutedForeground,
                            modifier = Modifier.weight(1f),
                        )
                        VerreButton(
                            text = s.actionClear,
                            onClick = {
                                onSearchOpenChange(false)
                                onSearchClear()
                            },
                            variant = VerreButtonVariant.Ghost,
                            small = true,
                        )
                    }
                }
                if (searchHits.isEmpty()) {
                    item(key = "search-empty") {
                        Text(
                            text = s.sidebarNoMatches,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else {
                    items(searchHits, key = { "hit:${it.thread.id}" }) { hit ->
                        SidebarThreadRow(
                            thread = hit.thread,
                            selected = activeThreadId == hit.thread.id,
                            unread = hit.thread.id in unreadThreads,
                            attaching = hit.thread.id in attachingThreads,
                            nowMs = nowMs,
                            snippet = stripMarkTags(hit.snippet),
                            agents = agents,
                            canManageHost = canManageHost,
                            swipeKey = "hit:${hit.thread.id}",
                            openedSwipeKey = openedSwipeKey,
                            onOpenedSwipeKeyChange = { openedSwipeKey = it },
                            onSelect = { onSelectThread(hit.thread.id) },
                            onToggleUnread = { onToggleUnreadThread(hit.thread.id, hit.thread.id !in unreadThreads) },
                            onTogglePin = { onTogglePinThread(hit.thread.id, !hit.thread.pinned) },
                            onToggleArchive = { onToggleArchiveThread(hit.thread.id, !hit.thread.archived) },
                            onAttach = { onAttachThread(hit.thread.id) },
                            onCopyMarkdown = { onCopyThreadMarkdown(hit.thread) },
                            onCopySessionId = { onCopySessionId(hit.thread.nativeId) },
                            onDelete = { onDeleteThread(hit.thread) },
                        )
                    }
                }
            } else if (activeHost == null) {
                item(key = "no-host") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = s.sidebarEmptyNoHost,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                        )
                        VerreButton(
                            text = s.welcomeCta,
                            onClick = onOpenHosts,
                            icon = Icons.Outlined.Link,
                            variant = VerreButtonVariant.Primary,
                            small = true,
                        )
                    }
                }
            } else {
                // Kettu-inspired "Needs you" section (approvals, open questions, errors surfaced first)
                if (needsAttentionThreads.isNotEmpty()) {
                    item(key = "sec-needs-attention") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(c.warning))
                            Text(
                                text = s.sidebarNeedsAttention,
                                style = VerreType.smMedium,
                                color = c.warningFg,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = needsAttentionThreads.size.toString(),
                                style = VerreType.xs.tabular,
                                color = c.warningFg,
                            )
                        }
                    }
                    items(needsAttentionThreads, key = { "attn:${it.id}" }) { th ->
                        val isError = th.status == FfiThreadStatus.ERROR
                        val projLabel = th.cwd?.let { cwd ->
                            if (isQuickChat(cwd, quickChatDirs)) s.sidebarQuickChats
                            else projectNameByKey[normalizePath(cwd)] ?: shortPath(cwd)
                        } ?: s.sidebarQuickChats
                        val cardBg = if (isError) c.dangerBg else c.warningBg
                        val cardBorder = if (isError) c.dangerBorder else c.warningBorder
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cardBg)
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    openedSwipeKey = null
                                    onSelectThread(th.id)
                                }
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (isError) c.danger else c.warning,
                                modifier = Modifier.size(19.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = th.title.trim().ifEmpty { s.sidebarUntitled },
                                    style = VerreType.bodyMedium,
                                    color = c.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$projLabel · ${if (isError) s.statusError else s.statusAwaitingInput}",
                                    style = VerreType.xs,
                                    color = if (isError) c.danger else c.warningFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatRelativeTime(th.updatedAt, nowMs, s.isZh),
                                style = VerreType.xs.tabular,
                                color = c.mutedForeground,
                            )
                        }
                    }
                }

                // Pinned section
                if (pinnedThreads.isNotEmpty()) {
                    item(key = "sec-pinned") {
                        Text(
                            text = s.sidebarPinned,
                            style = VerreType.smMedium,
                            color = c.mutedForeground,
                            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                        )
                    }
                    items(pinnedThreads, key = { "pin:${it.id}" }) { th ->
                        SidebarThreadRow(
                            thread = th,
                            selected = activeThreadId == th.id,
                            unread = th.id in unreadThreads,
                            attaching = th.id in attachingThreads,
                            nowMs = nowMs,
                            snippet = null,
                            agents = agents,
                            canManageHost = canManageHost,
                            swipeKey = "pin:${th.id}",
                            openedSwipeKey = openedSwipeKey,
                            onOpenedSwipeKeyChange = { openedSwipeKey = it },
                            onSelect = { onSelectThread(th.id) },
                            onToggleUnread = { onToggleUnreadThread(th.id, th.id !in unreadThreads) },
                            onTogglePin = { onTogglePinThread(th.id, !th.pinned) },
                            onToggleArchive = { onToggleArchiveThread(th.id, !th.archived) },
                            onAttach = { onAttachThread(th.id) },
                            onCopyMarkdown = { onCopyThreadMarkdown(th) },
                            onCopySessionId = { onCopySessionId(th.nativeId) },
                            onDelete = { onDeleteThread(th) },
                        )
                    }
                }

                // Section 1: Projects
                item(key = "sec-projects") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 2.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = s.sidebarProjects,
                            style = VerreType.smMedium,
                            color = c.mutedForeground,
                            modifier = Modifier.weight(1f),
                        )
                        if (archivedCount > 0) {
                            VerreIconButton(
                                icon = Icons.Outlined.FilterList,
                                contentDescription = if (showArchived) s.sidebarHideArchived(archivedCount) else s.sidebarShowArchived(archivedCount),
                                onClick = onToggleShowArchived,
                                active = showArchived,
                                size = 26.dp,
                                iconSize = 15.dp,
                            )
                        }
                        VerreIconButton(
                            icon = Icons.Outlined.CreateNewFolder,
                            contentDescription = s.sidebarAddProject,
                            onClick = onAddProject,
                            enabled = connected,
                            size = 26.dp,
                            iconSize = 15.dp,
                        )
                    }
                }

                if (visibleProjects.isEmpty()) {
                    item(key = "no-projects") {
                        Text(
                            text = s.sidebarNoProjects,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    for (proj in visibleProjects) {
                        val key = normalizePath(proj.path)
                        val collapsed = key in collapsedProjects
                        val projThreads = byProject[key].orEmpty()
                        val hasAttention = projThreads.any {
                            it.status == FfiThreadStatus.AWAITING_INPUT || it.openQuestion || it.status == FfiThreadStatus.ERROR
                        }
                        val hasRunning = projThreads.any { it.status == FfiThreadStatus.RUNNING }
                        val showAll = key in expandedAllProjects
                        val previewLimit = 5
                        val visibleProjThreads = if (showAll || projThreads.size <= previewLimit) {
                            projThreads
                        } else {
                            val head = projThreads.take(previewLimit).toMutableList()
                            val headIds = head.mapTo(HashSet()) { it.id }
                            for (th in projThreads.drop(previewLimit)) {
                                if (th.id == activeThreadId ||
                                    th.status == FfiThreadStatus.RUNNING ||
                                    th.status == FfiThreadStatus.AWAITING_INPUT ||
                                    th.openQuestion
                                ) {
                                    if (headIds.add(th.id)) head.add(th)
                                }
                            }
                            head
                        }
                        val hiddenThreadCount = (projThreads.size - visibleProjThreads.size).coerceAtLeast(0)

                        item(key = "proj:${proj.path}") {
                            SidebarProjectRow(
                                project = proj,
                                collapsed = collapsed,
                                threadCount = projThreads.size,
                                hasAttention = hasAttention,
                                hasRunning = hasRunning,
                                connected = connected,
                                onToggleCollapsed = {
                                    openedSwipeKey = null
                                    onToggleProjectCollapsed(key)
                                },
                                onNewThread = { onNewThread(proj.path) },
                                onTogglePin = { onTogglePinProject(proj.path, !proj.pinned) },
                                onArchiveAll = { onArchiveProjectThreads(proj.path) },
                                onRemoveProject = { onRemoveProject(proj) },
                            )
                        }
                        if (!collapsed) {
                            items(visibleProjThreads, key = { "pth:${it.id}" }) { th ->
                                Box(modifier = Modifier.padding(start = 12.dp)) {
                                    SidebarThreadRow(
                                        thread = th,
                                        selected = activeThreadId == th.id,
                                        unread = th.id in unreadThreads,
                                        attaching = th.id in attachingThreads,
                                        nowMs = nowMs,
                                        snippet = null,
                                        agents = agents,
                                        canManageHost = canManageHost,
                                        swipeKey = "pth:${th.id}",
                                        openedSwipeKey = openedSwipeKey,
                                        onOpenedSwipeKeyChange = { openedSwipeKey = it },
                                        onSelect = { onSelectThread(th.id) },
                                        onToggleUnread = { onToggleUnreadThread(th.id, th.id !in unreadThreads) },
                                        onTogglePin = { onTogglePinThread(th.id, !th.pinned) },
                                        onToggleArchive = { onToggleArchiveThread(th.id, !th.archived) },
                                        onAttach = { onAttachThread(th.id) },
                                        onCopyMarkdown = { onCopyThreadMarkdown(th) },
                                        onCopySessionId = { onCopySessionId(th.nativeId) },
                                        onDelete = { onDeleteThread(th) },
                                    )
                                }
                            }
                            if (hiddenThreadCount > 0 || (showAll && projThreads.size > previewLimit)) {
                                item(key = "pmore:${proj.path}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, top = 1.dp, bottom = 4.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                expandedAllProjects = if (showAll) expandedAllProjects - key else expandedAllProjects + key
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = if (showAll) s.sidebarShowLess else s.sidebarShowMoreThreads(hiddenThreadCount),
                                            style = VerreType.xs.copy(fontWeight = FontWeight.Medium),
                                            color = c.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Quick chats
                item(key = "sec-quick") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 2.dp, top = 12.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = s.sidebarQuickChats,
                            style = VerreType.smMedium,
                            color = c.mutedForeground,
                            modifier = Modifier.weight(1f),
                        )
                        if (quickThreads.isNotEmpty()) {
                            Text(
                                text = quickThreads.size.toString(),
                                style = VerreType.sm.tabular,
                                color = c.mutedForeground,
                            )
                        }
                        VerreIconButton(
                            icon = Icons.Outlined.Edit,
                            contentDescription = s.sidebarNewChat,
                            onClick = { onNewThread(null) },
                            enabled = connected,
                            size = 26.dp,
                            iconSize = 15.dp,
                        )
                    }
                }

                if (quickThreads.isEmpty() && visibleProjects.isEmpty()) {
                    item(key = "empty-threads") {
                        Text(
                            text = s.sidebarEmptyThreads,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    items(quickThreads, key = { "qth:${it.id}" }) { th ->
                        SidebarThreadRow(
                            thread = th,
                            selected = activeThreadId == th.id,
                            unread = th.id in unreadThreads,
                            attaching = th.id in attachingThreads,
                            nowMs = nowMs,
                            snippet = null,
                            agents = agents,
                            canManageHost = canManageHost,
                            swipeKey = "qth:${th.id}",
                            openedSwipeKey = openedSwipeKey,
                            onOpenedSwipeKeyChange = { openedSwipeKey = it },
                            onSelect = { onSelectThread(th.id) },
                            onToggleUnread = { onToggleUnreadThread(th.id, th.id !in unreadThreads) },
                            onTogglePin = { onTogglePinThread(th.id, !th.pinned) },
                            onToggleArchive = { onToggleArchiveThread(th.id, !th.archived) },
                            onAttach = { onAttachThread(th.id) },
                            onCopyMarkdown = { onCopyThreadMarkdown(th) },
                            onCopySessionId = { onCopySessionId(th.nativeId) },
                            onDelete = { onDeleteThread(th) },
                        )
                    }
                }

                item(key = "bottom-pad") { Spacer(Modifier.height(if (isPhoneHome) 76.dp else 14.dp)) }
            }
        }

            // Thumb-zone floating New Chat pill on phone home screen
            if (isPhoneHome && activeHost != null && connected) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 12.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = c.accent,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .clickable {
                                openedSwipeKey = null
                                onNewThread(null)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = s.sidebarNewChat,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = s.sidebarNewChat,
                            style = VerreType.smMedium,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        // Bottom footer bar (adapts to system font scale)
        HorizontalDivider(color = c.border.copy(alpha = 0.6f), thickness = 0.5.dp)
        SidebarFooter(
            hosts = hosts,
            activeHost = activeHost,
            connection = connection,
            agents = agents,
            onOpenSettings = onOpenSettings,
            onOpenHosts = onOpenHosts,
            onSwitchHost = onSwitchHost,
            onReconnect = onReconnect,
            onRefresh = onRefresh,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SidebarProjectRow(
    project: FfiProject,
    collapsed: Boolean,
    threadCount: Int,
    hasAttention: Boolean,
    hasRunning: Boolean,
    connected: Boolean,
    onToggleCollapsed: () -> Unit,
    onNewThread: () -> Unit,
    onTogglePin: () -> Unit,
    onArchiveAll: () -> Unit,
    onRemoveProject: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (collapsed) -90f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "project_chevron",
    )

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = onToggleCollapsed,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(start = 6.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = c.mutedForeground,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
            if (project.exists) {
                VerreProjectMonogram(name = project.name, size = 18.dp)
            } else {
                Icon(
                    imageVector = if (collapsed) Icons.Outlined.Folder else Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = c.mutedForeground,
                    modifier = Modifier.size(17.dp),
                )
            }
            Text(
                text = project.name,
                style = VerreType.bodyMedium,
                color = c.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (collapsed && (hasAttention || hasRunning)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (hasAttention) c.warning else c.accent),
                )
            }
            if (project.pinned) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = null,
                    tint = c.mutedForeground,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = threadCount.toString(),
                style = VerreType.sm.tabular,
                color = c.mutedForeground,
            )
            VerreIconButton(
                icon = Icons.Outlined.MoreHoriz,
                contentDescription = s.headerMoreTooltip,
                onClick = { menuOpen = true },
                size = 32.dp,
                iconSize = 17.dp,
            )
            VerreIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = s.sidebarNewChat,
                onClick = onNewThread,
                enabled = connected,
                size = 32.dp,
                iconSize = 18.dp,
            )
        }
    }

    if (menuOpen) {
        VerreBottomSheet(
            title = project.name,
            subtitle = project.path,
            onDismiss = { menuOpen = false },
        ) {
            VerreSheetActionRow(
                title = s.sidebarNewChat,
                icon = Icons.Outlined.Edit,
                enabled = connected,
                onClick = {
                    menuOpen = false
                    onNewThread()
                },
            )
            VerreSheetActionRow(
                title = if (project.pinned) s.sidebarUnpinProject else s.sidebarPinProject,
                icon = Icons.Outlined.PushPin,
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            if (threadCount > 0) {
                VerreSheetActionRow(
                    title = s.sidebarArchiveAllProject,
                    icon = Icons.Outlined.Archive,
                    onClick = {
                        menuOpen = false
                        onArchiveAll()
                    },
                )
            }
            HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
            VerreSheetActionRow(
                title = s.sidebarRemoveProject,
                icon = Icons.Outlined.Delete,
                danger = true,
                onClick = {
                    menuOpen = false
                    onRemoveProject()
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SidebarThreadRow(
    thread: FfiThreadSummary,
    selected: Boolean,
    unread: Boolean,
    attaching: Boolean,
    nowMs: Long,
    snippet: String?,
    agents: List<FfiAgentInfo>,
    canManageHost: Boolean,
    swipeKey: String,
    openedSwipeKey: String?,
    onOpenedSwipeKeyChange: (String?) -> Unit,
    onSelect: () -> Unit,
    onToggleUnread: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onAttach: () -> Unit,
    onCopyMarkdown: () -> Unit,
    onCopySessionId: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    val agentInfo = remember(agents, thread.agentId) {
        agents.firstOrNull { it.id == thread.agentId }
    }
    val agentCanDelete = agentInfo?.nativeDelete == true
    val needsInput = thread.status == FfiThreadStatus.AWAITING_INPUT || thread.openQuestion
    val displayTitle = thread.title.trim().ifEmpty { s.sidebarUntitled }

    val swipeActions = buildList {
        if (!thread.archived) {
            add(
                VerreSwipeAction(
                    icon = if (unread) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                    label = if (unread) s.threadMarkRead else s.threadMarkUnread,
                    backgroundColor = c.accent,
                    onClick = onToggleUnread,
                ),
            )
        }
        add(
            VerreSwipeAction(
                icon = Icons.Outlined.PushPin,
                label = if (thread.pinned) s.headerUnpin else s.headerPin,
                backgroundColor = c.warning,
                onClick = onTogglePin,
            ),
        )
        add(
            VerreSwipeAction(
                icon = Icons.Outlined.Archive,
                label = if (thread.archived) s.headerRestore else s.headerArchive,
                backgroundColor = c.mutedForeground,
                onClick = onToggleArchive,
            ),
        )
    }

    VerreSwipeRevealRow(
        itemKey = swipeKey,
        openedKey = openedSwipeKey,
        onOpenedKeyChange = onOpenedSwipeKeyChange,
        trailingActions = swipeActions,
        rowBackground = c.sidebarBg,
    ) { isRevealed, close ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (selected) c.sidebarRowActive else Color.Transparent)
                .combinedClickable(
                    onClick = {
                        if (isRevealed || openedSwipeKey != null) {
                            close()
                            onOpenedSwipeKeyChange(null)
                        } else {
                            onSelect()
                        }
                    },
                    onLongClick = {
                        close()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                when {
                    attaching || thread.status == FfiThreadStatus.RUNNING -> VerreSpinner(size = 16.dp, color = c.accent)
                    needsInput -> Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = c.warning,
                        modifier = Modifier.size(18.dp),
                    )
                    thread.status == FfiThreadStatus.ERROR -> Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = c.danger,
                        modifier = Modifier.size(18.dp),
                    )
                    else -> VerreAgentBadge(agentId = thread.agentId, size = 18.dp)
                }

                Text(
                    text = displayTitle,
                    style = if (selected || unread) VerreType.bodyMedium else VerreType.body,
                    color = c.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (unread && !needsInput && thread.status == FfiThreadStatus.IDLE) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                    )
                }

                Text(
                    text = formatRelativeTime(thread.updatedAt, nowMs, s.isZh),
                    style = VerreType.sm.tabular,
                    color = c.mutedForeground,
                )
            }

            if (!snippet.isNullOrBlank()) {
                Text(
                    text = snippet,
                    style = VerreType.sm,
                    color = c.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (menuOpen) {
        val relTime = formatRelativeTime(thread.updatedAt, nowMs, s.isZh)
        VerreBottomSheet(
            title = displayTitle,
            subtitle = "${agentInfo?.name ?: thread.agentId} · $relTime",
            onDismiss = { menuOpen = false },
        ) {
            if (!thread.archived) {
                VerreSheetActionRow(
                    title = if (unread) s.threadMarkRead else s.threadMarkUnread,
                    icon = if (unread) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                    onClick = {
                        menuOpen = false
                        onToggleUnread()
                    },
                )
            }
            VerreSheetActionRow(
                title = if (thread.pinned) s.headerUnpin else s.headerPin,
                icon = Icons.Outlined.PushPin,
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            VerreSheetActionRow(
                title = if (thread.archived) s.headerRestore else s.headerArchive,
                icon = Icons.Outlined.Archive,
                onClick = {
                    menuOpen = false
                    onToggleArchive()
                },
            )
            if (!thread.live && thread.resumable && !thread.archived) {
                VerreSheetActionRow(
                    title = if (attaching) s.threadResumingSession else s.threadResumeSession,
                    icon = Icons.Outlined.PlayArrow,
                    enabled = !attaching,
                    onClick = {
                        menuOpen = false
                        onAttach()
                    },
                )
            }
            HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
            VerreSheetActionRow(
                title = s.threadCopyMarkdown,
                icon = Icons.Outlined.ContentCopy,
                onClick = {
                    menuOpen = false
                    onCopyMarkdown()
                },
            )
            VerreSheetActionRow(
                title = s.threadCopyId,
                icon = Icons.Outlined.ContentCopy,
                onClick = {
                    menuOpen = false
                    onCopySessionId()
                },
            )
            if (canManageHost && agentCanDelete) {
                HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                VerreSheetActionRow(
                    title = s.threadDelete,
                    icon = Icons.Outlined.Delete,
                    danger = true,
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun SidebarFooter(
    hosts: List<SavedHost>,
    activeHost: SavedHost?,
    connection: FfiConnectionState,
    agents: List<FfiAgentInfo>,
    onOpenSettings: () -> Unit,
    onOpenHosts: () -> Unit,
    onSwitchHost: (SavedHost) -> Unit,
    onReconnect: () -> Unit,
    onRefresh: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var usageOpen by remember { mutableStateOf(false) }
    var hostSwitchOpen by remember { mutableStateOf(false) }

    val dotColor = when (connection) {
        is FfiConnectionState.Connected -> c.success
        is FfiConnectionState.Connecting, is FfiConnectionState.Reconnecting -> c.warning
        is FfiConnectionState.Unauthorized -> c.danger
        is FfiConnectionState.Disconnected -> c.mutedForeground
    }
    val needsReconnect = connection is FfiConnectionState.Reconnecting ||
        connection is FfiConnectionState.Disconnected ||
        connection is FfiConnectionState.Unauthorized

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        VerreIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = s.sidebarTooltipSettings,
            onClick = onOpenSettings,
            size = 38.dp,
            iconSize = 19.dp,
        )

        VerreIconButton(
            icon = Icons.Outlined.Schedule,
            contentDescription = s.sidebarUsageTooltip,
            onClick = { usageOpen = true },
            size = 38.dp,
            iconSize = 19.dp,
        )

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier
                .widthIn(max = 160.dp)
                .clip(RoundedCornerShape(VerreRadius.sm))
                .clickable {
                    if (hosts.size > 1) hostSwitchOpen = true else onOpenHosts()
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = activeHost?.displayName ?: s.sidebarNoHost,
                style = VerreType.sm,
                color = c.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hosts.size > 1) {
                Icon(
                    imageVector = Icons.Rounded.UnfoldMore,
                    contentDescription = s.sidebarHostsTooltip,
                    tint = c.mutedForeground,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        if (activeHost != null) {
            VerreIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = if (needsReconnect) s.sidebarTooltipReconnect else s.sidebarTooltipRefresh,
                onClick = if (needsReconnect) onReconnect else onRefresh,
                size = 38.dp,
                iconSize = 19.dp,
            )
        }
    }

    if (usageOpen) {
        val nowMs = remember(usageOpen, agents) { System.currentTimeMillis() }
        val withLimits = agents.filter { it.rateLimits.isNotEmpty() }
        VerreBottomSheet(
            title = s.sidebarUsageTooltip,
            trailing = if (withLimits.isNotEmpty()) {
                { VerreBadge(text = withLimits.size.toString()) }
            } else null,
            onDismiss = { usageOpen = false },
        ) {
            if (withLimits.isEmpty()) {
                Text(
                    text = s.sidebarNoRateLimits,
                    style = VerreType.sm,
                    color = c.mutedForeground,
                    modifier = Modifier.padding(12.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    withLimits.forEachIndexed { idx, agent ->
                        if (idx > 0) HorizontalDivider(color = c.border)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VerreAgentBadge(agentId = agent.id, size = 18.dp)
                                Text(agent.name, style = VerreType.bodyMedium, color = c.foreground, modifier = Modifier.weight(1f))
                                val ageText = formatSnapshotAge(agent.rateLimitsUpdatedAt, nowMs, s)
                                if (ageText != null) {
                                    Text(ageText, style = VerreType.xs, color = c.mutedForeground)
                                }
                            }
                            for (rl in agent.rateLimits) {
                                val used = rl.usedPercent.coerceIn(0.0, 100.0)
                                val usedInt = used.roundToInt()
                                val remaining = (100.0 - used).coerceIn(0.0, 100.0).roundToInt()
                                val (fill, valColor) = when {
                                    used >= 100.0 -> c.danger to c.danger
                                    used >= 80.0 -> c.warning to c.warningFg
                                    else -> c.rateFillFg to c.foreground.copy(alpha = 0.9f)
                                }
                                val resetText = formatRateLimitReset(rl.resetsAt, nowMs, s)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.muted.copy(alpha = 0.55f))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = rl.label,
                                            style = VerreType.smMedium,
                                            color = c.foreground,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = s.usageRemaining(remaining),
                                            style = VerreType.smMedium.tabular,
                                            color = valColor,
                                        )
                                    }
                                    Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                                        val barH = 4.5.dp.toPx()
                                        val y = (size.height - barH) / 2f
                                        drawRoundRect(
                                            color = c.rateTrackBg,
                                            topLeft = Offset(0f, y),
                                            size = Size(size.width, barH),
                                            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                                        )
                                        if (remaining > 0) {
                                            val fw = (size.width * (remaining / 100f)).coerceAtLeast(4.dp.toPx())
                                            drawRoundRect(
                                                color = fill,
                                                topLeft = Offset(0f, y),
                                                size = Size(fw, barH),
                                                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(s.usageUsed(usedInt), style = VerreType.xs.tabular, color = c.mutedForeground)
                                        if (resetText != null) {
                                            Text(resetText, style = VerreType.xs.tabular, color = c.mutedForeground)
                                        }
                                    }
                                    rl.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                                        Text(
                                            text = detail,
                                            style = VerreType.xs,
                                            color = c.mutedForeground.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (hostSwitchOpen) {
        VerreBottomSheet(
            title = s.hostsDialogTitle,
            onDismiss = { hostSwitchOpen = false },
        ) {
            for (host in hosts) {
                VerreSheetActionRow(
                    title = host.displayName,
                    subtitle = host.origin,
                    icon = Icons.Outlined.Dns,
                    selected = host.origin == activeHost?.origin,
                    onClick = {
                        hostSwitchOpen = false
                        onSwitchHost(host)
                    },
                )
            }
            HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
            VerreSheetActionRow(
                title = s.headerManageHosts,
                icon = Icons.Outlined.Link,
                onClick = {
                    hostSwitchOpen = false
                    onOpenHosts()
                },
            )
        }
    }
}
