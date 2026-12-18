package dev.verre.mobile.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.data.AudioRecorder
import dev.verre.mobile.data.SessionUiState
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ffi.FfiImageAttachment
import dev.verre.mobile.ffi.FfiInteractionRequest
import dev.verre.mobile.ffi.FfiItemKind
import dev.verre.mobile.ffi.FfiMentionTarget
import dev.verre.mobile.ffi.FfiRawEntry
import dev.verre.mobile.ffi.FfiSlashCommand
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadTimeline
import dev.verre.mobile.ffi.FfiTimelineItem
import dev.verre.mobile.ffi.FfiToolCall
import dev.verre.mobile.ui.components.ComposerUsageBar
import dev.verre.mobile.ui.components.DiffStats
import dev.verre.mobile.ui.components.MdLinkTarget
import dev.verre.mobile.ui.components.UsageDetailsSheet
import dev.verre.mobile.ui.components.VerreAgentBadge
import dev.verre.mobile.ui.components.VerreBottomSheet
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreDiffBlock
import dev.verre.mobile.ui.components.VerreDrawerIcon
import dev.verre.mobile.ui.components.VerreDropdownMenu
import dev.verre.mobile.ui.components.VerreGhostIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreMarkdown
import dev.verre.mobile.ui.components.VerreMenuDivider
import dev.verre.mobile.ui.components.VerreMenuItem
import dev.verre.mobile.ui.components.VerreOptionPickerSheet
import dev.verre.mobile.ui.components.VerreProjectMonogram
import dev.verre.mobile.ui.components.VerreTerminalBlock
import dev.verre.mobile.ui.components.VerreTopBar
import dev.verre.mobile.ui.components.computeDiffStats
import dev.verre.mobile.ui.components.formatChoiceLabel
import dev.verre.mobile.ui.components.isDangerChoice
import dev.verre.mobile.ui.components.optionCategoryIcon
import dev.verre.mobile.ui.components.partitionConfigOptions
import dev.verre.mobile.ui.components.unwrapShellCommand
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private data class LocalImageDraft(
    val id: String,
    val preview: Bitmap,
    val attachment: FfiImageAttachment,
)

private sealed interface MentionSuggestion {
    val key: String
    val badge: String
    val label: String
    val detail: String?

    data class WorkspaceFile(val path: String) : MentionSuggestion {
        override val key: String get() = "file:$path"
        override val badge: String get() = "file"
        override val label: String get() = path
        override val detail: String? get() = null
    }

    data class AgentTarget(val target: FfiMentionTarget) : MentionSuggestion {
        override val key: String get() = "${target.kind}:${target.name}"
        override val badge: String get() = target.kind
        override val label: String get() = target.name
        override val detail: String? get() = target.description
    }
}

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

private suspend fun loadImageAttachmentFromUri(
    context: Context,
    uri: Uri,
): LocalImageDraft? = withContext(Dispatchers.IO) {
    runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext null
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return@withContext null
        val maxSide = 2048
        val scaled = if (decoded.width > maxSide || decoded.height > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).roundToInt().coerceAtLeast(1),
                (decoded.height * ratio).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        val compressed = out.toByteArray()
        val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
        LocalImageDraft(
            id = "${uri}_${System.nanoTime()}",
            preview = scaled,
            attachment = FfiImageAttachment(
                mimeType = "image/jpeg",
                base64Data = b64,
            ),
        )
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConversationScreen(
    threadId: String,
    uiState: SessionUiState,
    sessionManager: VerreSessionManager,
    onBack: () -> Unit,
    onOpenThread: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    val recorder = remember { AudioRecorder(scope) }

    val initialDraft = remember(threadId, uiState.activeHost?.origin) {
        sessionManager.getDraft(threadId)
    }
    var loading by remember(threadId) { mutableStateOf(true) }
    var draftText by remember(threadId) { mutableStateOf(initialDraft.text) }
    val attachedFiles = remember(threadId) {
        mutableStateListOf<String>().apply { addAll(initialDraft.files) }
    }
    val attachedImages = remember(threadId) { mutableStateListOf<LocalImageDraft>() }
    var sending by remember(threadId) { mutableStateOf(false) }
    var recordingVoice by remember { mutableStateOf(false) }
    var transcribingVoice by remember { mutableStateOf(false) }

    var showWorkspaceSheet by remember { mutableStateOf(false) }
    var activeFileLink by remember { mutableStateOf<MdLinkTarget.File?>(null) }
    var showRawLogSheet by remember { mutableStateOf(false) }
    var rawEntries by remember { mutableStateOf<List<FfiRawEntry>>(emptyList()) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showComposerAddMenu by remember { mutableStateOf(false) }
    var activeOptionPicker by remember { mutableStateOf<FfiConfigOption?>(null) }
    var showExtraOptionsSheet by remember { mutableStateOf(false) }
    var showUsageDetailsSheet by remember { mutableStateOf(false) }

    var fileSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var agentMentionTargets by remember { mutableStateOf<List<FfiMentionTarget>>(emptyList()) }
    var loadedMentionKey by remember { mutableStateOf<String?>(null) }
    var headerGitStatus by remember(threadId) { mutableStateOf<FfiGitStatus?>(null) }

    val timeline: FfiThreadTimeline? = uiState.timelines[threadId]
    val thread = timeline?.thread ?: uiState.threads.firstOrNull { it.id == threadId }
    val agent = uiState.agents.firstOrNull { it.id == thread?.agentId }
    val isRunning = thread?.status == FfiThreadStatus.RUNNING
    val blocks = remember(timeline?.items) { groupTimelineItems(timeline?.items.orEmpty()) }

    val latestDraftText by rememberUpdatedState(draftText)
    val latestAttachedFiles by rememberUpdatedState(attachedFiles.toList())

    // Debounced draft persistence so edits survive app kills too.
    LaunchedEffect(threadId, draftText, attachedFiles.size) {
        delay(220)
        sessionManager.saveDraft(threadId, draftText, attachedFiles.toList())
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && recorder.start()) {
            recordingVoice = true
            scope.launch { sessionManager.voiceWarmup() }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            uris.forEach { uri ->
                loadImageAttachmentFromUri(context, uri)?.let { img ->
                    attachedImages.add(img)
                }
            }
        }
    }

    LaunchedEffect(threadId) {
        loading = true
        sessionManager.openThread(threadId)
        loading = false
    }

    // Lightly refresh git diff summary for the Desktop-style header chip (± N +A -D) on open and turn end.
    LaunchedEffect(thread?.cwd, isRunning) {
        val cwd = thread?.cwd?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (!isRunning) {
            sessionManager.gitStatus(cwd).onSuccess { headerGitStatus = it }
        }
    }

    DisposableEffect(threadId) {
        onDispose {
            // Immediately flush draft when navigating back so nothing is ever lost.
            sessionManager.saveDraft(threadId, latestDraftText, latestAttachedFiles)
            if (recorder.isRecording) recorder.stop()
            scope.launch { sessionManager.closeThread(threadId) }
        }
    }

    LaunchedEffect(blocks.size) {
        if (blocks.isNotEmpty()) {
            listState.animateScrollToItem(blocks.lastIndex)
        }
    }

    fun appendMentionPath(path: String) {
        val sep = if (draftText.isEmpty() || draftText.last().isWhitespace()) "" else " "
        draftText = "$draftText$sep@$path "
        if (path !in attachedFiles) attachedFiles.add(path)
    }

    // Detect active @mention query at end of composer text.
    val mentionMatch = remember(draftText) {
        Regex("(?:^|\\s)@([^\\s@]*)$").find(draftText)
    }

    // Fetch workspace file suggestions + agent mention targets (skills/plugins/apps) on @.
    LaunchedEffect(mentionMatch?.value, thread?.cwd, agent?.id, agent?.mentionTargets) {
        val cwd = thread?.cwd
        if (mentionMatch == null || cwd.isNullOrBlank()) {
            fileSuggestions = emptyList()
            return@LaunchedEffect
        }
        val query = mentionMatch.groupValues[1]
        if (agent?.mentionTargets == true) {
            val cacheKey = "${agent.id}\n$cwd"
            if (loadedMentionKey != cacheKey) {
                sessionManager.agentMentions(agent.id, cwd)
                    .onSuccess {
                        agentMentionTargets = it
                        loadedMentionKey = cacheKey
                    }
            }
        }
        delay(80)
        sessionManager.findFiles(cwd, query)
            .onSuccess { fileSuggestions = it.take(10) }
            .onFailure { fileSuggestions = emptyList() }
    }

    val mentionSuggestions = remember(mentionMatch?.value, fileSuggestions, agentMentionTargets) {
        if (mentionMatch == null) return@remember emptyList<MentionSuggestion>()
        val query = mentionMatch.groupValues[1].lowercase()
        val matchedTargets = agentMentionTargets
            .filter {
                query.isEmpty() ||
                    it.name.lowercase().contains(query) ||
                    (it.description?.lowercase()?.contains(query) == true)
            }
            .take(6)
            .map { MentionSuggestion.AgentTarget(it) }
        val matchedFiles = fileSuggestions
            .take(8)
            .map { MentionSuggestion.WorkspaceFile(it) }
        matchedTargets + matchedFiles
    }

    // Detect active /slash command autocomplete (when input starts with / and no space yet).
    val slashSuggestions = remember(draftText, timeline?.commands) {
        val match = Regex("^/(\\S*)$").matchEntire(draftText) ?: return@remember emptyList<FfiSlashCommand>()
        val query = match.groupValues[1].lowercase()
        val commands = timeline?.commands.orEmpty()
        commands.filter { cmd ->
            query.isEmpty() ||
                cmd.name.lowercase().contains(query) ||
                (cmd.description?.lowercase()?.contains(query) == true)
        }.take(8)
    }

    val unrecognizedSlashCommand = remember(draftText, timeline?.commands, slashSuggestions) {
        val trimmed = draftText.trimStart()
        if (!trimmed.startsWith("/")) {
            null
        } else {
            val cmdName = trimmed.substring(1).substringBefore(' ').trim()
            if (cmdName.isEmpty() || slashSuggestions.isNotEmpty()) {
                null
            } else {
                val known = timeline?.commands?.any { it.name.equals(cmdName, ignoreCase = true) } == true
                if (known) null else "/$cmdName"
            }
        }
    }

    val handleOpenLink: (MdLinkTarget) -> Unit = { target ->
        when (target) {
            is MdLinkTarget.Web -> runCatching { uriHandler.openUri(target.url) }
            is MdLinkTarget.File -> activeFileLink = target
        }
    }

    val hostDisplayName = uiState.activeHost?.displayName
        ?: uiState.appInfo?.hostname?.takeUnless { it.equals("localhost", ignoreCase = true) }
        ?: "Verre"
    val folderDisplayName = remember(thread?.cwd) {
        thread?.cwd?.substringAfterLast('/')?.substringAfterLast('\\')?.takeIf { it.isNotBlank() }
    }
    val isHostOnline = uiState.connectionState is FfiConnectionState.Connected

    val gitChangeCount = headerGitStatus?.files?.size ?: 0
    val gitAdds = remember(headerGitStatus) {
        headerGitStatus?.files?.sumOf { it.additions?.toInt() ?: 0 } ?: 0
    }
    val gitDels = remember(headerGitStatus) {
        headerGitStatus?.files?.sumOf { it.deletions?.toInt() ?: 0 } ?: 0
    }

    Scaffold(
        containerColor = c.canvas,
        topBar = {
            VerreTopBar(
                backgroundColor = c.canvas,
                showDivider = true,
                leading = {
                    VerreGhostIconButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = c.ink,
                        iconSize = 22.dp,
                        onClick = onBack,
                    )
                },
                title = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showOverflowMenu = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        // Breadcrumb row matching Verre Desktop: [AgentIcon] [live dot] [Monogram project]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            VerreAgentBadge(agentId = thread?.agentId, size = 14.dp)
                            val liveDotColor = when {
                                isRunning -> c.control
                                thread?.status == FfiThreadStatus.AWAITING_INPUT -> c.attentionDot
                                thread?.live == true -> c.online
                                else -> Color.Transparent
                            }
                            if (liveDotColor != Color.Transparent) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(liveDotColor),
                                )
                            }
                            if (folderDisplayName != null) {
                                VerreProjectMonogram(name = folderDisplayName, size = 14.dp)
                                Text(
                                    text = folderDisplayName,
                                    style = VerreType.caption,
                                    color = c.ink3,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Text(
                                    text = hostDisplayName,
                                    style = VerreType.caption,
                                    color = c.ink3,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = thread?.title?.ifBlank { "Untitled conversation" } ?: "Conversation",
                            style = VerreType.navTitle.copy(fontSize = 15.5.sp),
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (!thread?.cwd.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showWorkspaceSheet = true }
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (gitChangeCount > 0) {
                                Text(
                                    text = "± $gitChangeCount",
                                    style = VerreType.caption.tabular.copy(fontWeight = FontWeight.Medium),
                                    color = c.ink2,
                                )
                                if (gitAdds > 0) {
                                    Text(
                                        text = "+$gitAdds",
                                        style = VerreType.caption.tabular,
                                        color = c.diffAddText,
                                    )
                                }
                                if (gitDels > 0) {
                                    Text(
                                        text = "-$gitDels",
                                        style = VerreType.caption.tabular,
                                        color = c.diffDelText,
                                    )
                                }
                            } else {
                                VerreDrawerIcon(size = 17.dp, tint = c.ink2)
                            }
                        }
                    }
                    Box {
                        VerreGhostIconButton(
                            icon = Icons.Default.MoreHoriz,
                            contentDescription = "Conversation actions",
                            tint = c.ink2,
                            size = 34.dp,
                            iconSize = 19.dp,
                            onClick = { showOverflowMenu = true },
                        )
                        VerreDropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            VerreMenuItem(
                                text = "Raw wire log",
                                icon = Icons.Default.Terminal,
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
                                VerreMenuItem(
                                    text = "Fork conversation",
                                    icon = Icons.AutoMirrored.Filled.CallSplit,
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
                                VerreMenuItem(
                                    text = if (thread.pinned) "Unpin" else "Pin",
                                    icon = Icons.Default.PushPin,
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            sessionManager.updateThread(threadId, pinned = !thread.pinned)
                                        }
                                    },
                                )
                                VerreMenuDivider()
                                VerreMenuItem(
                                    text = "Archive",
                                    icon = Icons.Default.Archive,
                                    muted = true,
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            sessionManager.updateThread(threadId, archived = true)
                                                .onSuccess { onBack() }
                                        }
                                    },
                                )
                                if (thread.live) {
                                    VerreMenuItem(
                                        text = "Detach runtime",
                                        icon = Icons.Default.LinkOff,
                                        muted = true,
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

                // /slash command autocomplete popup (matches Verre Desktop Composer.tsx)
                if (slashSuggestions.isNotEmpty()) {
                    VerreCard(
                        cornerRadius = 16.dp,
                        padding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp),
                        ) {
                            slashSuggestions.forEachIndexed { idx, cmd ->
                                if (idx > 0) VerreHairlineDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            draftText = "/${cmd.name} "
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "/${cmd.name}",
                                                style = VerreType.monoSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = c.ink,
                                            )
                                            cmd.inputHint?.takeIf { it.isNotBlank() }?.let { hint ->
                                                Text(
                                                    text = hint,
                                                    style = VerreType.monoSmall,
                                                    color = c.faint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        cmd.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                            Text(
                                                text = desc,
                                                style = VerreType.caption,
                                                color = c.ink2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (cmd.native) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(c.subtle)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text("native", style = VerreType.monoSmall, color = c.faint)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // @file and agent mention target popup (skills/plugins/apps + workspace files)
                if (mentionSuggestions.isNotEmpty()) {
                    VerreCard(
                        cornerRadius = 16.dp,
                        padding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp),
                        ) {
                            items(mentionSuggestions, key = { it.key }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when (item) {
                                                is MentionSuggestion.WorkspaceFile -> {
                                                    draftText = draftText.replace(
                                                        Regex("@[^\\s@]*$"),
                                                        "@${item.path} ",
                                                    )
                                                    if (item.path !in attachedFiles) {
                                                        attachedFiles.add(item.path)
                                                    }
                                                }
                                                is MentionSuggestion.AgentTarget -> {
                                                    draftText = draftText.replace(
                                                        Regex("@[^\\s@]*$"),
                                                        "${item.target.insert} ",
                                                    )
                                                }
                                            }
                                            fileSuggestions = emptyList()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(c.subtle)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = item.badge,
                                            style = VerreType.monoSmall,
                                            color = if (item is MentionSuggestion.AgentTarget) c.control else c.ink3,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.label,
                                            style = VerreType.monoSmall,
                                            color = c.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        item.detail?.takeIf { it.isNotBlank() }?.let { desc ->
                                            Text(
                                                text = desc,
                                                style = VerreType.caption,
                                                color = c.ink3,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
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
                    val (primaryOptions, extraOptions) = remember(timeline?.options) {
                        partitionConfigOptions(timeline?.options.orEmpty())
                    }

                    Surface(
                        color = c.composerCard,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, c.line),
                        shadowElevation = if (c.isDark) 0.dp else 1.5.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Attached image thumbnails & @file chips
                            if (attachedImages.isNotEmpty() || attachedFiles.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    attachedImages.forEach { img ->
                                        Box(modifier = Modifier.size(54.dp)) {
                                            Image(
                                                bitmap = img.preview.asImageBitmap(),
                                                contentDescription = "Attached image",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(0.5.dp, c.line, RoundedCornerShape(10.dp)),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.65f))
                                                    .clickable { attachedImages.remove(img) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove image",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp),
                                                )
                                            }
                                        }
                                    }
                                    attachedFiles.forEach { file ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(c.subtle)
                                                .border(0.5.dp, c.lineSubtle, RoundedCornerShape(8.dp))
                                                .padding(start = 7.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                tint = c.ink3,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = file.substringAfterLast('/'),
                                                style = VerreType.monoSmall,
                                                color = c.ink2,
                                                maxLines = 1,
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove file",
                                                tint = c.faint,
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clickable { attachedFiles.remove(file) },
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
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
                                    minLines = 2,
                                    maxLines = 8,
                                    textStyle = VerreType.prose.copy(color = c.ink),
                                    cursorBrush = SolidColor(c.ink),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Reference-style wrapping toolbar: + menu, mode/danger pill, agent-badge model chip, thought chip
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .clickable { showComposerAddMenu = true },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add attachment or mention",
                                                tint = c.ink2,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        VerreDropdownMenu(
                                            expanded = showComposerAddMenu,
                                            onDismissRequest = { showComposerAddMenu = false },
                                        ) {
                                            if (agent?.imageInput == true) {
                                                VerreMenuItem(
                                                    text = "Attach image",
                                                    icon = Icons.Default.AddPhotoAlternate,
                                                    onClick = {
                                                        showComposerAddMenu = false
                                                        photoPickerLauncher.launch(
                                                            PickVisualMediaRequest(
                                                                ActivityResultContracts.PickVisualMedia.ImageOnly,
                                                            ),
                                                        )
                                                    },
                                                )
                                            }
                                            if (!thread?.cwd.isNullOrBlank()) {
                                                VerreMenuItem(
                                                    text = "Mention file (@)",
                                                    icon = Icons.Default.AlternateEmail,
                                                    onClick = {
                                                        showComposerAddMenu = false
                                                        val sep = if (draftText.isEmpty() || draftText.last().isWhitespace()) "" else " "
                                                        draftText = "$draftText$sep@"
                                                    },
                                                )
                                            }
                                            if (!timeline?.commands.isNullOrEmpty()) {
                                                VerreMenuItem(
                                                    text = "Slash command (/)",
                                                    icon = Icons.Default.Terminal,
                                                    onClick = {
                                                        showComposerAddMenu = false
                                                        draftText = if (draftText.isBlank()) "/" else draftText
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    // Desktop canonical order: Model -> Thought level -> Modes/Approval (amber warning for permissive choices)
                                    primaryOptions.forEach { option ->
                                        val activeChoice =
                                            option.choices.firstOrNull { it.value == option.currentValue }
                                        val danger = isDangerChoice(option, activeChoice)
                                        val isModel = option.category == FfiConfigCategory.MODEL
                                        val isThought = option.category == FfiConfigCategory.THOUGHT_LEVEL
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { activeOptionPicker = option }
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (danger || isThought || option.category == FfiConfigCategory.MODE) {
                                                Icon(
                                                    imageVector = optionCategoryIcon(option, activeChoice),
                                                    contentDescription = null,
                                                    tint = if (danger) c.attention else c.ink3,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                            Text(
                                                text = activeChoice?.let { formatChoiceLabel(option, it) }
                                                    ?: option.currentValue.ifBlank { option.name },
                                                style = VerreType.facts.copy(
                                                    fontWeight = if (isModel || danger) FontWeight.Medium else FontWeight.Normal,
                                                ),
                                                color = when {
                                                    danger -> c.attention
                                                    isModel -> c.ink
                                                    else -> c.ink2
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = if (isModel) 132.dp else 118.dp),
                                            )
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = if (danger) c.attention.copy(alpha = 0.7f) else c.faint,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }

                                    if (extraOptions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { showExtraOptionsSheet = true }
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = "More options",
                                                tint = c.ink3,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "+${extraOptions.size}",
                                                style = VerreType.caption.tabular,
                                                color = c.ink2,
                                            )
                                        }
                                    }
                                }

                                // Voice & Send/Stop actions anchored bottom-right
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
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

                                    val hasPayload = draftText.isNotBlank() || attachedImages.isNotEmpty()
                                    val showStop = isRunning && !hasPayload
                                    val canSend = !sending && hasPayload
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    showStop -> c.danger
                                                    canSend -> c.inkFill
                                                    else -> c.subtle
                                                },
                                            )
                                            .clickable(enabled = showStop || canSend) {
                                                if (showStop) {
                                                    scope.launch { sessionManager.interruptThread(threadId) }
                                                } else {
                                                    val textToSend = draftText
                                                    val filesToSend = attachedFiles.toList()
                                                    val imagesToSend = attachedImages.toList()
                                                    draftText = ""
                                                    attachedFiles.clear()
                                                    attachedImages.clear()
                                                    sessionManager.clearDraft(threadId)
                                                    scope.launch {
                                                        sending = true
                                                        val res = sessionManager.sendMessage(
                                                            threadId = threadId,
                                                            text = textToSend,
                                                            files = filesToSend,
                                                            images = imagesToSend.map { it.attachment },
                                                        )
                                                        if (res.isFailure && draftText.isEmpty()) {
                                                            draftText = textToSend
                                                            attachedFiles.addAll(filesToSend)
                                                            attachedImages.addAll(imagesToSend)
                                                            sessionManager.saveDraft(threadId, textToSend, filesToSend)
                                                        }
                                                        sending = false
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (showStop) Icons.Default.Stop else Icons.Default.ArrowUpward,
                                            contentDescription = if (showStop) "Stop" else "Send",
                                            tint = when {
                                                showStop -> Color.White
                                                canSend -> c.onFill
                                                else -> c.faint
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom status bar below composer (host + folder on left, quota ring + context pie on right)
                    ComposerUsageBar(
                        usage = timeline?.usage,
                        agent = agent,
                        hostName = hostDisplayName,
                        isHostOnline = isHostOnline,
                        folderName = folderDisplayName ?: "Quick chat",
                        onOpenDetails = { showUsageDetailsSheet = true },
                    )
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
                                cwd = thread?.cwd,
                                onOpenChildThread = onOpenThread,
                                onOpenLink = handleOpenLink,
                                onPreviewFile = { relPath ->
                                    activeFileLink = MdLinkTarget.File(
                                        path = relPath,
                                        line = null,
                                        label = relPath,
                                    )
                                },
                            )
                        }
                        is TimelineBlock.Single -> {
                            SingleTimelineItem(
                                item = block.item,
                                copyText = block.copyText,
                                onOpenLink = handleOpenLink,
                                onForkTurn = if (agent?.forkAtTurn == true && !isRunning && block.item.turnId != null) {
                                    {
                                        scope.launch {
                                            sessionManager.forkThread(threadId, block.item.turnId)
                                                .onSuccess { forked -> onOpenThread(forked.id) }
                                        }
                                    }
                                } else if (agent?.forkWhole == true && !isRunning) {
                                    {
                                        scope.launch {
                                            sessionManager.forkThread(threadId)
                                                .onSuccess { forked -> onOpenThread(forked.id) }
                                        }
                                    }
                                } else {
                                    null
                                },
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
            timelineItems = timeline?.items.orEmpty(),
            sessionManager = sessionManager,
            onMentionFile = { relPath -> appendMentionPath(relPath) },
            onDismiss = { showWorkspaceSheet = false },
        )
    }

    activeFileLink?.let { fileTarget ->
        FileLinkSheet(
            target = fileTarget,
            threadCwd = thread?.cwd,
            projects = uiState.projects,
            sessionManager = sessionManager,
            onMentionFile = if (!thread?.cwd.isNullOrBlank()) {
                { relPath -> appendMentionPath(relPath) }
            } else {
                null
            },
            onDismiss = { activeFileLink = null },
        )
    }

    if (showRawLogSheet) {
        VerreBottomSheet(onDismissRequest = { showRawLogSheet = false }) {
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

    if (showExtraOptionsSheet) {
        val (_, extraOptions) = remember(timeline?.options) {
            partitionConfigOptions(timeline?.options.orEmpty())
        }
        VerreBottomSheet(onDismissRequest = { showExtraOptionsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("More options", style = VerreType.navTitle, color = c.ink)
                Spacer(Modifier.height(4.dp))
                extraOptions.forEachIndexed { idx, opt ->
                    if (idx > 0) VerreHairlineDivider()
                    val active = opt.choices.firstOrNull { it.value == opt.currentValue }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showExtraOptionsSheet = false
                                activeOptionPicker = opt
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(opt.name, style = VerreType.rowTitle, color = c.ink)
                        Text(
                            text = active?.let { formatChoiceLabel(opt, it) } ?: opt.currentValue,
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    activeOptionPicker?.let { option ->
        VerreOptionPickerSheet(
            option = option,
            currentValue = option.currentValue,
            onSelect = { value ->
                activeOptionPicker = null
                scope.launch {
                    sessionManager.setThreadOption(threadId, option.id, value)
                }
            },
            onDismiss = { activeOptionPicker = null },
        )
    }

    if (showUsageDetailsSheet) {
        UsageDetailsSheet(
            usage = timeline?.usage,
            agent = agent,
            onDismiss = { showUsageDetailsSheet = false },
        )
    }
}

private fun reasoningPreviewLine(text: String, streaming: Boolean): String {
    val flat = text.replace("**", "").replace(Regex("\\s+"), " ").trim()
    if (!streaming) return flat.take(120)
    val heading = Regex("^[ \\t]*\\*\\*(.+?)\\*\\*[ \\t]*$", RegexOption.MULTILINE)
        .findAll(text)
        .lastOrNull()
        ?.groupValues
        ?.getOrNull(1)
    if (!heading.isNullOrBlank()) return heading.replace(Regex("\\s+"), " ").trim()
    return flat.takeLast(120).trim()
}

/**
 * Quiet progressive-disclosure WorkGroup matching Verre Desktop's WorkLog:
 * - Single step renders as one clean row (no redundant wrapper)
 * - Multiple steps collapse into a single "Worked · N steps" line expanding along a hairline rail
 */
@Composable
private fun WorkGroupRow(
    steps: List<FfiTimelineItem>,
    cwd: String?,
    onOpenChildThread: (String) -> Unit,
    onOpenLink: (MdLinkTarget) -> Unit,
    onPreviewFile: (String) -> Unit,
) {
    val c = VerrePalette.colors
    if (steps.size == 1) {
        WorkStepRow(
            step = steps.first(),
            cwd = cwd,
            onOpenChildThread = onOpenChildThread,
            onOpenLink = onOpenLink,
            onPreviewFile = onPreviewFile,
        )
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
    val summaryText = remember(steps, active) {
        var commands = 0
        var edits = 0
        var reads = 0
        var otherTools = 0
        steps.forEach { step ->
            val tool = (step.kind as? FfiItemKind.ToolCall)?.tool ?: return@forEach
            when (tool.kind) {
                "execute" -> commands++
                "edit", "delete", "move" -> edits++
                "read" -> reads++
                else -> otherTools++
            }
        }
        buildList {
            add(if (active) "Working · ${steps.size} steps" else "Worked · ${steps.size} steps")
            if (commands > 0) add("Ran $commands ${if (commands == 1) "command" else "commands"}")
            if (edits > 0) add("Edited $edits ${if (edits == 1) "file" else "files"}")
            if (reads > 0) add("Read $reads ${if (reads == 1) "file" else "files"}")
            if (otherTools > 0) add("$otherTools web/MCP ${if (otherTools == 1) "call" else "calls"}")
        }.joinToString(" · ")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (active) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(c.control),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = c.ink3,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = summaryText,
                style = VerreType.facts,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                contentDescription = null,
                tint = c.faint,
                modifier = Modifier.size(15.dp),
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
                    WorkStepRow(
                        step = step,
                        cwd = cwd,
                        onOpenChildThread = onOpenChildThread,
                        onOpenLink = onOpenLink,
                        onPreviewFile = onPreviewFile,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkStepRow(
    step: FfiTimelineItem,
    cwd: String?,
    onOpenChildThread: (String) -> Unit,
    onOpenLink: (MdLinkTarget) -> Unit,
    onPreviewFile: (String) -> Unit,
) {
    val c = VerrePalette.colors
    var expanded by remember(step.id) { mutableStateOf(false) }

    when (val k = step.kind) {
        is FfiItemKind.Reasoning -> {
            val preview = remember(k.text, k.streaming) { reasoningPreviewLine(k.text, k.streaming) }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (k.streaming) "Thinking…" else "Thought",
                        style = VerreType.facts.copy(fontWeight = FontWeight.Medium),
                        color = c.ink2,
                    )
                    if (!expanded && preview.isNotEmpty()) {
                        Text(
                            text = preview,
                            style = VerreType.caption,
                            color = c.faint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = c.faint,
                        modifier = Modifier.size(15.dp),
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.subtle)
                                .padding(10.dp),
                        ) {
                            VerreMarkdown(text = k.text, onOpenLink = onOpenLink)
                        }
                    }
                }
            }
        }
        is FfiItemKind.ToolCall -> {
            ToolStepRow(
                tool = k.tool,
                cwd = cwd,
                onOpenChildThread = onOpenChildThread,
                onPreviewFile = onPreviewFile,
            )
        }
        else -> Unit
    }
}

@Composable
private fun ToolStepRow(
    tool: FfiToolCall,
    cwd: String?,
    onOpenChildThread: (String) -> Unit,
    onPreviewFile: (String) -> Unit,
) {
    val c = VerrePalette.colors
    var expanded by remember(tool.callId) { mutableStateOf(false) }

    val displayTitle = remember(tool.kind, tool.title, tool.name) {
        val raw = tool.title.ifBlank { tool.name ?: tool.kind }
        if (tool.kind == "execute") {
            val unwrapped = unwrapShellCommand(raw)
            val firstLine = unwrapped.lines().firstOrNull { it.isNotBlank() } ?: unwrapped
            if (unwrapped.lines().count { it.isNotBlank() } > 1) "$firstLine …" else firstLine
        } else {
            raw
        }
    }

    val toolDiffStats = remember(tool.content) {
        var adds = 0
        var dels = 0
        tool.content.forEach { block ->
            if (block.kind == "diff") {
                val st = computeDiffStats(block.unifiedDiff, block.oldText, block.newText)
                adds += st.adds
                dels += st.dels
            }
        }
        DiffStats(adds, dels)
    }

    val toolIcon = when (tool.kind) {
        "execute" -> Icons.Default.Terminal
        "edit" -> Icons.Default.Edit
        "read" -> Icons.Default.Description
        "search" -> Icons.Default.Search
        "delete" -> Icons.Default.DeleteOutline
        else -> Icons.Default.Build
    }
    val toolVerb = when (tool.kind) {
        "execute" -> "Ran"
        "edit" -> "Edited"
        "read" -> "Read"
        "search" -> "Searched"
        "delete" -> "Deleted"
        "move" -> "Moved"
        else -> null
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                contentDescription = null,
                tint = c.faint,
                modifier = Modifier.size(15.dp),
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(c.card)
                    .border(0.75.dp, c.line, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = toolIcon,
                    contentDescription = null,
                    tint = if (tool.status == "failed") c.danger else if (tool.status == "in_progress") c.control else c.ink2,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (toolVerb != null) {
                Text(
                    text = toolVerb,
                    style = VerreType.facts.copy(fontWeight = FontWeight.Medium),
                    color = c.ink,
                )
            }
            Text(
                text = displayTitle,
                style = VerreType.facts,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (toolDiffStats.total > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (toolDiffStats.adds > 0) {
                        Text(
                            text = "+${toolDiffStats.adds}",
                            style = VerreType.monoSmall.tabular,
                            color = c.diffAddText,
                        )
                    }
                    if (toolDiffStats.dels > 0) {
                        Text(
                            text = "-${toolDiffStats.dels}",
                            style = VerreType.monoSmall.tabular,
                            color = c.diffDelText,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            val hasRichContent = tool.content.any { it.kind == "diff" || it.kind == "terminal" }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!hasRichContent) {
                    tool.inputJson?.takeIf { it.isNotBlank() }?.let { input ->
                        Text(
                            text = input.take(1500),
                            style = VerreType.monoSmall,
                            color = c.ink2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.codeBlock)
                                .border(0.5.dp, c.lineSubtle, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        )
                    }
                }
                tool.content.forEach { block ->
                    when (block.kind) {
                        "terminal" -> {
                            VerreTerminalBlock(
                                command = block.command,
                                output = block.text,
                                exitCode = block.exitCode,
                            )
                        }
                        "diff" -> {
                            VerreDiffBlock(
                                path = block.path,
                                unifiedDiff = block.unifiedDiff,
                                oldText = block.oldText,
                                newText = block.newText,
                                cwd = cwd,
                                maxHeight = 280.dp,
                                onPreviewFile = onPreviewFile,
                            )
                        }
                        "image" -> {
                            val bmp = remember(block.imageBase64) {
                                block.imageBase64?.let { b64 ->
                                    runCatching {
                                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    }.getOrNull()
                                }
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Tool output image",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(0.5.dp, c.lineSubtle, RoundedCornerShape(10.dp)),
                                )
                            }
                        }
                        else -> {
                            block.text?.takeIf { it.isNotBlank() }?.let { txt ->
                                Text(
                                    text = txt.take(2000),
                                    style = VerreType.monoSmall,
                                    color = c.ink2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.codeBlock)
                                        .border(0.5.dp, c.lineSubtle, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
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
    onOpenLink: (MdLinkTarget) -> Unit,
    onForkTurn: (() -> Unit)?,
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.widthIn(max = 315.dp),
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
                    VerreMarkdown(text = kind.text, onOpenLink = onOpenLink)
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
            val isWarn = kind.level == "warning" ||
                kind.text.contains("compact", ignoreCase = true) ||
                kind.text.contains("context", ignoreCase = true)
            if (isErr) {
                VerreCard(
                    backgroundColor = c.dangerTint,
                    borderColor = c.dangerBorder,
                    cornerRadius = 12.dp,
                    padding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = kind.text,
                        style = VerreType.facts,
                        color = c.danger,
                    )
                }
            } else if (isWarn) {
                // Sleek inline amber notice matching Verre Desktop's compaction warning row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = c.attention,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = kind.text,
                        style = VerreType.facts,
                        color = c.attention,
                    )
                }
            } else {
                Text(
                    text = kind.text,
                    style = VerreType.facts,
                    color = c.ink3,
                    modifier = Modifier.padding(vertical = 2.dp, horizontal = 2.dp),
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
                kind.durationMs?.let { ms ->
                    val totalSecs = (ms.toDouble() / 1000.0).roundToInt()
                    val formatted = when {
                        totalSecs >= 60 -> "${totalSecs / 60}m ${totalSecs % 60}s"
                        totalSecs >= 10 -> "${totalSecs}s"
                        else -> "${"%.1f".format(ms.toDouble() / 1000.0)}s"
                    }
                    add(formatted)
                }
                if (kind.stopReason != "end_turn") add(kind.stopReason)
            }.joinToString(" · ")

            if (meta.isNotEmpty() || !copyText.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!copyText.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(copyText))
                                    copied = true
                                }
                                .padding(3.dp),
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy reply",
                                tint = if (copied) c.online else c.faint,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    if (onForkTurn != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onForkTurn)
                                .padding(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallSplit,
                                contentDescription = "Fork from here",
                                tint = c.faint,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = VerreType.facts.tabular,
                            color = c.faint,
                        )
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
