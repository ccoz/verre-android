package dev.verre.mobile.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.SideQuestionEntry
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ffi.FfiRawEntry
import dev.verre.mobile.ffi.FfiSideAnswer
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/drawer.rs`.
 */
@Composable
fun VerreInspectorDrawer(
    activeTab: InspectorTab,
    cwd: String?,
    threadId: String?,
    canSideQuestion: Boolean,
    sideQuestionHistory: Boolean,
    gitStatus: Result<FfiGitStatus>?,
    gitStatusError: String?,
    selectedDiffPath: String?,
    gitDiff: Result<FfiGitDiff>?,
    fileQuery: String,
    filePreview: Result<FfiFilePreview>?,
    rawEntries: Result<List<FfiRawEntry>>?,
    persistedSideAnswers: List<FfiSideAnswer>,
    sideQuestions: List<SideQuestionEntry>,
    onSwitchTab: (InspectorTab) -> Unit,
    onClose: () -> Unit,
    onRefreshGit: () -> Unit,
    onSelectDiffFile: (String) -> Unit,
    onCollapseDiffFile: () -> Unit,
    onMentionFile: (String) -> Unit,
    onFileQueryChange: (String) -> Unit,
    onReadFile: (String) -> Unit,
    onDownloadPdf: (String) -> Unit,
    onRefreshRaw: () -> Unit,
    onAskSideQuestion: (String) -> Unit,
    onClearSideQuestions: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val hasSideEntries = persistedSideAnswers.isNotEmpty() || sideQuestions.isNotEmpty()
    val showSideTab = canSideQuestion || hasSideEntries || activeTab == InspectorTab.Side

    val tabs = buildList {
        add(InspectorTab.Git to s.drawerTabGit)
        add(InspectorTab.File to s.drawerTabFile)
        add(InspectorTab.Raw to s.drawerTabRaw)
        if (showSideTab) add(InspectorTab.Side to s.drawerTabSide)
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(c.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Mobile segmented pill tab header for comfortable thumb switching
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.muted)
                    .horizontalScroll(rememberScrollState())
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for ((tab, label) in tabs) {
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) c.surface else Color.Transparent)
                            .then(
                                if (selected) Modifier.border(1.dp, c.border.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                                else Modifier
                            )
                            .clickable { onSwitchTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = if (selected) VerreType.smMedium else VerreType.sm,
                            color = if (selected) c.foreground else c.mutedForeground,
                            maxLines = 1,
                        )
                    }
                }
            }
            VerreIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = s.drawerCloseTooltip,
                onClick = onClose,
                size = 28.dp,
                iconSize = 15.dp,
            )
        }

        VerreDivider()

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                InspectorTab.Git -> GitDrawerTab(
                    cwd = cwd,
                    gitStatus = gitStatus,
                    gitStatusError = gitStatusError,
                    selectedDiffPath = selectedDiffPath,
                    gitDiff = gitDiff,
                    onRefresh = onRefreshGit,
                    onSelectDiffFile = onSelectDiffFile,
                    onCollapseDiffFile = onCollapseDiffFile,
                    onMentionFile = onMentionFile,
                    onReadFile = onReadFile,
                    onToast = onToast,
                )
                InspectorTab.File -> FileDrawerTab(
                    cwd = cwd,
                    fileQuery = fileQuery,
                    filePreview = filePreview,
                    onFileQueryChange = onFileQueryChange,
                    onReadFile = onReadFile,
                    onDownloadPdf = onDownloadPdf,
                    onToast = onToast,
                )
                InspectorTab.Raw -> RawDrawerTab(
                    threadId = threadId,
                    rawEntries = rawEntries,
                    onRefresh = onRefreshRaw,
                    onToast = onToast,
                )
                InspectorTab.Side -> SideDrawerTab(
                    threadId = threadId,
                    canSideQuestion = canSideQuestion,
                    sideQuestionHistory = sideQuestionHistory,
                    persistedAnswers = persistedSideAnswers,
                    entries = sideQuestions,
                    onAsk = onAskSideQuestion,
                    onClear = onClearSideQuestions,
                    onToast = onToast,
                )
            }
        }
    }
}

@Composable
private fun GitDrawerTab(
    cwd: String?,
    gitStatus: Result<FfiGitStatus>?,
    gitStatusError: String?,
    selectedDiffPath: String?,
    gitDiff: Result<FfiGitDiff>?,
    onRefresh: () -> Unit,
    onSelectDiffFile: (String) -> Unit,
    onCollapseDiffFile: () -> Unit,
    onMentionFile: (String) -> Unit,
    onReadFile: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val clipboard = LocalClipboardManager.current

    if (cwd == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VerreEmptyState(
                icon = Icons.Outlined.AccountTree,
                title = s.drawerNoWorkspace,
                description = s.drawerNoWorkspaceGit,
            )
        }
        return
    }

    val statusOk = gitStatus?.getOrNull()
    val fileCount = statusOk?.files?.size ?: 0

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.AccountTree, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
            Text(
                text = statusOk?.branch ?: "Git",
                style = VerreType.smMedium,
                color = c.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (fileCount > 0) {
                Text(s.drawerGitFilesCount(fileCount), style = VerreType.sm, color = c.mutedForeground)
            }
            VerreIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = s.actionRefresh,
                onClick = onRefresh,
                size = 26.dp,
                iconSize = 15.dp,
            )
        }
        VerreDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (gitStatusError != null && statusOk != null) {
                item(key = "git-refresh-error") {
                    VerreAlert(text = gitStatusError, tone = VerreAlertTone.Danger)
                }
            }
            when {
                gitStatus == null -> item {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VerreSpinner(size = 14.dp)
                        Text(s.drawerLoadingGit(cwd), style = VerreType.sm, color = c.mutedForeground)
                    }
                }
                gitStatus.isFailure -> item {
                    VerreAlert(text = gitStatus.exceptionOrNull()?.message ?: "Git error", tone = VerreAlertTone.Danger)
                }
                statusOk != null && !statusOk.isRepo -> item {
                    Text(s.drawerNotGit, style = VerreType.sm, color = c.mutedForeground, modifier = Modifier.padding(8.dp))
                }
                statusOk != null && statusOk.files.isEmpty() -> item {
                    Text(s.drawerGitClean, style = VerreType.sm, color = c.mutedForeground, modifier = Modifier.padding(8.dp))
                }
                statusOk != null -> {
                    items(statusOk.files, key = { it.path }) { f ->
                        val selected = selectedDiffPath == f.path
                        val (letter, badgeColor) = when (f.status.lowercase()) {
                            "modified", "m" -> "M" to c.warningFg
                            "added", "a" -> "A" to c.diffAddFg
                            "untracked", "u", "?" -> "U" to c.diffAddFg
                            "deleted", "d" -> "D" to c.diffDelFg
                            "renamed", "r" -> "R" to c.accent
                            else -> "?" to c.mutedForeground
                        }
                        val (dir, name) = splitRelPath(f.path)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(VerreRadius.sm))
                                    .background(if (selected) c.muted else Color.Transparent)
                                    .clickable {
                                        if (selected) onCollapseDiffFile() else onSelectDiffFile(f.path)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = c.mutedForeground,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = letter,
                                    style = VerreType.monoSm.copy(fontWeight = FontWeight.SemiBold),
                                    color = badgeColor,
                                    modifier = Modifier.width(12.dp),
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(name, style = VerreType.monoSm.copy(fontWeight = FontWeight.Medium), color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (dir.isNotEmpty()) {
                                        Text(dir, style = VerreType.monoSm, color = c.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    }
                                }
                                val addCount = f.additions?.toInt() ?: 0
                                val delCount = f.deletions?.toInt() ?: 0
                                if (addCount > 0 || delCount > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (addCount > 0) Text("+$addCount", style = VerreType.monoSm, color = c.diffAddFg)
                                        if (delCount > 0) Text("-$delCount", style = VerreType.monoSm, color = c.diffDelFg)
                                    }
                                }
                            }

                            // Inline expanded diff directly under the selected file (exact Verre ChangesPanel)
                            if (selected) {
                                val shape = RoundedCornerShape(VerreRadius.md)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, end = 4.dp, bottom = 6.dp, top = 2.dp)
                                        .clip(shape)
                                        .background(c.codeBg)
                                        .border(1.dp, c.border, shape)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = f.path,
                                            style = VerreType.monoSm,
                                            color = c.mutedForeground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        VerreIconButton(
                                            icon = Icons.Outlined.AlternateEmail,
                                            contentDescription = s.drawerMentionFileTooltip,
                                            onClick = { onMentionFile(f.path) },
                                            size = 24.dp,
                                            iconSize = 14.dp,
                                        )
                                        VerreIconButton(
                                            icon = Icons.Outlined.ContentCopy,
                                            contentDescription = s.drawerCopyPathTooltip,
                                            onClick = {
                                                clipboard.setText(AnnotatedString(f.path))
                                                onToast(s.drawerCopiedPath)
                                            },
                                            size = 24.dp,
                                            iconSize = 14.dp,
                                        )
                                        VerreIconButton(
                                            icon = Icons.Outlined.Description,
                                            contentDescription = s.drawerPreviewFileTooltip,
                                            onClick = { onReadFile(f.path) },
                                            size = 24.dp,
                                            iconSize = 14.dp,
                                        )
                                    }

                                    when {
                                        gitDiff == null -> Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) { VerreSpinner(size = 14.dp) }
                                        gitDiff.isFailure -> VerreAlert(
                                            text = gitDiff.exceptionOrNull()?.message ?: "Diff error",
                                            tone = VerreAlertTone.Danger,
                                        )
                                        else -> {
                                            val diff = gitDiff.getOrNull()
                                            val diffText = diff?.diff
                                            when {
                                                diff?.binary == true -> Text(s.drawerBinaryDiff, style = VerreType.sm, color = c.mutedForeground)
                                                !diffText.isNullOrEmpty() -> VerreUnifiedDiff(diffText = diffText)
                                                else -> Text(s.drawerNoDiff, style = VerreType.sm, color = c.mutedForeground)
                                            }
                                            if (diff?.truncated == true) {
                                                Text(s.drawerDiffTruncated, style = VerreType.xs, color = c.mutedForeground)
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
private fun FileDrawerTab(
    cwd: String?,
    fileQuery: String,
    filePreview: Result<FfiFilePreview>?,
    onFileQueryChange: (String) -> Unit,
    onReadFile: (String) -> Unit,
    onDownloadPdf: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val clipboard = LocalClipboardManager.current

    if (cwd == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VerreEmptyState(
                icon = Icons.Outlined.Code,
                title = s.drawerNoWorkspace,
                description = s.drawerNoWorkspaceFile,
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VerreTextField(
                value = fileQuery,
                onValueChange = onFileQueryChange,
                placeholder = s.drawerFilePlaceholder,
                mono = true,
                clearable = true,
                imeAction = ImeAction.Go,
                onSubmit = { if (fileQuery.isNotBlank()) onReadFile(fileQuery.trim()) },
                modifier = Modifier.weight(1f),
            )
            VerreButton(
                text = s.actionOpen,
                onClick = { if (fileQuery.isNotBlank()) onReadFile(fileQuery.trim()) },
                variant = VerreButtonVariant.Outline,
                small = true,
                enabled = fileQuery.isNotBlank(),
            )
        }
        VerreDivider()

        when {
            filePreview == null -> Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(s.drawerFileEmpty, style = VerreType.sm, color = c.mutedForeground)
            }
            filePreview.isFailure -> Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                VerreAlert(text = filePreview.exceptionOrNull()?.message ?: "Read failed", tone = VerreAlertTone.Danger)
            }
            else -> {
                val file = filePreview.getOrNull() ?: return
                val textBody = file.text
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.codeHeaderBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = file.path,
                            style = VerreType.monoSm.copy(fontWeight = FontWeight.SemiBold),
                            color = c.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${file.sizeBytes} B", style = VerreType.xs.tabular, color = c.mutedForeground)
                        file.language?.takeIf { it.isNotBlank() }?.let { VerreBadge(text = it) }
                        if (file.truncated) VerreBadge(text = s.drawerTruncated, tone = VerreBadgeTone.Warning)
                        if (textBody != null) {
                            VerreIconButton(
                                icon = Icons.Outlined.ContentCopy,
                                contentDescription = s.actionCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(textBody))
                                    onToast(s.drawerCopiedFile)
                                },
                                size = 24.dp,
                                iconSize = 14.dp,
                            )
                        }
                    }
                    VerreDivider()

                    when (file.kind) {
                        "text" -> SelectionContainer {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(c.codeBg)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            ) {
                                Text(textBody.orEmpty(), style = VerreType.monoSm, color = c.foreground, softWrap = false)
                            }
                        }
                        "image" -> {
                            val bmp = remember(file.base64) {
                                file.base64?.let { b64 ->
                                    runCatching {
                                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                    }.getOrNull()
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = file.path,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    Text(s.drawerImageDecodeFailed(file.mimeType.orEmpty()), style = VerreType.sm, color = c.mutedForeground)
                                }
                            }
                        }
                        "pdf" -> Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(s.drawerPdfHint, style = VerreType.sm, color = c.mutedForeground)
                            VerreButton(
                                text = s.drawerDownloadPdf,
                                onClick = { onDownloadPdf(file.path) },
                                icon = Icons.Outlined.Download,
                                variant = VerreButtonVariant.Primary,
                                small = true,
                            )
                        }
                        "directory" -> Box(modifier = Modifier.padding(16.dp)) {
                            Text(s.drawerIsDir, style = VerreType.sm, color = c.mutedForeground)
                        }
                        else -> Box(modifier = Modifier.padding(12.dp)) {
                            VerreAlert(text = file.unsupportedReason ?: "Unsupported file", tone = VerreAlertTone.Info)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RawDrawerTab(
    threadId: String?,
    rawEntries: Result<List<FfiRawEntry>>?,
    onRefresh: () -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val clipboard = LocalClipboardManager.current

    if (threadId == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VerreEmptyState(
                icon = Icons.Outlined.Terminal,
                title = s.drawerNoThread,
                description = s.drawerNoThreadRaw,
            )
        }
        return
    }

    var filterText by remember(threadId) { mutableStateOf("") }
    var dirFilter by remember(threadId) { mutableStateOf<String?>(null) }

    val entries = rawEntries?.getOrNull().orEmpty()
    val needle = filterText.trim().lowercase()
    val filtered = remember(entries, dirFilter, needle) {
        entries.filter { e ->
            (dirFilter == null || e.direction == dirFilter) &&
                (needle.isEmpty() || e.text.lowercase().contains(needle))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VerreTextField(
                value = filterText,
                onValueChange = { filterText = it },
                placeholder = s.drawerRawFilter,
                clearable = true,
                modifier = Modifier.weight(1f),
            )
            VerreIconButton(
                icon = Icons.Outlined.ContentCopy,
                contentDescription = s.drawerRawCopyAll,
                onClick = {
                    val dump = filtered.joinToString("\n") { "[${it.direction.uppercase()} ${formatClockTime(it.ts)}] ${it.text}" }
                    clipboard.setText(AnnotatedString(dump))
                    onToast(s.drawerRawCopiedAll)
                },
                enabled = filtered.isNotEmpty(),
                size = 26.dp,
                iconSize = 14.dp,
            )
            VerreIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = s.actionRefresh,
                onClick = onRefresh,
                size = 26.dp,
                iconSize = 15.dp,
            )
        }

        // Row 2: Direction filter pills + entry count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val pills = listOf(
                null to s.drawerRawAll,
                "spawn" to "SPAWN",
                "sent" to "SENT",
                "received" to "RECV",
                "stderr" to "STDERR",
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                for ((dir, label) in pills) {
                    val active = dirFilter == dir
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VerreRadius.sm))
                            .background(if (active) c.muted else Color.Transparent)
                            .clickable { dirFilter = dir }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = label,
                            style = VerreType.xs,
                            color = if (active) c.foreground else c.mutedForeground,
                        )
                    }
                }
            }
            Text(s.drawerRawEntries(filtered.size), style = VerreType.xs.tabular, color = c.mutedForeground)
        }

        VerreDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when {
                rawEntries == null -> item {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VerreSpinner(size = 14.dp)
                        Text(s.drawerLoadingRaw, style = VerreType.sm, color = c.mutedForeground)
                    }
                }
                rawEntries.isFailure -> item {
                    VerreAlert(text = rawEntries.exceptionOrNull()?.message ?: "Raw log error", tone = VerreAlertTone.Danger)
                }
                entries.isEmpty() -> item {
                    Text(s.drawerRawEmpty, style = VerreType.sm, color = c.mutedForeground, modifier = Modifier.padding(8.dp))
                }
                else -> {
                    items(filtered.take(250)) { entry ->
                        val (dirLabel, dirBg, dirFg) = when (entry.direction) {
                            "spawn" -> Triple("SPAWN", c.border.copy(alpha = 0.5f), c.foreground)
                            "sent" -> Triple("SENT", c.accent.copy(alpha = 0.14f), c.accent)
                            "received" -> Triple("RECV", c.diffAddBg, c.diffAddFg)
                            else -> Triple("STDERR", c.warning.copy(alpha = 0.16f), c.warningFg)
                        }
                        val wrapped = remember(entry.text) { wrapWirePayload(entry.text, 48) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VerreRadius.md))
                                .background(c.muted)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(dirBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(dirLabel, style = VerreType.monoSm.copy(fontWeight = FontWeight.SemiBold), color = dirFg)
                                }
                                Text(formatClockTime(entry.ts), style = VerreType.monoSm.tabular, color = c.mutedForeground)
                                Spacer(Modifier.weight(1f))
                                VerreIconButton(
                                    icon = Icons.Outlined.ContentCopy,
                                    contentDescription = s.actionCopy,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(entry.text))
                                        onToast(s.drawerRawCopiedEntry)
                                    },
                                    size = 24.dp,
                                    iconSize = 13.dp,
                                )
                            }
                            SelectionContainer {
                                Text(wrapped, style = VerreType.monoSm, color = c.foreground)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideDrawerTab(
    threadId: String?,
    canSideQuestion: Boolean,
    sideQuestionHistory: Boolean,
    persistedAnswers: List<FfiSideAnswer>,
    entries: List<SideQuestionEntry>,
    onAsk: (String) -> Unit,
    onClear: () -> Unit,
    onToast: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var draft by remember(threadId) { mutableStateOf("") }

    if (threadId == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VerreEmptyState(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = s.drawerNoThread,
                description = s.sideEmpty,
            )
        }
        return
    }

    val pending = entries.any { it.answer == null && it.error == null }
    val persistedQuestions = remember(persistedAnswers) { persistedAnswers.mapTo(HashSet()) { it.question } }
    val localOnlyEntries = remember(entries, persistedQuestions) {
        entries.filterNot { it.error == null && it.answer != null && it.question in persistedQuestions }
    }
    val hasAny = persistedAnswers.isNotEmpty() || localOnlyEntries.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.ChatBubbleOutline, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
            Text(s.sideTitle, style = VerreType.smMedium, color = c.foreground, modifier = Modifier.weight(1f))
            if (hasAny) {
                VerreIconButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = s.sideClear,
                    onClick = onClear,
                    enabled = !pending,
                    size = 26.dp,
                    iconSize = 14.dp,
                )
            }
        }
        VerreDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!hasAny) {
                item(key = "side-empty") {
                    Column(
                        modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (canSideQuestion) s.sideEmpty else s.sideUnsupported,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                        )
                        if (canSideQuestion && !sideQuestionHistory) {
                            Text(
                                text = s.sideSeparate,
                                style = VerreType.sm,
                                color = c.mutedForeground,
                            )
                        }
                    }
                }
            } else {
                if (!sideQuestionHistory) {
                    item(key = "side-separate-hint") {
                        Text(
                            text = s.sideSeparate,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                        )
                    }
                }
                items(persistedAnswers, key = { "persisted:${it.id}" }) { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.userBubbleBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                SelectionContainer {
                                    Text(entry.question, style = VerreType.sm, color = c.userBubbleFg)
                                }
                            }
                        }
                        VerreMarkdown(text = entry.answer, onToast = onToast)
                    }
                }
                items(localOnlyEntries, key = { "local:${it.id}" }) { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.userBubbleBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                SelectionContainer {
                                    Text(entry.question, style = VerreType.sm, color = c.userBubbleFg)
                                }
                            }
                        }
                        when {
                            entry.answer != null -> VerreMarkdown(text = entry.answer, onToast = onToast)
                            entry.error != null -> VerreAlert(text = entry.error, tone = VerreAlertTone.Danger)
                            else -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VerreSpinner(size = 13.dp)
                                Text(s.statusStreaming, style = VerreType.sm, color = c.mutedForeground)
                            }
                        }
                    }
                }
            }
        }

        VerreDivider()

        val canAsk = canSideQuestion && !pending && draft.isNotBlank()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VerreTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = s.sidePlaceholder,
                enabled = canSideQuestion,
                imeAction = ImeAction.Send,
                onSubmit = {
                    if (canAsk) {
                        val q = draft.trim()
                        draft = ""
                        onAsk(q)
                    }
                },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (canAsk) c.accent else c.sendIdleBg)
                    .clickable(enabled = canAsk) {
                        val q = draft.trim()
                        draft = ""
                        onAsk(q)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = s.sideAsk,
                    tint = if (canAsk) Color.White else c.sendIdleFg,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
