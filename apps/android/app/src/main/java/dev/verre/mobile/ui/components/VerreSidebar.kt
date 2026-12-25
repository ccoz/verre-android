package dev.verre.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

        // Calm Search + New chat action row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                        .clip(RoundedCornerShape(VerreRadius.md))
                        .clickable { onSearchOpenChange(true) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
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

        // Scrollable Projects + Quick Chats area
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
                // Pinned section
                if (pinnedThreads.isNotEmpty()) {
                    item(key = "sec-pinned") {
                        Text(
                            text = s.sidebarPinned,
                            style = VerreType.smMedium,
                            color = c.mutedForeground,
                            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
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

                        item(key = "proj:${proj.path}") {
                            SidebarProjectRow(
                                project = proj,
                                collapsed = collapsed,
                                threadCount = projThreads.size,
                                connected = connected,
                                onToggleCollapsed = { onToggleProjectCollapsed(key) },
                                onNewThread = { onNewThread(proj.path) },
                                onTogglePin = { onTogglePinProject(proj.path, !proj.pinned) },
                                onArchiveAll = { onArchiveProjectThreads(proj.path) },
                            )
                        }
                        if (!collapsed) {
                            items(projThreads, key = { "pth:${it.id}" }) { th ->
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

                item(key = "bottom-pad") { Spacer(Modifier.height(12.dp)) }
            }
        }

        // Bottom footer bar (adapts to system font scale)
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
    connected: Boolean,
    onToggleCollapsed: () -> Unit,
    onNewThread: () -> Unit,
    onTogglePin: () -> Unit,
    onArchiveAll: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .clip(RoundedCornerShape(VerreRadius.sm))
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
                imageVector = if (collapsed) Icons.Rounded.ChevronRight else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = c.mutedForeground,
                modifier = Modifier.size(16.dp),
            )
            Icon(
                imageVector = if (collapsed) Icons.Outlined.Folder else Icons.Outlined.FolderOpen,
                contentDescription = null,
                tint = c.mutedForeground,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = project.name,
                style = VerreType.bodyMedium,
                color = c.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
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
                icon = Icons.Rounded.Add,
                contentDescription = s.sidebarNewChat,
                onClick = onNewThread,
                enabled = connected,
                size = 34.dp,
                iconSize = 18.dp,
            )
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = c.surface,
        ) {
            DropdownMenuItem(
                text = { Text(s.sidebarNewChat, style = VerreType.sm, color = c.foreground) },
                enabled = connected,
                onClick = {
                    menuOpen = false
                    onNewThread()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (project.pinned) s.sidebarUnpinProject else s.sidebarPinProject,
                        style = VerreType.sm,
                        color = c.foreground,
                    )
                },
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            if (threadCount > 0) {
                DropdownMenuItem(
                    text = { Text(s.sidebarArchiveAllProject, style = VerreType.sm, color = c.foreground) },
                    onClick = {
                        menuOpen = false
                        onArchiveAll()
                    },
                )
            }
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

    val agentCanDelete = remember(agents, thread.agentId) {
        agents.firstOrNull { it.id == thread.agentId }?.nativeDelete == true
    }
    val needsInput = thread.status == FfiThreadStatus.AWAITING_INPUT || thread.openQuestion

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(VerreRadius.sm))
                .background(if (selected) c.sidebarRowActive else Color.Transparent)
                .combinedClickable(
                    onClick = onSelect,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(horizontal = 10.dp, vertical = 9.dp),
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

                val title = thread.title.trim().ifEmpty { s.sidebarUntitled }
                Text(
                    text = title,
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

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = c.surface,
        ) {
            if (!thread.archived) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (unread) s.threadMarkRead else s.threadMarkUnread,
                            style = VerreType.sm,
                            color = c.foreground,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (unread) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                            null,
                            tint = c.mutedForeground,
                            modifier = Modifier.size(15.dp),
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onToggleUnread()
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        if (thread.pinned) s.headerUnpin else s.headerPin,
                        style = VerreType.sm,
                        color = c.foreground,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Outlined.PushPin, null, tint = c.mutedForeground, modifier = Modifier.size(15.dp))
                },
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (thread.archived) s.headerRestore else s.headerArchive,
                        style = VerreType.sm,
                        color = c.foreground,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Archive, null, tint = c.mutedForeground, modifier = Modifier.size(15.dp))
                },
                onClick = {
                    menuOpen = false
                    onToggleArchive()
                },
            )
            if (!thread.live && thread.resumable && !thread.archived) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (attaching) s.threadResumingSession else s.threadResumeSession,
                            style = VerreType.sm,
                            color = if (attaching) c.mutedForeground else c.foreground,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.PlayArrow, null, tint = c.mutedForeground, modifier = Modifier.size(15.dp))
                    },
                    enabled = !attaching,
                    onClick = {
                        menuOpen = false
                        onAttach()
                    },
                )
            }
            HorizontalDivider(color = c.border)
            DropdownMenuItem(
                text = { Text(s.threadCopyMarkdown, style = VerreType.sm, color = c.foreground) },
                leadingIcon = {
                    Icon(Icons.Outlined.ContentCopy, null, tint = c.mutedForeground, modifier = Modifier.size(15.dp))
                },
                onClick = {
                    menuOpen = false
                    onCopyMarkdown()
                },
            )
            DropdownMenuItem(
                text = { Text(s.threadCopyId, style = VerreType.sm, color = c.foreground) },
                leadingIcon = {
                    Icon(Icons.Outlined.ContentCopy, null, tint = c.mutedForeground, modifier = Modifier.size(15.dp))
                },
                onClick = {
                    menuOpen = false
                    onCopySessionId()
                },
            )
            if (canManageHost && agentCanDelete) {
                HorizontalDivider(color = c.border)
                DropdownMenuItem(
                    text = { Text(s.threadDelete, style = VerreType.sm, color = c.danger) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Delete, null, tint = c.danger, modifier = Modifier.size(15.dp))
                    },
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
            .heightIn(min = 50.dp)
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

        Box {
            VerreIconButton(
                icon = Icons.Outlined.Schedule,
                contentDescription = s.sidebarUsageTooltip,
                onClick = { usageOpen = true },
                size = 38.dp,
                iconSize = 19.dp,
            )
            DropdownMenu(
                expanded = usageOpen,
                onDismissRequest = { usageOpen = false },
                containerColor = c.surface,
            ) {
                val nowMs = remember(usageOpen, agents) { System.currentTimeMillis() }
                Column(
                    modifier = Modifier
                        .widthIn(min = 280.dp, max = 340.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = s.sidebarUsageTooltip,
                        style = VerreType.smMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.foreground,
                    )
                    val withLimits = agents.filter { it.rateLimits.isNotEmpty() }
                    if (withLimits.isEmpty()) {
                        Text(
                            text = s.sidebarNoRateLimits,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            withLimits.forEachIndexed { idx, agent ->
                                if (idx > 0) HorizontalDivider(color = c.border)
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        VerreAgentBadge(agentId = agent.id, size = 14.dp)
                                        Text(agent.name, style = VerreType.smMedium, color = c.foreground, modifier = Modifier.weight(1f))
                                        val ageText = formatSnapshotAge(agent.rateLimitsUpdatedAt, nowMs, s)
                                        if (ageText != null) {
                                            Text(ageText, style = VerreType.xs, color = c.mutedForeground)
                                        }
                                    }
                                    for (rl in agent.rateLimits) {
                                        val used = rl.usedPercent.coerceIn(0.0, 100.0)
                                        val remaining = (100.0 - used).coerceIn(0.0, 100.0).roundToInt()
                                        val (fill, valColor) = when {
                                            used >= 100.0 -> c.danger to c.danger
                                            used >= 80.0 -> c.warning to c.warningFg
                                            else -> c.rateFillFg to c.foreground.copy(alpha = 0.88f)
                                        }
                                        val resetText = formatRateLimitReset(rl.resetsAt, nowMs, s)
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = rl.label,
                                                    style = VerreType.sm,
                                                    color = c.mutedForeground,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Canvas(modifier = Modifier.width(38.dp).height(6.dp)) {
                                                    val barH = 3.5.dp.toPx()
                                                    val y = (size.height - barH) / 2f
                                                    drawRoundRect(
                                                        color = c.rateTrackBg,
                                                        topLeft = Offset(0f, y),
                                                        size = Size(size.width, barH),
                                                        cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                                                    )
                                                    if (remaining > 0) {
                                                        val fw = (size.width * (remaining / 100f)).coerceAtLeast(3.dp.toPx())
                                                        drawRoundRect(
                                                            color = fill,
                                                            topLeft = Offset(0f, y),
                                                            size = Size(fw, barH),
                                                            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = s.usageRemaining(remaining),
                                                    style = VerreType.xs.tabular.copy(fontWeight = FontWeight.Medium),
                                                    color = valColor,
                                                )
                                            }
                                            if (resetText != null || !rl.detail.isNullOrBlank()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = rl.detail.orEmpty(),
                                                        style = VerreType.xs,
                                                        color = c.mutedForeground.copy(alpha = 0.8f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    if (resetText != null) {
                                                        Text(resetText, style = VerreType.xs.tabular, color = c.mutedForeground)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier
                .widthIn(max = 148.dp)
                .clip(RoundedCornerShape(VerreRadius.sm))
                .clickable(onClick = onOpenHosts)
                .padding(horizontal = 8.dp, vertical = 5.dp),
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
        }

        if (hosts.size > 1) {
            Box {
                VerreIconButton(
                    icon = Icons.Rounded.UnfoldMore,
                    contentDescription = s.sidebarHostsTooltip,
                    onClick = { hostSwitchOpen = true },
                    size = 26.dp,
                    iconSize = 15.dp,
                )
                DropdownMenu(
                    expanded = hostSwitchOpen,
                    onDismissRequest = { hostSwitchOpen = false },
                    containerColor = c.surface,
                ) {
                    hosts.forEach { host ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = host.displayName,
                                    style = if (host.origin == activeHost?.origin) VerreType.smMedium else VerreType.sm,
                                    color = c.foreground,
                                )
                            },
                            onClick = {
                                hostSwitchOpen = false
                                onSwitchHost(host)
                            },
                        )
                    }
                }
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
}
