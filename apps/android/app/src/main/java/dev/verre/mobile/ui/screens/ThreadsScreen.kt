package dev.verre.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import dev.verre.mobile.ui.theme.VerreAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadsScreen(
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onOpenThread: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchOpen) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search threads…") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Column {
                            Text(
                                text = uiState.appInfo?.hostname ?: uiState.activeHost?.label ?: "Verre",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectionSubtitle(uiState.connectionState)
                        }
                    }
                },
                actions = {
                    if (searchOpen) {
                        IconButton(onClick = {
                            searchOpen = false
                            searchQuery = ""
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search")
                        }
                    } else {
                        IconButton(onClick = { searchOpen = true }) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                        IconButton(onClick = { scope.launch { sessionManager.refreshAll() } }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState.connectionState is FfiConnectionState.Connected) {
                FloatingActionButton(onClick = { showNewThreadSheet = true }) {
                    Icon(Icons.Default.Add, contentDescription = "New thread")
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
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Host search index running in memory: $idxErr",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            uiState.bannerError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sessionManager.clearBannerError() },
                ) {
                    Text(
                        text = "$err (tap to dismiss)",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            if (!searchOpen && visibleProjects.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedProjectPath == null,
                        onClick = { selectedProjectPath = null },
                        label = { Text("All") },
                    )
                    visibleProjects.forEach { project ->
                        FilterChip(
                            selected = selectedProjectPath == project.path,
                            onClick = {
                                selectedProjectPath = if (selectedProjectPath == project.path) null else project.path
                            },
                            label = { Text(project.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            if (searchOpen) {
                if (searching) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(searchHits, key = { it.thread.id }) { hit ->
                            ThreadRow(
                                thread = hit.thread,
                                snippetOverride = hit.snippet
                                    .replace("<mark>", "")
                                    .replace("</mark>", ""),
                                onClick = { onOpenThread(hit.thread.id) },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            } else if (filteredThreads.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (uiState.connectionState is FfiConnectionState.Connecting) {
                            "Loading conversations…"
                        } else {
                            "No conversations yet. Tap + to start one."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(filteredThreads, key = { it.id }) { thread ->
                        ThreadRow(
                            thread = thread,
                            snippetOverride = null,
                            onClick = { onOpenThread(thread.id) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
private fun ConnectionSubtitle(state: FfiConnectionState) {
    val (label, dotColor) = when (state) {
        is FfiConnectionState.Connected -> "Connected" to VerreAccent.Success
        FfiConnectionState.Connecting -> "Connecting…" to VerreAccent.AwaitingInput
        is FfiConnectionState.Reconnecting -> "Reconnecting (#${state.attempt})…" to VerreAccent.AwaitingInput
        is FfiConnectionState.Unauthorized -> "Unauthorized" to MaterialTheme.colorScheme.error
        FfiConnectionState.Disconnected -> "Offline" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ThreadRow(
    thread: FfiThreadSummary,
    snippetOverride: String?,
    onClick: () -> Unit,
) {
    val statusColor = when (thread.status) {
        FfiThreadStatus.RUNNING -> VerreAccent.Running
        FfiThreadStatus.AWAITING_INPUT -> VerreAccent.AwaitingInput
        FfiThreadStatus.ERROR -> MaterialTheme.colorScheme.error
        FfiThreadStatus.IDLE -> if (thread.live) VerreAccent.Success else Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(statusColor),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (thread.pinned) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = thread.title.ifBlank { "Untitled conversation" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatRelativeTime(thread.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val secondary = snippetOverride ?: thread.preview
            if (!secondary.isNullOrBlank()) {
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = thread.agentId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                thread.cwd?.substringAfterLast('/')?.substringAfterLast('\\')?.let { folder ->
                    Text(
                        text = "· $folder",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (thread.status == FfiThreadStatus.AWAITING_INPUT) {
                    Text(
                        text = "· Needs input",
                        style = MaterialTheme.typography.labelSmall,
                        color = VerreAccent.AwaitingInput,
                    )
                }
            }
        }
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var selectedAgentId by remember(agents) { mutableStateOf(agents.firstOrNull()?.id.orEmpty()) }
    var selectedCwd by remember(initialProjectPath) { mutableStateOf(initialProjectPath.orEmpty()) }
    var promptText by remember { mutableStateOf("") }
    var options by remember { mutableStateOf<List<FfiConfigOption>>(emptyList()) }
    val selectedOptionValues = remember { mutableStateMapOf<String, String>() }
    var starting by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAgentId, selectedCwd) {
        if (selectedAgentId.isBlank()) return@LaunchedEffect
        selectedOptionValues.clear()
        sessionManager.agentOptions(
            agentId = selectedAgentId,
            cwd = selectedCwd.ifBlank { null },
        ).onSuccess { res ->
            options = res.options.sortedBy { optionSlotRank(it.category) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("New Conversation", style = MaterialTheme.typography.titleMedium)

            // Agent slot (fixed first slot per Verre DESIGN.md)
            if (agents.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    agents.forEach { agent ->
                        FilterChip(
                            selected = selectedAgentId == agent.id,
                            onClick = { selectedAgentId = agent.id },
                            label = { Text(agent.name) },
                        )
                    }
                }
            }

            // Project / Quick chat picker
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCwd.isEmpty(),
                    onClick = { selectedCwd = "" },
                    label = { Text("Quick chat") },
                )
                projects.forEach { proj ->
                    FilterChip(
                        selected = selectedCwd == proj.path,
                        onClick = { selectedCwd = proj.path },
                        label = { Text(proj.name) },
                    )
                }
            }

            // Capability-driven options in fixed order: model -> thinking -> mode -> other
            options.forEach { opt ->
                if (opt.choices.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = opt.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val current = selectedOptionValues[opt.id] ?: opt.currentValue
                            opt.choices.forEach { choice ->
                                FilterChip(
                                    selected = current == choice.value,
                                    onClick = { selectedOptionValues[opt.id] = choice.value },
                                    label = { Text(choice.name) },
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                placeholder = { Text("Message the agent…") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                enabled = !starting && selectedAgentId.isNotBlank() && promptText.isNotBlank(),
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
                    .padding(bottom = 16.dp),
            ) {
                if (starting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Start")
            }
        }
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
