package dev.verre.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Difference
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiInteractionRequest
import dev.verre.mobile.ffi.FfiItemKind
import dev.verre.mobile.ffi.FfiMessageEditAction
import dev.verre.mobile.ffi.FfiThreadFindMatch
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ffi.FfiThreadTimeline
import dev.verre.mobile.ffi.FfiTimelineItem
import dev.verre.mobile.ffi.FfiTokenUsage
import dev.verre.mobile.ffi.FfiToolCall
import dev.verre.mobile.ffi.FfiToolContent
import dev.verre.mobile.ffi.FfiTurnRun
import dev.verre.mobile.ffi.isNativeForkTurn
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface TimelineBlock {
    val key: String
    data class Single(val item: FfiTimelineItem) : TimelineBlock {
        override val key: String get() = "single:${item.id}"
    }
    data class DelegatedCall(val item: FfiTimelineItem) : TimelineBlock {
        override val key: String get() = "delegated:${item.id}"
    }
    data class StepGroup(val items: List<FfiTimelineItem>) : TimelineBlock {
        override val key: String get() = "steps:${items.first().id}"
    }
}

private data class TurnAnswers(
    val ends: Map<String, String>,
    val fallbacks: Map<String, String>,
)

private data class TurnMeta(
    val startedAt: Long?,
    val changed: Boolean,
)

private fun computeTurnMeta(items: List<FfiTimelineItem>): Map<String, TurnMeta> {
    val meta = HashMap<String, TurnMeta>()
    var startedAt: Long? = null
    var prevModel: String? = null
    var prevEffort: String? = null
    fun differs(now: String?, before: String?): Boolean =
        !now.isNullOrEmpty() && !before.isNullOrEmpty() && now != before

    for (item in items) {
        if (item.kind is FfiItemKind.UserMessage) {
            startedAt = startedAt ?: item.ts
        }
        val k = item.kind as? FfiItemKind.TurnEnd ?: continue
        val itemTs = item.ts
        val durMs = k.durationMs
        val fallbackStart = if (itemTs != null && durMs != null) {
            (itemTs - durMs.toLong()).coerceAtLeast(0L)
        } else null
        meta[item.id] = TurnMeta(
            startedAt = startedAt ?: fallbackStart,
            changed = differs(k.run.model, prevModel) || differs(k.run.effort, prevEffort),
        )
        k.run.model?.takeIf { it.isNotEmpty() }?.let { prevModel = it }
        k.run.effort?.takeIf { it.isNotEmpty() }?.let { prevEffort = it }
        startedAt = null
    }
    return meta
}

private fun choiceLabelFor(options: List<FfiConfigOption>, category: FfiConfigCategory, value: String): String =
    options
        .firstOrNull { it.category == category }
        ?.choices
        ?.firstOrNull { it.value == value }
        ?.name
        ?: value

private fun formatTurnRunSummary(run: FfiTurnRun, options: List<FfiConfigOption>): String? {
    val parts = mutableListOf<String>()
    run.model?.takeIf { it.isNotEmpty() }?.let {
        parts.add(choiceLabelFor(options, FfiConfigCategory.MODEL, it))
    }
    run.effort?.takeIf { it.isNotEmpty() }?.let {
        parts.add(choiceLabelFor(options, FfiConfigCategory.THOUGHT_LEVEL, it))
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun isStartupConfigNotice(text: String): Boolean =
    text.contains("unrecognized configuration setting") ||
        text.contains("Under-development features enabled:") ||
        text.contains("suppress_unstable_features_warning")

private fun isVisibleItem(item: FfiTimelineItem): Boolean = when (val k = item.kind) {
    is FfiItemKind.AgentMessage -> k.streaming || k.text.isNotBlank()
    is FfiItemKind.Reasoning -> k.streaming || k.text.isNotBlank()
    else -> true
}

private fun isUnsettled(item: FfiTimelineItem): Boolean = when (val k = item.kind) {
    is FfiItemKind.AgentMessage -> k.streaming
    is FfiItemKind.Reasoning -> k.streaming
    is FfiItemKind.ToolCall -> k.tool.status == "pending" || k.tool.status == "in_progress"
    is FfiItemKind.Request -> !k.request.resolved
    else -> false
}

private fun isLogItem(item: FfiTimelineItem): Boolean = when (val k = item.kind) {
    is FfiItemKind.Reasoning, is FfiItemKind.ToolCall, is FfiItemKind.Notice -> true
    is FfiItemKind.Request -> k.request.resolved
    else -> false
}

private fun foldedPreambleIds(items: List<FfiTimelineItem>, running: Boolean): Set<String> {
    val folded = HashSet<String>()
    val spans = mutableListOf<List<FfiTimelineItem>>()
    val seenTurns = HashSet<String>()
    var current = mutableListOf<FfiTimelineItem>()

    for (item in items) {
        when (item.kind) {
            is FfiItemKind.UserMessage -> {
                val tid = item.turnId
                val opensTurn = if (tid != null) seenTurns.add(tid) else true
                if (opensTurn && current.isNotEmpty()) {
                    spans.add(current)
                    current = mutableListOf()
                }
                current.add(item)
            }
            is FfiItemKind.TurnEnd -> {
                current.add(item)
                spans.add(current)
                current = mutableListOf()
            }
            else -> current.add(item)
        }
    }
    if (current.isNotEmpty()) spans.add(current)

    val lastSpanIdx = (spans.size - 1).coerceAtLeast(0)
    spans.forEachIndexed { sIdx, span ->
        if (running && sIdx == lastSpanIdx && span.none { it.kind is FfiItemKind.TurnEnd }) {
            return@forEachIndexed
        }
        var lastMsgIdx: Int? = null
        var lastWorkIdx: Int? = null
        span.forEachIndexed { i, it ->
            when (val k = it.kind) {
                is FfiItemKind.AgentMessage -> if (k.streaming || k.text.isNotBlank()) lastMsgIdx = i
                is FfiItemKind.Reasoning, is FfiItemKind.ToolCall -> lastWorkIdx = i
                else -> Unit
            }
        }
        val lw = lastWorkIdx
        val lm = lastMsgIdx
        if (lw != null && lm != null) {
            span.forEachIndexed { i, it ->
                val k = it.kind
                if (k is FfiItemKind.AgentMessage && !k.streaming && i < lw && i < lm) {
                    folded.add(it.id)
                }
            }
        }
    }
    return folded
}

private fun answersByTurn(
    items: List<FfiTimelineItem>,
    running: Boolean,
    preambles: Set<String>,
): TurnAnswers {
    val ends = HashMap<String, String>()
    val fallbacks = HashMap<String, String>()
    val seenTurns = HashSet<String>()
    val texts = mutableListOf<String>()
    var lastAnswer: String? = null
    var unsettled = false

    fun close(finalTurn: Boolean) {
        val ansId = lastAnswer
        if (ansId != null && texts.isNotEmpty() && !unsettled && !(finalTurn && running)) {
            fallbacks[ansId] = texts.joinToString("\n\n")
        }
        texts.clear()
        lastAnswer = null
        unsettled = false
    }

    for (item in items) {
        when (val k = item.kind) {
            is FfiItemKind.UserMessage -> {
                val tid = item.turnId
                val opensTurn = if (tid != null) seenTurns.add(tid) else true
                if (opensTurn) close(finalTurn = false)
            }
            is FfiItemKind.TurnEnd -> {
                ends[item.id] = texts.joinToString("\n\n")
                texts.clear()
                lastAnswer = null
                unsettled = false
            }
            else -> {
                if (isUnsettled(item)) unsettled = true
                if (k is FfiItemKind.AgentMessage && !k.streaming && item.id !in preambles && k.text.isNotBlank()) {
                    texts.add(k.text)
                    lastAnswer = item.id
                }
            }
        }
    }
    close(finalTurn = true)
    return TurnAnswers(ends, fallbacks)
}

private fun isFoldable(item: FfiTimelineItem, preambles: Set<String>): Boolean = when (val k = item.kind) {
    is FfiItemKind.Reasoning -> true
    is FfiItemKind.ToolCall -> k.tool.childThreadIds.isEmpty() && k.tool.subagentSteps.isEmpty() && !k.tool.omittedSubagent
    is FfiItemKind.Notice -> k.level == "info" || (k.level == "warning" && isStartupConfigNotice(k.text))
    is FfiItemKind.Request -> k.request.resolved
    is FfiItemKind.AgentMessage -> item.id in preambles
    else -> false
}

private fun buildTimelineRows(
    items: List<FfiTimelineItem>,
    running: Boolean,
): Triple<List<TimelineBlock>, TurnAnswers, String?> {
    val visible = items.filter(::isVisibleItem)
    val preambles = foldedPreambleIds(visible, running)
    val answers = answersByTurn(items, running, preambles)

    val blocks = mutableListOf<TimelineBlock>()
    var i = 0
    while (i < visible.size) {
        if (isFoldable(visible[i], preambles)) {
            val group = mutableListOf<FfiTimelineItem>()
            while (i < visible.size && isFoldable(visible[i], preambles)) {
                group.add(visible[i])
                i++
            }
            blocks.add(TimelineBlock.StepGroup(group))
        } else {
            val item = visible[i]
            val k = item.kind
            if (k is FfiItemKind.ToolCall && (k.tool.childThreadIds.isNotEmpty() || k.tool.subagentSteps.isNotEmpty() || k.tool.omittedSubagent)) {
                blocks.add(TimelineBlock.DelegatedCall(item))
            } else {
                blocks.add(TimelineBlock.Single(item))
            }
            i++
        }
    }
    val lastTurnEndId = blocks.asReversed().firstOrNull {
        it is TimelineBlock.Single && it.item.kind is FfiItemKind.TurnEnd
    }?.let { (it as TimelineBlock.Single).item.id }

    return Triple(blocks, answers, lastTurnEndId)
}

private fun blockTopPadding(prev: TimelineBlock?, curr: TimelineBlock): Dp {
    if (prev == null) return 0.dp
    val prevItem = when (prev) {
        is TimelineBlock.Single -> prev.item
        is TimelineBlock.DelegatedCall -> prev.item
        is TimelineBlock.StepGroup -> prev.items.last()
    }
    val currItem = when (curr) {
        is TimelineBlock.Single -> curr.item
        is TimelineBlock.DelegatedCall -> curr.item
        is TimelineBlock.StepGroup -> curr.items.first()
    }
    if (currItem.kind is FfiItemKind.TurnEnd) return 4.dp
    if (prevItem.kind is FfiItemKind.TurnEnd || currItem.kind is FfiItemKind.UserMessage) return 18.dp
    val prevLog = prev is TimelineBlock.StepGroup || isLogItem(prevItem)
    val currLog = curr is TimelineBlock.StepGroup || isLogItem(currItem)
    if (prevLog && currLog) return 2.dp
    if (prevLog || currLog) return 8.dp
    return 12.dp
}

private fun toolDiffCounts(content: List<FfiToolContent>): Pair<Int, Int> {
    var add = 0
    var del = 0
    for (block in content) {
        when (block.kind) {
            "diff" -> {
                val unified = block.unifiedDiff
                if (unified != null) {
                    for ((kind, _) in classifyUnifiedDiffLines(unified)) {
                        when (kind) {
                            DiffLineKind.Add -> add++
                            DiffLineKind.Del -> del++
                            else -> Unit
                        }
                    }
                } else {
                    block.oldText?.let { del += it.lines().size }
                    block.newText?.let { add += it.lines().size }
                }
            }
            "omitted" -> {
                for (f in block.omittedFiles) {
                    add += f.additions.toInt()
                    del += f.deletions.toInt()
                }
            }
        }
    }
    return add to del
}

private fun toolExitCode(call: FfiToolCall): Int? {
    call.content.firstOrNull { it.kind == "omitted" }?.let { return it.exitCode }
    return call.content.firstOrNull { it.kind == "terminal" && it.exitCode != null }?.exitCode
}

private fun formatToolTitle(call: FfiToolCall): String {
    val base = call.title.trim().ifEmpty { call.name ?: "Tool call" }
    if (call.kind == "edit" && !base.contains('.') && !base.contains('/') && !base.contains('\\')) {
        val paths = call.content.flatMap { block ->
            when (block.kind) {
                "diff" -> listOfNotNull(block.path)
                "omitted" -> block.omittedFiles.map { it.path }
                else -> emptyList()
            }
        }
        if (paths.isNotEmpty()) {
            val names = paths.map { shortPath(it) }
            val head = names.take(3).joinToString(", ")
            return if (names.size > 3) "$base · $head +${names.size - 3}" else "$base · $head"
        }
    }
    return base
}

private fun firstLinePreview(text: String): String =
    text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty().replace('\t', ' ')

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/timeline.rs`.
 */
@Composable
fun TimelineView(
    timeline: FfiThreadTimeline,
    threads: List<FfiThreadSummary>,
    agents: List<FfiAgentInfo>,
    editActions: Map<String, FfiMessageEditAction>,
    loadingOlder: Boolean,
    loadOlderError: String?,
    findOpen: Boolean,
    findQuery: String,
    findMatches: List<FfiThreadFindMatch>,
    findActiveIndex: Int,
    findLoading: Boolean,
    findError: String?,
    horizontalPadding: Dp,
    onFindQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onFindClose: () -> Unit,
    onLoadOlder: () -> Unit,
    onLoadToolItem: suspend (String) -> Result<Unit>,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
    onOpenChildThread: (String) -> Unit,
    onPreviewFile: (String) -> Unit,
    onForkThread: (String?) -> Unit,
    onRequestEditMessage: (FfiMessageEditAction, String, List<String>, Int, String?) -> Unit,
    onRequestRewindFiles: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()

    val summary = remember(threads, timeline.thread) {
        threads.firstOrNull { it.id == timeline.thread.id } ?: timeline.thread
    }
    val isRunning = summary.status == FfiThreadStatus.RUNNING
    val agent = remember(agents, summary.agentId) { agents.firstOrNull { it.id == summary.agentId } }

    val idleAndEditable = summary.resumable &&
        summary.status != FfiThreadStatus.RUNNING &&
        summary.status != FfiThreadStatus.AWAITING_INPUT &&
        timeline.queue.isEmpty() &&
        agent != null && agent.installed && agent.error == null
    val canForkAtTurn = idleAndEditable && agent?.forkAtTurn == true
    val canForkWhole = idleAndEditable && agent?.forkWhole == true
    val canRollback = idleAndEditable && agent?.historyRollback == true
    val canRewind = idleAndEditable && agent?.historyRewindFiles == true
    val lastUserMessageId = remember(timeline.items, canRollback) {
        if (!canRollback) null
        else timeline.items.lastOrNull { it.kind is FfiItemKind.UserMessage }?.id
    }

    val (blocks, answers, lastTurnEndId) = remember(timeline.items, isRunning) {
        buildTimelineRows(timeline.items, isRunning)
    }
    val turnMeta = remember(timeline.items) { computeTurnMeta(timeline.items) }

    val expandedStepGroups = remember(timeline.thread.id) { mutableStateMapOf<String, Boolean>() }
    val expandedSteps = remember(timeline.thread.id) { mutableStateMapOf<String, Boolean>() }
    val expandedRawIo = remember(timeline.thread.id) { mutableStateMapOf<String, Boolean>() }
    val loadingToolItems = remember(timeline.thread.id) { mutableStateMapOf<String, Boolean>() }
    val failedToolItems = remember(timeline.thread.id) { mutableStateMapOf<String, String>() }
    val expandedTurnDetails = remember(timeline.thread.id) { mutableStateMapOf<String, Boolean>() }
    val questionSelections = remember(timeline.thread.id) { mutableStateMapOf<String, Map<String, Set<String>>>() }
    val questionFreeText = remember(timeline.thread.id) { mutableStateMapOf<String, Map<String, String>>() }

    fun triggerLoadToolItem(itemId: String) {
        if (loadingToolItems[itemId] == true) return
        failedToolItems.remove(itemId)
        loadingToolItems[itemId] = true
        scope.launch {
            val res = onLoadToolItem(itemId)
            loadingToolItems.remove(itemId)
            res.onFailure { err ->
                failedToolItems[itemId] = err.message ?: "Load failed"
            }
        }
    }

    // Per-thread LazyListState with reverseLayout = true:
    // index 0 is the visual bottom (newest message) and older history appends to higher indices,
    // so prepending older messages NEVER shifts visible items or interrupts upward scrolling.
    val listState = remember(timeline.thread.id) { LazyListState() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Dismiss soft keyboard naturally when user drags the conversation timeline
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            keyboardController?.hide()
        }
    }

    val isNearBottom by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex <= 1
        }
    }

    // Auto-stick to bottom when a new tail block arrives (never when older history is prepended)
    val tailBlockKey = blocks.lastOrNull()?.key
    var prevTailBlockKey by remember(timeline.thread.id) { mutableStateOf(tailBlockKey) }
    LaunchedEffect(tailBlockKey) {
        val changed = tailBlockKey != prevTailBlockKey
        prevTailBlockKey = tailBlockKey
        if (changed && isNearBottom && blocks.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    // Smooth auto-load older messages when approaching the top of loaded history.
    // Because reverseLayout = true anchors at the visual bottom, newly loaded items appear
    // seamlessly above the current viewport with zero scroll jump.
    val oldestItemId = timeline.items.firstOrNull()?.id
    val shouldLoadOlder by remember(timeline.hasMore, loadingOlder, loadOlderError, blocks.size, listState) {
        derivedStateOf {
            if (!timeline.hasMore || loadingOlder || loadOlderError != null || blocks.isEmpty()) {
                false
            } else {
                val layout = listState.layoutInfo
                val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
                layout.totalItemsCount > 2 && lastVisible >= (blocks.size - 3).coerceAtLeast(1)
            }
        }
    }
    LaunchedEffect(shouldLoadOlder, oldestItemId) {
        if (shouldLoadOlder) onLoadOlder()
    }

    // Scroll to active find match (mapped into reverseLayout index space)
    val activeFindItemId = if (findOpen && findMatches.isNotEmpty()) {
        findMatches.getOrNull(findActiveIndex)?.itemId
    } else null

    LaunchedEffect(activeFindItemId) {
        if (activeFindItemId != null) {
            val blockIdx = blocks.indexOfFirst { block ->
                when (block) {
                    is TimelineBlock.Single -> block.item.id == activeFindItemId
                    is TimelineBlock.DelegatedCall -> block.item.id == activeFindItemId
                    is TimelineBlock.StepGroup -> block.items.any { it.id == activeFindItemId }
                }
            }
            if (blockIdx >= 0) {
                val targetBlock = blocks[blockIdx]
                if (targetBlock is TimelineBlock.StepGroup) {
                    expandedStepGroups[targetBlock.key] = true
                }
                val reversedIdx = 1 + (blocks.lastIndex - blockIdx)
                listState.animateScrollToItem(reversedIdx)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Floating in-thread find bar matching Verre's ThreadFindBar
            if (findOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            shadowElevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                VerreTextField(
                                    value = findQuery,
                                    onValueChange = onFindQueryChange,
                                    placeholder = s.findPlaceholder,
                                    leadingIcon = Icons.Outlined.Search,
                                    clearable = true,
                                    imeAction = ImeAction.Search,
                                    onSubmit = onFindNext,
                                    modifier = Modifier.widthIn(min = 140.dp, max = 220.dp),
                                )
                                when {
                                    findLoading -> VerreSpinner(size = 13.dp)
                                    findError != null -> Text(
                                        text = findError,
                                        style = VerreType.xs,
                                        color = c.danger,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 100.dp),
                                    )
                                    findQuery.isNotBlank() -> Text(
                                        text = if (findMatches.isEmpty()) s.findNoResults else "${findActiveIndex + 1} / ${findMatches.size}",
                                        style = VerreType.monoSm.tabular,
                                        color = c.mutedForeground,
                                    )
                                }
                                VerreIconButton(
                                    icon = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = s.findPrevious,
                                    onClick = onFindPrev,
                                    enabled = findMatches.isNotEmpty(),
                                    size = 26.dp,
                                    iconSize = 16.dp,
                                )
                                VerreIconButton(
                                    icon = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = s.findNext,
                                    onClick = onFindNext,
                                    enabled = findMatches.isNotEmpty(),
                                    size = 26.dp,
                                    iconSize = 16.dp,
                                )
                                VerreIconButton(
                                    icon = Icons.Outlined.Close,
                                    contentDescription = s.findClose,
                                    onClick = onFindClose,
                                    size = 26.dp,
                                    iconSize = 15.dp,
                                )
                            }
                        }
                    }
                }
            }

            if (timeline.items.isEmpty() && !timeline.hasMore && !loadingOlder && loadOlderError == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    VerreEmptyState(
                        icon = Icons.Outlined.Forum,
                        title = s.timelineEmptyTitle,
                        description = s.timelineEmptyDesc,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    verticalArrangement = Arrangement.Top,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = 14.dp,
                        bottom = 16.dp,
                    ),
                ) {
                    // Index 0 (visual bottom): Live "Working…" indicator or zero-height bottom anchor
                    item(key = "timeline-live-tail") {
                        val lastEndIdx = timeline.items.indexOfLast { it.kind is FfiItemKind.TurnEnd }
                        val tail = if (lastEndIdx >= 0) timeline.items.drop(lastEndIdx + 1) else timeline.items
                        val hasVisibleLive = tail.any(::isUnsettled)
                        if (isRunning && !hasVisibleLive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 760.dp)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    VerreSpinner(size = 13.dp)
                                    Text(s.timelineWorking, style = VerreType.sm, color = c.mutedForeground)
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(1.dp))
                        }
                    }

                    // Reversed blocks: revIdx = 0 is newest (blocks.lastIndex), revIdx = lastIndex is oldest (0)
                    items(
                        count = blocks.size,
                        key = { revIdx -> blocks[blocks.lastIndex - revIdx].key },
                    ) { revIdx ->
                        val idx = blocks.lastIndex - revIdx
                        val block = blocks[idx]
                        val prev = if (idx > 0) blocks[idx - 1] else null
                        val topPad = blockTopPadding(prev, block)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = topPad),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                            ) {
                                when (block) {
                                    is TimelineBlock.StepGroup -> {
                                        StepGroupRow(
                                            groupKey = block.key,
                                            steps = block.items,
                                            expanded = expandedStepGroups[block.key] == true,
                                            onToggleExpanded = {
                                                expandedStepGroups[block.key] = !(expandedStepGroups[block.key] == true)
                                            },
                                            expandedSteps = expandedSteps,
                                            expandedRawIo = expandedRawIo,
                                            loadingToolItems = loadingToolItems,
                                            failedToolItems = failedToolItems,
                                            onLoadToolItem = ::triggerLoadToolItem,
                                            questionSelections = questionSelections,
                                            questionFreeText = questionFreeText,
                                            onRespondPermission = onRespondPermission,
                                            onRespondQuestions = onRespondQuestions,
                                            onCancelRequest = onCancelRequest,
                                            onPreviewFile = onPreviewFile,
                                            onToast = onToast,
                                        )
                                    }

                                    is TimelineBlock.DelegatedCall -> {
                                        DelegatedCallRow(
                                            item = block.item,
                                            threads = threads,
                                            agents = agents,
                                            expandedSteps = expandedSteps,
                                            expandedRawIo = expandedRawIo,
                                            loadingToolItems = loadingToolItems,
                                            failedToolItems = failedToolItems,
                                            onLoadToolItem = ::triggerLoadToolItem,
                                            onOpenChildThread = onOpenChildThread,
                                            onPreviewFile = onPreviewFile,
                                            onToast = onToast,
                                        )
                                    }

                                    is TimelineBlock.Single -> {
                                        val isActiveMatch = activeFindItemId == block.item.id
                                        val isAnyMatch = findOpen && findMatches.any { it.itemId == block.item.id }
                                        val highlightBg = when {
                                            isActiveMatch -> c.accent.copy(alpha = 0.12f)
                                            isAnyMatch -> c.accent.copy(alpha = 0.05f)
                                            else -> Color.Transparent
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(highlightBg)
                                                .padding(if (isActiveMatch || isAnyMatch) 6.dp else 0.dp),
                                        ) {
                                            SingleTimelineItem(
                                                item = block.item,
                                                answers = answers,
                                                turnMeta = turnMeta[block.item.id],
                                                options = timeline.options,
                                                detailsExpanded = expandedTurnDetails[block.item.id] == true,
                                                onToggleDetails = {
                                                    expandedTurnDetails[block.item.id] = !(expandedTurnDetails[block.item.id] == true)
                                                },
                                                canForkAtTurn = canForkAtTurn,
                                                canForkWhole = canForkWhole,
                                                canRewind = canRewind,
                                                lastTurnEndId = lastTurnEndId,
                                                lastUserMessageId = lastUserMessageId,
                                                editAction = editActions[block.item.id],
                                                questionSelections = questionSelections,
                                                questionFreeText = questionFreeText,
                                                onRespondPermission = onRespondPermission,
                                                onRespondQuestions = onRespondQuestions,
                                                onCancelRequest = onCancelRequest,
                                                onPreviewFile = onPreviewFile,
                                                onForkThread = onForkThread,
                                                onRequestEditMessage = onRequestEditMessage,
                                                onRequestRewindFiles = onRequestRewindFiles,
                                                onToast = onToast,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Visual top: loading earlier / load earlier pill / error retry
                    item(key = "timeline-top") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp)
                                    .padding(bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                when {
                                    loadingOlder -> Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VerreSpinner(size = 13.dp)
                                        Text(s.timelineLoadingEarlier, style = VerreType.sm, color = c.mutedForeground)
                                    }
                                    loadOlderError != null -> Row(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = s.timelineLoadEarlierFailed(loadOlderError),
                                            style = VerreType.sm,
                                            color = c.danger,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        VerreButton(
                                            text = s.timelineRetryEarlier,
                                            onClick = onLoadOlder,
                                            icon = Icons.Outlined.Refresh,
                                            small = true,
                                        )
                                    }
                                    timeline.hasMore -> VerreButton(
                                        text = s.timelineLoadEarlier,
                                        onClick = onLoadOlder,
                                        icon = Icons.Outlined.History,
                                        variant = VerreButtonVariant.Ghost,
                                        small = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle "Jump to latest" pill when scrolled up in history
        if (!isNearBottom && blocks.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.border),
                shadowElevation = 3.dp,
            ) {
                Row(
                    modifier = Modifier
                        .clickable {
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowDownward,
                        contentDescription = null,
                        tint = c.mutedForeground,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(s.timelineJumpLatest, style = VerreType.smMedium, color = c.foreground)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepGroupRow(
    groupKey: String,
    steps: List<FfiTimelineItem>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    expandedSteps: MutableMap<String, Boolean>,
    expandedRawIo: MutableMap<String, Boolean>,
    loadingToolItems: Map<String, Boolean>,
    failedToolItems: Map<String, String>,
    onLoadToolItem: (String) -> Unit,
    questionSelections: MutableMap<String, Map<String, Set<String>>>,
    questionFreeText: MutableMap<String, Map<String, String>>,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
    onPreviewFile: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings

    var stepCount = 0
    var failedCount = 0
    var readCount = 0
    var editCount = 0
    var cmdCount = 0
    var diffAdd = 0
    var diffDel = 0
    var anyRunning = false

    for (item in steps) {
        when (val k = item.kind) {
            is FfiItemKind.Reasoning -> {
                stepCount++
                if (k.streaming) anyRunning = true
            }
            is FfiItemKind.ToolCall -> {
                stepCount++
                when (k.tool.kind) {
                    "read" -> readCount++
                    "edit", "delete", "move" -> {
                        editCount++
                        val (a, d) = toolDiffCounts(k.tool.content)
                        diffAdd += a
                        diffDel += d
                    }
                    "execute" -> cmdCount++
                }
                when (k.tool.status) {
                    "pending", "in_progress" -> anyRunning = true
                    "failed" -> failedCount++
                }
            }
            else -> Unit
        }
    }
    val displaySteps = maxOf(stepCount, steps.size)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VerreRadius.sm))
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 4.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (anyRunning) {
                VerreSpinner(size = 14.dp, color = c.accent)
            } else {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = if (failedCount > 0) c.danger else c.mutedForeground,
                    modifier = Modifier.size(15.dp),
                )
            }

            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (anyRunning) s.timelineStepsRunning(displaySteps) else s.timelineStepsSummary(displaySteps),
                    style = VerreType.sm,
                    color = c.mutedForeground,
                )
                if (failedCount > 0) {
                    Text("·", style = VerreType.sm, color = c.mutedForeground)
                    Text(s.timelineStepsFailed(failedCount), style = VerreType.smMedium, color = c.danger)
                }
                if (readCount > 0) {
                    Text("·", style = VerreType.sm, color = c.mutedForeground)
                    Text(s.timelineStepsReads(readCount), style = VerreType.sm, color = c.mutedForeground)
                }
                if (editCount > 0) {
                    Text("·", style = VerreType.sm, color = c.mutedForeground)
                    Text(s.timelineStepsEdits(editCount), style = VerreType.sm, color = c.mutedForeground)
                    if (diffAdd > 0 || diffDel > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("(", style = VerreType.sm, color = c.mutedForeground)
                            if (diffAdd > 0) Text("+$diffAdd", style = VerreType.monoSm, color = c.diffAddFg)
                            if (diffDel > 0) Text("-$diffDel", style = VerreType.monoSm, color = c.diffDelFg)
                            Text(")", style = VerreType.sm, color = c.mutedForeground)
                        }
                    }
                }
                if (cmdCount > 0) {
                    Text("·", style = VerreType.sm, color = c.mutedForeground)
                    Text(s.timelineStepsCmds(cmdCount), style = VerreType.sm, color = c.mutedForeground)
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = c.mutedForeground.copy(alpha = 0.75f),
                modifier = Modifier.size(15.dp),
            )
        }

        if (expanded) {
            // Left vertical hairline guide directly beneath Layers icon (exact Verre WorkLog)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(start = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(c.border),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (item in steps) {
                        when (val k = item.kind) {
                            is FfiItemKind.Reasoning -> ReasoningRow(
                                stateKey = item.id,
                                ts = item.ts,
                                text = k.text,
                                streaming = k.streaming,
                                expanded = expandedSteps[item.id] == true,
                                onToggle = { expandedSteps[item.id] = !(expandedSteps[item.id] == true) },
                            )
                            is FfiItemKind.ToolCall -> WorklogToolRow(
                                itemId = item.id,
                                stateKey = item.id,
                                ts = item.ts,
                                call = k.tool,
                                expandedSteps = expandedSteps,
                                expandedRawIo = expandedRawIo,
                                loadingToolItems = loadingToolItems,
                                failedToolItems = failedToolItems,
                                onLoadToolItem = onLoadToolItem,
                                onPreviewFile = onPreviewFile,
                            )
                            is FfiItemKind.AgentMessage -> Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                VerreMarkdown(text = k.text, textColor = c.mutedForeground, onToast = onToast)
                            }
                            is FfiItemKind.Notice -> Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Info, null, tint = c.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = k.text,
                                    style = VerreType.sm,
                                    color = c.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                item.ts?.let {
                                    Text(formatClockTime(it), style = VerreType.monoSm.tabular, color = c.mutedForeground.copy(alpha = 0.6f))
                                }
                            }
                            is FfiItemKind.Request -> RequestBlock(
                                req = k.request,
                                selections = questionSelections[k.request.requestId].orEmpty(),
                                freeText = questionFreeText[k.request.requestId].orEmpty(),
                                onSelectionsChange = { questionSelections[k.request.requestId] = it },
                                onFreeTextChange = { questionFreeText[k.request.requestId] = it },
                                onRespondPermission = onRespondPermission,
                                onRespondQuestions = onRespondQuestions,
                                onCancelRequest = onCancelRequest,
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReasoningRow(
    stateKey: String,
    ts: Long?,
    text: String,
    streaming: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val preview = remember(text) { firstLinePreview(text) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VerreRadius.sm))
                .clickable(onClick = onToggle)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (streaming) VerreSpinner(size = 13.dp, color = c.accent)
            else VerreBrainIcon(size = 15.dp, tint = c.mutedForeground)

            Text(
                text = s.timelineThinkingLabel,
                style = VerreType.smMedium,
                color = c.foreground.copy(alpha = 0.82f),
            )
            if (preview.isNotEmpty()) {
                Text(
                    text = preview,
                    style = VerreType.sm,
                    color = c.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            ts?.let {
                Text(
                    text = formatClockTime(it),
                    style = VerreType.monoSm.tabular,
                    color = c.mutedForeground.copy(alpha = 0.58f),
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = c.mutedForeground.copy(alpha = 0.65f),
                modifier = Modifier.size(14.dp),
            )
        }
        if (expanded) {
            SelectionContainer {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 6.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(VerreRadius.md))
                        .background(c.muted)
                        .padding(10.dp),
                ) {
                    Text(text = text, style = VerreType.sm, color = c.mutedForeground)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorklogToolRow(
    itemId: String,
    stateKey: String,
    ts: Long?,
    call: FfiToolCall,
    expandedSteps: MutableMap<String, Boolean>,
    expandedRawIo: MutableMap<String, Boolean>,
    loadingToolItems: Map<String, Boolean>,
    failedToolItems: Map<String, String>,
    onLoadToolItem: (String) -> Unit,
    onPreviewFile: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val expanded = expandedSteps[stateKey] == true
    val running = call.status == "pending" || call.status == "in_progress"
    val failed = call.status == "failed"
    val isOmitted = call.omitted
    val exitCode = if (failed) toolExitCode(call) else null
    val hasSubagentSteps = call.subagentSteps.isNotEmpty() || call.omittedSubagent
    val expandable = call.content.isNotEmpty() || call.locations.isNotEmpty() ||
        call.inputJson != null || call.outputJson != null || hasSubagentSteps || isOmitted
    val title = remember(call) { formatToolTitle(call) }
    val (diffAdd, diffDel) = remember(call.content) { toolDiffCounts(call.content) }
    val iconColor = if (failed) c.danger else c.mutedForeground
    val labelColor = if (failed) c.danger else c.foreground.copy(alpha = 0.78f)

    // Auto-fetch full body if expanded while still omitted
    LaunchedEffect(expanded, isOmitted, itemId) {
        if (expanded && isOmitted && loadingToolItems[itemId] != true && failedToolItems[itemId] == null) {
            onLoadToolItem(itemId)
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VerreRadius.sm))
                .clickable(enabled = expandable) {
                    val next = !expanded
                    expandedSteps[stateKey] = next
                    if (next && isOmitted) onLoadToolItem(itemId)
                }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                running -> VerreSpinner(size = 13.dp, color = c.accent)
                call.kind == "think" -> VerreBrainIcon(size = 15.dp, tint = iconColor)
                else -> {
                    val icon = when (call.kind) {
                        "read" -> Icons.Outlined.Description
                        "edit" -> Icons.Outlined.Difference
                        "delete" -> Icons.Outlined.Delete
                        "move" -> Icons.Outlined.Folder
                        "search" -> Icons.Outlined.Search
                        "execute" -> Icons.Outlined.Terminal
                        "fetch" -> Icons.Outlined.Language
                        "agent" -> Icons.Outlined.Memory
                        else -> Icons.Outlined.Build
                    }
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(14.dp))
                }
            }

            if (hasSubagentSteps) {
                Text(
                    text = s.itemSubagent,
                    style = VerreType.smMedium,
                    color = c.foreground.copy(alpha = 0.85f),
                )
            }
            Text(
                text = title,
                style = VerreType.sm,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (diffAdd > 0 || diffDel > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (diffAdd > 0) Text("+$diffAdd", style = VerreType.monoSm, color = c.diffAddFg)
                    if (diffDel > 0) Text("-$diffDel", style = VerreType.monoSm, color = c.diffDelFg)
                }
            }
            if (call.status == "cancelled") {
                Text(s.timelineCancelled, style = VerreType.xs, color = c.mutedForeground)
            } else if (exitCode != null) {
                Text("exit $exitCode", style = VerreType.monoSm, color = c.danger)
            } else if (failed) {
                Icon(Icons.Outlined.Close, null, tint = c.danger, modifier = Modifier.size(12.dp))
            }
            ts?.let {
                Text(
                    text = formatClockTime(it),
                    style = VerreType.monoSm.tabular,
                    color = c.mutedForeground.copy(alpha = 0.58f),
                )
            }
            if (expandable) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = c.mutedForeground.copy(alpha = 0.65f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        if (expanded && expandable) {
            val showContent = !hasSubagentSteps || failed || isOmitted
            val showRaw = expandedRawIo[stateKey] == true
            val autoShowRaw = call.content.isEmpty() && !hasSubagentSteps

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 6.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(VerreRadius.md))
                    .background(c.muted)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (call.subagentSteps.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(c.border),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (step in call.subagentSteps) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = step.title.ifBlank { step.kind },
                                        style = VerreType.sm,
                                        color = if (step.status == "failed") c.danger else c.foreground.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    step.ts?.let {
                                        Text(formatClockTime(it), style = VerreType.monoSm.tabular, color = c.mutedForeground.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (call.locations.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (loc in call.locations) {
                            val label = if (loc.line != null) "${loc.path}:${loc.line}" else loc.path
                            VerreButton(
                                text = label,
                                onClick = { onPreviewFile(loc.path) },
                                icon = Icons.Outlined.Code,
                                small = true,
                            )
                        }
                    }
                }

                if (showContent) {
                    for (content in call.content) {
                        when (content.kind) {
                            "text" -> content.text?.let { txt ->
                                SelectionContainer {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                    ) {
                                        Text(txt, style = VerreType.monoSm, color = c.foreground, softWrap = false)
                                    }
                                }
                            }
                            "terminal" -> {
                                content.command?.let { cmd ->
                                    Text("$ $cmd", style = VerreType.monoSm.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                                }
                                content.text?.takeIf { it.isNotEmpty() }?.let { out ->
                                    SelectionContainer {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                        ) {
                                            Text(out, style = VerreType.monoSm, color = c.foreground, softWrap = false)
                                        }
                                    }
                                }
                                content.exitCode?.let { code ->
                                    Text("exit $code", style = VerreType.monoSm, color = c.mutedForeground)
                                }
                            }
                            "diff" -> {
                                content.path?.let { p ->
                                    Text(p, style = VerreType.monoSm.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                                }
                                val unified = content.unifiedDiff
                                if (unified != null) {
                                    VerreUnifiedDiff(diffText = unified)
                                } else {
                                    content.oldText?.let { Text("- $it", style = VerreType.monoSm, color = c.diffDelFg) }
                                    content.newText?.let { Text("+ $it", style = VerreType.monoSm, color = c.diffAddFg) }
                                }
                            }
                            "image" -> VerreBadge(text = "Tool image (${content.mimeType.orEmpty()})")
                            "omitted" -> {
                                val loadErr = failedToolItems[itemId]
                                if (loadErr != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = loadErr,
                                            style = VerreType.sm,
                                            color = c.danger,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        VerreButton(
                                            text = s.actionRetry,
                                            onClick = { onLoadToolItem(itemId) },
                                            icon = Icons.Outlined.Refresh,
                                            small = true,
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        VerreSpinner(size = 13.dp)
                                        Text(
                                            text = s.timelineLoadingToolOutput,
                                            style = VerreType.sm,
                                            color = c.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val inp = call.inputJson
                val out = call.outputJson
                if (inp != null || out != null) {
                    if (showRaw || autoShowRaw) {
                        inp?.let {
                            Text("Input", style = VerreType.xs, color = c.mutedForeground)
                            SelectionContainer {
                                Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                    Text(it, style = VerreType.monoSm, color = c.foreground, softWrap = false)
                                }
                            }
                        }
                        out?.let {
                            Text("Output", style = VerreType.xs, color = c.mutedForeground)
                            SelectionContainer {
                                Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                    Text(it, style = VerreType.monoSm, color = c.foreground, softWrap = false)
                                }
                            }
                        }
                    } else {
                        VerreButton(
                            text = s.itemRawTool(call.name ?: "tool"),
                            onClick = { expandedRawIo[stateKey] = true },
                            variant = VerreButtonVariant.Ghost,
                            small = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DelegatedCallRow(
    item: FfiTimelineItem,
    threads: List<FfiThreadSummary>,
    agents: List<FfiAgentInfo>,
    expandedSteps: MutableMap<String, Boolean>,
    expandedRawIo: MutableMap<String, Boolean>,
    loadingToolItems: Map<String, Boolean>,
    failedToolItems: Map<String, String>,
    onLoadToolItem: (String) -> Unit,
    onOpenChildThread: (String) -> Unit,
    onPreviewFile: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val call = (item.kind as? FfiItemKind.ToolCall)?.tool ?: return

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WorklogToolRow(
            itemId = item.id,
            stateKey = item.id,
            ts = item.ts,
            call = call,
            expandedSteps = expandedSteps,
            expandedRawIo = expandedRawIo,
            loadingToolItems = loadingToolItems,
            failedToolItems = failedToolItems,
            onLoadToolItem = onLoadToolItem,
            onPreviewFile = onPreviewFile,
        )

        for (childId in call.childThreadIds) {
            val child = threads.firstOrNull { it.id == childId }
            val agentId = child?.agentId ?: childId.substringBefore(':').ifBlank { "agent" }
            val agentName = agents.firstOrNull { it.id == agentId }?.name ?: agentId
            val childTitle = child?.title?.takeIf { it.isNotBlank() } ?: call.title
            val shape = RoundedCornerShape(10.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp)
                    .clip(shape)
                    .background(c.surface)
                    .border(1.dp, c.border, shape)
                    .clickable { onOpenChildThread(childId) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerreAgentBadge(agentId = agentId, size = 16.dp)
                Text(s.timelineDelegatedTo(agentName), style = VerreType.smMedium, color = c.foreground)
                Text(
                    text = childTitle,
                    style = VerreType.sm,
                    color = c.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                when (child?.status) {
                    FfiThreadStatus.RUNNING -> VerreSpinner(size = 13.dp, color = c.accent)
                    FfiThreadStatus.ERROR -> Icon(Icons.Outlined.ErrorOutline, null, tint = c.danger, modifier = Modifier.size(14.dp))
                    FfiThreadStatus.AWAITING_INPUT -> Icon(Icons.Outlined.WarningAmber, null, tint = c.warning, modifier = Modifier.size(14.dp))
                    else -> Icon(Icons.Outlined.Check, null, tint = c.success, modifier = Modifier.size(14.dp))
                }
                Text(s.timelineViewChild, style = VerreType.sm, color = c.mutedForeground)
            }
        }
    }
}

@Composable
private fun SingleTimelineItem(
    item: FfiTimelineItem,
    answers: TurnAnswers,
    turnMeta: TurnMeta?,
    options: List<FfiConfigOption>,
    detailsExpanded: Boolean,
    onToggleDetails: () -> Unit,
    canForkAtTurn: Boolean,
    canForkWhole: Boolean,
    canRewind: Boolean,
    lastTurnEndId: String?,
    lastUserMessageId: String?,
    editAction: FfiMessageEditAction?,
    questionSelections: MutableMap<String, Map<String, Set<String>>>,
    questionFreeText: MutableMap<String, Map<String, String>>,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
    onPreviewFile: (String) -> Unit,
    onForkThread: (String?) -> Unit,
    onRequestEditMessage: (FfiMessageEditAction, String, List<String>, Int, String?) -> Unit,
    onRequestRewindFiles: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val clipboard = LocalClipboardManager.current

    when (val k = item.kind) {
        is FfiItemKind.AgentMessage -> {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VerreMarkdown(text = k.text, onToast = onToast)
                if (k.streaming) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VerreSpinner(size = 12.dp)
                        Text(s.statusStreaming, style = VerreType.sm, color = c.mutedForeground)
                    }
                } else {
                    val fallback = answers.fallbacks[item.id]
                    if (fallback != null) {
                        Row(
                            modifier = Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VerreIconButton(
                                icon = Icons.Outlined.ContentCopy,
                                contentDescription = s.actionCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(fallback))
                                    onToast(s.timelineCopiedResponse)
                                },
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                        }
                    }
                }
            }
        }

        is FfiItemKind.UserMessage -> {
            val showActions = k.text.isNotBlank() || canRewind || editAction != null
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .clip(RoundedCornerShape(VerreRadius.bubble))
                            .background(c.userBubbleBg)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (k.text.isNotEmpty()) {
                            SelectionContainer {
                                Text(text = k.text, style = VerreType.prose, color = c.userBubbleFg)
                            }
                        }
                        if (k.files.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (path in k.files) {
                                    VerreButton(
                                        text = "@${shortPath(path)}",
                                        onClick = { onPreviewFile(path) },
                                        icon = Icons.Outlined.Description,
                                        small = true,
                                    )
                                }
                            }
                        }
                        if (k.imageCount > 0u) {
                            VerreBadge(text = "Image ×${k.imageCount}", tone = VerreBadgeTone.Primary)
                        }
                    }
                }
                if (showActions) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (k.text.isNotBlank()) {
                            VerreIconButton(
                                icon = Icons.Outlined.ContentCopy,
                                contentDescription = s.actionCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(k.text))
                                    onToast(s.timelineCopiedMessage)
                                },
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                        }
                        if (canRewind) {
                            VerreIconButton(
                                icon = Icons.Outlined.History,
                                contentDescription = s.historyRewindFiles,
                                onClick = { onRequestRewindFiles(item.id) },
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                        }
                        if (editAction != null) {
                            VerreIconButton(
                                icon = Icons.Outlined.Edit,
                                contentDescription = when (editAction) {
                                    is FfiMessageEditAction.Rollback -> s.historyRollback
                                    is FfiMessageEditAction.Fork -> s.historyEditInBranch
                                    is FfiMessageEditAction.NewThread -> s.historyEditInNewChat
                                },
                                onClick = {
                                    onRequestEditMessage(
                                        editAction,
                                        k.text,
                                        k.files,
                                        k.imageCount.toInt(),
                                        lastUserMessageId,
                                    )
                                },
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                        }
                    }
                }
            }
        }

        is FfiItemKind.Plan -> {
            val shape = RoundedCornerShape(VerreRadius.md)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.surface)
                    .border(1.dp, c.border, shape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Checklist, null, tint = c.foreground, modifier = Modifier.size(15.dp))
                    Text(s.timelinePlan, style = VerreType.smMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                }
                for (entry in k.entries) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (entry.status) {
                            "completed" -> Icon(Icons.Outlined.Check, null, tint = c.success, modifier = Modifier.size(13.dp))
                            "in_progress" -> VerreSpinner(size = 12.dp, color = c.accent)
                            else -> Icon(Icons.Outlined.RadioButtonUnchecked, null, tint = c.mutedForeground, modifier = Modifier.size(12.dp))
                        }
                        Text(entry.content, style = VerreType.sm, color = c.foreground, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        is FfiItemKind.Request -> RequestBlock(
            req = k.request,
            selections = questionSelections[k.request.requestId].orEmpty(),
            freeText = questionFreeText[k.request.requestId].orEmpty(),
            onSelectionsChange = { questionSelections[k.request.requestId] = it },
            onFreeTextChange = { questionFreeText[k.request.requestId] = it },
            onRespondPermission = onRespondPermission,
            onRespondQuestions = onRespondQuestions,
            onCancelRequest = onCancelRequest,
        )

        is FfiItemKind.Notice -> {
            val tone = when (k.level) {
                "warning" -> VerreAlertTone.Warning
                "error" -> VerreAlertTone.Danger
                else -> VerreAlertTone.Info
            }
            VerreAlert(text = k.text, tone = tone)
        }

        is FfiItemKind.TurnEnd -> {
            val answerText = answers.ends[item.id]?.takeIf { it.isNotBlank() }
            val turnIdVal = item.turnId
            val forkInfo: Pair<String?, String>? = when {
                canForkAtTurn && turnIdVal != null && isNativeForkTurn(turnIdVal) -> turnIdVal to s.itemForkFromHere
                canForkWhole && lastTurnEndId == item.id -> null to s.threadFork
                else -> null
            }
            val stopLabel: Pair<String, Color>? = when (k.stopReason) {
                "cancelled" -> s.timelineCancelled to c.warning
                "max_tokens" -> "Max tokens" to c.warning
                "refusal" -> "Refused" to c.warning
                "error" -> s.statusError to c.danger
                else -> null
            }
            val duration = k.durationMs?.let { formatDurationMs(it) }
            val tokens = k.usage?.takeIf { it.input != null || it.output != null }?.let { u ->
                s.itemTurnTokens(formatTokens(u.input ?: 0UL), formatTokens(u.output ?: 0UL))
            }
            val runSummary = remember(k.run, options) { formatTurnRunSummary(k.run, options) }
            val changedRun = if (turnMeta?.changed == true) runSummary else null
            val detailLines = remember(runSummary, turnMeta, k.run.thinkingMs, tokens, s.isZh) {
                buildList {
                    runSummary?.let { add(it) }
                    turnMeta?.startedAt?.let { add(s.itemTurnStarted(formatClockTime(it))) }
                    k.run.thinkingMs?.takeIf { it > 0UL }?.let { add(s.itemTurnThinking(formatDurationMs(it))) }
                    tokens?.let { add(it) }
                }
            }
            if (stopLabel != null || answerText != null || forkInfo != null || duration != null || tokens != null || changedRun != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        stopLabel?.let { (lbl, col) ->
                            Text(lbl, style = VerreType.smMedium, color = col)
                        }
                        if (answerText != null) {
                            VerreIconButton(
                                icon = Icons.Outlined.ContentCopy,
                                contentDescription = s.actionCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(answerText))
                                    onToast(s.timelineCopiedResponse)
                                },
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                        }
                        if (forkInfo != null) {
                            VerreIconButton(
                                icon = Icons.AutoMirrored.Rounded.CallSplit,
                                contentDescription = forkInfo.second,
                                onClick = { onForkThread(forkInfo.first) },
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                        }
                        val primaryMeta = duration ?: tokens
                        if (primaryMeta != null) {
                            Text(
                                text = primaryMeta,
                                style = VerreType.sm.tabular,
                                color = c.mutedForeground,
                                modifier = if (detailLines.isNotEmpty()) {
                                    Modifier
                                        .clip(RoundedCornerShape(VerreRadius.sm))
                                        .clickable(onClick = onToggleDetails)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                } else {
                                    Modifier
                                },
                            )
                        }
                        if (changedRun != null) {
                            Text("·", style = VerreType.sm, color = c.mutedForeground)
                            Text(
                                text = changedRun,
                                style = VerreType.sm,
                                color = c.mutedForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                    if (detailsExpanded && detailLines.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .padding(top = 4.dp, start = 4.dp)
                                .clip(RoundedCornerShape(VerreRadius.md))
                                .background(c.muted)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (line in detailLines) {
                                Text(line, style = VerreType.xs.tabular, color = c.mutedForeground)
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RequestBlock(
    req: FfiInteractionRequest,
    selections: Map<String, Set<String>>,
    freeText: Map<String, String>,
    onSelectionsChange: (Map<String, Set<String>>) -> Unit,
    onFreeTextChange: (Map<String, String>) -> Unit,
    onRespondPermission: (String, String) -> Unit,
    onRespondQuestions: (String, Map<String, List<String>>) -> Unit,
    onCancelRequest: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings

    if (req.resolved) {
        val summaryText = when {
            req.timedOut -> s.timelineTimedOut
            req.cancelled -> s.timelineCancelled
            else -> req.resolutionSummary ?: s.actionDone
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VerreRadius.md))
                .background(c.muted)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (req.rejected) {
                Icon(Icons.Outlined.Shield, null, tint = c.danger, modifier = Modifier.size(14.dp))
            } else {
                Icon(Icons.Outlined.VerifiedUser, null, tint = c.success, modifier = Modifier.size(14.dp))
            }
            Text(req.title, style = VerreType.smMedium, color = c.foreground, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            VerreBadge(
                text = summaryText,
                tone = if (req.rejected) VerreBadgeTone.Danger else VerreBadgeTone.Neutral,
            )
        }
        return
    }

    var nowMs by remember(req.requestId, req.expiresAt) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(req.requestId, req.expiresAt) {
        val exp = req.expiresAt ?: return@LaunchedEffect
        while (System.currentTimeMillis() < exp) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
        nowMs = System.currentTimeMillis()
    }
    val countdownText = req.expiresAt?.let { exp ->
        val remaining = (exp - nowMs).coerceAtLeast(0L)
        s.timelineAutoDenyIn(formatCountdownMs(remaining))
    }

    val shape = RoundedCornerShape(VerreRadius.lg)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.requestBg)
            .border(1.5.dp, c.requestBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.WarningAmber, null, tint = c.warning, modifier = Modifier.size(16.dp))
            Text(req.title, style = VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground, modifier = Modifier.weight(1f))
            if (countdownText != null) {
                Text(countdownText, style = VerreType.monoSm.tabular, color = c.warningFg)
            }
            VerreBadge(
                text = if (!req.blocking) s.timelineOpenQuestion else s.timelineActionNeeded,
                tone = VerreBadgeTone.Warning,
            )
        }

        req.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            SelectionContainer {
                Text(detail, style = VerreType.monoSm, color = c.foreground)
            }
        }

        if (req.isPermission) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (opt in req.permissionOptions) {
                    val variant = when (opt.kind) {
                        "allow_once" -> VerreButtonVariant.Primary
                        "allow_always" -> VerreButtonVariant.Outline
                        else -> VerreButtonVariant.Danger
                    }
                    VerreButton(
                        text = opt.label,
                        onClick = { onRespondPermission(req.requestId, opt.id) },
                        variant = variant,
                        small = true,
                    )
                }
                VerreButton(
                    text = s.actionCancel,
                    onClick = { onCancelRequest(req.requestId) },
                    variant = VerreButtonVariant.Ghost,
                    small = true,
                )
            }
        } else {
            for (q in req.questions) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.header?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = VerreType.smMedium.copy(fontWeight = FontWeight.SemiBold), color = c.foreground)
                    }
                    Text(q.text, style = VerreType.body, color = c.foreground)

                    val chosen = selections[q.id].orEmpty()
                    if (q.choices.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (ch in q.choices) {
                                val active = ch.label in chosen
                                VerreButton(
                                    text = ch.label,
                                    onClick = {
                                        val nextSet = if (q.multiSelect) {
                                            if (active) chosen - ch.label else chosen + ch.label
                                        } else {
                                            setOf(ch.label)
                                        }
                                        onSelectionsChange(selections + (q.id to nextSet))
                                    },
                                    variant = if (active) VerreButtonVariant.Primary else VerreButtonVariant.Outline,
                                    small = true,
                                )
                            }
                        }
                    }

                    if (q.allowFreeText || q.choices.isEmpty()) {
                        VerreTextField(
                            value = freeText[q.id].orEmpty(),
                            onValueChange = { onFreeTextChange(freeText + (q.id to it)) },
                            placeholder = s.timelineAnswerPlaceholder,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            val ready = req.questions.all { q ->
                if (!q.required) true
                else !selections[q.id].isNullOrEmpty() || !freeText[q.id].isNullOrBlank()
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerreButton(
                    text = s.timelineSubmitAnswers,
                    onClick = {
                        val answersMap = LinkedHashMap<String, List<String>>()
                        for (q in req.questions) {
                            val vals = selections[q.id].orEmpty().toMutableList()
                            freeText[q.id]?.trim()?.takeIf { it.isNotEmpty() }?.let { vals.add(it) }
                            answersMap[q.id] = vals
                        }
                        onRespondQuestions(req.requestId, answersMap)
                    },
                    variant = VerreButtonVariant.Primary,
                    small = true,
                    enabled = ready,
                )
                VerreButton(
                    text = s.actionCancel,
                    onClick = { onCancelRequest(req.requestId) },
                    variant = VerreButtonVariant.Ghost,
                    small = true,
                )
            }
        }
    }
}
