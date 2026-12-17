package dev.verre.mobile.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreCircleIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreMarkdown
import dev.verre.mobile.ui.components.VerreTopBar
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface TimelineBlock {
    val key: String

    data class Single(
        val item: FfiTimelineItem,
        val copyText: String? = null,
    ) : TimelineBlock {
        override val key: String get() = item.id
    }

    data class WorkGroup(
        override val key: String,
        val steps: List<FfiTimelineItem>,
    ) : TimelineBlock
}

private fun groupTimelineItems(items: List<FfiTimelineItem>): List<TimelineBlock> {
    val result = ArrayList<TimelineBlock>(items.size)
    val workBuf = mutableListOf<FfiTimelineItem>()
    var lastAgentText: String? = null

    fun flushWork() {
        if (workBuf.isNotEmpty()) {
            result.add(TimelineBlock.WorkGroup("wg:${workBuf.first().id}", workBuf.toList()))
            workBuf.clear()
        }
    }

    for (item in items) {
        when (val k = item.kind) {
            is FfiItemKind.Reasoning, is FfiItemKind.ToolCall -> {
                workBuf.add(item)
            }
            is FfiItemKind.AgentMessage -> {
                flushWork()
                lastAgentText = k.text
                result.add(TimelineBlock.Single(item))
            }
            is FfiItemKind.TurnEnd -> {
                flushWork()
                result.add(TimelineBlock.Single(item, copyText = lastAgentText))
                lastAgentText = null
            }
            else -> {
                flushWork()
                if (k is FfiItemKind.UserMessage) lastAgentText = null
                result.add(TimelineBlock.Single(item))
            }
        }
    }
    flushWork()
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    threadId: String,
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onBack: () -> Unit,
    onOpenThread: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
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
    var fileSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    val timeline: FfiThreadTimeline? = uiState.timelines[threadId]
    val thread = timeline?.thread ?: uiState.threads.firstOrNull { it.id == threadId }
    val agent = uiState.agents.firstOrNull { it.id == thread?.agentId }
    val isRunning = thread?.status == FfiThreadStatus.RUNNING
    val blocks = remember(timeline?.items) { groupTimelineItems(timeline?.items.orEmpty()) }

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

    LaunchedEffect(blocks.size) {
        if (blocks.isNotEmpty()) {
            listState.animateScrollToItem(blocks.lastIndex)
        }
    }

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
        containerColor = c.canvas,
        topBar = {
            VerreTopBar(
                backgroundColor = c.canvas,
                showDivider = scrolled,
                leading = {
                    VerreCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = thread?.title?.ifBlank { "Untitled conversation" } ?: "Conversation",
                            style = VerreType.navTitle,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (isRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(c.control),
                                )
                            } else if (thread?.status == FfiThreadStatus.AWAITING_INPUT) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(c.attentionDot),
                                )
                            }
                            Text(
                                text = buildString {
                                    append(thread?.agentId.orEmpty())
                                    thread?.cwd?.substringAfterLast('/')?.substringAfterLast('\\')?.let {
                                        append(" · $it")
                                    }
                                },
                                style = VerreType.caption,
                                color = c.ink3,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    if (!thread?.cwd.isNullOrBlank()) {
                        VerreCircleIconButton(
                            icon = Icons.Default.Code,
                            contentDescription = "Workspace diffs & files",
                            onClick = { showWorkspaceSheet = true },
                        )
                    }
                    Box {
                        VerreCircleIconButton(
                            icon = Icons.Default.MoreVert,
                            contentDescription = "More",
                            onClick = { showOverflowMenu = true },
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = c.card,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Raw wire log", style = VerreType.body, color = c.ink) },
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
                                    text = { Text("Fork conversation", style = VerreType.body, color = c.ink) },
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
                                    text = {
                                        Text(
                                            if (thread.pinned) "Unpin" else "Pin",
                                            style = VerreType.body,
                                            color = c.ink,
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            sessionManager.updateThread(threadId, pinned = !thread.pinned)
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Archive", style = VerreType.body, color = c.ink) },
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
                                        text = { Text("Detach runtime", style = VerreType.body, color = c.ink2) },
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
                    .background(c.canvas)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Delivery-unknown recovery banner
                val pending = uiState.pendingSend
                if (pending != null && pending.threadId == threadId && pending.deliveryUnknown) {
                    VerreCard(
                        backgroundColor = c.dangerTint,
                        borderColor = c.dangerBorder,
                        cornerRadius = 14.dp,
                        padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Delivery unconfirmed.",
                                style = VerreType.facts,
                                color = c.danger,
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
                                Text("Send anyway", style = VerreType.buttonSmall, color = c.danger)
                            }
                            TextButton(onClick = { sessionManager.dismissPendingSend() }) {
                                Text("Dismiss", style = VerreType.buttonSmall, color = c.ink2)
                            }
                        }
                    }
                }

                // Queued follow-up messages
                timeline?.queue?.forEach { queued ->
                    Surface(
                        color = c.subtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.5.dp, c.lineSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Queued · ${queued.text}",
                                style = VerreType.caption,
                                color = c.ink2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        scope.launch { sessionManager.cancelQueued(threadId, queued.id) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Cancel queued",
                                    tint = c.faint,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }

                // @file mention quick pills
                if (fileSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        fileSuggestions.forEach { path ->
                            Surface(
                                color = c.subtle,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.5.dp, c.line),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        draftText = draftText.replace(Regex("@[^\\s@]+$"), "@$path ")
                                        if (path !in attachedFiles) attachedFiles.add(path)
                                        fileSuggestions = emptyList()
                                    },
                            ) {
                                Text(
                                    text = "@$path",
                                    style = VerreType.monoSmall,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                if (unrecognizedSlashCommand != null) {
                    Text(
                        text = "$unrecognizedSlashCommand is not a reported command and will be sent as plain text.",
                        style = VerreType.caption,
                        color = c.attention,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }

                // Floating rounded Composer Card
                if (thread?.resumable == false) {
                    Surface(
                        color = c.subtle,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "This conversation is read-only history.",
                            style = VerreType.facts,
                            color = c.ink3,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    val orderedOptions = remember(timeline?.options) {
                        timeline?.options?.sortedBy { optionSlotRank(it.category) }.orEmpty()
                    }
                    Surface(
                        color = c.composerCard,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(0.75.dp, c.line),
                        shadowElevation = if (c.isDark) 0.dp else 3.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (draftText.isEmpty()) {
                                    Text(
                                        text = when {
                                            isRunning && agent?.midTurnInput == true -> "Steer running turn…"
                                            isRunning -> "Queue a follow-up…"
                                            else -> "Message ${thread?.agentId ?: "agent"}…"
                                        },
                                        style = VerreType.prose,
                                        color = c.faint,
                                    )
                                }
                                BasicTextField(
                                    value = draftText,
                                    onValueChange = { draftText = it },
                                    maxLines = 6,
                                    textStyle = VerreType.prose.copy(color = c.ink),
                                    cursorBrush = SolidColor(c.ink),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // Fixed-order capability option chips inside composer
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    orderedOptions.forEach { option ->
                                        val activeChoice =
                                            option.choices.firstOrNull { it.value == option.currentValue }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(c.subtle)
                                                .clickable { activeOptionPicker = option }
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = activeChoice?.name
                                                    ?: option.currentValue.ifBlank { option.name },
                                                style = VerreType.caption,
                                                color = c.ink2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = c.faint,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }

                                // Host offline voice button
                                if (uiState.voiceStatus?.ready == true) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (recordingVoice) c.dangerTint else c.subtle)
                                            .clickable(enabled = !transcribingVoice) {
                                                if (recordingVoice) {
                                                    recordingVoice = false
                                                    val pcm = recorder.stop()
                                                    if (pcm.isNotEmpty()) {
                                                        scope.launch {
                                                            transcribingVoice = true
                                                            sessionManager.voiceTranscribe(pcm)
                                                                .onSuccess { text ->
                                                                    draftText = if (draftText.isBlank()) {
                                                                        text
                                                                    } else {
                                                                        "$draftText $text"
                                                                    }
                                                                }
                                                            transcribingVoice = false
                                                        }
                                                    }
                                                } else {
                                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (transcribingVoice) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 2.dp,
                                                color = c.ink,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (recordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                                contentDescription = "Voice dictation",
                                                tint = if (recordingVoice) c.danger else c.ink2,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                }

                                // Monochrome circular Send / Stop button
                                val showStop = isRunning && draftText.isBlank()
                                val canSend = !sending && draftText.isNotBlank()
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .alpha(if (showStop || canSend) 1f else 0.32f)
                                        .clip(CircleShape)
                                        .background(if (showStop) c.danger else c.inkFill)
                                        .clickable(enabled = showStop || canSend) {
                                            if (showStop) {
                                                scope.launch { sessionManager.interruptThread(threadId) }
                                            } else {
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
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (showStop) Icons.Default.Stop else Icons.Default.ArrowUpward,
                                        contentDescription = if (showStop) "Stop" else "Send",
                                        tint = if (showStop) androidx.compose.ui.graphics.Color.White else c.onFill,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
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
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = c.ink,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (timeline?.hasMore == true) {
                    item(key = "load_older") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            VerreButton(
                                text = "Load earlier messages",
                                style = VerreButtonStyle.Subtle,
                                compact = true,
                                onClick = { scope.launch { sessionManager.loadOlderItems(threadId) } },
                            )
                        }
                    }
                }

                items(blocks, key = { it.key }) { block ->
                    when (block) {
                        is TimelineBlock.WorkGroup -> {
                            WorkGroupRow(
                                steps = block.steps,
                                onOpenChildThread = onOpenThread,
                            )
                        }
                        is TimelineBlock.Single -> {
                            SingleTimelineItem(
                                item = block.item,
                                copyText = block.copyText,
                                onRespondPermission = { reqId, optId ->
                                    scope.launch { sessionManager.respondPermission(threadId, reqId, optId) }
                                },
                                onRespondQuestions = { reqId, answers ->
                                    scope.launch { sessionManager.respondQuestions(threadId, reqId, answers) }
                                },
                                onCancelRequest = { reqId ->
                                    scope.launch { sessionManager.cancelRequest(threadId, reqId) }
                                },
                            )
                        }
                    }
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
        ModalBottomSheet(
            onDismissRequest = { showRawLogSheet = false },
            containerColor = c.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text("Raw Wire Log", style = VerreType.navTitle, color = c.ink)
                Spacer(Modifier.height(10.dp))
                VerreHairlineDivider()
                LazyColumn(
                    modifier = Modifier.height(440.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(rawEntries) { entry ->
                        Text(
                            text = "[${entry.direction}] ${entry.text}",
                            style = VerreType.monoSmall,
                            color = c.ink2,
                        )
                    }
                }
            }
        }
    }

    activeOptionPicker?.let { option ->
        ModalBottomSheet(
            onDismissRequest = { activeOptionPicker = null },
            containerColor = c.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(option.name, style = VerreType.navTitle, color = c.ink)
                Spacer(Modifier.height(10.dp))
                option.choices.forEachIndexed { idx, choice ->
                    if (idx > 0) VerreHairlineDivider()
                    val selected = choice.value == option.currentValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeOptionPicker = null
                                scope.launch {
                                    sessionManager.setThreadOption(threadId, option.id, choice.value)
                                }
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = choice.name,
                                style = VerreType.rowTitle,
                                color = if (choice.danger) c.danger else c.ink,
                            )
                            choice.description?.let { desc ->
                                Text(
                                    text = desc,
                                    style = VerreType.facts,
                                    color = c.ink2,
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = c.control,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

/**
 * Quiet progressive-disclosure WorkGroup matching Kettu's minimalist work rail:
 * - Single step renders as one clean row (no redundant wrapper)
 * - Multiple steps collapse into a single "Worked · N steps" line expanding along a hairline rail
 */
@Composable
private fun WorkGroupRow(
    steps: List<FfiTimelineItem>,
    onOpenChildThread: (String) -> Unit,
) {
    val c = VerrePalette.colors
    if (steps.size == 1) {
        WorkStepRow(step = steps.first(), onOpenChildThread = onOpenChildThread)
        return
    }

    val active = steps.any { item ->
        when (val k = item.kind) {
            is FfiItemKind.Reasoning -> k.streaming
            is FfiItemKind.ToolCall -> k.tool.status == "in_progress" || k.tool.status == "pending"
            else -> false
        }
    }
    var expanded by remember(steps.first().id) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (active) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(c.control),
                )
            }
            Text(
                text = if (active) "Working · ${steps.size} steps" else "Worked · ${steps.size} steps",
                style = VerreType.facts,
                color = c.ink3,
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                contentDescription = null,
                tint = c.faint,
                modifier = Modifier.size(16.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            val railColor = c.rail
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .drawBehind {
                        val x = 6.dp.toPx()
                        drawLine(
                            color = railColor,
                            start = Offset(x, 4.dp.toPx()),
                            end = Offset(x, size.height - 4.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    .padding(start = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                steps.forEach { step ->
                    WorkStepRow(step = step, onOpenChildThread = onOpenChildThread)
                }
            }
        }
    }
}

@Composable
private fun WorkStepRow(
    step: FfiTimelineItem,
    onOpenChildThread: (String) -> Unit,
) {
    val c = VerrePalette.colors
    var expanded by remember(step.id) { mutableStateOf(false) }

    when (val k = step.kind) {
        is FfiItemKind.Reasoning -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = if (k.streaming) "Thinking…" else "Thought",
                        style = VerreType.facts,
                        color = c.ink3,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = c.faint,
                        modifier = Modifier.size(15.dp),
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    SelectionContainer {
                        Text(
                            text = k.text,
                            style = VerreType.facts,
                            color = c.ink2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.subtle)
                                .padding(10.dp),
                        )
                    }
                }
            }
        }
        is FfiItemKind.ToolCall -> {
            ToolStepRow(tool = k.tool, onOpenChildThread = onOpenChildThread)
        }
        else -> Unit
    }
}

@Composable
private fun ToolStepRow(
    tool: FfiToolCall,
    onOpenChildThread: (String) -> Unit,
) {
    val c = VerrePalette.colors
    var expanded by remember(tool.callId) { mutableStateOf(false) }
    val statusDot = when (tool.status) {
        "failed" -> c.danger
        "in_progress", "pending" -> c.control
        else -> c.faint
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(statusDot),
            )
            Text(
                text = tool.title.ifBlank { tool.name ?: tool.kind },
                style = VerreType.facts,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = c.faint,
                modifier = Modifier.size(15.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.codeBlock)
                    .border(0.5.dp, c.lineSubtle, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tool.inputJson?.let { input ->
                    Text(
                        text = input.take(1200),
                        style = VerreType.monoSmall,
                        color = c.ink2,
                    )
                }
                tool.content.forEach { block ->
                    when (block.kind) {
                        "terminal" -> {
                            block.command?.let { cmd ->
                                Text(
                                    text = "$ $cmd",
                                    style = VerreType.monoSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.ink,
                                )
                            }
                            block.text?.takeIf { it.isNotBlank() }?.let { out ->
                                Text(
                                    text = out.take(2000),
                                    style = VerreType.monoSmall,
                                    color = c.ink2,
                                )
                            }
                        }
                        "diff" -> {
                            block.path?.let { path ->
                                Text(
                                    text = path,
                                    style = VerreType.monoSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.ink,
                                )
                            }
                            block.unifiedDiff?.let { unified ->
                                Text(
                                    text = unified.take(2000),
                                    style = VerreType.monoSmall,
                                    color = c.ink2,
                                )
                            }
                        }
                        else -> {
                            block.text?.let { txt ->
                                Text(
                                    text = txt.take(1500),
                                    style = VerreType.facts,
                                    color = c.ink2,
                                )
                            }
                        }
                    }
                }
                tool.childThreadIds.forEach { childId ->
                    VerreButton(
                        text = "Inspect child session",
                        style = VerreButtonStyle.Primary,
                        compact = true,
                        onClick = { onOpenChildThread(childId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleTimelineItem(
    item: FfiTimelineItem,
    copyText: String?,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
) {
    val c = VerrePalette.colors
    when (val kind = item.kind) {
        is FfiItemKind.UserMessage -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    color = c.userBubble,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 6.dp,
                    ),
                    modifier = Modifier.widthIn(max = 310.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = kind.text,
                            style = VerreType.prose,
                            color = c.ink,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                if (kind.files.isNotEmpty() || kind.imageCount > 0u) {
                    Text(
                        text = buildList {
                            kind.files.forEach { add("@$it") }
                            if (kind.imageCount > 0u) add("${kind.imageCount} image(s)")
                        }.joinToString("  "),
                        style = VerreType.monoSmall,
                        color = c.faint,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }

        is FfiItemKind.AgentMessage -> {
            SelectionContainer {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VerreMarkdown(text = kind.text)
                    if (kind.streaming) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(width = 7.dp, height = 14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(c.ink3),
                        )
                    }
                }
            }
        }

        is FfiItemKind.Plan -> {
            VerreCard(
                backgroundColor = c.subtle,
                borderColor = c.lineSubtle,
                cornerRadius = 14.dp,
                padding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Plan", style = VerreType.section, color = c.ink2)
                Spacer(Modifier.height(6.dp))
                kind.entries.forEach { entry ->
                    val mark = when (entry.status) {
                        "completed" -> "✓"
                        "in_progress" -> "•"
                        else -> "○"
                    }
                    Text(
                        text = "$mark  ${entry.content}",
                        style = VerreType.facts,
                        color = if (entry.status == "completed") c.faint else c.ink,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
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
            val isErr = kind.level == "error"
            VerreCard(
                backgroundColor = if (isErr) c.dangerTint else c.subtle,
                borderColor = if (isErr) c.dangerBorder else c.lineSubtle,
                cornerRadius = 12.dp,
                padding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = kind.text,
                    style = VerreType.facts,
                    color = if (isErr) c.danger else c.ink2,
                )
            }
        }

        is FfiItemKind.TurnEnd -> {
            val clipboard = LocalClipboardManager.current
            var copied by remember { mutableStateOf(false) }
            LaunchedEffect(copied) {
                if (copied) {
                    delay(1400)
                    copied = false
                }
            }
            val meta = buildList {
                kind.durationMs?.let { ms -> add("${"%.1f".format(ms.toDouble() / 1000.0)}s") }
                kind.usage?.output?.let { out -> add("$out tok") }
                if (kind.stopReason != "end_turn") add(kind.stopReason)
            }.joinToString(" · ")

            if (meta.isNotEmpty() || !copyText.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = VerreType.caption.tabular,
                            color = c.faint,
                        )
                    }
                    if (!copyText.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(copyText))
                                    copied = true
                                }
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy reply",
                                tint = if (copied) c.online else c.faint,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (copied) "Copied" else "Copy",
                                style = VerreType.caption,
                                color = if (copied) c.online else c.faint,
                            )
                        }
                    }
                }
            }
        }

        is FfiItemKind.Reasoning, is FfiItemKind.ToolCall -> Unit
    }
}

@Composable
private fun InteractionRequestCard(
    request: FfiInteractionRequest,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
) {
    val c = VerrePalette.colors
    if (request.resolved) {
        // Quiet resolved receipt
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.subtle)
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = c.online,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = request.title,
                style = VerreType.facts,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = request.resolutionSummary ?: "Resolved",
                style = VerreType.caption,
                color = c.faint,
            )
        }
        return
    }

    VerreCard(
        backgroundColor = c.card,
        borderColor = c.attentionBorder,
        cornerRadius = 18.dp,
        padding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Warm header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.attentionTint)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(c.attentionDot),
            )
            Text(
                text = if (request.isPermission) "Approval needed" else "Input requested",
                style = VerreType.section,
                color = c.attention,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = request.title,
                style = VerreType.rowTitle,
                color = c.ink,
            )

            request.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                Text(
                    text = detail,
                    style = VerreType.monoSmall,
                    color = c.ink2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.codeBlock)
                        .padding(10.dp),
                )
            }

            if (request.isPermission) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    request.permissionOptions.forEach { opt ->
                        val style = when {
                            opt.kind.startsWith("reject") -> VerreButtonStyle.Danger
                            opt.kind == "allow_once" -> VerreButtonStyle.InkFill
                            else -> VerreButtonStyle.Subtle
                        }
                        VerreButton(
                            text = opt.label,
                            style = style,
                            compact = true,
                            onClick = { onRespondPermission(request.requestId, opt.id) },
                        )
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
                        Text(q.text, style = VerreType.rowTitle, color = c.ink)
                        val current = selections[q.id].orEmpty()
                        q.choices.forEach { choice ->
                            val picked = choice.label in current
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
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
                                Text(choice.label, style = VerreType.body, color = c.ink)
                            }
                        }
                        if (q.allowFreeText) {
                            VerreInputField(
                                value = freeText[q.id].orEmpty(),
                                onValueChange = { freeText[q.id] = it },
                                placeholder = "Custom answer…",
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VerreButton(
                        text = "Submit",
                        style = VerreButtonStyle.InkFill,
                        compact = true,
                        onClick = {
                            val merged = request.questions.associate { q ->
                                val list = buildList {
                                    addAll(selections[q.id].orEmpty())
                                    freeText[q.id]?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                                }
                                q.id to list
                            }
                            onRespondQuestions(request.requestId, merged)
                        },
                    )
                    VerreButton(
                        text = "Cancel",
                        style = VerreButtonStyle.Subtle,
                        compact = true,
                        onClick = { onCancelRequest(request.requestId) },
                    )
                }
            }
        }
    }
}
