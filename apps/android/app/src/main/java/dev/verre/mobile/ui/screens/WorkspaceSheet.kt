package dev.verre.mobile.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ui.theme.VerreAccent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceSheet(
    cwd: String,
    sessionManager: VerreSessionManager,
    onDismiss: () -> Unit,
) {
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedDiff != null || selectedFile != null) {
                    IconButton(onClick = {
                        selectedDiff = null
                        selectedFile = null
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDiff?.path
                            ?: selectedFile?.path
                            ?: gitStatus?.branch?.let { "Git · $it" }
                            ?: "Workspace",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cwd,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { loadStatus() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                error != null -> {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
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
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else if (status.files.isEmpty()) {
                        Text(
                            text = "Working tree clean.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(status.files, key = { it.path }) { change ->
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
                                                        // Fallback to read-only file preview for untracked files
                                                        sessionManager.readWorkspaceFile(cwd, change.path)
                                                            .onSuccess { selectedFile = it }
                                                            .onFailure { err -> error = err.message }
                                                    }
                                                loading = false
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = change.path,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val adds = change.additions
                                    val dels = change.deletions
                                    if (adds != null || dels != null) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "+${adds ?: 0u} -${dels ?: 0u}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = change.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
    val dark = isSystemInDarkTheme()
    val content = diff.diff
    if (diff.binary) {
        Text("Binary file diff cannot be displayed.", style = MaterialTheme.typography.bodySmall)
        return
    }
    if (content.isNullOrBlank()) {
        Text("No unified diff available.", style = MaterialTheme.typography.bodySmall)
        return
    }
    val lines = remember(content) { content.lines() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        if (diff.truncated) {
            Text(
                text = "Diff truncated for size.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        lines.forEach { line ->
            val bg = when {
                line.startsWith("+") && !line.startsWith("+++") -> VerreAccent.DiffAddBg
                line.startsWith("-") && !line.startsWith("---") -> VerreAccent.DiffDelBg
                else -> Color.Transparent
            }
            val fg = when {
                line.startsWith("+") && !line.startsWith("+++") ->
                    if (dark) VerreAccent.DiffAddTextDark else VerreAccent.DiffAddText
                line.startsWith("-") && !line.startsWith("---") ->
                    if (dark) VerreAccent.DiffDelTextDark else VerreAccent.DiffDelText
                line.startsWith("@@") -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
            Text(
                text = line,
                color = fg,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun FilePreviewViewer(preview: FfiFilePreview) {
    when (preview.kind) {
        "text" -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
            ) {
                if (preview.truncated) {
                    Text(
                        text = "Preview truncated (256 KiB cap).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = preview.text.orEmpty(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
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
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text("Could not decode image preview.", style = MaterialTheme.typography.bodySmall)
            }
        }
        "pdf" -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "PDF file (${preview.sizeBytes} bytes). Streamable via /api/workspace/file.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        else -> {
            Text(
                text = preview.unsupportedReason ?: "Preview unavailable (${preview.kind}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
