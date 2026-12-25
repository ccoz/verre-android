package dev.verre.mobile.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiException
import dev.verre.mobile.ffi.FfiMessageEditAction
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiRewindFilesResult
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ui.components.VerreAlert
import dev.verre.mobile.ui.components.VerreAlertTone
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonVariant
import dev.verre.mobile.ui.components.VerreDialog
import dev.verre.mobile.ui.components.VerreSpinner
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.launch

data class PendingEditMessage(
    val threadId: String,
    val action: FfiMessageEditAction,
    val text: String,
    val files: List<String>,
    val imageCount: Int,
    val lastUserMessageId: String?,
)

/**
 * Exact 1:1 port of `app.rs::show_edit_message_dialog`.
 */
@Composable
fun EditMessageDialog(
    pending: PendingEditMessage,
    sessionManager: VerreSessionManager,
    onRolledBack: (String, List<String>, Int) -> Unit,
    onForked: (String, String, List<String>, Int) -> Unit,
    onNewChat: (String, List<String>, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var backgroundWork by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val title = when (pending.action) {
        is FfiMessageEditAction.Rollback -> if (backgroundWork) s.threadDetachBackgroundTitle else s.historyRollbackTitle
        is FfiMessageEditAction.Fork -> s.historyEditInBranchTitle
        is FfiMessageEditAction.NewThread -> s.historyEditInNewChatTitle
    }
    val body = when (pending.action) {
        is FfiMessageEditAction.Rollback -> s.historyRollbackBody
        is FfiMessageEditAction.Fork -> s.historyEditInBranchBody
        is FfiMessageEditAction.NewThread -> s.historyEditInNewChatBody
    }
    val confirmLabel = when (pending.action) {
        is FfiMessageEditAction.Rollback -> if (backgroundWork) s.historyReleaseAndEdit else s.historyRollbackConfirm
        is FfiMessageEditAction.Fork -> s.historyEditInBranchConfirm
        is FfiMessageEditAction.NewThread -> s.historyEditInNewChatConfirm
    }
    val isDestructive = pending.action is FfiMessageEditAction.Rollback && backgroundWork

    VerreDialog(title = title, onDismiss = { if (!busy) onDismiss() }, maxWidth = 460.dp) {
        if (isDestructive) {
            VerreAlert(text = s.threadDetachBackgroundBody, tone = VerreAlertTone.Warning)
        }
        Text(body, style = VerreType.sm, color = c.mutedForeground)
        error?.let { VerreAlert(text = it, tone = VerreAlertTone.Danger) }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            VerreButton(
                text = s.actionCancel,
                onClick = onDismiss,
                variant = VerreButtonVariant.Ghost,
                enabled = !busy,
            )
            Spacer(Modifier.size(8.dp))
            VerreButton(
                text = confirmLabel,
                onClick = {
                    when (val act = pending.action) {
                        is FfiMessageEditAction.Rollback -> {
                            val lastId = pending.lastUserMessageId ?: return@VerreButton
                            busy = true
                            error = null
                            scope.launch {
                                val res = sessionManager.rollbackThread(
                                    threadId = pending.threadId,
                                    beforeTurnId = act.turnId,
                                    lastSeenUserMessageId = lastId,
                                    allowBackgroundRelease = backgroundWork,
                                )
                                busy = false
                                res.onSuccess {
                                    onRolledBack(pending.text, pending.files, pending.imageCount)
                                    onDismiss()
                                }.onFailure { err ->
                                    if (err is FfiException.BackgroundWork) {
                                        backgroundWork = true
                                    } else {
                                        error = err.message ?: "Rollback failed"
                                    }
                                }
                            }
                        }
                        is FfiMessageEditAction.Fork -> {
                            busy = true
                            error = null
                            scope.launch {
                                val res = sessionManager.forkThread(pending.threadId, act.turnId)
                                busy = false
                                res.onSuccess { forked ->
                                    onForked(forked.id, pending.text, pending.files, pending.imageCount)
                                    onDismiss()
                                }.onFailure { err ->
                                    error = err.message ?: "Fork failed"
                                }
                            }
                        }
                        is FfiMessageEditAction.NewThread -> {
                            onNewChat(pending.text, pending.files, pending.imageCount)
                            onDismiss()
                        }
                    }
                },
                variant = if (isDestructive) VerreButtonVariant.Danger else VerreButtonVariant.Primary,
                enabled = !busy,
                loading = busy,
            )
        }
    }
}

/**
 * Exact 1:1 port of `app.rs::show_rewind_files_dialog`.
 */
@Composable
fun RewindFilesDialog(
    threadId: String,
    userMessageId: String,
    canPreview: Boolean,
    sessionManager: VerreSessionManager,
    onRewound: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(canPreview) }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<FfiRewindFilesResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var skippedLinks by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(threadId, userMessageId, canPreview) {
        if (canPreview) {
            loading = true
            val res = sessionManager.rewindFiles(threadId, userMessageId, dryRun = true)
            loading = false
            res.onSuccess { preview = it }.onFailure { error = it.message ?: "Preview failed" }
        }
    }

    val failure = error ?: preview?.takeIf { !it.canRewind }?.let { it.error ?: s.historyRewindUnavailable }
    val ready = !loading && skippedLinks == null && failure == null

    VerreDialog(
        title = if (skippedLinks != null) s.historyRewound else s.historyRewindTitle,
        onDismiss = { if (!busy) onDismiss() },
        maxWidth = 480.dp,
    ) {
        if (ready) {
            Text(s.historyRewindBody, style = VerreType.sm, color = c.mutedForeground)
        }
        when {
            loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerreSpinner(size = 14.dp)
                Text(s.historyChecking, style = VerreType.sm, color = c.mutedForeground)
            }
            skippedLinks != null -> VerreAlert(
                text = s.historyRewoundSkipped(skippedLinks!!.toInt()),
                tone = VerreAlertTone.Warning,
            )
            failure != null -> VerreAlert(text = failure, tone = VerreAlertTone.Danger)
            preview != null -> {
                val res = preview!!
                if (res.filesChanged.isEmpty()) {
                    Text(s.historyRewindNoFiles, style = VerreType.sm, color = c.mutedForeground)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(s.historyRewindFileList(res.filesChanged.size), style = VerreType.sm, color = c.mutedForeground, modifier = Modifier.weight(1f))
                        val ins = res.insertions ?: 0UL
                        val del = res.deletions ?: 0UL
                        if (ins > 0UL || del > 0UL) {
                            Text("+$ins", style = VerreType.monoSm, color = c.diffAddFg)
                            Text("-$del", style = VerreType.monoSm, color = c.diffDelFg)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .clip(RoundedCornerShape(VerreRadius.md))
                            .background(c.muted)
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        for (file in res.filesChanged) {
                            Text(file, style = VerreType.monoSm, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (ready) {
                VerreButton(
                    text = s.actionCancel,
                    onClick = onDismiss,
                    variant = VerreButtonVariant.Ghost,
                    enabled = !busy,
                )
                Spacer(Modifier.size(8.dp))
                VerreButton(
                    text = s.historyRewindConfirm,
                    onClick = {
                        busy = true
                        scope.launch {
                            val res = sessionManager.rewindFiles(threadId, userMessageId, dryRun = false)
                            busy = false
                            res.onSuccess { r ->
                                if (!r.canRewind) {
                                    preview = r
                                } else if (r.skippedLinks > 0UL) {
                                    skippedLinks = r.skippedLinks.toLong()
                                    onRewound()
                                } else {
                                    onRewound()
                                    onDismiss()
                                }
                            }.onFailure { err ->
                                error = err.message ?: "Rewind failed"
                            }
                        }
                    },
                    variant = VerreButtonVariant.Primary,
                    enabled = !busy,
                    loading = busy,
                )
            } else {
                VerreButton(text = s.actionClose, onClick = onDismiss, variant = VerreButtonVariant.Ghost)
            }
        }
    }
}

/**
 * Exact 1:1 port of `app.rs::show_delete_thread_dialog`.
 */
@Composable
fun DeleteThreadDialog(
    thread: FfiThreadSummary,
    agentName: String,
    sessionManager: VerreSessionManager,
    onDeleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()

    var children by remember { mutableStateOf<List<String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }

    fun loadPreview() {
        error = null
        children = null
        scope.launch {
            sessionManager.deleteThreadPreview(thread.id)
                .onSuccess { children = it }
                .onFailure { error = it.message ?: "Preview failed" }
        }
    }

    LaunchedEffect(thread.id) { loadPreview() }

    val displayTitle = thread.title.trim().ifEmpty { s.sidebarUntitled }

    VerreDialog(
        title = s.threadDeleteTitle,
        onDismiss = { if (!deleting) onDismiss() },
        maxWidth = 460.dp,
    ) {
        Text("“$displayTitle”", style = VerreType.bodyMedium, color = c.foreground)
        Text(s.threadDeleteBody(agentName), style = VerreType.sm, color = c.mutedForeground)
        val ch = children
        if (!ch.isNullOrEmpty()) {
            VerreAlert(text = s.threadDeleteChildren(ch.size), tone = VerreAlertTone.Warning)
        }
        error?.let { VerreAlert(text = it, tone = VerreAlertTone.Danger) }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            VerreButton(
                text = s.actionCancel,
                onClick = onDismiss,
                variant = VerreButtonVariant.Ghost,
                enabled = !deleting,
            )
            Spacer(Modifier.size(8.dp))
            if (error != null) {
                VerreButton(
                    text = s.actionRetry,
                    onClick = { loadPreview() },
                    variant = VerreButtonVariant.Primary,
                )
            } else {
                VerreButton(
                    text = if (ch != null) s.threadDeleteConfirm else s.actionLoading,
                    onClick = {
                        val kids = ch ?: return@VerreButton
                        deleting = true
                        scope.launch {
                            val res = sessionManager.deleteThread(thread.id, kids)
                            deleting = false
                            res.onSuccess {
                                onDeleted()
                                onDismiss()
                            }.onFailure { err ->
                                error = err.message ?: "Delete failed"
                            }
                        }
                    },
                    variant = VerreButtonVariant.Danger,
                    enabled = !deleting && ch != null,
                    loading = deleting,
                )
            }
        }
    }
}

@Composable
fun RemoveProjectDialog(
    project: FfiProject,
    sessionManager: VerreSessionManager,
    onRemoved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val canDirectRemove = project.added && project.rootThreadCount == 0u
    val body = if (canDirectRemove) s.sidebarRemoveProjectAddedBody else s.sidebarRemoveProjectHideBody

    VerreDialog(
        title = s.sidebarRemoveProjectTitle,
        onDismiss = { if (!busy) onDismiss() },
        maxWidth = 460.dp,
    ) {
        Text("“${project.name}”", style = VerreType.bodyMedium, color = c.foreground)
        Text(
            text = project.path,
            style = VerreType.monoSm,
            color = c.mutedForeground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(body, style = VerreType.sm, color = c.mutedForeground)
        error?.let { VerreAlert(text = it, tone = VerreAlertTone.Danger) }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            VerreButton(
                text = s.actionCancel,
                onClick = onDismiss,
                variant = VerreButtonVariant.Ghost,
                enabled = !busy,
            )
            Spacer(Modifier.size(8.dp))
            VerreButton(
                text = s.sidebarRemoveProjectConfirm,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        val res = sessionManager.removeOrHideProject(project)
                        busy = false
                        res.onSuccess {
                            onRemoved()
                            onDismiss()
                        }.onFailure { err ->
                            error = err.message ?: "Remove project failed"
                        }
                    }
                },
                variant = VerreButtonVariant.Danger,
                enabled = !busy,
                loading = busy,
            )
        }
    }
}
