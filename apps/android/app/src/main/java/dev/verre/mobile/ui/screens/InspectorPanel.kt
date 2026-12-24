package dev.verre.mobile.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.verre.mobile.data.SideQuestionEntry
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ffi.FfiRawEntry
import dev.verre.mobile.ui.components.DiffStatsBadges
import dev.verre.mobile.ui.components.VerreBottomSheet
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreDiffBlock
import dev.verre.mobile.ui.components.VerreGhostIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.VerreInputField
import dev.verre.mobile.ui.components.VerreMarkdown
import dev.verre.mobile.ui.components.rememberCopyAction
import dev.verre.mobile.ui.components.rememberDecodedBase64Image
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class InspectorTab {
    GIT,
    FILES,
    SIDE,
    RAW,
}

@Composable
fun InspectorModalSheet(
    initialTab: InspectorTab,
    cwd: String?,
    threadId: String?,
    canSideQuestion: Boolean,
    initialFilePath: String? = null,
    sessionManager: VerreSessionManager,
    onMentionFile: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    VerreBottomSheet(onDismissRequest = onDismiss) {
        InspectorPanelContent(
            activeTab = activeTab,
            onSelectTab = { activeTab = it },
            cwd = cwd,
            threadId = threadId,
            canSideQuestion = canSideQuestion,
            initialFilePath = initialFilePath,
            sessionManager = sessionManager,
            onMentionFile = onMentionFile,
            onClose = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .imePadding(),
        )
    }
}

@Composable
fun InspectorPanelContent(
    activeTab: InspectorTab,
    onSelectTab: (InspectorTab) -> Unit,
    cwd: String?,
    threadId: String?,
    canSideQuestion: Boolean,
    initialFilePath: String? = null,
    sessionManager: VerreSessionManager,
    onMentionFile: ((String) -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val l10n = VerreL10n.strings
    val sideFlow = remember(sessionManager, threadId) {
        threadId?.let { sessionManager.sideQuestionsFlow(it) }
    }
    val sideEntries: List<SideQuestionEntry> = if (sideFlow != null) {
        sideFlow.collectAsStateWithLifecycle(initialValue = emptyList()).value
    } else {
        emptyList()
    }
    val showSideTab = canSideQuestion || sideEntries.isNotEmpty() || activeTab == InspectorTab.SIDE

    val tabs = remember(showSideTab, l10n) {
        buildList {
            add(InspectorTab.GIT to l10n.inspectorGit)
            add(InspectorTab.FILES to l10n.inspectorFiles)
            if (showSideTab) add(InspectorTab.SIDE to l10n.inspectorSide)
            add(InspectorTab.RAW to l10n.inspectorRaw)
        }
    }

    var fileQuery by remember(cwd, initialFilePath) { mutableStateOf(initialFilePath.orEmpty()) }

    Column(
        modifier = modifier.background(c.card),
    ) {
        // Tab bar + close button (matching verre-remote drawer.rs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEach { (tab, label) ->
                    val selected = activeTab == tab
                    Surface(
                        color = if (selected) c.controlTint else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = if (selected) BorderStroke(0.75.dp, c.control.copy(alpha = 0.35f)) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTab(tab) },
                    ) {
                        Text(
                            text = label,
                            style = VerreType.buttonSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) c.control else c.ink2,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            VerreGhostIconButton(
                icon = Icons.Default.Close,
                contentDescription = l10n.close,
                tint = c.ink3,
                size = 32.dp,
                iconSize = 18.dp,
                onClick = onClose,
            )
        }
        VerreHairlineDivider()

        when (activeTab) {
            InspectorTab.GIT -> InspectorGitTab(
                cwd = cwd,
                sessionManager = sessionManager,
                onMentionFile = onMentionFile,
                onPreviewFile = { path ->
                    fileQuery = path
                    onSelectTab(InspectorTab.FILES)
                },
            )
            InspectorTab.FILES -> InspectorFilesTab(
                cwd = cwd,
                fileQuery = fileQuery,
                onFileQueryChange = { fileQuery = it },
                sessionManager = sessionManager,
                onMentionFile = onMentionFile,
            )
            InspectorTab.SIDE -> InspectorSideTab(
                threadId = threadId,
                canSideQuestion = canSideQuestion,
                entries = sideEntries,
                sessionManager = sessionManager,
            )
            InspectorTab.RAW -> InspectorRawTab(
                threadId = threadId,
                sessionManager = sessionManager,
            )
        }
    }
}

@Composable
private fun InspectorGitTab(
    cwd: String?,
    sessionManager: VerreSessionManager,
    onMentionFile: ((String) -> Unit)?,
    onPreviewFile: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()
    var loading by remember(cwd) { mutableStateOf(false) }
    var error by remember(cwd) { mutableStateOf<String?>(null) }
    var status by remember(cwd) { mutableStateOf<FfiGitStatus?>(null) }
    val expanded = remember(cwd) { mutableStateMapOf<String, Boolean>() }
    val diffs = remember(cwd) { mutableStateMapOf<String, FfiGitDiff>() }
    val diffLoading = remember(cwd) { mutableStateMapOf<String, Boolean>() }

    fun reload() {
        val dir = cwd?.takeIf { it.isNotBlank() } ?: return
        scope.launch {
            loading = true
            error = null
            diffs.clear()
            sessionManager.gitStatus(dir)
                .onSuccess { status = it }
                .onFailure { error = it.message ?: "Failed to load git status" }
            loading = false
        }
    }

    LaunchedEffect(cwd) { reload() }

    if (cwd.isNullOrBlank()) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Text("No workspace folder attached to this conversation.", style = VerreType.facts, color = c.faint)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = status?.branch?.let { "Branch · $it" } ?: "Git Status",
                style = VerreType.section,
                color = c.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            VerreGhostIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Refresh",
                tint = c.ink2,
                size = 30.dp,
                iconSize = 17.dp,
                onClick = { reload() },
            )
        }
        VerreHairlineDivider()

        when {
            loading && status == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = c.control)
                }
            }
            error != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(error!!, style = VerreType.facts, color = c.danger)
                }
            }
            status?.isRepo != true -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("Not a Git repository.", style = VerreType.facts, color = c.faint)
                }
            }
            status!!.files.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("Working tree clean.", style = VerreType.facts, color = c.faint)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = status!!.files, key = { it.path }) { file ->
                        val isOpen = expanded[file.path] == true
                        val badgeColor = when (file.status.lowercase()) {
                            "modified", "m" -> c.warning
                            "added", "a", "untracked", "u", "?" -> c.diffAddText
                            "deleted", "d" -> c.diffDelText
                            else -> c.control
                        }
                        val badgeChar = file.status.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                        VerreCard(
                            backgroundColor = c.canvas,
                            borderColor = c.line,
                            cornerRadius = 10.dp,
                            padding = PaddingValues(0.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !isOpen
                                        expanded[file.path] = next
                                        if (next && !diffs.containsKey(file.path) && diffLoading[file.path] != true) {
                                            scope.launch {
                                                diffLoading[file.path] = true
                                                sessionManager.gitDiff(cwd, file.path)
                                                    .onSuccess { diffs[file.path] = it }
                                                diffLoading.remove(file.path)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = badgeChar,
                                    style = VerreType.monoSmall.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor,
                                )
                                Text(
                                    text = file.path,
                                    style = VerreType.monoSmall,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                DiffStatsBadges(
                                    adds = file.additions?.toInt() ?: 0,
                                    dels = file.deletions?.toInt() ?: 0,
                                )
                                Icon(
                                    imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = c.faint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            AnimatedVisibility(visible = isOpen) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (onMentionFile != null) {
                                            VerreButton(
                                                text = "@ Mention",
                                                style = VerreButtonStyle.Subtle,
                                                compact = true,
                                                onClick = { onMentionFile(file.path) },
                                            )
                                        }
                                        VerreButton(
                                            text = "Preview",
                                            style = VerreButtonStyle.Subtle,
                                            compact = true,
                                            onClick = { onPreviewFile(file.path) },
                                        )
                                    }
                                    when {
                                        diffLoading[file.path] == true -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = c.control,
                                            )
                                        }
                                        diffs[file.path] != null -> {
                                            val d = diffs[file.path]!!
                                            if (d.binary) {
                                                Text("Binary file diff not shown.", style = VerreType.caption, color = c.faint)
                                            } else {
                                                VerreDiffBlock(
                                                    path = d.path,
                                                    unifiedDiff = d.diff,
                                                    oldText = d.oldText,
                                                    newText = d.newText,
                                                    cwd = cwd,
                                                    maxHeight = 280.dp,
                                                    onPreviewFile = onPreviewFile,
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
        }
    }
}

@Composable
private fun InspectorFilesTab(
    cwd: String?,
    fileQuery: String,
    onFileQueryChange: (String) -> Unit,
    sessionManager: VerreSessionManager,
    onMentionFile: ((String) -> Unit)?,
) {
    val c = VerrePalette.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (copied, copyAction) = rememberCopyAction()

    var matches by remember(cwd) { mutableStateOf<List<String>>(emptyList()) }
    var preview by remember(cwd) { mutableStateOf<FfiFilePreview?>(null) }
    var loading by remember(cwd) { mutableStateOf(false) }
    var error by remember(cwd) { mutableStateOf<String?>(null) }

    fun loadFile(path: String) {
        val dir = cwd?.takeIf { it.isNotBlank() } ?: return
        scope.launch {
            loading = true
            error = null
            sessionManager.readWorkspaceFile(dir, path)
                .onSuccess { preview = it }
                .onFailure { error = it.message ?: "Could not read file" }
            loading = false
        }
    }

    LaunchedEffect(cwd, fileQuery) {
        val dir = cwd?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        delay(150)
        sessionManager.findFiles(dir, fileQuery.trim())
            .onSuccess { matches = it.take(30) }
        if (fileQuery.isNotBlank() && preview?.path != fileQuery && !fileQuery.endsWith('/')) {
            if (fileQuery.contains('.')) {
                loadFile(fileQuery)
            }
        }
    }

    if (cwd.isNullOrBlank()) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Text("No workspace folder attached to this conversation.", style = VerreType.facts, color = c.faint)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VerreInputField(
            value = fileQuery,
            onValueChange = onFileQueryChange,
            placeholder = "Filter workspace files…",
        )

        if (preview != null) {
            val file = preview!!
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = file.path,
                    style = VerreType.monoSmall.copy(fontWeight = FontWeight.Medium),
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onMentionFile != null) {
                    VerreGhostIconButton(
                        icon = Icons.Default.AlternateEmail,
                        contentDescription = "Mention file",
                        tint = c.ink2,
                        size = 30.dp,
                        iconSize = 16.dp,
                        onClick = { onMentionFile(file.path) },
                    )
                }
                val fileText = file.text
                if (file.kind == "text" && !fileText.isNullOrEmpty()) {
                    VerreGhostIconButton(
                        icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "Copy file",
                        tint = if (copied) c.online else c.ink2,
                        size = 30.dp,
                        iconSize = 16.dp,
                        onClick = { copyAction(fileText) },
                    )
                    VerreGhostIconButton(
                        icon = Icons.Default.Share,
                        contentDescription = "Share file",
                        tint = c.ink2,
                        size = 30.dp,
                        iconSize = 16.dp,
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, file.path)
                                putExtra(Intent.EXTRA_TEXT, fileText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, file.path))
                        },
                    )
                }
                VerreGhostIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close preview",
                    tint = c.ink3,
                    size = 30.dp,
                    iconSize = 16.dp,
                    onClick = { preview = null },
                )
            }
            VerreHairlineDivider()

            when (file.kind) {
                "text" -> {
                    SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.codeBlock)
                                .border(0.5.dp, c.codeBlockRing, RoundedCornerShape(10.dp))
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp),
                        ) {
                            Text(
                                text = file.text.orEmpty(),
                                style = VerreType.monoSmall,
                                color = c.ink,
                            )
                        }
                    }
                }
                "image" -> {
                    val bmp = file.base64?.let { rememberDecodedBase64Image(it) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = file.path,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }
                }
                "pdf" -> {
                    Text(
                        text = "PDF document (${file.sizeBytes / 1024u} KB)",
                        style = VerreType.facts,
                        color = c.ink2,
                    )
                }
                else -> {
                    Text(
                        text = file.unsupportedReason ?: "Unsupported file type (${file.kind})",
                        style = VerreType.facts,
                        color = c.faint,
                    )
                }
            }
        } else {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.control)
            }
            error?.let { Text(it, style = VerreType.facts, color = c.danger) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(items = matches, key = { it }) { path ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { loadFile(path) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = c.ink3,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = path,
                            style = VerreType.monoSmall,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorSideTab(
    threadId: String?,
    canSideQuestion: Boolean,
    entries: List<SideQuestionEntry>,
    sessionManager: VerreSessionManager,
) {
    val c = VerrePalette.colors
    val l10n = VerreL10n.strings
    var draft by remember(threadId) { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        if (entries.isNotEmpty() && threadId != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("/btw", style = VerreType.monoSmall, color = c.ink3, modifier = Modifier.weight(1f))
                VerreGhostIconButton(
                    icon = Icons.Default.DeleteOutline,
                    contentDescription = l10n.sideClear,
                    tint = c.ink3,
                    size = 30.dp,
                    iconSize = 16.dp,
                    onClick = { sessionManager.clearSideQuestions(threadId) },
                )
            }
            VerreHairlineDivider()
        }

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(l10n.sideEmpty, style = VerreType.facts, color = c.faint)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items = entries, key = { it.id }) { entry ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Surface(
                                color = c.userBubble,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.widthIn(max = 280.dp),
                            ) {
                                Text(
                                    text = entry.question,
                                    style = VerreType.body,
                                    color = c.ink,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                        when {
                            entry.error != null -> {
                                Text(entry.error, style = VerreType.facts, color = c.danger)
                            }
                            entry.answer != null -> {
                                SelectionContainer {
                                    VerreMarkdown(text = entry.answer, onOpenLink = {})
                                }
                            }
                            else -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = c.control,
                                    )
                                    Text("Thinking…", style = VerreType.caption, color = c.faint)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canSideQuestion && threadId != null) {
            VerreHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    VerreInputField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = l10n.sidePlaceholder,
                    )
                }
                val canSend = draft.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (canSend) c.inkFill else c.subtle)
                        .clickable(enabled = canSend) {
                            val q = draft.trim()
                            draft = ""
                            sessionManager.askSideQuestion(threadId, q)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Ask",
                        tint = if (canSend) c.onFill else c.faint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectorRawTab(
    threadId: String?,
    sessionManager: VerreSessionManager,
) {
    val c = VerrePalette.colors
    val scope = rememberCoroutineScope()
    val (copied, copyAction) = rememberCopyAction()
    var entries by remember(threadId) { mutableStateOf<List<FfiRawEntry>>(emptyList()) }
    var loading by remember(threadId) { mutableStateOf(false) }
    var filterText by remember(threadId) { mutableStateOf("") }
    var directionFilter by remember(threadId) { mutableStateOf<String?>(null) }

    fun reload() {
        val tid = threadId ?: return
        scope.launch {
            loading = true
            sessionManager.rawLog(tid).onSuccess { entries = it }
            loading = false
        }
    }

    LaunchedEffect(threadId) { reload() }

    val filtered = remember(entries, filterText, directionFilter) {
        entries.filter { e ->
            (directionFilter == null || e.direction.equals(directionFilter, ignoreCase = true)) &&
                (filterText.isBlank() || e.text.contains(filterText, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                VerreInputField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    placeholder = "Filter raw wire log…",
                )
            }
            VerreGhostIconButton(
                icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = "Copy all",
                tint = if (copied) c.online else c.ink2,
                size = 32.dp,
                iconSize = 16.dp,
                onClick = {
                    val text = filtered.joinToString("\n") { "[${it.direction}] ${it.text}" }
                    copyAction(text)
                },
            )
            VerreGhostIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Refresh",
                tint = c.ink2,
                size = 32.dp,
                iconSize = 17.dp,
                onClick = { reload() },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(null to "All", "sent" to "Sent", "received" to "Recv", "stderr" to "Stderr").forEach { (dir, label) ->
                val selected = directionFilter == dir
                Surface(
                    color = if (selected) c.controlTint else c.subtle,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { directionFilter = dir },
                ) {
                    Text(
                        text = label,
                        style = VerreType.caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (selected) c.control else c.ink2,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (loading && entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.control)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    items = filtered,
                    key = { idx, e -> "${idx}_${e.ts}_${e.direction}_${e.text.hashCode()}" },
                ) { _, entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.codeBlock)
                            .border(0.5.dp, c.lineSubtle, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = entry.direction.uppercase(),
                            style = VerreType.monoSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = when (entry.direction) {
                                "sent" -> c.control
                                "stderr" -> c.danger
                                else -> c.ink3
                            },
                        )
                        SelectionContainer {
                            Text(
                                text = entry.text.take(2000),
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
