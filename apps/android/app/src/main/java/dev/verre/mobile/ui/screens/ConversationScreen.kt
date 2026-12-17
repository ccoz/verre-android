package dev.verre.mobile.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.data.AudioRecorder
import dev.verre.mobile.data.SessionUiState
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiInteractionRequest
import dev.verre.mobile.ffi.FfiItemKind
import dev.verre.mobile.ffi.FfiRawEntry
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadTimeline
import dev.verre.mobile.ffi.FfiTimelineItem
import dev.verre.mobile.ffi.FfiToolCall
import dev.verre.mobile.ui.theme.VerreAccent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    threadId: String,
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onBack: () -> Unit,
    onOpenThread: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val recorder = remember { AudioRecorder(scope) }

    var loading by remember { mutableStateOf(true) }
    var draftText by remember { mutableStateOf("") }
    val attachedFiles = remember { mutableStateListOf<String>() }
    var sending by remember { mutableStateOf(false) }
    var recordingVoice by remember { mutableStateOf(false) }
    var transcribingVoice by remember { mutableStateOf(false) }

    var showWorkspaceSheet by remember { mutableStateOf(false) }
    var showRawLogSheet by remember { mutableStateOf(false) }
    var rawEntries by remember { mutableStateOf<List<FfiRawEntry>>(emptyList()) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var activeOptionPicker by remember { mutableStateOf<FfiConfigOption?>(null) }

    // Inline @ file mention suggestions
    var fileSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    val timeline: FfiThreadTimeline? = uiState.timelines[threadId]
    val thread = timeline?.thread ?: uiState.threads.firstOrNull { it.id == threadId }
    val agent = uiState.agents.firstOrNull { it.id == thread?.agentId }
    val isRunning = thread?.status == FfiThreadStatus.RUNNING

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && recorder.start()) {
            recordingVoice = true
            scope.launch { sessionManager.voiceWarmup() }
        }
    }

    LaunchedEffect(threadId) {
        loading = true
        sessionManager.openThread(threadId)
        loading = false
    }

    DisposableEffect(threadId) {
        onDispose {
            if (recorder.isRecording) recorder.stop()
            scope.launch { sessionManager.closeThread(threadId) }
        }
    }

    // Auto-scroll to latest item when new messages arrive
    LaunchedEffect(timeline?.items?.size) {
        val count = timeline?.items?.size ?: 0
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    // Lightweight @file lookup when user types `@query`
    LaunchedEffect(draftText, thread?.cwd) {
        val cwd = thread?.cwd
        val match = Regex("(?:^|\\s)@([^\\s@]{1,64})$").find(draftText)
        if (cwd != null && match != null) {
            val query = match.groupValues[1]
            sessionManager.findFiles(cwd, query)
                .onSuccess { fileSuggestions = it.take(6) }
                .onFailure { fileSuggestions = emptyList() }
        } else {
            fileSuggestions = emptyList()
        }
    }

    // Unrecognized /command warning (Verre product rule #9: no silent failure)
    val unrecognizedSlashCommand = remember(draftText, timeline?.commands) {
        val trimmed = draftText.trimStart()
        if (!trimmed.startsWith("/")) {
            null
        } else {
            val cmdName = trimmed.substring(1).substringBefore(' ').trim()
            if (cmdName.isEmpty()) {
                null
            } else {
                val known = timeline?.commands?.any { it.name.equals(cmdName, ignoreCase = true) } == true
                if (known) null else "/$cmdName"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = thread?.title?.ifBlank { "Untitled conversation" } ?: "Conversation",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = buildString {
                                append(thread?.agentId.orEmpty())
                                thread?.cwd?.substringAfterLast('/')?.substringAfterLast('\\')?.let {
                                    append(" · $it")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (!thread?.cwd.isNullOrBlank()) {
                        IconButton(onClick = { showWorkspaceSheet = true }) {
                            Icon(Icons.Default.Code, contentDescription = "Workspace diffs & files")
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Raw wire log") },
                                onClick = {
                                    showOverflowMenu = false
                                    scope.launch {
                                        sessionManager.rawLog(threadId)
                                            .onSuccess {
                                                rawEntries = it
                                                showRawLogSheet = true
                                            }
                                    }
                                },
                            )
                            if (agent?.forkWhole == true && !isRunning) {
                                DropdownMenuItem(
                                    text = { Text("Fork conversation") },
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            sessionManager.forkThread(threadId)
                                                .onSuccess { forked -> onOpenThread(forked.id) }
                                        }
                                    },
                                )
                            }
                            if (thread != null) {
                                DropdownMenuItem(
                                    text = { Text(if (thread.pinned) "Unpin" else "Pin") },
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            sessionManager.updateThread(threadId, pinned = !thread.pinned)
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Archive") },
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            sessionManager.updateThread(threadId, archived = true)
                                                .onSuccess { onBack() }
                                        }
                                    },
                                )
                                if (thread.live) {
                                    DropdownMenuItem(
                                        text = { Text("Detach runtime") },
                                        onClick = {
                                            showOverflowMenu = false
                                            scope.launch { sessionManager.detachThread(threadId) }
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Delivery-unknown recovery banner
                val pending = uiState.pendingSend
                if (pending != null && pending.threadId == threadId && pending.deliveryUnknown) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Last message delivery unconfirmed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = {
                                scope.launch {
                                    sessionManager.sendMessage(
                                        threadId = threadId,
                                        text = pending.text,
                                        files = pending.files,
                                        images = emptyList(),
                                        forceNewId = true,
                                    )
                                }
                            }) {
                                Text("Send anyway")
                            }
                            TextButton(onClick = { sessionManager.dismissPendingSend() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }

                // Queued messages waiting for current turn
                timeline?.queue?.forEach { queued ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Queued: ${queued.text}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { scope.launch { sessionManager.cancelQueued(threadId, queued.id) } },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel queued", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // @file mention suggestions
                if (fileSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        fileSuggestions.forEach { path ->
                            AssistChip(
                                onClick = {
                                    draftText = draftText.replace(Regex("@[^\\s@]+$"), "@$path ")
                                    if (path !in attachedFiles) attachedFiles.add(path)
                                    fileSuggestions = emptyList()
                                },
                                label = { Text(path, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }

                // Unrecognized /command explicit notice
                if (unrecognizedSlashCommand != null) {
                    Text(
                        text = "$unrecognizedSlashCommand is not a reported command and will be sent as plain text.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VerreAccent.AwaitingInput,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }

                // Composer input row
                if (thread?.resumable == false) {
                    Text(
                        text = "This conversation is read-only history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            placeholder = {
                                Text(
                                    if (isRunning && agent?.midTurnInput == true) {
                                        "Steer running turn…"
                                    } else if (isRunning) {
                                        "Queue follow-up…"
                                    } else {
                                        "Message…"
                                    },
                                )
                            },
                            maxLines = 5,
                            modifier = Modifier.weight(1f),
                        )

                        // Host offline voice dictation button when available on host
                        if (uiState.voiceStatus?.ready == true) {
                            IconButton(
                                enabled = !transcribingVoice,
                                onClick = {
                                    if (recordingVoice) {
                                        recordingVoice = false
                                        val pcm = recorder.stop()
                                        if (pcm.isNotEmpty()) {
                                            scope.launch {
                                                transcribingVoice = true
                                                sessionManager.voiceTranscribe(pcm)
                                                    .onSuccess { text ->
                                                        draftText = if (draftText.isBlank()) text else "$draftText $text"
                                                    }
                                                transcribingVoice = false
                                            }
                                        }
                                    } else {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                            ) {
                                if (transcribingVoice) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = if (recordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = if (recordingVoice) "Stop dictation" else "Voice dictation",
                                        tint = if (recordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (isRunning && draftText.isBlank()) {
                            IconButton(onClick = { scope.launch { sessionManager.interruptThread(threadId) } }) {
                                Icon(
                                    Icons.Default.Stop,
                                    contentDescription = "Interrupt",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            IconButton(
                                enabled = !sending && draftText.isNotBlank(),
                                onClick = {
                                    val textToSend = draftText
                                    val filesToSend = attachedFiles.toList()
                                    draftText = ""
                                    attachedFiles.clear()
                                    scope.launch {
                                        sending = true
                                        sessionManager.sendMessage(
                                            threadId = threadId,
                                            text = textToSend,
                                            files = filesToSend,
                                            images = emptyList(),
                                        )
                                        sending = false
                                    }
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                            }
                        }
                    }

                    // Fixed-order capability option slots: model -> thinking -> mode -> other
                    val orderedOptions = remember(timeline?.options) {
                        timeline?.options?.sortedBy { optionSlotRank(it.category) }.orEmpty()
                    }
                    if (orderedOptions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            orderedOptions.forEach { option ->
                                val activeChoice = option.choices.firstOrNull { it.value == option.currentValue }
                                AssistChip(
                                    onClick = { activeOptionPicker = option },
                                    label = {
                                        Text(
                                            text = activeChoice?.name ?: option.currentValue.ifBlank { option.name },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (loading && timeline == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        } else {
            val items = timeline?.items.orEmpty()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (timeline?.hasMore == true) {
                    item(key = "load_older") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { scope.launch { sessionManager.loadOlderItems(threadId) } }) {
                                Text("Load earlier messages")
                            }
                        }
                    }
                }

                items(items, key = { it.id }) { item ->
                    TimelineItemCard(
                        item = item,
                        onRespondPermission = { reqId, optId ->
                            scope.launch { sessionManager.respondPermission(threadId, reqId, optId) }
                        },
                        onRespondQuestions = { reqId, answers ->
                            scope.launch { sessionManager.respondQuestions(threadId, reqId, answers) }
                        },
                        onCancelRequest = { reqId ->
                            scope.launch { sessionManager.cancelRequest(threadId, reqId) }
                        },
                        onOpenChildThread = onOpenThread,
                    )
                }
            }
        }
    }

    if (showWorkspaceSheet && !thread?.cwd.isNullOrBlank()) {
        WorkspaceSheet(
            cwd = thread!!.cwd!!,
            sessionManager = sessionManager,
            onDismiss = { showWorkspaceSheet = false },
        )
    }

    if (showRawLogSheet) {
        ModalBottomSheet(onDismissRequest = { showRawLogSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("Raw Wire Log", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(rawEntries) { entry ->
                        Text(
                            text = "[${entry.direction}] ${entry.text}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    activeOptionPicker?.let { option ->
        ModalBottomSheet(onDismissRequest = { activeOptionPicker = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(option.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                option.choices.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeOptionPicker = null
                                scope.launch {
                                    sessionManager.setThreadOption(threadId, option.id, choice.value)
                                }
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = choice.value == option.currentValue,
                            onClick = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = choice.name,
                                color = if (choice.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            choice.description?.let { desc ->
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TimelineItemCard(
    item: FfiTimelineItem,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
    onOpenChildThread: (String) -> Unit,
) {
    when (val kind = item.kind) {
        is FfiItemKind.UserMessage -> {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(0.88f),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectionContainer {
                            Text(
                                text = kind.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        if (kind.files.isNotEmpty()) {
                            Text(
                                text = kind.files.joinToString("  ") { "@$it" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (kind.imageCount > 0u) {
                            Text(
                                text = "${kind.imageCount} image attachment(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        is FfiItemKind.AgentMessage -> {
            SelectionContainer {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LightweightMarkdown(text = kind.text)
                    if (kind.streaming) {
                        Text(
                            text = "▍",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        is FfiItemKind.Reasoning -> {
            // Progressive disclosure: collapsed by default
            var expanded by remember(item.id) { mutableStateOf(false) }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (kind.streaming) "Thinking…" else "Reasoning",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (expanded) {
                        Spacer(Modifier.height(6.dp))
                        SelectionContainer {
                            Text(
                                text = kind.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        is FfiItemKind.ToolCall -> {
            CollapsibleToolCard(tool = kind.tool, onOpenChildThread = onOpenChildThread)
        }

        is FfiItemKind.Plan -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Plan", style = MaterialTheme.typography.labelMedium)
                    kind.entries.forEach { entry ->
                        val mark = when (entry.status) {
                            "completed" -> "✓"
                            "in_progress" -> "•"
                            else -> "○"
                        }
                        Text(
                            text = "$mark ${entry.content}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        is FfiItemKind.Request -> {
            InteractionRequestCard(
                request = kind.request,
                onRespondPermission = onRespondPermission,
                onRespondQuestions = onRespondQuestions,
                onCancelRequest = onCancelRequest,
            )
        }

        is FfiItemKind.Notice -> {
            val container = if (kind.level == "error") {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            val fg = if (kind.level == "error") {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(color = container, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = kind.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        is FfiItemKind.TurnEnd -> {
            val meta = buildList {
                kind.durationMs?.let { ms -> add("${"%.1f".format(ms.toDouble() / 1000.0)}s") }
                kind.usage?.output?.let { out -> add("$out tok") }
                if (kind.stopReason != "end_turn") add(kind.stopReason)
            }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CollapsibleToolCard(
    tool: FfiToolCall,
    onOpenChildThread: (String) -> Unit,
) {
    var expanded by remember(tool.callId) { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Terminal,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tool.title.ifBlank { tool.name ?: tool.kind },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tool.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (tool.status) {
                        "failed" -> MaterialTheme.colorScheme.error
                        "in_progress" -> VerreAccent.Running
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                Spacer(Modifier.height(6.dp))
                tool.inputJson?.let { input ->
                    Text(
                        text = input.take(1200),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                tool.content.forEach { block ->
                    Spacer(Modifier.height(6.dp))
                    when (block.kind) {
                        "terminal" -> {
                            block.command?.let { cmd ->
                                Text(
                                    text = "$ $cmd",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            block.text?.takeIf { it.isNotBlank() }?.let { out ->
                                Text(
                                    text = out.take(2000),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        "diff" -> {
                            block.path?.let { path ->
                                Text(
                                    text = path,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            block.unifiedDiff?.let { unified ->
                                Text(
                                    text = unified.take(2000),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        else -> {
                            block.text?.let { txt ->
                                Text(
                                    text = txt.take(1500),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                tool.childThreadIds.forEach { childId ->
                    TextButton(onClick = { onOpenChildThread(childId) }) {
                        Text("Inspect linked child session ->")
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractionRequestCard(
    request: FfiInteractionRequest,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (request.resolved) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (request.resolved) {
                    Text(
                        text = request.resolutionSummary ?: "Resolved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            request.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                Text(
                    text = detail,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!request.resolved) {
                if (request.isPermission) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        request.permissionOptions.forEach { opt ->
                            val isReject = opt.kind.startsWith("reject")
                            if (isReject) {
                                OutlinedButton(
                                    onClick = { onRespondPermission(request.requestId, opt.id) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error,
                                    ),
                                ) {
                                    Text(opt.label)
                                }
                            } else {
                                Button(onClick = { onRespondPermission(request.requestId, opt.id) }) {
                                    Text(opt.label)
                                }
                            }
                        }
                    }
                } else {
                    val selections = remember(request.requestId) {
                        mutableStateMapOf<String, List<String>>()
                    }
                    val freeText = remember(request.requestId) {
                        mutableStateMapOf<String, String>()
                    }
                    request.questions.forEach { q ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(q.text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            val current = selections[q.id].orEmpty()
                            q.choices.forEach { choice ->
                                val picked = choice.label in current
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selections[q.id] = if (q.multiSelect) {
                                                if (picked) current - choice.label else current + choice.label
                                            } else {
                                                listOf(choice.label)
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (q.multiSelect) {
                                        Checkbox(checked = picked, onCheckedChange = null)
                                    } else {
                                        RadioButton(selected = picked, onClick = null)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(choice.label, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (q.allowFreeText) {
                                OutlinedTextField(
                                    value = freeText[q.id].orEmpty(),
                                    onValueChange = { freeText[q.id] = it },
                                    placeholder = { Text("Custom answer…") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val merged = request.questions.associate { q ->
                                val list = buildList {
                                    addAll(selections[q.id].orEmpty())
                                    freeText[q.id]?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                                }
                                q.id to list
                            }
                            onRespondQuestions(request.requestId, merged)
                        }) {
                            Text("Submit")
                        }
                        OutlinedButton(onClick = { onCancelRequest(request.requestId) }) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Zero-dependency lightweight Markdown renderer that separates fenced code blocks from prose
 * without pulling in a heavy WebView.
 */
@Composable
private fun LightweightMarkdown(text: String) {
    val segments = remember(text) { splitMarkdownBlocks(text) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEach { seg ->
            if (seg.isCode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        if (!seg.language.isNullOrBlank()) {
                            Text(
                                text = seg.language,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        Text(
                            text = seg.content,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        )
                    }
                }
            } else {
                Text(
                    text = seg.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

private data class MdSegment(
    val content: String,
    val isCode: Boolean,
    val language: String? = null,
)

private fun splitMarkdownBlocks(input: String): List<MdSegment> {
    val result = mutableListOf<MdSegment>()
    val lines = input.lines()
    val buf = StringBuilder()
    var inCode = false
    var codeLang: String? = null

    fun flush() {
        val text = buf.toString().trimEnd('\n')
        if (text.isNotEmpty()) {
            result.add(MdSegment(text, inCode, codeLang))
        }
        buf.clear()
    }

    for (line in lines) {
        if (line.trimStart().startsWith("```")) {
            flush()
            if (!inCode) {
                inCode = true
                codeLang = line.trimStart().removePrefix("```").trim().ifEmpty { null }
            } else {
                inCode = false
                codeLang = null
            }
        } else {
            if (buf.isNotEmpty()) buf.append('\n')
            buf.append(line)
        }
    }
    flush()
    return result
}
