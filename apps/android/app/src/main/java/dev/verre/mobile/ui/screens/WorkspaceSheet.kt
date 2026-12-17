package dev.verre.mobile.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ffi.FfiItemKind
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiTimelineItem
import dev.verre.mobile.ffi.FfiToolContent
import dev.verre.mobile.ui.components.MdLinkTarget
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonStyle
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreCircleIconButton
import dev.verre.mobile.ui.components.VerreDiffBlock
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.components.computeDiffStats
import dev.verre.mobile.ui.components.splitDirAndName
import dev.verre.mobile.ui.components.stripCwdPrefix
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class EditedFileSummary(
    val path: String,
    val status: String,
    val adds: Int,
    val dels: Int,
    val diffs: List<FfiToolContent>,
)

private fun extractThreadEditedFiles(
    items: List<FfiTimelineItem>,
    cwd: String,
): List<EditedFileSummary> {
    val map = LinkedHashMap<String, MutableList<Pair<String, FfiToolContent>>>()
    for (item in items) {
        val toolCall = (item.kind as? FfiItemKind.ToolCall)?.tool ?: continue
        if (toolCall.kind !in setOf("edit", "delete", "move")) continue
        for (block in toolCall.content) {
            if (block.kind != "diff") continue
            val rawPath = block.path?.takeIf { it.isNotBlank() } ?: continue
            val rel = stripCwdPrefix(rawPath, cwd)
            map.getOrPut(rel) { mutableListOf() }.add(toolCall.kind to block)
        }
    }
    return map.entries.map { (path, entries) ->
        var adds = 0
        var dels = 0
        entries.forEach { (_, block) ->
            val st = computeDiffStats(block.unifiedDiff, block.oldText, block.newText)
            adds += st.adds
            dels += st.dels
        }
        val status = when (entries.last().first) {
            "delete" -> "deleted"
            "move" -> "renamed"
            else -> "modified"
        }
        EditedFileSummary(
            path = path,
            status = status,
            adds = adds,
            dels = dels,
            diffs = entries.map { it.second },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceSheet(
    cwd: String,
    timelineItems: List<FfiTimelineItem> = emptyList(),
    sessionManager: VerreSessionManager,
    onMentionFile: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var gitStatus by remember { mutableStateOf<FfiGitStatus?>(null) }
    var selectedFile by remember { mutableStateOf<FfiFilePreview?>(null) }
    var selectedFileLine by remember { mutableStateOf<Int?>(null) }

    val expandedPaths = remember { mutableStateMapOf<String, Boolean>() }
    val loadedDiffs = remember { mutableStateMapOf<String, FfiGitDiff>() }
    val loadingDiffPaths = remember { mutableStateMapOf<String, Boolean>() }
    val diffErrors = remember { mutableStateMapOf<String, String>() }

    val threadEdits = remember(timelineItems, cwd) {
        extractThreadEditedFiles(timelineItems, cwd)
    }

    fun loadStatus() {
        scope.launch {
            loading = true
            error = null
            loadedDiffs.clear()
            diffErrors.clear()
            sessionManager.gitStatus(cwd)
                .onSuccess { gitStatus = it }
                .onFailure { error = it.message ?: "Failed to inspect workspace" }
            loading = false
        }
    }

    fun loadGitDiffFor(path: String) {
        if (loadedDiffs.containsKey(path) || loadingDiffPaths[path] == true) return
        scope.launch {
            loadingDiffPaths[path] = true
            diffErrors.remove(path)
            sessionManager.gitDiff(cwd, path)
                .onSuccess { loadedDiffs[path] = it }
                .onFailure { err -> diffErrors[path] = err.message ?: "Could not load diff" }
            loadingDiffPaths.remove(path)
        }
    }

    LaunchedEffect(cwd) { loadStatus() }

    val gitFiles = gitStatus?.takeIf { it.isRepo }?.files.orEmpty()
    val useThreadFallback = gitFiles.isEmpty() && threadEdits.isNotEmpty()
    val displayedPaths = remember(gitFiles, threadEdits, useThreadFallback) {
        if (useThreadFallback) threadEdits.map { it.path } else gitFiles.map { it.path }
    }
    val allExpanded = displayedPaths.isNotEmpty() && displayedPaths.all { expandedPaths[it] == true }

    val totalAdds = remember(gitFiles, threadEdits, useThreadFallback) {
        if (useThreadFallback) threadEdits.sumOf { it.adds } else gitFiles.sumOf { (it.additions ?: 0u).toInt() }
    }
    val totalDels = remember(gitFiles, threadEdits, useThreadFallback) {
        if (useThreadFallback) threadEdits.sumOf { it.dels } else gitFiles.sumOf { (it.deletions ?: 0u).toInt() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.desk,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedFile != null) {
                    VerreCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = {
                            selectedFile = null
                            selectedFileLine = null
                        },
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            selectedFile != null -> selectedFile!!.path
                            useThreadFallback -> "Edited in thread (${threadEdits.size})"
                            gitStatus?.branch != null -> "Changes · ${gitStatus!!.branch}"
                            else -> "Changes"
                        },
                        style = VerreType.navTitle,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = cwd,
                            style = VerreType.monoSmall,
                            color = c.faint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (selectedFile == null && (totalAdds > 0 || totalDels > 0)) {
                            Text(
                                text = "+$totalAdds",
                                style = VerreType.monoSmall.tabular,
                                color = c.diffAddText,
                            )
                            Text(
                                text = "-$totalDels",
                                style = VerreType.monoSmall.tabular,
                                color = c.diffDelText,
                            )
                        }
                    }
                }
                if (selectedFile == null && displayedPaths.isNotEmpty()) {
                    VerreCircleIconButton(
                        icon = if (allExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                        contentDescription = if (allExpanded) "Collapse all" else "Expand all",
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = {
                            if (allExpanded) {
                                expandedPaths.clear()
                            } else {
                                displayedPaths.forEach { p ->
                                    expandedPaths[p] = true
                                    if (!useThreadFallback) loadGitDiffFor(p)
                                }
                            }
                        },
                    )
                }
                VerreCircleIconButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    size = 32.dp,
                    iconSize = 16.dp,
                    onClick = { loadStatus() },
                )
            }

            Spacer(Modifier.height(10.dp))
            VerreHairlineDivider()
            Spacer(Modifier.height(10.dp))

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = c.ink,
                        )
                    }
                }
                error != null && !useThreadFallback -> {
                    VerreCard(
                        backgroundColor = c.dangerTint,
                        borderColor = c.dangerBorder,
                        cornerRadius = 12.dp,
                        padding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(error!!, style = VerreType.facts, color = c.danger)
                    }
                }
                selectedFile != null -> {
                    FilePreviewViewer(preview = selectedFile!!, highlightLine = selectedFileLine)
                }
                useThreadFallback -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(threadEdits, key = { it.path }) { entry ->
                            val isExpanded = expandedPaths[entry.path] == true
                            ChangeFileCard(
                                path = entry.path,
                                status = entry.status,
                                adds = entry.adds,
                                dels = entry.dels,
                                expanded = isExpanded,
                                onToggleExpand = { expandedPaths[entry.path] = !isExpanded },
                                onPreviewFile = {
                                    scope.launch {
                                        loading = true
                                        sessionManager.readWorkspaceFile(cwd, entry.path)
                                            .onSuccess { selectedFile = it }
                                            .onFailure { err -> error = err.message }
                                        loading = false
                                    }
                                },
                                onMentionFile = onMentionFile?.let { cb ->
                                    {
                                        cb(entry.path)
                                        onDismiss()
                                    }
                                },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    entry.diffs.forEach { block ->
                                        VerreDiffBlock(
                                            path = block.path,
                                            unifiedDiff = block.unifiedDiff,
                                            oldText = block.oldText,
                                            newText = block.newText,
                                            cwd = cwd,
                                            showHeader = false,
                                            maxHeight = 280.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                gitStatus == null || !gitStatus!!.isRepo -> {
                    VerreCard(
                        cornerRadius = 16.dp,
                        padding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Not a Git repository and no file edits recorded in this conversation.",
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                }
                gitFiles.isEmpty() -> {
                    VerreCard(
                        cornerRadius = 16.dp,
                        padding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Working tree clean.",
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(gitFiles, key = { it.path }) { change ->
                            val isExpanded = expandedPaths[change.path] == true
                            ChangeFileCard(
                                path = change.path,
                                status = change.status,
                                adds = change.additions?.toInt(),
                                dels = change.deletions?.toInt(),
                                expanded = isExpanded,
                                onToggleExpand = {
                                    val next = !isExpanded
                                    expandedPaths[change.path] = next
                                    if (next) loadGitDiffFor(change.path)
                                },
                                onPreviewFile = {
                                    scope.launch {
                                        loading = true
                                        sessionManager.readWorkspaceFile(cwd, change.path)
                                            .onSuccess { selectedFile = it }
                                            .onFailure { err -> error = err.message }
                                        loading = false
                                    }
                                },
                                onMentionFile = onMentionFile?.let { cb ->
                                    {
                                        cb(change.path)
                                        onDismiss()
                                    }
                                },
                            ) {
                                when {
                                    loadingDiffPaths[change.path] == true -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = c.ink2,
                                            )
                                        }
                                    }
                                    diffErrors[change.path] != null -> {
                                        Text(
                                            text = diffErrors[change.path]!!,
                                            style = VerreType.caption,
                                            color = c.danger,
                                            modifier = Modifier.padding(6.dp),
                                        )
                                    }
                                    loadedDiffs[change.path] != null -> {
                                        val diff = loadedDiffs[change.path]!!
                                        if (diff.binary) {
                                            Text(
                                                text = "Binary file diff cannot be displayed.",
                                                style = VerreType.caption,
                                                color = c.ink3,
                                                modifier = Modifier.padding(6.dp),
                                            )
                                        } else {
                                            VerreDiffBlock(
                                                path = diff.path,
                                                unifiedDiff = diff.diff,
                                                cwd = cwd,
                                                truncated = diff.truncated,
                                                showHeader = false,
                                                maxHeight = 320.dp,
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

@Composable
private fun ChangeFileCard(
    path: String,
    status: String,
    adds: Int?,
    dels: Int?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onPreviewFile: () -> Unit,
    onMentionFile: (() -> Unit)?,
    diffContent: @Composable () -> Unit,
) {
    val c = VerrePalette.colors
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1300)
            copied = false
        }
    }

    val (badgeChar, badgeColor) = when (status) {
        "added", "untracked" -> "A" to c.diffAddText
        "deleted" -> "D" to c.diffDelText
        "renamed" -> "R" to c.control
        else -> "M" to c.attention
    }
    val (dir, name) = remember(path) { splitDirAndName(path) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = c.card,
        border = BorderStroke(0.5.dp, c.lineSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.subtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeChar,
                        style = VerreType.monoSmall,
                        color = badgeColor,
                    )
                }
                Text(
                    text = buildAnnotatedString {
                        if (dir.isNotEmpty()) {
                            withStyle(SpanStyle(color = c.faint)) { append(dir) }
                        }
                        withStyle(SpanStyle(color = c.ink, fontWeight = FontWeight.Medium)) { append(name) }
                    },
                    style = VerreType.monoSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if ((adds != null && adds > 0) || (dels != null && dels > 0)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (adds != null && adds > 0) {
                            Text(
                                text = "+$adds",
                                style = VerreType.monoSmall.tabular,
                                color = c.diffAddText,
                            )
                        }
                        if (dels != null && dels > 0) {
                            Text(
                                text = "-$dels",
                                style = VerreType.monoSmall.tabular,
                                color = c.diffDelText,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = c.faint,
                    modifier = Modifier.size(16.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmallActionChip(
                            icon = Icons.Default.Description,
                            label = "Preview",
                            onClick = onPreviewFile,
                        )
                        if (onMentionFile != null) {
                            SmallActionChip(
                                icon = Icons.Default.AlternateEmail,
                                label = "Mention",
                                onClick = onMentionFile,
                            )
                        }
                        SmallActionChip(
                            icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            label = if (copied) "Copied" else "Copy path",
                            tintOverride = if (copied) c.online else null,
                            onClick = {
                                clipboard.setText(AnnotatedString(path))
                                copied = true
                            },
                        )
                    }
                    diffContent()
                }
            }
        }
    }
}

@Composable
private fun SmallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tintOverride: Color? = null,
    onClick: () -> Unit,
) {
    val c = VerrePalette.colors
    val fg = tintOverride ?: c.ink2
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.subtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp),
        )
        Text(text = label, style = VerreType.caption, color = fg)
    }
}

private val NON_PREVIEWABLE_REGEX = Regex(
    "\\.(?:apk|aab|exe|msi|dll|dmg|appimage|so|dylib|pkg|deb|rpm|iso|zip|7z|gz|tar|rar|jar|dex|class|o|a)$",
    RegexOption.IGNORE_CASE,
)

private fun resolveFileToWorkspace(
    targetPath: String,
    threadCwd: String?,
    projects: List<FfiProject>,
): Pair<String, String>? {
    val norm = targetPath.replace('\\', '/')
    val isAbs = norm.startsWith("/") || Regex("^[A-Za-z]:/").containsMatchIn(norm)
    if (!isAbs) {
        return threadCwd?.takeIf { it.isNotBlank() }?.let { it to norm.removePrefix("./") }
    }
    val candidates = buildList {
        threadCwd?.takeIf { it.isNotBlank() }?.let { add(it) }
        projects.forEach { if (it.path.isNotBlank()) add(it.path) }
    }.distinct().sortedByDescending { it.length }

    for (root in candidates) {
        val normRoot = root.replace('\\', '/').trimEnd('/') + "/"
        if (norm.startsWith(normRoot)) {
            return root to norm.removePrefix(normRoot)
        }
    }
    return null
}

/**
 * Sheet opened when tapping a `file://` or relative workspace link inside conversation Markdown.
 * Previews supported text/image files read-only via `workspace.readFile` when inside a known project,
 * and shows an honest notice + Copy Path / @Mention actions for host binaries (e.g. `.apk`) or outside paths.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileLinkSheet(
    target: MdLinkTarget.File,
    threadCwd: String?,
    projects: List<FfiProject>,
    sessionManager: VerreSessionManager,
    onMentionFile: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    val resolved = remember(target.path, threadCwd, projects) {
        resolveFileToWorkspace(target.path, threadCwd, projects)
    }
    val isBinaryArtifact = remember(target.path) { NON_PREVIEWABLE_REGEX.containsMatchIn(target.path) }

    var loading by remember(target.path) { mutableStateOf(resolved != null && !isBinaryArtifact) }
    var preview by remember(target.path) { mutableStateOf<FfiFilePreview?>(null) }
    var previewError by remember(target.path) { mutableStateOf<String?>(null) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }

    LaunchedEffect(target.path, resolved, isBinaryArtifact) {
        if (resolved == null || isBinaryArtifact) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        previewError = null
        sessionManager.readWorkspaceFile(resolved.first, resolved.second)
            .onSuccess { preview = it }
            .onFailure { err -> previewError = err.message ?: "Could not read file from host" }
        loading = false
    }

    val (_, fileName) = remember(target.path) { splitDirAndName(target.path) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.desk,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (preview != null) Modifier.fillMaxHeight(0.84f) else Modifier)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildString {
                        append(fileName.ifEmpty { target.label })
                        target.line?.let { append(":$it") }
                    },
                    style = VerreType.navTitle,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = target.path,
                    style = VerreType.monoSmall,
                    color = c.faint,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerreButton(
                    text = if (copied) "Path Copied" else "Copy Path",
                    icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    style = VerreButtonStyle.InkFill,
                    compact = true,
                    onClick = {
                        clipboard.setText(AnnotatedString(target.path))
                        copied = true
                    },
                )
                if (onMentionFile != null && resolved != null && resolved.first == threadCwd) {
                    VerreButton(
                        text = "@ Mention",
                        icon = Icons.Default.AlternateEmail,
                        style = VerreButtonStyle.Subtle,
                        compact = true,
                        onClick = {
                            onMentionFile(resolved.second)
                            onDismiss()
                        },
                    )
                }
            }

            VerreHairlineDivider()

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
                isBinaryArtifact -> {
                    VerreCard(
                        cornerRadius = 14.dp,
                        padding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Host binary file",
                            style = VerreType.rowTitle,
                            color = c.ink,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "This file lives on the remote host machine. For security, Verre's remote client only previews workspace source text, images, and PDFs and does not download arbitrary binaries (such as .apk) over RPC.",
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                resolved == null -> {
                    VerreCard(
                        cornerRadius = 14.dp,
                        padding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Path is outside the active workspace on the remote host. Remote preview is restricted to files inside known projects.",
                            style = VerreType.facts,
                            color = c.ink2,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                previewError != null -> {
                    VerreCard(
                        backgroundColor = c.dangerTint,
                        borderColor = c.dangerBorder,
                        cornerRadius = 14.dp,
                        padding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = previewError!!,
                            style = VerreType.facts,
                            color = c.danger,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                preview != null -> {
                    FilePreviewViewer(preview = preview!!, highlightLine = target.line)
                }
            }
        }
    }
}

@Composable
fun FilePreviewViewer(
    preview: FfiFilePreview,
    highlightLine: Int? = null,
) {
    val c = VerrePalette.colors
    when (preview.kind) {
        "text" -> {
            val lines = remember(preview.text) { preview.text.orEmpty().lines() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.codeBlock)
                    .border(0.5.dp, c.lineSubtle, RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                if (preview.truncated) {
                    Text(
                        text = "Preview truncated (256 KiB cap).",
                        style = VerreType.caption,
                        color = c.faint,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                lines.forEachIndexed { idx, line ->
                    val lineNo = idx + 1
                    val isHighlighted = highlightLine != null && lineNo == highlightLine
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isHighlighted) c.controlTint else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = lineNo.toString().padStart(4, ' '),
                            style = VerreType.monoSmall.tabular,
                            color = if (isHighlighted) c.control else c.faint,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                        Text(
                            text = line,
                            style = VerreType.monoSmall,
                            color = c.ink,
                        )
                    }
                }
            }
        }
        "image" -> {
            val bitmap = remember(preview.base64) {
                preview.base64?.let { b64 ->
                    runCatching {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }.getOrNull()
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = preview.path,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)),
                )
            } else {
                Text("Could not decode image preview.", style = VerreType.facts, color = c.ink2)
            }
        }
        "pdf" -> {
            VerreCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "PDF file (${preview.sizeBytes} bytes) · available on host",
                    style = VerreType.facts,
                    color = c.ink2,
                )
            }
        }
        else -> {
            VerreCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = preview.unsupportedReason ?: "Preview unavailable (${preview.kind}).",
                    style = VerreType.facts,
                    color = c.ink2,
                )
            }
        }
    }
}
