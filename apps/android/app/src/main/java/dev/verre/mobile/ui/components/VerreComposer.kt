package dev.verre.mobile.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.PendingSend
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiImageAttachment
import dev.verre.mobile.ffi.FfiMentionTarget
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiQueuedMessage
import dev.verre.mobile.ffi.FfiRateLimit
import dev.verre.mobile.ffi.FfiSlashCommand
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadUsage
import dev.verre.mobile.ffi.FfiTimelineItem
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlin.math.roundToInt

data class NewThreadControls(
    val agents: List<FfiAgentInfo>,
    val selectedAgentId: String,
    val projects: List<FfiProject>,
    val selectedCwd: String?,
    val homeDir: String?,
    val canManageHost: Boolean,
    val onSelectAgent: (String) -> Unit,
    val onRefreshAgents: () -> Unit,
    val onSelectProject: (String?) -> Unit,
    val onAddFolder: () -> Unit,
)

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/composer.rs`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerreComposer(
    draft: String,
    fileMentions: List<String>,
    images: List<FfiImageAttachment>,
    activeAtQuery: String?,
    fileSuggestions: List<String>,
    agentMentions: List<FfiMentionTarget>,
    sending: Boolean,
    inFlightMessageId: String? = null,
    pendingRecovery: PendingSend?,
    agent: FfiAgentInfo?,
    status: FfiThreadStatus?,
    resumable: Boolean,
    connected: Boolean,
    options: List<FfiConfigOption>,
    selectedOverrides: Map<String, String>?,
    needsSessionForOptions: Boolean,
    commands: List<FfiSlashCommand>,
    queue: List<FfiQueuedMessage>,
    usage: FfiThreadUsage?,
    timelineItems: List<FfiTimelineItem> = emptyList(),
    threadModel: String? = null,
    rateLimits: List<FfiRateLimit>,
    hasCwd: Boolean,
    voiceReady: Boolean,
    voiceRecording: Boolean,
    voiceTranscribing: Boolean,
    horizontalPadding: Dp,
    newThread: NewThreadControls? = null,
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
    onInterrupt: () -> Unit,
    onCancelQueued: (String) -> Unit,
    onDismissRecovery: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val isRunning = status == FfiThreadStatus.RUNNING
    val canSteer = agent?.midTurnInput == true
    val canAttachImage = agent?.imageInput == true
    val agentName = agent?.name ?: "Agent"
    var queueExpanded by remember { mutableStateOf(false) }

    val canSend = draft.isNotBlank() || images.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.background)
            .imePadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = c.border.copy(alpha = 0.45f), thickness = 0.5.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 6.dp,
                    bottom = if (imeVisible) 6.dp else 10.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Queued messages strip (compact collapsible summary when multiple items are queued)
            if (queue.isNotEmpty()) {
                val showList = queue.size == 1 || queueExpanded
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.muted)
                        .border(1.dp, c.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (queue.size > 1) Modifier.clickable { queueExpanded = !queueExpanded }
                                else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isRunning) s.composerQueued(queue.size) else s.composerQueueHeld(queue.size),
                            style = VerreType.xs.copy(fontWeight = FontWeight.SemiBold),
                            color = c.mutedForeground,
                            modifier = Modifier.weight(1f),
                        )
                        if (queue.size > 1) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = c.mutedForeground,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    val shownQueue = if (showList) queue else queue.take(1)
                    for (q in shownQueue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = q.text.ifBlank { "(attachment)" },
                                style = VerreType.sm,
                                color = c.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            VerreIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = s.composerCancelQueuedTooltip,
                                onClick = { onCancelQueued(q.id) },
                                size = 28.dp,
                                iconSize = 15.dp,
                            )
                        }
                    }
                }
            }

            // Delivery unconfirmed recovery bar
            if (pendingRecovery != null && pendingRecovery.deliveryUnknown) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VerreRadius.md))
                        .background(c.muted)
                        .border(1.dp, c.border, RoundedCornerShape(VerreRadius.md))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = s.composerDeliveryUnconfirmed("timeout"),
                        style = VerreType.smMedium,
                        color = c.foreground,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VerreButton(
                            text = s.composerSendAnyway,
                            onClick = {
                                onDismissRecovery()
                                onSend()
                            },
                            variant = VerreButtonVariant.Outline,
                            small = true,
                        )
                        VerreButton(
                            text = s.composerDismiss,
                            onClick = onDismissRecovery,
                            variant = VerreButtonVariant.Ghost,
                            small = true,
                        )
                    }
                }
            }

            if (!resumable) {
                VerreAlert(text = s.composerReadonly, tone = VerreAlertTone.Info)
                return@Column
            }

            // Slash command picker
            val slashMatches = remember(draft, commands) {
                val q = slashCommandQuery(draft) ?: return@remember emptyList()
                val lower = q.lowercase()
                commands
                    .filter { !it.leavesThread }
                    .filter {
                        lower.isEmpty() ||
                            it.name.lowercase().contains(lower) ||
                            it.description?.lowercase()?.contains(lower) == true
                    }
                    .take(8)
            }
            val completingSlash = slashMatches.isNotEmpty()
            val leavingCmd = remember(draft, commands) { leavingSlashCommand(draft, commands) }
            val sendBlockedByCommand = leavingCmd != null
            if (leavingCmd != null) {
                VerreAlert(text = s.composerLeavesThread(leavingCmd), tone = VerreAlertTone.Warning)
            } else if (!completingSlash) {
                val unknownCmd = remember(draft, commands) { unrecognizedSlashCommand(draft, commands) }
                if (unknownCmd != null) {
                    VerreAlert(text = s.composerUnknownCommand(unknownCmd), tone = VerreAlertTone.Warning)
                }
            } else {
                val shape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(shape)
                        .background(c.surface)
                        .border(1.dp, c.border, shape)
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = s.composerCommandsHeader,
                        style = VerreType.xs,
                        color = c.mutedForeground,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    for (cmd in slashMatches) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(VerreRadius.sm))
                                .clickable { onDraftChange("/${cmd.name} ") }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("/${cmd.name}", style = VerreType.monoSm.copy(fontWeight = FontWeight.Medium), color = c.foreground)
                            cmd.inputHint?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = VerreType.monoSm, color = c.mutedForeground)
                            }
                            cmd.description?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    text = it,
                                    style = VerreType.sm,
                                    color = c.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // @ mention / file completion card
            if (activeAtQuery != null) {
                val lowerQ = activeAtQuery.lowercase()
                val matchedTargets = agentMentions.filter {
                    lowerQ.isEmpty() || it.name.lowercase().contains(lowerQ)
                }.take(6)
                if (matchedTargets.isNotEmpty() || fileSuggestions.isNotEmpty()) {
                    val shape = RoundedCornerShape(VerreRadius.md)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(shape)
                            .background(c.surface)
                            .border(1.dp, c.border, shape)
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = s.composerMentionsFor(activeAtQuery),
                                style = VerreType.xs,
                                color = c.mutedForeground,
                                modifier = Modifier.weight(1f),
                            )
                            VerreIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = s.composerCloseMentionsTooltip,
                                onClick = onDismissAtQuery,
                                size = 24.dp,
                                iconSize = 14.dp,
                            )
                        }
                        for (t in matchedTargets) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(VerreRadius.sm))
                                    .clickable { onPickAgentMention(t) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, null, tint = c.mutedForeground, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${t.name} — ${t.insert}",
                                    style = VerreType.sm,
                                    color = c.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        for (path in fileSuggestions.take(8)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(VerreRadius.sm))
                                    .clickable { onPickFileSuggestion(path) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Code, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
                                Text(
                                    text = path,
                                    style = VerreType.monoSm,
                                    color = c.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Native floating rounded composer card (rounded=22dp, 1dp hairline border, soft shadow)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = c.composerBg,
                border = BorderStroke(1.dp, c.composerBorder),
                shadowElevation = if (c.isDark) 0.dp else 2.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Attached files & images inside the top of the card
                    if (fileMentions.isNotEmpty() || images.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            fileMentions.forEachIndexed { idx, path ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VerreRadius.sm))
                                        .background(c.muted)
                                        .padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text("@${shortPath(path)}", style = VerreType.monoSm, color = c.foreground)
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = s.actionClose,
                                        tint = c.mutedForeground,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { onRemoveFileMention(idx) },
                                    )
                                }
                            }
                            images.forEachIndexed { idx, img ->
                                val bmp = remember(img.base64Data) {
                                    runCatching {
                                        val bytes = Base64.decode(img.base64Data, Base64.DEFAULT)
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                    }.getOrNull()
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VerreRadius.md))
                                        .background(c.muted)
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Image, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
                                    }
                                    Text("Image ${idx + 1}", style = VerreType.xs, color = c.foreground)
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = s.actionClose,
                                        tint = c.mutedForeground,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { onRemoveImage(idx) },
                                    )
                                }
                            }
                        }
                    }

                    // Borderless multiline input area (px=16, pt=14, pb=6)
                    val placeholder = when {
                        !connected -> s.composerPlaceholderDisconnected
                        voiceTranscribing -> s.composerVoiceTranscribing
                        isRunning && canSteer -> s.composerPlaceholderSteer
                        isRunning -> s.composerPlaceholderQueue
                        agent != null -> s.composerPlaceholderDefault(agentName)
                        else -> s.composerPlaceholderGeneric
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            .heightIn(min = 42.dp, max = 168.dp),
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = VerreType.prose,
                                color = c.mutedForeground,
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = onDraftChange,
                            textStyle = VerreType.prose.copy(color = c.foreground),
                            cursorBrush = SolidColor(c.accent),
                            minLines = 2,
                            maxLines = 7,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Bottom controls row: [+] [AgentPicker?] [Model v] [Brain High v] [Shield Mode v] [More] ... [Mic?] [Stop?] [Send]
                    val (primaryOpts, extraOpts) = remember(options, selectedOverrides) {
                        partitionOptions(options, selectedOverrides)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            VerreIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = s.composerAddTooltip,
                                onClick = onPickImages,
                                enabled = canAttachImage,
                                size = 36.dp,
                                iconSize = 20.dp,
                            )

                            if (newThread != null) {
                                AgentPickerTrigger(ctrl = newThread, current = agent)
                            }

                            for (opt in primaryOpts) {
                                OptionPickerTrigger(
                                    option = opt,
                                    selectedOverrides = selectedOverrides,
                                    onSelect = { v -> onSetOption(opt.id, v) },
                                )
                            }

                            if (extraOpts.isNotEmpty()) {
                                ExtraOptionsMenu(
                                    options = extraOpts,
                                    selectedOverrides = selectedOverrides,
                                    onSelect = onSetOption,
                                )
                            }

                            if (needsSessionForOptions) {
                                Row(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(VerreRadius.md))
                                        .clickable(onClick = onPrepareNewOptions)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Outlined.Settings, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
                                    Text(s.composerLoadOptions, style = VerreType.sm, color = c.mutedForeground)
                                }
                            }
                        }

                        // Voice input (compact icon when server voice is ready)
                        if (voiceReady) {
                            VerreIconButton(
                                icon = if (voiceRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                contentDescription = s.composerVoiceHold,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleVoice()
                                },
                                tint = if (voiceRecording) c.danger else c.mutedForeground,
                                active = voiceRecording,
                                size = 38.dp,
                                iconSize = 19.dp,
                            )
                        }

                        // Right-side circular stop / cancel-send & send buttons (38dp thumb-friendly touch target)
                        val canCancelSend = sending && inFlightMessageId != null
                        if (canCancelSend || isRunning) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(c.danger)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (canCancelSend) onCancelSend() else onInterrupt()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White),
                                )
                            }
                        }

                        if ((!isRunning && !canCancelSend) || canSend) {
                            val ready = connected && canSend && !sending && !sendBlockedByCommand
                            val bg = if (ready) c.accent else c.sendIdleBg
                            val fg = if (ready) Color.White else c.sendIdleFg
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .clickable(enabled = ready) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSend()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (sending) {
                                    VerreSpinner(size = 15.dp, color = fg)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = when {
                                            isRunning && canSteer -> s.composerSteer
                                            isRunning -> s.composerQueue
                                            else -> s.composerSend
                                        },
                                        tint = fg,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom footer strip: auto-folds smoothly while soft keyboard is open (Kettu ComposerTrayFoldPolicy)
            val ctxStats = remember(usage, timelineItems) { contextMeterStats(usage, timelineItems) }
            val activeModelText = remember(options, selectedOverrides, threadModel, timelineItems) {
                resolveActiveModelText(options, selectedOverrides, threadModel, timelineItems)
            }
            AnimatedVisibility(
                visible = !imeVisible && (newThread != null || ctxStats != null || rateLimits.isNotEmpty()),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (newThread != null) {
                        ProjectPickerTrigger(
                            ctrl = newThread,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    FlowRow(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (ctxStats != null) {
                            ContextMeterChip(stats = ctxStats, usage = usage)
                        }
                        if (rateLimits.isNotEmpty()) {
                            RateLimitsChip(
                                rateLimits = rateLimits,
                                activeModelText = activeModelText,
                                agent = agent,
                                usage = usage,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMeterChip(
    stats: ContextMeterStats,
    usage: FfiThreadUsage?,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var open by remember { mutableStateOf(false) }

    val percent = stats.percent
    val ratio = ((percent ?: 0) / 100f).coerceIn(0f, 1f)
    val trackRing = c.mutedForeground.copy(alpha = 0.28f)
    val (ringColor, valColor) = when {
        percent != null && percent >= 90 -> c.danger to c.danger
        percent != null && percent >= 80 -> c.warning to c.warningFg
        else -> c.mutedForeground to c.foreground.copy(alpha = 0.86f)
    }
    val inlineValue = remember(stats) {
        val usedFmt = stats.usedTokens?.let(::formatTokens)
        val winFmt = stats.windowTokens?.let(::formatTokens)
        when {
            percent != null && usedFmt != null && winFmt != null -> "$percent% · $usedFmt/$winFmt"
            percent != null -> "$percent%"
            usedFmt != null -> usedFmt
            else -> ""
        }
    }

    Row(
        modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(c.muted.copy(alpha = 0.55f))
            .clickable { open = true }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val sw = 2.1.dp.toPx()
            val inset = sw / 2f
            val arcSize = Size(size.width - sw, size.height - sw)
            drawArc(
                color = trackRing,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw),
            )
            if (ratio > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = ratio * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
            }
        }
        Text(s.composerContextShort, style = VerreType.xs, color = c.mutedForeground)
        if (inlineValue.isNotEmpty()) {
            Text(inlineValue, style = VerreType.xs.tabular, color = valColor)
        }
    }

    if (open) {
        val heading = when {
            percent != null -> s.composerContextUsed(percent)
            stats.usedTokens != null -> s.composerContextTokensOnly(formatTokens(stats.usedTokens))
            else -> s.composerContextShort
        }
        VerreBottomSheet(
            title = s.composerContextShort,
            subtitle = heading,
            onDismiss = { open = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (percent != null) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                        val barH = 6.dp.toPx()
                        val y = (size.height - barH) / 2f
                        drawRoundRect(
                            color = c.rateTrackBg,
                            topLeft = Offset(0f, y),
                            size = Size(size.width, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                        )
                        if (ratio > 0f) {
                            val fw = (size.width * ratio).coerceAtLeast(6.dp.toPx())
                            drawRoundRect(
                                color = ringColor,
                                topLeft = Offset(0f, y),
                                size = Size(fw, barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                            )
                        }
                    }
                }
                if (stats.usedTokens != null && stats.windowTokens != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.muted)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.composerContextShort, style = VerreType.sm, color = c.mutedForeground)
                        Text(
                            text = s.composerContextTokens(
                                formatTokens(stats.usedTokens),
                                formatTokens(stats.windowTokens),
                            ),
                            style = VerreType.monoSm.tabular.copy(fontWeight = FontWeight.Medium),
                            color = c.foreground,
                        )
                    }
                }
                val last = usage?.lastTurn
                if (last != null && (last.input != null || last.output != null)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.muted)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Turn", style = VerreType.sm, color = c.mutedForeground)
                        Text(
                            text = s.itemTurnTokens(
                                formatTokens(last.input ?: 0UL),
                                formatTokens(last.output ?: 0UL),
                            ),
                            style = VerreType.monoSm.tabular,
                            color = c.foreground,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RateLimitsChip(
    rateLimits: List<FfiRateLimit>,
    activeModelText: String?,
    agent: FfiAgentInfo?,
    usage: FfiThreadUsage?,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var open by remember { mutableStateOf(false) }

    val modelFiltered = remember(rateLimits, activeModelText) {
        filterLimitsForModel(rateLimits, activeModelText)
    }
    val modelFilteredLabels = remember(modelFiltered, rateLimits) {
        if (modelFiltered.size < rateLimits.size) modelFiltered.mapTo(HashSet()) { it.label } else emptySet()
    }
    val shownLimits = remember(modelFiltered) { headlineLimits(modelFiltered) }
    val allLabels = remember(rateLimits) { rateLimits.map { it.label } }
    val hiddenCount = (rateLimits.size - shownLimits.size).coerceAtLeast(0)

    val external = agent?.rateLimitsExternal == true
    val fromLiveThread = !external && !usage?.rateLimits.isNullOrEmpty()
    val updatedAt = if (fromLiveThread) null else agent?.rateLimitsUpdatedAt
    val sourceLabel = if (external) agent?.rateLimitsSource else null
    val providerLabel = if (!external) agent?.provider else null

    Row(
        modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(c.muted.copy(alpha = 0.55f))
            .clickable { open = true }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (rl in shownLimits) {
            val used = rl.usedPercent.coerceIn(0.0, 100.0)
            val remaining = (100.0 - used).coerceIn(0.0, 100.0).roundToInt()
            val shortLabel = shortLimitLabel(rl.label, allLabels)
            val (fill, valColor) = when {
                used >= 100.0 -> c.danger to c.danger
                used >= 80.0 -> c.warning to c.warningFg
                else -> c.rateFillFg to c.foreground.copy(alpha = 0.86f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(shortLabel, style = VerreType.xs, color = c.mutedForeground)
                Canvas(modifier = Modifier.width(22.dp).height(6.dp)) {
                    val barH = 3.5.dp.toPx()
                    val y = (size.height - barH) / 2f
                    drawRoundRect(
                        color = c.rateTrackBg,
                        topLeft = Offset(0f, y),
                        size = Size(size.width, barH),
                        cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                    )
                    if (remaining > 0) {
                        val fw = (size.width * (remaining / 100f)).coerceAtLeast(3.dp.toPx())
                        drawRoundRect(
                            color = fill,
                            topLeft = Offset(0f, y),
                            size = Size(fw, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                        )
                    }
                }
                Text("$remaining%", style = VerreType.xs.tabular, color = valColor)
            }
        }
        if (hiddenCount > 0) {
            Text(
                text = "+$hiddenCount",
                style = VerreType.xs.tabular,
                color = c.mutedForeground,
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = c.mutedForeground.copy(alpha = 0.7f),
            modifier = Modifier.size(13.dp),
        )
    }

    if (open) {
        val nowMs = remember(open, rateLimits) { System.currentTimeMillis() }
        val ageText = formatSnapshotAge(updatedAt, nowMs, s)
        val subtitle = listOfNotNull(
            sourceLabel?.takeIf { it.isNotBlank() },
            ageText,
            if (sourceLabel.isNullOrBlank() && !providerLabel.isNullOrBlank()) s.usageRoutedVia(providerLabel) else null,
        ).joinToString(" · ").takeIf { it.isNotBlank() }

        VerreBottomSheet(
            title = s.usageLimitsTitle,
            subtitle = subtitle,
            trailing = { VerreBadge(text = rateLimits.size.toString()) },
            onDismiss = { open = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (rl in rateLimits) {
                    val used = rl.usedPercent.coerceIn(0.0, 100.0)
                    val usedInt = used.roundToInt()
                    val remaining = (100.0 - used).coerceIn(0.0, 100.0).roundToInt()
                    val (fill, valColor) = when {
                        used >= 100.0 -> c.danger to c.danger
                        used >= 80.0 -> c.warning to c.warningFg
                        else -> c.rateFillFg to c.foreground.copy(alpha = 0.9f)
                    }
                    val resetText = formatRateLimitReset(rl.resetsAt, nowMs, s)
                    val isCurrentModel = rl.label in modelFilteredLabels

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrentModel) c.muted else c.muted.copy(alpha = 0.55f))
                            .then(
                                if (isCurrentModel) Modifier.border(1.dp, c.accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = rl.label,
                                style = VerreType.bodyMedium,
                                color = c.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isCurrentModel) {
                                VerreBadge(text = s.usageCurrentModelBadge, tone = VerreBadgeTone.Primary)
                            }
                            Text(
                                text = s.usageRemaining(remaining),
                                style = VerreType.smMedium.tabular,
                                color = valColor,
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                            val barH = 4.5.dp.toPx()
                            val y = (size.height - barH) / 2f
                            drawRoundRect(
                                color = c.rateTrackBg,
                                topLeft = Offset(0f, y),
                                size = Size(size.width, barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                            )
                            if (remaining > 0) {
                                val fw = (size.width * (remaining / 100f)).coerceAtLeast(4.dp.toPx())
                                drawRoundRect(
                                    color = fill,
                                    topLeft = Offset(0f, y),
                                    size = Size(fw, barH),
                                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = s.usageUsed(usedInt),
                                style = VerreType.xs.tabular,
                                color = c.mutedForeground,
                            )
                            if (resetText != null) {
                                Text(
                                    text = resetText,
                                    style = VerreType.xs.tabular,
                                    color = c.mutedForeground,
                                )
                            }
                        }
                        rl.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                            Text(
                                text = detail,
                                style = VerreType.xs,
                                color = c.mutedForeground.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionPickerTrigger(
    option: FfiConfigOption,
    selectedOverrides: Map<String, String>?,
    onSelect: (String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val choices = remember(option) { prepareChoices(option) }
    if (choices.isEmpty()) return

    var open by remember { mutableStateOf(false) }
    val currentVal = selectedOverrides?.get(option.id) ?: option.currentValue
    val current = choices.firstOrNull { it.choice.value == currentVal }
    val danger = current?.danger == true
    val label = current?.label ?: option.name
    val textColor = when {
        danger -> c.foreground
        current != null -> c.foreground.copy(alpha = 0.88f)
        else -> c.mutedForeground
    }
    val iconColor = if (danger) c.warningFg else c.mutedForeground
    val safeDefault = choices.firstOrNull { !it.danger }?.choice?.value

    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (danger) c.warningBg else c.muted.copy(alpha = 0.55f))
            .then(
                if (danger) Modifier.border(1.dp, c.warningBorder, RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable { open = true }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (danger) {
            VerreShieldOffIcon(size = 15.dp, tint = iconColor)
        } else {
            when (option.category) {
                FfiConfigCategory.MODEL -> Unit
                FfiConfigCategory.THOUGHT_LEVEL -> VerreBrainIcon(size = 15.dp, tint = iconColor)
                FfiConfigCategory.MODE -> Icon(Icons.Outlined.Shield, null, tint = iconColor, modifier = Modifier.size(14.dp))
                FfiConfigCategory.OTHER -> Icon(Icons.Outlined.Settings, null, tint = iconColor, modifier = Modifier.size(14.dp))
            }
        }
        Text(
            text = label,
            style = VerreType.smMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 148.dp),
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = if (danger) c.warningFg else c.mutedForeground.copy(alpha = 0.7f),
            modifier = Modifier.size(14.dp),
        )
    }

    if (open) {
        VerreBottomSheet(
            title = option.name,
            subtitle = option.description?.takeIf { it.isNotBlank() },
            onDismiss = { open = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                var lastSection: String? = null
                for (entry in choices) {
                    if (entry.section.isNotEmpty() && lastSection != entry.section) {
                        if (lastSection != null) HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                        VerreSheetSectionHeader(text = entry.section)
                        lastSection = entry.section
                    }
                    val selected = entry.choice.value == currentVal
                    VerreSheetActionRow(
                        title = entry.label,
                        subtitle = entry.choice.description?.takeIf { it.isNotBlank() },
                        icon = if (entry.danger) Icons.Outlined.WarningAmber else null,
                        selected = selected,
                        danger = entry.danger && !selected,
                        onClick = {
                            open = false
                            onSelect(entry.choice.value)
                        },
                    )
                }
                if (danger && safeDefault != null && safeDefault != currentVal) {
                    HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 6.dp))
                    VerreSheetActionRow(
                        title = s.composerResetDefault,
                        icon = Icons.Outlined.RestartAlt,
                        onClick = {
                            open = false
                            onSelect(safeDefault)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtraOptionsMenu(
    options: List<FfiConfigOption>,
    selectedOverrides: Map<String, String>?,
    onSelect: (String, String) -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var open by remember { mutableStateOf(false) }

    VerreIconButton(
        icon = Icons.Outlined.Settings,
        contentDescription = s.composerMoreOptions,
        onClick = { open = true },
        size = 34.dp,
        iconSize = 16.dp,
    )

    if (open) {
        VerreBottomSheet(
            title = s.composerMoreOptions,
            onDismiss = { open = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.forEachIndexed { idx, opt ->
                    if (idx > 0) HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                    VerreSheetSectionHeader(text = opt.name)
                    val currentVal = selectedOverrides?.get(opt.id) ?: opt.currentValue
                    for (entry in prepareChoices(opt)) {
                        val selected = entry.choice.value == currentVal
                        VerreSheetActionRow(
                            title = entry.label,
                            subtitle = entry.choice.description?.takeIf { it.isNotBlank() },
                            selected = selected,
                            onClick = {
                                open = false
                                onSelect(opt.id, entry.choice.value)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentPickerTrigger(
    ctrl: NewThreadControls,
    current: FfiAgentInfo?,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var open by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(c.muted.copy(alpha = 0.55f))
            .clickable { open = true }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (current != null) {
            VerreAgentBadge(agentId = current.id, size = 15.dp)
        }
        Text(
            text = current?.name ?: s.newThreadAgent,
            style = VerreType.smMedium,
            color = c.foreground.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
    }

    if (open) {
        VerreBottomSheet(
            title = s.newThreadAgent,
            onDismiss = { open = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (ctrl.agents.isEmpty()) {
                    Text(
                        text = s.composerNoAgents,
                        style = VerreType.sm,
                        color = c.mutedForeground,
                        modifier = Modifier.padding(12.dp),
                    )
                } else {
                    for (ag in ctrl.agents) {
                        val unavailable = !ag.installed || ag.error != null
                        val selected = ag.id == ctrl.selectedAgentId
                        val label = if (!ag.version.isNullOrBlank()) "${ag.name} (${ag.version})" else ag.name
                        val sub = when {
                            unavailable -> ag.error
                            ag.authState == "required" -> s.composerNeedsSignIn
                            else -> ag.account
                        }
                        VerreSheetActionRow(
                            title = label,
                            subtitle = sub,
                            leading = { VerreAgentBadge(agentId = ag.id, size = 22.dp) },
                            selected = selected,
                            enabled = !unavailable,
                            onClick = {
                                open = false
                                ctrl.onSelectAgent(ag.id)
                            },
                        )
                    }
                }
                HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 6.dp))
                VerreSheetActionRow(
                    title = s.composerRefreshAgents,
                    icon = Icons.Outlined.Refresh,
                    onClick = {
                        open = false
                        ctrl.onRefreshAgents()
                    },
                )
            }
        }
    }
}

@Composable
private fun ProjectPickerTrigger(
    ctrl: NewThreadControls,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var open by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val selectedNorm = ctrl.selectedCwd?.let(::normalizePath)
    val currentProj = selectedNorm?.let { norm -> ctrl.projects.firstOrNull { normalizePath(it.path) == norm } }
    val currentName = when {
        ctrl.selectedCwd != null && currentProj != null -> currentProj.name
        ctrl.selectedCwd != null -> shortPath(ctrl.selectedCwd).ifEmpty { tildePath(ctrl.selectedCwd, ctrl.homeDir) }
        else -> s.composerQuickChat
    }

    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(c.muted.copy(alpha = 0.55f))
            .clickable { open = true }
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (ctrl.selectedCwd != null) {
            if (currentProj != null && !currentProj.exists) {
                Icon(Icons.Outlined.Folder, null, tint = c.mutedForeground.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
            } else {
                VerreProjectMonogram(name = currentName, size = 16.dp)
            }
            Text(
                text = currentName,
                style = VerreType.smMedium,
                color = c.foreground.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Icon(Icons.Outlined.Forum, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
            Text(currentName, style = VerreType.sm, color = c.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = c.mutedForeground, modifier = Modifier.size(14.dp))
    }

    if (open) {
        VerreBottomSheet(
            title = s.sidebarProjects,
            onDismiss = {
                search = ""
                open = false
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerreTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = s.composerProjectSearch,
                    leadingIcon = Icons.Outlined.Search,
                    clearable = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                val terms = search.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
                val quickHay = "${s.composerQuickChat} quick scratch".lowercase()
                val showQuick = terms.isEmpty() || terms.all { quickHay.contains(it) }
                val matched = ctrl.projects
                    .filter { it.exists && !it.hidden }
                    .filter { p ->
                        if (terms.isEmpty()) true
                        else {
                            val hay = "${p.name} ${p.path} ${tildePath(p.path, ctrl.homeDir)}".lowercase()
                            terms.all { hay.contains(it) }
                        }
                    }
                    .sortedWith(
                        compareByDescending<FfiProject> { it.pinned }
                            .thenByDescending { it.lastActivityAt ?: 0L }
                            .thenBy { it.name.lowercase() },
                    )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (!showQuick && matched.isEmpty()) {
                        Text(
                            text = s.composerNoProjects,
                            style = VerreType.sm,
                            color = c.mutedForeground,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        if (showQuick) {
                            VerreSheetActionRow(
                                title = s.composerQuickChat,
                                icon = Icons.Outlined.Forum,
                                selected = ctrl.selectedCwd == null,
                                onClick = {
                                    search = ""
                                    open = false
                                    ctrl.onSelectProject(null)
                                },
                            )
                            if (matched.isNotEmpty()) {
                                HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }

                        for (p in matched) {
                            val isSel = selectedNorm == normalizePath(p.path)
                            VerreSheetActionRow(
                                title = p.name,
                                subtitle = tildePath(p.path, ctrl.homeDir),
                                leading = { VerreProjectMonogram(name = p.name, size = 24.dp) },
                                selected = isSel,
                                trailing = if (p.pinned && !isSel) {
                                    {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            null,
                                            tint = c.mutedForeground.copy(alpha = 0.65f),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                } else null,
                                onClick = {
                                    search = ""
                                    open = false
                                    ctrl.onSelectProject(p.path)
                                },
                            )
                        }
                    }
                }

                VerreDivider()
                if (ctrl.canManageHost) {
                    VerreSheetActionRow(
                        title = s.composerAddFolder,
                        icon = Icons.Outlined.CreateNewFolder,
                        onClick = {
                            search = ""
                            open = false
                            ctrl.onAddFolder()
                        },
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.CreateNewFolder, null, tint = c.mutedForeground.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                            Text(s.composerAddFolder, style = VerreType.sm, color = c.mutedForeground.copy(alpha = 0.7f))
                        }
                        Text(s.remoteAddFolderLocal, style = VerreType.xs, color = c.mutedForeground)
                    }
                }
            }
        }
    }
}
