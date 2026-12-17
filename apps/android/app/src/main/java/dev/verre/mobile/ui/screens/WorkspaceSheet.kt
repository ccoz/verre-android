package dev.verre.mobile.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ui.components.VerreCard
import dev.verre.mobile.ui.components.VerreCircleIconButton
import dev.verre.mobile.ui.components.VerreHairlineDivider
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceSheet(
    cwd: String,
    sessionManager: VerreSessionManager,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var gitStatus by remember { mutableStateOf<FfiGitStatus?>(null) }
    var selectedDiff by remember { mutableStateOf<FfiGitDiff?>(null) }
    var selectedFile by remember { mutableStateOf<FfiFilePreview?>(null) }

    fun loadStatus() {
        scope.launch {
            loading = true
            error = null
            sessionManager.gitStatus(cwd)
                .onSuccess { gitStatus = it }
                .onFailure { error = it.message ?: "Failed to inspect workspace" }
            loading = false
        }
    }

    LaunchedEffect(cwd) { loadStatus() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.desk,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedDiff != null || selectedFile != null) {
                    VerreCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = {
                            selectedDiff = null
                            selectedFile = null
                        },
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDiff?.path
                            ?: selectedFile?.path
                            ?: gitStatus?.branch?.let { "Changes · $it" }
                            ?: "Workspace",
                        style = VerreType.navTitle,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cwd,
                        style = VerreType.monoSmall,
                        color = c.faint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                error != null -> {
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
                selectedDiff != null -> {
                    DiffViewer(diff = selectedDiff!!)
                }
                selectedFile != null -> {
                    FilePreviewViewer(preview = selectedFile!!)
                }
                else -> {
                    val status = gitStatus
                    if (status == null || !status.isRepo) {
                        Text(
                            text = "Not a Git repository.",
                            style = VerreType.facts,
                            color = c.faint,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else if (status.files.isEmpty()) {
                        Text(
                            text = "Working tree clean.",
                            style = VerreType.facts,
                            color = c.faint,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            itemsIndexed(status.files, key = { _, ch -> ch.path }) { idx, change ->
                                val isFirst = idx == 0
                                val isLast = idx == status.files.lastIndex
                                val shape = RoundedCornerShape(
                                    topStart = if (isFirst) 16.dp else 0.dp,
                                    topEnd = if (isFirst) 16.dp else 0.dp,
                                    bottomStart = if (isLast) 16.dp else 0.dp,
                                    bottomEnd = if (isLast) 16.dp else 0.dp,
                                )
                                val (badgeChar, badgeColor) = when (change.status) {
                                    "added", "untracked" -> "A" to c.diffAddText
                                    "deleted" -> "D" to c.diffDelText
                                    "renamed" -> "R" to c.control
                                    else -> "M" to c.attention
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(c.card),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                scope.launch {
                                                    loading = true
                                                    error = null
                                                    sessionManager.gitDiff(cwd, change.path)
                                                        .onSuccess { selectedDiff = it }
                                                        .onFailure {
                                                            sessionManager.readWorkspaceFile(cwd, change.path)
                                                                .onSuccess { selectedFile = it }
                                                                .onFailure { err -> error = err.message }
                                                        }
                                                    loading = false
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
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
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = change.path,
                                            style = VerreType.monoSmall,
                                            color = c.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        val adds = change.additions
                                        val dels = change.deletions
                                        if (adds != null || dels != null) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "+${adds ?: 0u}",
                                                style = VerreType.monoSmall.tabular,
                                                color = c.diffAddText,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "-${dels ?: 0u}",
                                                style = VerreType.monoSmall.tabular,
                                                color = c.diffDelText,
                                            )
                                        }
                                    }
                                    if (!isLast) {
                                        VerreHairlineDivider(modifier = Modifier.padding(start = 44.dp))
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
fun DiffViewer(diff: FfiGitDiff) {
    val c = VerrePalette.colors
    val content = diff.diff
    if (diff.binary) {
        Text("Binary file diff cannot be displayed.", style = VerreType.facts, color = c.ink2)
        return
    }
    if (content.isNullOrBlank()) {
        Text("No unified diff available.", style = VerreType.facts, color = c.ink2)
        return
    }
    val lines = remember(content) { content.lines() }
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
        if (diff.truncated) {
            Text(
                text = "Diff truncated for size.",
                style = VerreType.caption,
                color = c.faint,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        lines.forEach { line ->
            val bg = when {
                line.startsWith("+") && !line.startsWith("+++") -> c.diffAddBg
                line.startsWith("-") && !line.startsWith("---") -> c.diffDelBg
                else -> Color.Transparent
            }
            val fg = when {
                line.startsWith("+") && !line.startsWith("+++") -> c.diffAddText
                line.startsWith("-") && !line.startsWith("---") -> c.diffDelText
                line.startsWith("@@") -> c.control
                else -> c.ink
            }
            Text(
                text = line,
                style = VerreType.monoSmall,
                color = fg,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 10.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun FilePreviewViewer(preview: FfiFilePreview) {
    val c = VerrePalette.colors
    when (preview.kind) {
        "text" -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.codeBlock)
                    .border(0.5.dp, c.lineSubtle, RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                if (preview.truncated) {
                    Text("Preview truncated (256 KiB cap).", style = VerreType.caption, color = c.faint)
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = preview.text.orEmpty(),
                    style = VerreType.monoSmall,
                    color = c.ink,
                )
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
                    text = "PDF file (${preview.sizeBytes} bytes) · streamable via /api/workspace/file",
                    style = VerreType.facts,
                    color = c.ink2,
                )
            }
        }
        else -> {
            Text(
                text = preview.unsupportedReason ?: "Preview unavailable (${preview.kind}).",
                style = VerreType.facts,
                color = c.ink2,
            )
        }
    }
}
