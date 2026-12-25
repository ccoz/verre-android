package dev.verre.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.PendingSend
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiImageAttachment
import dev.verre.mobile.ffi.FfiMentionTarget
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiSlashCommand
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/app.rs::show_new_thread_body`:
 * Vertically centered `[ProjectMonogram + Project Name / "New thread"]` directly above the
 * floating `VerreComposer` with embedded `AgentPicker` & `ProjectPicker`.
 */
@Composable
fun NewThreadView(
    agents: List<FfiAgentInfo>,
    selectedAgentId: String,
    projects: List<FfiProject>,
    quickChatDirs: List<String>,
    selectedCwd: String,
    homeDir: String?,
    canManageHost: Boolean,
    connected: Boolean,
    options: List<FfiConfigOption>,
    selectedOverrides: Map<String, String>,
    needsSessionForOptions: Boolean,
    commands: List<FfiSlashCommand>,
    draft: String,
    fileMentions: List<String>,
    images: List<FfiImageAttachment>,
    activeAtQuery: String?,
    fileSuggestions: List<String>,
    agentMentions: List<FfiMentionTarget>,
    sending: Boolean,
    inFlightMessageId: String? = null,
    pendingRecovery: PendingSend?,
    voiceReady: Boolean,
    voiceRecording: Boolean,
    voiceTranscribing: Boolean,
    horizontalPadding: Dp,
    onSelectAgent: (String) -> Unit,
    onRefreshAgents: () -> Unit,
    onSelectProject: (String?) -> Unit,
    onAddFolder: () -> Unit,
    onDraftChange: (String) -> Unit,
    onRemoveFileMention: (Int) -> Unit,
    onRemoveImage: (Int) -> Unit,
    onPickImages: () -> Unit,
    onDismissAtQuery: () -> Unit,
    onPickAgentMention: (FfiMentionTarget) -> Unit,
    onPickFileSuggestion: (String) -> Unit,
    onSetOption: (String, String) -> Unit,
    onPrepareNewOptions: () -> Unit,
    onSend: () -> Unit,
    onCancelSend: () -> Unit = {},
    onDismissRecovery: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings

    val installedAgents = agents.filter { it.installed }
    val pickerAgents = installedAgents.ifEmpty { agents }
    val visibleProjects = projects.filter { !it.hidden && !isQuickChat(it.path, quickChatDirs) }
    val effectiveCwd = selectedCwd.trim().takeIf { it.isNotEmpty() }
    val selectedProject = effectiveCwd?.let { cwd ->
        val norm = normalizePath(cwd)
        projects.firstOrNull { normalizePath(it.path) == norm }
    }
    val selectedName = effectiveCwd?.let { cwd ->
        selectedProject?.name ?: shortPath(cwd).ifEmpty { tildePath(cwd, homeDir) }
    }
    val duplicateName = selectedName != null && visibleProjects.count {
        it.name.equals(selectedName, ignoreCase = true)
    } > 1
    val missingFolder = selectedProject?.exists == false
    val agentSnapshot = agents.firstOrNull { it.id == selectedAgentId }
    val canStart = connected && selectedAgentId.isNotBlank() && !missingFolder

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = horizontalPadding)
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (effectiveCwd != null && selectedName != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (missingFolder) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = c.mutedForeground.copy(alpha = 0.7f),
                            modifier = Modifier.size(26.dp),
                        )
                    } else {
                        VerreProjectMonogram(name = selectedName, size = 28.dp)
                    }
                    Text(
                        text = selectedName,
                        style = VerreType.heading,
                        color = c.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (duplicateName || missingFolder) {
                    Text(
                        text = tildePath(effectiveCwd, homeDir),
                        style = VerreType.monoSm,
                        color = c.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(
                    text = s.newThreadTitle,
                    style = VerreType.heading,
                    color = c.foreground,
                )
            }
        }

        VerreComposer(
            draft = draft,
            fileMentions = fileMentions,
            images = images,
            activeAtQuery = activeAtQuery,
            fileSuggestions = fileSuggestions,
            agentMentions = agentMentions,
            sending = sending,
            inFlightMessageId = inFlightMessageId,
            pendingRecovery = pendingRecovery,
            agent = agentSnapshot,
            status = null,
            resumable = true,
            connected = canStart,
            options = options,
            selectedOverrides = selectedOverrides,
            needsSessionForOptions = needsSessionForOptions,
            commands = commands,
            queue = emptyList(),
            usage = null,
            rateLimits = agentSnapshot?.rateLimits.orEmpty(),
            hasCwd = effectiveCwd != null,
            voiceReady = voiceReady,
            voiceRecording = voiceRecording,
            voiceTranscribing = voiceTranscribing,
            horizontalPadding = horizontalPadding,
            newThread = NewThreadControls(
                agents = pickerAgents,
                selectedAgentId = selectedAgentId,
                projects = visibleProjects,
                selectedCwd = effectiveCwd,
                homeDir = homeDir,
                canManageHost = canManageHost,
                onSelectAgent = onSelectAgent,
                onRefreshAgents = onRefreshAgents,
                onSelectProject = onSelectProject,
                onAddFolder = onAddFolder,
            ),
            onDraftChange = onDraftChange,
            onRemoveFileMention = onRemoveFileMention,
            onRemoveImage = onRemoveImage,
            onPickImages = onPickImages,
            onDismissAtQuery = onDismissAtQuery,
            onPickAgentMention = onPickAgentMention,
            onPickFileSuggestion = onPickFileSuggestion,
            onSetOption = onSetOption,
            onPrepareNewOptions = onPrepareNewOptions,
            onSend = onSend,
            onCancelSend = onCancelSend,
            onInterrupt = {},
            onCancelQueued = {},
            onDismissRecovery = onDismissRecovery,
            onToggleVoice = onToggleVoice,
        )
    }
}
