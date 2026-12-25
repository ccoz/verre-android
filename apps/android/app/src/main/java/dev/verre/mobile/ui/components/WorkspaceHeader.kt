package dev.verre.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ffi.formatResumeCommand
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType

enum class InspectorTab { Git, File, Raw, Side }

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/app.rs::show_header`.
 */
@Composable
fun WorkspaceHeader(
    sidebarOpen: Boolean,
    showBackToHome: Boolean = false,
    connected: Boolean,
    creatingNewThread: Boolean,
    activeThread: FfiThreadSummary?,
    threadAgent: FfiAgentInfo?,
    isUnread: Boolean,
    isAttaching: Boolean,
    hasTimelineItems: Boolean,
    quickChatDirs: List<String>,
    canManageHost: Boolean,
    drawerOpen: Boolean,
    activeDrawerTab: InspectorTab,
    renaming: Boolean,
    renameDraft: String,
    onExpandSidebar: () -> Unit,
    onNewChat: () -> Unit,
    onOpenHosts: () -> Unit,
    onRenameDraftChange: (String) -> Unit,
    onRenameSave: () -> Unit,
    onRenameCancel: () -> Unit,
    onStartRename: () -> Unit,
    onToggleUnread: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onOpenFind: () -> Unit,
    onCopyResume: (String) -> Unit,
    onForkWhole: () -> Unit,
    onToggleDrawerTab: (InspectorTab) -> Unit,
    onOpenParent: (String) -> Unit,
    onCopyMarkdown: () -> Unit,
    onExportMarkdown: () -> Unit,
    onCopySessionId: () -> Unit,
    onReleaseSession: () -> Unit,
    onAttachSession: () -> Unit,
    onClearError: (String) -> Unit,
    onDeleteThread: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    var moreOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.background)
            .statusBarsPadding()
            .heightIn(min = 52.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (!sidebarOpen) {
            if (showBackToHome) {
                VerreIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = s.sidebarExpandTooltip,
                    onClick = onExpandSidebar,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(VerreRadius.sm))
                        .clickable(onClick = onExpandSidebar),
                    contentAlignment = Alignment.Center,
                ) {
                    VerreDrawerIcon(size = 18.dp, tint = c.mutedForeground)
                }
                VerreIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = s.sidebarNewChat,
                    onClick = onNewChat,
                    enabled = connected,
                    size = 38.dp,
                    iconSize = 19.dp,
                )
            }
        }

        when {
            creatingNewThread -> {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = c.foreground,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = s.headerNewConversation,
                    style = VerreType.title,
                    color = c.foreground,
                )
                Spacer(Modifier.weight(1f))
            }

            activeThread != null -> {
                if (renaming) {
                    VerreTextField(
                        value = renameDraft,
                        onValueChange = onRenameDraftChange,
                        placeholder = s.headerRename,
                        imeAction = ImeAction.Done,
                        onSubmit = onRenameSave,
                        modifier = Modifier.weight(1f),
                    )
                    VerreButton(
                        text = s.actionSave,
                        onClick = onRenameSave,
                        variant = VerreButtonVariant.Primary,
                        small = true,
                    )
                    VerreButton(
                        text = s.actionCancel,
                        onClick = onRenameCancel,
                        variant = VerreButtonVariant.Ghost,
                        small = true,
                    )
                } else {
                    // Exact Verre breadcrumb: [AgentBadge 18dp] [Project / 快速对话] › [Thread title]
                    VerreAgentBadge(agentId = activeThread.agentId, size = 18.dp)

                    val contextLabel = if (isQuickChat(activeThread.cwd, quickChatDirs)) {
                        s.sidebarQuickChats
                    } else {
                        activeThread.cwd?.let { shortPath(it) } ?: s.sidebarQuickChats
                    }
                    Text(
                        text = contextLabel,
                        style = VerreType.body,
                        color = c.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (showBackToHome) Modifier.widthIn(max = 96.dp) else Modifier,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = c.mutedForeground,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = activeThread.title.trim().ifEmpty { s.sidebarUntitled },
                        style = VerreType.bodyMedium,
                        color = c.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (activeThread.status != FfiThreadStatus.IDLE || activeThread.openQuestion) {
                        val tone = when {
                            activeThread.status == FfiThreadStatus.AWAITING_INPUT || activeThread.openQuestion -> VerreBadgeTone.Warning
                            activeThread.status == FfiThreadStatus.ERROR -> VerreBadgeTone.Danger
                            else -> VerreBadgeTone.Primary
                        }
                        val label = if (activeThread.status == FfiThreadStatus.IDLE && activeThread.openQuestion) {
                            s.statusAwaitingInput
                        } else {
                            statusLabel(activeThread.status, s)
                        }
                        VerreBadge(text = label, tone = tone)
                    }

                    // Calm icon-only right actions: [Git] [Files] [Side?] [•••]
                    val canSide = activeThread.resumable && threadAgent?.sideQuestion == true
                    val canForkWhole = activeThread.resumable && threadAgent?.forkWhole == true
                    val threadIdle = activeThread.status != FfiThreadStatus.RUNNING &&
                        activeThread.status != FfiThreadStatus.AWAITING_INPUT

                    if (activeThread.cwd != null) {
                        VerreIconButton(
                            icon = Icons.Outlined.AccountTree,
                            contentDescription = s.drawerTabGit,
                            active = drawerOpen && activeDrawerTab == InspectorTab.Git,
                            onClick = { onToggleDrawerTab(InspectorTab.Git) },
                            size = 38.dp,
                            iconSize = 19.dp,
                        )
                        VerreIconButton(
                            icon = Icons.Outlined.Code,
                            contentDescription = s.drawerTabFile,
                            active = drawerOpen && activeDrawerTab == InspectorTab.File,
                            onClick = { onToggleDrawerTab(InspectorTab.File) },
                            size = 38.dp,
                            iconSize = 19.dp,
                        )
                    }

                    if (canSide) {
                        VerreIconButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = s.sideTitle,
                            active = drawerOpen && activeDrawerTab == InspectorTab.Side,
                            onClick = { onToggleDrawerTab(InspectorTab.Side) },
                            size = 38.dp,
                            iconSize = 19.dp,
                        )
                    }

                    VerreIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = s.headerMoreTooltip,
                        onClick = { moreOpen = true },
                        size = 38.dp,
                        iconSize = 20.dp,
                    )

                    if (moreOpen) {
                        val sheetTitle = activeThread.title.trim().ifEmpty { s.sidebarUntitled }
                        val sheetSub = listOfNotNull(
                            threadAgent?.name ?: activeThread.agentId,
                            activeThread.cwd?.let { shortPath(it) },
                        ).joinToString(" · ")

                        VerreBottomSheet(
                            title = sheetTitle,
                            subtitle = sheetSub,
                            onDismiss = { moreOpen = false },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 480.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                // Mobile quick-action pills (Rename / Pin / Unread / Archive)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SheetQuickPill(
                                        label = s.headerRename,
                                        icon = Icons.Outlined.Edit,
                                        onClick = {
                                            moreOpen = false
                                            onStartRename()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    SheetQuickPill(
                                        label = if (activeThread.pinned) s.headerUnpin else s.headerPin,
                                        icon = Icons.Outlined.PushPin,
                                        active = activeThread.pinned,
                                        onClick = {
                                            moreOpen = false
                                            onTogglePin()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!activeThread.archived) {
                                        SheetQuickPill(
                                            label = if (isUnread) s.threadMarkRead else s.threadMarkUnread,
                                            icon = if (isUnread) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                                            active = isUnread,
                                            onClick = {
                                                moreOpen = false
                                                onToggleUnread()
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    SheetQuickPill(
                                        label = if (activeThread.archived) s.headerRestore else s.headerArchive,
                                        icon = Icons.Outlined.Archive,
                                        active = activeThread.archived,
                                        onClick = {
                                            moreOpen = false
                                            onToggleArchive()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))

                                VerreSheetActionRow(
                                    title = s.findPlaceholder,
                                    icon = Icons.Outlined.Search,
                                    onClick = {
                                        moreOpen = false
                                        onOpenFind()
                                    },
                                )
                                if (activeThread.resumable) {
                                    val resumeTpl = threadAgent?.resumeCommand
                                    val resumeCmd = if (!resumeTpl.isNullOrEmpty()) {
                                        formatResumeCommand(resumeTpl, activeThread.nativeId)
                                    } else {
                                        null
                                    }
                                    if (resumeCmd != null) {
                                        VerreSheetActionRow(
                                            title = s.threadCopyResume,
                                            icon = Icons.Outlined.Terminal,
                                            onClick = {
                                                moreOpen = false
                                                onCopyResume(resumeCmd)
                                            },
                                        )
                                    }
                                }
                                if (canForkWhole) {
                                    VerreSheetActionRow(
                                        title = s.threadFork,
                                        icon = Icons.AutoMirrored.Rounded.CallSplit,
                                        enabled = threadIdle,
                                        onClick = {
                                            moreOpen = false
                                            onForkWhole()
                                        },
                                    )
                                }
                                if (canSide) {
                                    VerreSheetActionRow(
                                        title = s.sideTitle,
                                        icon = Icons.Outlined.ChatBubbleOutline,
                                        onClick = {
                                            moreOpen = false
                                            onToggleDrawerTab(InspectorTab.Side)
                                        },
                                    )
                                }
                                VerreSheetActionRow(
                                    title = s.drawerTabRaw,
                                    icon = Icons.Outlined.Terminal,
                                    onClick = {
                                        moreOpen = false
                                        onToggleDrawerTab(InspectorTab.Raw)
                                    },
                                )
                                val parentId = activeThread.parentThreadId
                                if (parentId != null) {
                                    VerreSheetActionRow(
                                        title = s.threadOpenParent,
                                        icon = Icons.Outlined.ArrowUpward,
                                        onClick = {
                                            moreOpen = false
                                            onOpenParent(parentId)
                                        },
                                    )
                                }
                                if (hasTimelineItems) {
                                    HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                                    VerreSheetActionRow(
                                        title = s.threadCopyMarkdown,
                                        icon = Icons.Outlined.ContentCopy,
                                        onClick = {
                                            moreOpen = false
                                            onCopyMarkdown()
                                        },
                                    )
                                    VerreSheetActionRow(
                                        title = s.threadExportMarkdown,
                                        icon = Icons.Outlined.Share,
                                        onClick = {
                                            moreOpen = false
                                            onExportMarkdown()
                                        },
                                    )
                                }
                                HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                                VerreSheetActionRow(
                                    title = s.threadCopyId,
                                    subtitle = activeThread.nativeId,
                                    icon = Icons.Outlined.ContentCopy,
                                    onClick = {
                                        moreOpen = false
                                        onCopySessionId()
                                    },
                                )
                                if (activeThread.live) {
                                    VerreSheetActionRow(
                                        title = s.headerRelease,
                                        icon = Icons.Outlined.PowerSettingsNew,
                                        onClick = {
                                            moreOpen = false
                                            onReleaseSession()
                                        },
                                    )
                                } else if (activeThread.resumable && !activeThread.archived) {
                                    VerreSheetActionRow(
                                        title = if (isAttaching) s.threadResumingSession else s.threadResumeSession,
                                        icon = Icons.Outlined.PlayArrow,
                                        enabled = !isAttaching,
                                        onClick = {
                                            moreOpen = false
                                            onAttachSession()
                                        },
                                    )
                                }
                                val failId = activeThread.unseenFailureId
                                if (failId != null) {
                                    VerreSheetActionRow(
                                        title = s.headerClearError,
                                        icon = Icons.Outlined.Check,
                                        onClick = {
                                            moreOpen = false
                                            onClearError(failId)
                                        },
                                    )
                                }
                                if (canManageHost) {
                                    val canDelete = threadAgent?.nativeDelete == true
                                    HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 4.dp))
                                    VerreSheetActionRow(
                                        title = s.threadDelete,
                                        icon = Icons.Outlined.Delete,
                                        danger = true,
                                        enabled = canDelete,
                                        onClick = {
                                            moreOpen = false
                                            onDeleteThread()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Spacer(Modifier.weight(1f))
                VerreButton(
                    text = s.headerManageHosts,
                    onClick = onOpenHosts,
                    icon = Icons.Outlined.Dns,
                    variant = VerreButtonVariant.Ghost,
                    small = true,
                )
            }
        }
    }
}

@Composable
private fun SheetQuickPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val c = VerrePalette.colors
    val bg = if (active) c.accent.copy(alpha = 0.14f) else c.muted
    val fg = if (active) c.accent else c.foreground
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = VerreType.xs,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
