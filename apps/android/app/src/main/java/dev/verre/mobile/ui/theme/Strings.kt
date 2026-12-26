package dev.verre.mobile.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.verre.mobile.data.AppLanguage
import java.util.Locale

/**
 * Exact 1:1 port of `verre-remote/apps/desktop/src/locales/{zh-CN,en-US}/app.ftl`.
 */
@Immutable
sealed class VerreStrings {
    abstract val isZh: Boolean
    abstract val appTitle: String
    // Common actions
    abstract val actionClose: String
    abstract val actionCancel: String
    abstract val actionSave: String
    abstract val actionDone: String
    abstract val actionCopy: String
    abstract val actionClear: String
    abstract val actionRefresh: String
    abstract val actionRemove: String
    abstract val actionAdd: String
    abstract val actionOpen: String
    abstract val actionBrowse: String
    abstract val actionUp: String
    abstract val actionConnect: String
    abstract val actionReconnect: String
    abstract val actionSettings: String
    abstract val actionRetry: String
    abstract val actionLoading: String
    // Status
    abstract val statusIdle: String
    abstract val statusRunning: String
    abstract val statusAwaitingInput: String
    abstract val statusError: String
    abstract val statusLive: String
    abstract val statusArchived: String
    abstract val statusStreaming: String
    // Sidebar
    abstract val sidebarNoHost: String
    abstract val sidebarNewChat: String
    abstract val sidebarSearch: String
    abstract val sidebarSearchPlaceholder: String
    abstract val sidebarProjects: String
    abstract val sidebarNoProjects: String
    abstract val sidebarQuickChats: String
    abstract val sidebarNoMatches: String
    abstract val sidebarEmptyNoHost: String
    abstract val sidebarEmptyThreads: String
    abstract val sidebarPinned: String
    abstract val sidebarUntitled: String
    abstract val sidebarCollapseTooltip: String
    abstract val sidebarExpandTooltip: String
    abstract val sidebarHostsTooltip: String
    abstract val sidebarUsageTooltip: String
    abstract val sidebarNoRateLimits: String
    abstract val sidebarTooltipReconnect: String
    abstract val sidebarTooltipRefresh: String
    abstract val sidebarTooltipSettings: String
    abstract val sidebarPinProject: String
    abstract val sidebarUnpinProject: String
    abstract val sidebarArchiveAllProject: String
    abstract val sidebarRemoveProject: String
    abstract val sidebarRemoveProjectTitle: String
    abstract val sidebarRemoveProjectAddedBody: String
    abstract val sidebarRemoveProjectHideBody: String
    abstract val sidebarRemoveProjectConfirm: String
    abstract val sidebarAddProject: String
    abstract val sidebarNeedsAttention: String
    abstract val sidebarShowLess: String
    abstract val usageCurrentModelBadge: String
    // Header
    abstract val headerNewConversation: String
    abstract val headerManageHosts: String
    abstract val headerWorkbench: String
    abstract val headerRename: String
    abstract val headerPin: String
    abstract val headerUnpin: String
    abstract val headerArchive: String
    abstract val headerRestore: String
    abstract val headerRelease: String
    abstract val headerClearError: String
    abstract val headerGit: String
    abstract val headerFiles: String
    abstract val headerRaw: String
    abstract val headerMoreTooltip: String
    // Welcome & empty states
    abstract val welcomeTitle: String
    abstract val welcomeDesc: String
    abstract val welcomeCta: String
    abstract val emptySelectTitle: String
    abstract val emptySelectDesc: String
    abstract val loadingConversation: String
    // Banners
    abstract val bannerRepair: String
    // New thread
    abstract val newThreadTitle: String
    abstract val newThreadAgent: String
    abstract val composerQuickChat: String
    abstract val composerProjectSearch: String
    abstract val composerNoProjects: String
    abstract val composerAddFolder: String
    abstract val composerNoAgents: String
    abstract val composerNeedsSignIn: String
    abstract val composerRefreshAgents: String
    abstract val remoteAddFolderLocal: String
    // Timeline
    abstract val timelineLoadEarlier: String
    abstract val timelineLoadingEarlier: String
    abstract val timelineRetryEarlier: String
    abstract val timelineJumpLatest: String
    abstract val timelineEmptyTitle: String
    abstract val timelineEmptyDesc: String
    abstract val timelineCopiedResponse: String
    abstract val timelineCopiedCode: String
    abstract val timelineCopiedLink: String
    abstract val timelineCopiedMessage: String
    abstract val timelineThinkingLabel: String
    abstract val timelineViewChild: String
    abstract val timelinePlan: String
    abstract val timelineActionNeeded: String
    abstract val timelineOpenQuestion: String
    abstract val timelineCancelled: String
    abstract val timelineTimedOut: String
    abstract val timelineLoadingToolOutput: String
    abstract val timelineSubmitAnswers: String
    abstract val timelineAnswerPlaceholder: String
    abstract val timelineWorking: String
    abstract val itemSubagent: String
    // Composer
    abstract val composerCancelQueuedTooltip: String
    abstract val composerCancelSend: String
    abstract val composerCheckStatus: String
    abstract val composerSendAnyway: String
    abstract val composerDismiss: String
    abstract val composerReadonly: String
    abstract val composerCloseMentionsTooltip: String
    abstract val composerPlaceholderDisconnected: String
    abstract val composerPlaceholderSteer: String
    abstract val composerPlaceholderQueue: String
    abstract val composerPlaceholderGeneric: String
    abstract val composerLoadOptions: String
    abstract val composerAddTooltip: String
    abstract val composerMoreOptions: String
    abstract val composerResetDefault: String
    abstract val composerStop: String
    abstract val composerSend: String
    abstract val composerSteer: String
    abstract val composerQueue: String
    abstract val composerContextShort: String
    abstract val usageLimitsTitle: String
    abstract val usageResetDone: String
    abstract val usageUpdatedNow: String
    abstract val composerCommandsHeader: String
    abstract val composerVoiceHold: String
    abstract val composerVoiceTranscribing: String
    // Hosts dialog
    abstract val hostsDialogTitle: String
    abstract val hostsPaired: String
    abstract val hostsActive: String
    abstract val hostsAdmin: String
    abstract val hostsRemoveTooltip: String
    abstract val hostsPairNew: String
    abstract val hostsPairHint: String
    abstract val hostsAddressLabel: String
    abstract val hostsAddressPlaceholder: String
    abstract val hostsCodeLabel: String
    abstract val hostsCodePlaceholder: String
    abstract val hostsDeviceLabel: String
    abstract val hostsDevicePlaceholder: String
    abstract val hostsRetryTip: String
    abstract val hostsPairing: String
    abstract val hostsPairConnect: String
    abstract val hostsPairedToast: String
    abstract val hostsScanQr: String
    // Drawer
    abstract val drawerTabGit: String
    abstract val drawerTabFile: String
    abstract val drawerTabRaw: String
    abstract val drawerTabSide: String
    abstract val drawerCloseTooltip: String
    abstract val drawerNoWorkspace: String
    abstract val drawerNoWorkspaceGit: String
    abstract val drawerNoWorkspaceFile: String
    abstract val drawerNotGit: String
    abstract val drawerGitClean: String
    abstract val drawerBinaryDiff: String
    abstract val drawerNoDiff: String
    abstract val drawerDiffTruncated: String
    abstract val drawerFilePlaceholder: String
    abstract val drawerFileEmpty: String
    abstract val drawerTruncated: String
    abstract val drawerCopiedFile: String
    abstract val drawerPdfHint: String
    abstract val drawerDownloadPdf: String
    abstract val drawerIsDir: String
    abstract val drawerNoThread: String
    abstract val drawerNoThreadRaw: String
    abstract val drawerRawFilter: String
    abstract val drawerRawAll: String
    abstract val drawerRawCopyAll: String
    abstract val drawerRawCopiedAll: String
    abstract val drawerRawCopiedEntry: String
    abstract val drawerCopyPathTooltip: String
    abstract val drawerMentionFileTooltip: String
    abstract val drawerPreviewFileTooltip: String
    abstract val drawerCopiedPath: String
    abstract val drawerLoadingRaw: String
    abstract val drawerRawEmpty: String
    // Side question
    abstract val sideTitle: String
    abstract val sidePlaceholder: String
    abstract val sideAsk: String
    abstract val sideClear: String
    abstract val sideEmpty: String
    abstract val sideSeparate: String
    abstract val sideCommand: String
    abstract val sideTextOnly: String
    abstract val sideUnsupported: String
    // Settings
    abstract val settingsTitle: String
    abstract val settingsAppearance: String
    abstract val settingsThemeSystem: String
    abstract val settingsThemeLight: String
    abstract val settingsThemeDark: String
    abstract val settingsLanguage: String
    abstract val settingsLangSystem: String
    abstract val settingsNotificationsSection: String
    abstract val settingsBgMonitorToggle: String
    abstract val settingsConnectedHost: String
    abstract val settingsRevokeSelf: String
    abstract val settingsHostProjects: String
    abstract val settingsProjectPathPlaceholder: String
    abstract val settingsManageHostHint: String
    // History edit / Fork / Rewind
    abstract val itemForkFromHere: String
    abstract val threadFork: String
    abstract val threadForked: String
    abstract val threadDetachBackgroundTitle: String
    abstract val threadDetachBackgroundBody: String
    abstract val historyRollback: String
    abstract val historyRewindFiles: String
    abstract val historyRollbackTitle: String
    abstract val historyRollbackBody: String
    abstract val historyRollbackConfirm: String
    abstract val historyReleaseAndEdit: String
    abstract val historyEditInBranch: String
    abstract val historyEditInBranchTitle: String
    abstract val historyEditInBranchBody: String
    abstract val historyEditInBranchConfirm: String
    abstract val historyEditInNewChat: String
    abstract val historyEditInNewChatTitle: String
    abstract val historyEditInNewChatBody: String
    abstract val historyEditInNewChatConfirm: String
    abstract val historyImagesNotRestored: String
    abstract val historyRewindTitle: String
    abstract val historyRewindBody: String
    abstract val historyChecking: String
    abstract val historyRewindUnavailable: String
    abstract val historyRewindNoFiles: String
    abstract val historyRewindConfirm: String
    abstract val historyRewound: String
    // Find
    abstract val findPlaceholder: String
    abstract val findPrevious: String
    abstract val findNext: String
    abstract val findClose: String
    abstract val findNoResults: String
    // Thread menu & delete
    abstract val threadOpenParent: String
    abstract val threadCopyResume: String
    abstract val threadCopiedResume: String
    abstract val threadCopyMarkdown: String
    abstract val threadCopiedMarkdown: String
    abstract val threadExportMarkdown: String
    abstract val threadCopyId: String
    abstract val threadCopiedId: String
    abstract val threadMarkUnread: String
    abstract val threadMarkRead: String
    abstract val threadResumeSession: String
    abstract val threadResumingSession: String
    abstract val threadSessionResumed: String
    abstract val threadDelete: String
    abstract val threadDeleteTitle: String
    abstract val threadDeleteConfirm: String
    abstract val threadDeleted: String
    // Folder browser
    abstract val folderTitle: String
    abstract val folderChoose: String
    abstract val folderUp: String
    abstract val folderDrives: String
    abstract val folderEmpty: String

    fun sidebarSearchResults(count: Int) = if (isZh) "搜索结果（$count）" else "Search results ($count)"
    fun sidebarHideArchived(count: Int) = if (isZh) "隐藏归档（$count）" else "Hide archived ($count)"
    fun sidebarShowArchived(count: Int) = if (isZh) "显示归档（$count）" else "Show archived ($count)"
    fun bannerReconnecting(attempt: Long, reason: String) =
        if (isZh) "正在重连（第 $attempt 次）：$reason" else "Reconnecting (attempt $attempt): $reason"
    fun bannerAuthRequired(message: String) =
        if (isZh) "需要重新认证：$message" else "Authentication required: $message"
    fun bannerIndexMemory(error: String) =
        if (isZh) "远程主机历史索引当前运行在内存中：$error" else "Host history index running in memory: $error"
    fun timelineLoadEarlierFailed(error: String) =
        if (isZh) "加载更早消息失败：$error" else "Could not load earlier messages: $error"
    fun timelineStepsSummary(steps: Int) = if (isZh) "已执行 $steps 步" else "Executed $steps step(s)"
    fun timelineStepsRunning(steps: Int) = if (isZh) "正在执行（$steps 步）…" else "Working ($steps step(s))…"
    fun timelineStepsFailed(count: Int) = if (isZh) "失败 $count 次" else "$count failed"
    fun timelineStepsReads(count: Int) = if (isZh) "读取 $count 个文件" else "Read $count file(s)"
    fun timelineStepsEdits(count: Int) = if (isZh) "修改 $count 个文件" else "Edited $count file(s)"
    fun timelineStepsCmds(count: Int) = if (isZh) "运行 $count 条命令" else "Ran $count command(s)"
    fun timelineDelegatedTo(agent: String) = if (isZh) "委派给 $agent" else "Delegated to $agent"
    fun timelineApproved(id: String) = if (isZh) "已批准（$id）" else "Approved ($id)"
    fun timelineAnswered(count: Int) = if (isZh) "已回答（$count 项）" else "Answered ($count item(s))"
    fun timelineAutoDenyIn(time: String) = if (isZh) "$time 后自动拒绝" else "Auto-deny in $time"
    fun itemRawTool(name: String) = if (isZh) "原始数据（$name）" else "Raw ($name)"
    fun itemTurnStarted(time: String) = if (isZh) "开始于 $time" else "Started $time"
    fun itemTurnThinking(duration: String) = if (isZh) "思考耗时 $duration" else "Thought for $duration"
    fun itemTurnTokens(input: String, output: String) =
        if (isZh) "$input 输入 · $output 输出" else "$input in · $output out"
    fun composerQueued(count: Int) = if (isZh) "排队中（$count）" else "Queued ($count)"
    fun composerQueueHeld(count: Int) = if (isZh) "将在下次发送时发出（$count）" else "Will send next ($count)"
    fun composerLeavesThread(name: String) =
        if (isZh) "/$name 会切换至其他会话，当前会话不支持执行此命令。"
        else "/$name switches sessions and is not supported inside this thread."
    fun composerContextUsed(percent: Int) = if (isZh) "上下文：已用 $percent%" else "Context: $percent% used"
    fun composerContextTokens(used: String, window: String) = "$used / $window tokens"
    fun composerContextTokensOnly(used: String) = if (isZh) "上下文已用 $used tokens" else "Context: $used tokens"
    fun usageRemaining(percent: Int) = if (isZh) "剩余 $percent%" else "$percent% left"
    fun usageUsed(percent: Int) = if (isZh) "已用 $percent%" else "$percent% used"
    fun usageResetsIn(span: String) = if (isZh) "$span 后重置" else "Resets in $span"
    fun usageUpdatedAgo(span: String) = if (isZh) "$span 前更新" else "Updated $span ago"
    fun usageRoutedVia(provider: String) = if (isZh) "通过 $provider" else "via $provider"
    fun composerDeliveryUnconfirmed(reason: String) =
        if (isZh) "发送状态未确认：$reason" else "Delivery unconfirmed: $reason"
    fun composerUnknownCommand(name: String) =
        if (isZh) "/$name 不在该 Agent 声明的命令列表中，将作为普通文本原样发送。"
        else "/$name is not advertised by this agent and will be sent verbatim as plain text."
    fun composerMentionsFor(query: String) = if (isZh) "匹配 @$query" else "Mentions for @$query"
    fun composerPlaceholderDefault(agent: String) = if (isZh) "给 $agent 发消息…" else "Message $agent…"
    fun composerNoImages(agent: String) = if (isZh) "$agent 不支持图片输入" else "$agent does not accept image input"
    fun drawerLoadingGit(cwd: String) = if (isZh) "正在加载 $cwd 的 Git 状态…" else "Loading Git status for $cwd…"
    fun drawerGitFilesCount(count: Int) = if (isZh) "$count 个变更" else "$count changed"
    fun drawerRawEntries(count: Int) = if (isZh) "$count 条" else "$count entries"
    fun drawerImageDecodeFailed(mime: String) = if (isZh) "无法解码图片（$mime）。" else "Image ($mime) could not be decoded."
    fun settingsHostMeta(version: String, hostname: String, platform: String, admin: Boolean) =
        if (isZh) {
            val role = if (admin) "已授权主机管理" else "标准配对设备"
            "Verre $version · $hostname（$platform）· $role"
        } else {
            val role = if (admin) "Host management enabled" else "Standard paired device"
            "Verre $version · $hostname ($platform) · $role"
        }
    fun historyRewindFileList(count: Int) = if (isZh) "将恢复的文件（$count）" else "Files to restore ($count)"
    fun historyRewoundSkipped(count: Int) =
        if (isZh) "有些文件的路径上有链接，恢复不安全，已保持原样（$count 个）。"
        else "Some files were left as they are because a link in their path made restoring them unsafe ($count)."
    fun threadDeleteUnsupported(agent: String) =
        if (isZh) "$agent 没有删除单个对话的功能" else "$agent can't delete a single conversation"
    fun threadDeleteBody(agent: String) =
        if (isZh) "$agent 会从它自己的记录里删除这个对话，$agent 里也看不到了。Verre 同时清掉它的搜索记录、草稿、名字和诊断记录。项目里的文件不受影响。"
        else "$agent deletes it from its own records, so it is gone from $agent too. Verre also clears its search entry, draft, name and diagnostics. Files in the project stay as they are."
    fun threadDeleteChildren(count: Int) =
        if (isZh) "还会永久删除 $count 个关联的后台子会话，并清除它们的草稿。"
        else "This also permanently deletes linked background sub-sessions ($count) and clears their drafts."
    fun projectAddedToast(name: String) = if (isZh) "已添加项目 $name" else "Added project $name"
    fun projectRemovedToast(name: String) = if (isZh) "已移除项目 $name" else "Removed project $name"
    fun sidebarRunningCount(count: Int) = if (isZh) "$count 运行中" else "$count running"
    fun sidebarWaitingCount(count: Int) = if (isZh) "$count 待处理" else "$count waiting"
    fun sidebarShowMoreThreads(count: Int) = if (isZh) "展开其余 $count 条对话" else "Show $count more"
}

@Immutable
object ZhVerreStrings : VerreStrings() {
    override val isZh = true
    override val appTitle = "Verre Remote"
    override val actionClose = "关闭"
    override val actionCancel = "取消"
    override val actionSave = "保存"
    override val actionDone = "完成"
    override val actionCopy = "复制"
    override val actionClear = "清除"
    override val actionRefresh = "刷新"
    override val actionRemove = "移除"
    override val actionAdd = "添加"
    override val actionOpen = "打开"
    override val actionBrowse = "浏览"
    override val actionUp = "上一级"
    override val actionConnect = "连接"
    override val actionReconnect = "重连"
    override val actionSettings = "设置"
    override val actionRetry = "重试"
    override val actionLoading = "加载中…"
    override val statusIdle = "空闲"
    override val statusRunning = "运行中"
    override val statusAwaitingInput = "等待处理"
    override val statusError = "出错"
    override val statusLive = "在线"
    override val statusArchived = "已归档"
    override val statusStreaming = "输出中…"
    override val sidebarNoHost = "未连接主机"
    override val sidebarNewChat = "新建对话"
    override val sidebarSearch = "搜索"
    override val sidebarSearchPlaceholder = "搜索会话…"
    override val sidebarProjects = "项目"
    override val sidebarNoProjects = "还没有项目。新建一个会话即可添加。"
    override val sidebarQuickChats = "快速对话"
    override val sidebarNoMatches = "没有匹配的会话"
    override val sidebarEmptyNoHost = "配对一台远程 Verre 主机以查看会话。"
    override val sidebarEmptyThreads = "当前暂无会话。"
    override val sidebarPinned = "已置顶"
    override val sidebarUntitled = "未命名对话"
    override val sidebarCollapseTooltip = "收起侧边栏"
    override val sidebarExpandTooltip = "展开侧边栏"
    override val sidebarHostsTooltip = "切换或配对远程主机"
    override val sidebarUsageTooltip = "Agent 额度与用量"
    override val sidebarNoRateLimits = "当前连接的 Agent 暂无额度数据。"
    override val sidebarTooltipReconnect = "重新连接远程主机"
    override val sidebarTooltipRefresh = "刷新会话与项目列表"
    override val sidebarTooltipSettings = "设置"
    override val sidebarPinProject = "置顶项目"
    override val sidebarUnpinProject = "取消置顶项目"
    override val sidebarArchiveAllProject = "归档此项目全部会话"
    override val sidebarRemoveProject = "删除项目"
    override val sidebarRemoveProjectTitle = "从首页移除此项目？"
    override val sidebarRemoveProjectAddedBody = "将从 Verre 项目列表移除该文件夹，不会删除远程主机磁盘上的任何文件。"
    override val sidebarRemoveProjectHideBody = "将从首页项目列表中移除（隐藏）此项目及其会话入口，本地磁盘文件不受影响。"
    override val sidebarRemoveProjectConfirm = "移除项目"
    override val sidebarAddProject = "添加项目"
    override val sidebarNeedsAttention = "需要处理"
    override val sidebarShowLess = "收起"
    override val usageCurrentModelBadge = "当前模型"
    override val headerNewConversation = "新建对话"
    override val headerManageHosts = "管理主机"
    override val headerWorkbench = "工作台"
    override val headerRename = "重命名"
    override val headerPin = "置顶"
    override val headerUnpin = "取消置顶"
    override val headerArchive = "归档"
    override val headerRestore = "恢复"
    override val headerRelease = "释放进程"
    override val headerClearError = "清除错误提示"
    override val headerGit = "Git"
    override val headerFiles = "文件"
    override val headerRaw = "原始日志"
    override val headerMoreTooltip = "会话操作"
    override val welcomeTitle = "连接到远程 Verre 主机"
    override val welcomeDesc = "通过 Tailscale Serve、自建 HTTPS 反向代理或私网局域网直接控制远程 Verre 编程 Agent —— 无需浏览器，也无需本地 Agent 运行时。"
    override val welcomeCta = "配对远程主机"
    override val emptySelectTitle = "选择一个会话"
    override val emptySelectDesc = "从左侧选择一个历史会话，或在远程 Verre 主机上发起新的对话。"
    override val loadingConversation = "正在加载会话…"
    override val bannerRepair = "重新配对"
    override val newThreadTitle = "新建会话"
    override val newThreadAgent = "Agent"
    override val composerQuickChat = "快速对话"
    override val composerProjectSearch = "项目…"
    override val composerNoProjects = "未找到匹配的项目"
    override val composerAddFolder = "添加文件夹…"
    override val composerNoAgents = "未检测到可用 Agent"
    override val composerNeedsSignIn = "需要登录"
    override val composerRefreshAgents = "刷新 Agent"
    override val remoteAddFolderLocal = "需要主机管理权限配对码才能添加远程主机目录"
    override val timelineLoadEarlier = "加载更早消息"
    override val timelineLoadingEarlier = "正在加载更早消息…"
    override val timelineRetryEarlier = "重试"
    override val timelineJumpLatest = "回到最新"
    override val timelineEmptyTitle = "暂无消息"
    override val timelineEmptyDesc = "在下方输入内容以继续远程主机上的该会话。"
    override val timelineCopiedResponse = "已复制回复内容"
    override val timelineCopiedCode = "已复制代码块"
    override val timelineCopiedLink = "已复制链接到剪贴板"
    override val timelineCopiedMessage = "已复制消息"
    override val timelineThinkingLabel = "思考"
    override val timelineViewChild = "查看 →"
    override val timelinePlan = "执行计划"
    override val timelineActionNeeded = "需要确认"
    override val timelineOpenQuestion = "待回答问题"
    override val timelineCancelled = "已取消"
    override val timelineTimedOut = "已超时"
    override val timelineLoadingToolOutput = "正在加载输出…"
    override val timelineSubmitAnswers = "提交回答"
    override val timelineAnswerPlaceholder = "输入你的回答…"
    override val timelineWorking = "正在处理…"
    override val itemSubagent = "子代理"
    override val composerCancelQueuedTooltip = "取消排队消息"
    override val composerCancelSend = "取消发送"
    override val composerCheckStatus = "检查状态"
    override val composerSendAnyway = "仍然发送"
    override val composerDismiss = "忽略"
    override val composerReadonly = "该会话为只读历史记录，当前 Agent 无法继续对话。"
    override val composerCloseMentionsTooltip = "关闭补全"
    override val composerPlaceholderDisconnected = "连接已断开，正在重连远程主机…"
    override val composerPlaceholderSteer = "发送中途引导消息…"
    override val composerPlaceholderQueue = "加入下一轮排队消息…"
    override val composerPlaceholderGeneric = "给远程 Agent 发消息…"
    override val composerLoadOptions = "加载选项"
    override val composerAddTooltip = "选择要上传的图片"
    override val composerMoreOptions = "更多选项"
    override val composerResetDefault = "恢复默认"
    override val composerStop = "停止"
    override val composerSend = "发送"
    override val composerSteer = "引导"
    override val composerQueue = "排队"
    override val composerContextShort = "上下文"
    override val usageLimitsTitle = "用量额度"
    override val usageResetDone = "已重置"
    override val usageUpdatedNow = "刚刚更新"
    override val composerCommandsHeader = "斜杠指令"
    override val composerVoiceHold = "语音输入"
    override val composerVoiceTranscribing = "正在转写语音…"
    override val hostsDialogTitle = "远程 Verre 主机"
    override val hostsPaired = "已配对主机"
    override val hostsActive = "当前连接"
    override val hostsAdmin = "主机管理权限"
    override val hostsRemoveTooltip = "移除已保存主机"
    override val hostsPairNew = "配对新主机"
    override val hostsPairHint = "粘贴远程 Verre「设置 → 远程访问」生成的 #pair= 配对链接，扫描二维码，或手动输入主机地址与一次性配对码。"
    override val hostsAddressLabel = "主机地址或配对链接"
    override val hostsAddressPlaceholder = "https://machine.tailnet.ts.net:8443 或 http://192.168.1.10:47600/#pair=..."
    override val hostsCodeLabel = "配对码"
    override val hostsCodePlaceholder = "一次性配对码"
    override val hostsDeviceLabel = "设备名称"
    override val hostsDevicePlaceholder = "我的设备"
    override val hostsRetryTip = "提示：若超时但主机已消耗配对码，直接再次点击配对会自动复用同一会话提案以安全恢复。"
    override val hostsPairing = "配对中…"
    override val hostsPairConnect = "配对并连接"
    override val hostsPairedToast = "已成功配对远程 Verre 主机"
    override val hostsScanQr = "扫二维码"
    override val drawerTabGit = "Git 变更"
    override val drawerTabFile = "文件预览"
    override val drawerTabRaw = "原始日志"
    override val drawerTabSide = "旁问"
    override val drawerCloseTooltip = "关闭侧栏"
    override val drawerNoWorkspace = "无工作区"
    override val drawerNoWorkspaceGit = "打开关联项目目录的会话即可查看 Git 状态与 Diff。"
    override val drawerNoWorkspaceFile = "打开关联工作区的会话即可预览项目文件。"
    override val drawerNotGit = "当前目录不是 Git 仓库。"
    override val drawerGitClean = "工作区很干净，暂无未提交改动。"
    override val drawerBinaryDiff = "二进制文件，无法预览文本差异。"
    override val drawerNoDiff = "未返回差异内容。"
    override val drawerDiffTruncated = "差异内容超出主机大小限制，已截断。"
    override val drawerFilePlaceholder = "相对文件路径（例如 Cargo.toml）"
    override val drawerFileEmpty = "在上方输入相对路径，或在对话时间线中点击文件引用。"
    override val drawerTruncated = "已截断"
    override val drawerCopiedFile = "已复制文件内容"
    override val drawerPdfHint = "PDF 文件由远程主机直接流式传输下载。"
    override val drawerDownloadPdf = "下载 PDF"
    override val drawerIsDir = "该路径是远程主机上的目录。"
    override val drawerNoThread = "未打开会话"
    override val drawerNoThreadRaw = "打开任意会话即可审查与原生 Agent 的原始通信日志。"
    override val drawerRawFilter = "过滤原始日志…"
    override val drawerRawAll = "全部"
    override val drawerRawCopyAll = "全部复制"
    override val drawerRawCopiedAll = "已复制原始日志"
    override val drawerRawCopiedEntry = "已复制该条日志"
    override val drawerCopyPathTooltip = "复制路径"
    override val drawerMentionFileTooltip = "在输入框中引用"
    override val drawerPreviewFileTooltip = "预览文件"
    override val drawerCopiedPath = "已复制路径"
    override val drawerLoadingRaw = "正在加载原始通信日志…"
    override val drawerRawEmpty = "该会话暂无原始日志（尚未在 Verre 中附加运行过）。"
    override val sideTitle = "旁问"
    override val sidePlaceholder = "提问，不加入对话…"
    override val sideAsk = "提问"
    override val sideClear = "清空"
    override val sideEmpty = "回答会用到这个对话的上下文，但不会写进对话。"
    override val sideSeparate = "每次旁问都会独立执行，不会保留此前旁问的上下文。"
    override val sideCommand = "旁问一句，不打断当前任务"
    override val sideTextOnly = "旁问只支持文字。"
    override val sideUnsupported = "当前会话或 Agent 不支持旁问。"
    override val settingsTitle = "设置"
    override val settingsAppearance = "外观主题"
    override val settingsThemeSystem = "跟随系统"
    override val settingsThemeLight = "浅色"
    override val settingsThemeDark = "深色"
    override val settingsLanguage = "界面语言"
    override val settingsLangSystem = "跟随系统"
    override val settingsNotificationsSection = "通知与后台连接"
    override val settingsBgMonitorToggle = "后台保活（锁屏/切后台持续接收审批与完成通知）"
    override val settingsConnectedHost = "当前连接的远程主机"
    override val settingsRevokeSelf = "在远程主机上撤销本设备"
    override val settingsHostProjects = "远程主机项目"
    override val settingsProjectPathPlaceholder = "远程主机上的绝对目录路径"
    override val settingsManageHostHint = "添加远程主机目录需要使用 HTTPS 主机管理配对码；手动添加且无会话的空项目仍可直接移除。"
    override val itemForkFromHere = "从这里分叉"
    override val threadFork = "分叉会话"
    override val threadForked = "已分叉新会话"
    override val threadDetachBackgroundTitle = "仍有后台任务正在运行"
    override val threadDetachBackgroundBody = "释放进程可能会中断当前后台任务，是否继续释放并编辑？"
    override val historyRollback = "从这里编辑"
    override val historyRewindFiles = "恢复文件至此检查点"
    override val historyRollbackTitle = "从这条消息编辑？"
    override val historyRollbackBody = "移除这一轮及之后的对话，文件改动不撤销。"
    override val historyRollbackConfirm = "编辑"
    override val historyReleaseAndEdit = "释放进程并编辑"
    override val historyEditInBranch = "分支编辑"
    override val historyEditInBranchTitle = "在新分支编辑？"
    override val historyEditInBranchBody = "从此消息前新建分支，原对话与文件改动保留。"
    override val historyEditInBranchConfirm = "分支编辑"
    override val historyEditInNewChat = "在新对话编辑"
    override val historyEditInNewChatTitle = "在新对话编辑？"
    override val historyEditInNewChatBody = "将此消息带入新对话，原对话保留。"
    override val historyEditInNewChatConfirm = "新建对话"
    override val historyImagesNotRestored = "部分图片无法恢复，请重新添加。"
    override val historyRewindTitle = "恢复文件？"
    override val historyRewindBody = "受跟踪的文件会恢复到此消息之前的状态，对话内容保留。"
    override val historyChecking = "正在检查检查点…"
    override val historyRewindUnavailable = "此消息没有可用的文件检查点。"
    override val historyRewindNoFiles = "没有文件会改变。"
    override val historyRewindConfirm = "恢复文件"
    override val historyRewound = "文件已恢复"
    override val findPlaceholder = "在会话中查找"
    override val findPrevious = "上一个匹配"
    override val findNext = "下一个匹配"
    override val findClose = "关闭查找"
    override val findNoResults = "无结果"
    override val threadOpenParent = "打开父会话"
    override val threadCopyResume = "复制续接命令"
    override val threadCopiedResume = "已复制续接命令"
    override val threadCopyMarkdown = "复制为 Markdown"
    override val threadCopiedMarkdown = "已复制为 Markdown"
    override val threadExportMarkdown = "分享 / 导出 Markdown"
    override val threadCopyId = "复制会话 ID"
    override val threadCopiedId = "已复制会话 ID"
    override val threadMarkUnread = "标为未读"
    override val threadMarkRead = "标为已读"
    override val threadResumeSession = "恢复会话"
    override val threadResumingSession = "正在恢复会话…"
    override val threadSessionResumed = "已在远程主机恢复会话"
    override val threadDelete = "删除对话…"
    override val threadDeleteTitle = "永久删除这个对话？"
    override val threadDeleteConfirm = "删除"
    override val threadDeleted = "已删除对话"
    override val folderTitle = "选择文件夹"
    override val folderChoose = "选择此文件夹"
    override val folderUp = "上一级"
    override val folderDrives = "输入远程主机路径或驱动器"
    override val folderEmpty = "空文件夹"
}

@Immutable
object EnVerreStrings : VerreStrings() {
    override val isZh = false
    override val appTitle = "Verre Remote"
    override val actionClose = "Close"
    override val actionCancel = "Cancel"
    override val actionSave = "Save"
    override val actionDone = "Done"
    override val actionCopy = "Copy"
    override val actionClear = "Clear"
    override val actionRefresh = "Refresh"
    override val actionRemove = "Remove"
    override val actionAdd = "Add"
    override val actionOpen = "Open"
    override val actionBrowse = "Browse"
    override val actionUp = "Up"
    override val actionConnect = "Connect"
    override val actionReconnect = "Reconnect"
    override val actionSettings = "Settings"
    override val actionRetry = "Retry"
    override val actionLoading = "Loading…"
    override val statusIdle = "Idle"
    override val statusRunning = "Running"
    override val statusAwaitingInput = "Needs input"
    override val statusError = "Error"
    override val statusLive = "Live"
    override val statusArchived = "Archived"
    override val statusStreaming = "Streaming…"
    override val sidebarNoHost = "No host"
    override val sidebarNewChat = "New chat"
    override val sidebarSearch = "Search"
    override val sidebarSearchPlaceholder = "Search threads…"
    override val sidebarProjects = "Projects"
    override val sidebarNoProjects = "No projects yet. Start a conversation to add one."
    override val sidebarQuickChats = "Quick chats"
    override val sidebarNoMatches = "No matching threads"
    override val sidebarEmptyNoHost = "Pair a remote Verre host to view conversations."
    override val sidebarEmptyThreads = "No conversations here yet."
    override val sidebarPinned = "Pinned"
    override val sidebarUntitled = "Untitled conversation"
    override val sidebarCollapseTooltip = "Collapse sidebar"
    override val sidebarExpandTooltip = "Expand sidebar"
    override val sidebarHostsTooltip = "Switch or pair remote hosts"
    override val sidebarUsageTooltip = "Agent rate limits"
    override val sidebarNoRateLimits = "No rate limits reported by connected agents yet."
    override val sidebarTooltipReconnect = "Reconnect to remote host"
    override val sidebarTooltipRefresh = "Refresh threads and projects"
    override val sidebarTooltipSettings = "Settings"
    override val sidebarPinProject = "Pin project"
    override val sidebarUnpinProject = "Unpin project"
    override val sidebarArchiveAllProject = "Archive all conversations"
    override val sidebarRemoveProject = "Remove project"
    override val sidebarRemoveProjectTitle = "Remove this project from home?"
    override val sidebarRemoveProjectAddedBody = "Removes this folder from Verre's project list. Files on the remote host are not deleted."
    override val sidebarRemoveProjectHideBody = "Hides this project and its sessions from the home list. Files on disk remain untouched."
    override val sidebarRemoveProjectConfirm = "Remove"
    override val sidebarAddProject = "Add project"
    override val sidebarNeedsAttention = "Needs you"
    override val sidebarShowLess = "Show less"
    override val usageCurrentModelBadge = "Current"
    override val headerNewConversation = "New conversation"
    override val headerManageHosts = "Manage hosts"
    override val headerWorkbench = "Workbench"
    override val headerRename = "Rename"
    override val headerPin = "Pin"
    override val headerUnpin = "Unpin"
    override val headerArchive = "Archive"
    override val headerRestore = "Restore"
    override val headerRelease = "Release"
    override val headerClearError = "Clear error"
    override val headerGit = "Git"
    override val headerFiles = "Files"
    override val headerRaw = "Raw"
    override val headerMoreTooltip = "Conversation actions"
    override val welcomeTitle = "Connect to a remote Verre host"
    override val welcomeDesc = "Control your remote Verre coding agents directly over Tailscale Serve, HTTPS reverse proxy, or private LAN — no browser or local agent runtime required."
    override val welcomeCta = "Pair a remote host"
    override val emptySelectTitle = "Select a conversation"
    override val emptySelectDesc = "Pick a thread from the sidebar or start a new conversation on your remote Verre host."
    override val loadingConversation = "Loading conversation…"
    override val bannerRepair = "Re-pair"
    override val newThreadTitle = "New thread"
    override val newThreadAgent = "Agent"
    override val composerQuickChat = "Quick chat"
    override val composerProjectSearch = "Project…"
    override val composerNoProjects = "No matching projects"
    override val composerAddFolder = "Add folder…"
    override val composerNoAgents = "No agents found"
    override val composerNeedsSignIn = "Sign in required"
    override val composerRefreshAgents = "Refresh agents"
    override val remoteAddFolderLocal = "Adding host folders requires a Host Management pairing code"
    override val timelineLoadEarlier = "Load earlier messages"
    override val timelineLoadingEarlier = "Loading earlier messages…"
    override val timelineRetryEarlier = "Retry"
    override val timelineJumpLatest = "Jump to latest"
    override val timelineEmptyTitle = "No messages yet"
    override val timelineEmptyDesc = "Send a prompt below to continue this session on the remote host."
    override val timelineCopiedResponse = "Copied response"
    override val timelineCopiedCode = "Copied code block"
    override val timelineCopiedLink = "Copied link to clipboard"
    override val timelineCopiedMessage = "Message copied"
    override val timelineThinkingLabel = "Thinking"
    override val timelineViewChild = "View →"
    override val timelinePlan = "Plan"
    override val timelineActionNeeded = "Action needed"
    override val timelineOpenQuestion = "Open question"
    override val timelineCancelled = "Cancelled"
    override val timelineTimedOut = "Timed out"
    override val timelineLoadingToolOutput = "Loading output…"
    override val timelineSubmitAnswers = "Submit answers"
    override val timelineAnswerPlaceholder = "Type your answer…"
    override val timelineWorking = "Working…"
    override val itemSubagent = "Subagent"
    override val composerCancelQueuedTooltip = "Cancel queued message"
    override val composerCancelSend = "Cancel send"
    override val composerCheckStatus = "Check status"
    override val composerSendAnyway = "Send anyway"
    override val composerDismiss = "Dismiss"
    override val composerReadonly = "This conversation is read-only history and cannot be resumed by this agent."
    override val composerCloseMentionsTooltip = "Close mentions"
    override val composerPlaceholderDisconnected = "Disconnected — reconnecting to remote host…"
    override val composerPlaceholderSteer = "Send a mid-turn steering message…"
    override val composerPlaceholderQueue = "Queue next message…"
    override val composerPlaceholderGeneric = "Message the remote agent…"
    override val composerLoadOptions = "Load options"
    override val composerAddTooltip = "Attach images"
    override val composerMoreOptions = "More options"
    override val composerResetDefault = "Reset to default"
    override val composerStop = "Stop"
    override val composerSend = "Send"
    override val composerSteer = "Steer"
    override val composerQueue = "Queue"
    override val composerContextShort = "Context"
    override val usageLimitsTitle = "Rate limits"
    override val usageResetDone = "Reset"
    override val usageUpdatedNow = "Updated just now"
    override val composerCommandsHeader = "Commands"
    override val composerVoiceHold = "Voice input"
    override val composerVoiceTranscribing = "Transcribing voice…"
    override val hostsDialogTitle = "Remote Verre Hosts"
    override val hostsPaired = "Paired hosts"
    override val hostsActive = "Active"
    override val hostsAdmin = "Host admin"
    override val hostsRemoveTooltip = "Remove saved host"
    override val hostsPairNew = "Pair a new host"
    override val hostsPairHint = "Paste a #pair= link from Verre Settings → Remote access, scan QR code, or enter host URL and one-time pairing code."
    override val hostsAddressLabel = "Host address or pairing link"
    override val hostsAddressPlaceholder = "https://machine.tailnet.ts.net:8443 or http://192.168.1.10:47600/#pair=..."
    override val hostsCodeLabel = "Pairing code"
    override val hostsCodePlaceholder = "One-time code"
    override val hostsDeviceLabel = "Device name"
    override val hostsDevicePlaceholder = "My Device"
    override val hostsRetryTip = "Tip: clicking Pair again reuses the same session proposal to recover safely if the host timed out after consuming the code."
    override val hostsPairing = "Pairing…"
    override val hostsPairConnect = "Pair & Connect"
    override val hostsPairedToast = "Paired with remote Verre host"
    override val hostsScanQr = "Scan QR"
    override val drawerTabGit = "Git"
    override val drawerTabFile = "File"
    override val drawerTabRaw = "Raw log"
    override val drawerTabSide = "Side"
    override val drawerCloseTooltip = "Close inspector"
    override val drawerNoWorkspace = "No workspace"
    override val drawerNoWorkspaceGit = "Open a thread with a project directory to inspect Git status and diffs."
    override val drawerNoWorkspaceFile = "Open a thread with a workspace folder to preview project files."
    override val drawerNotGit = "This directory is not a Git repository."
    override val drawerGitClean = "Working tree is clean."
    override val drawerBinaryDiff = "Binary file — diff preview unavailable."
    override val drawerNoDiff = "No diff content returned."
    override val drawerDiffTruncated = "Diff was truncated by the host size limit."
    override val drawerFilePlaceholder = "Relative file path (e.g. Cargo.toml)"
    override val drawerFileEmpty = "Enter a relative path above or click a file reference in the timeline."
    override val drawerTruncated = "Truncated"
    override val drawerCopiedFile = "Copied file content"
    override val drawerPdfHint = "PDF preview is streamed directly from the remote host."
    override val drawerDownloadPdf = "Download PDF"
    override val drawerIsDir = "This path is a directory on the remote host."
    override val drawerNoThread = "No open thread"
    override val drawerNoThreadRaw = "Open a thread to inspect its exact wire traffic with the native agent."
    override val drawerRawFilter = "Filter wire log…"
    override val drawerRawAll = "All"
    override val drawerRawCopyAll = "Copy all"
    override val drawerRawCopiedAll = "Copied wire log"
    override val drawerRawCopiedEntry = "Copied entry"
    override val drawerCopyPathTooltip = "Copy file path"
    override val drawerMentionFileTooltip = "Mention in composer"
    override val drawerPreviewFileTooltip = "Preview file"
    override val drawerCopiedPath = "Copied path"
    override val drawerLoadingRaw = "Loading raw wire log…"
    override val drawerRawEmpty = "No wire log recorded for this session (not yet attached in Verre)."
    override val sideTitle = "Side question"
    override val sidePlaceholder = "Ask without adding to the conversation…"
    override val sideAsk = "Ask"
    override val sideClear = "Clear"
    override val sideEmpty = "Answers use the context of this conversation and stay out of it."
    override val sideSeparate = "Each side question starts separately and does not see earlier side answers."
    override val sideCommand = "Ask a side question without interrupting"
    override val sideTextOnly = "Side questions accept text only."
    override val sideUnsupported = "This agent does not support side questions on this session."
    override val settingsTitle = "Settings"
    override val settingsAppearance = "Appearance"
    override val settingsThemeSystem = "System"
    override val settingsThemeLight = "Light"
    override val settingsThemeDark = "Dark"
    override val settingsLanguage = "Language"
    override val settingsLangSystem = "Follow system"
    override val settingsNotificationsSection = "Notifications & Background"
    override val settingsBgMonitorToggle = "Background monitor (stay connected for approval & completion alerts)"
    override val settingsConnectedHost = "Connected Remote Host"
    override val settingsRevokeSelf = "Revoke this device on host"
    override val settingsHostProjects = "Host Projects"
    override val settingsProjectPathPlaceholder = "Absolute folder path on remote host"
    override val settingsManageHostHint = "Adding host directories requires an HTTPS Host Management pairing code. Manually added empty projects can still be removed."
    override val itemForkFromHere = "Fork from here"
    override val threadFork = "Fork thread"
    override val threadForked = "Forked conversation"
    override val threadDetachBackgroundTitle = "Background work is still running"
    override val threadDetachBackgroundBody = "Releasing the session may interrupt active background tasks. Release and continue?"
    override val historyRollback = "Edit from here"
    override val historyRewindFiles = "Rewind files to this point"
    override val historyRollbackTitle = "Edit from this message?"
    override val historyRollbackBody = "Removes this message and later turns. File edits stay on disk."
    override val historyRollbackConfirm = "Edit"
    override val historyReleaseAndEdit = "Release and edit"
    override val historyEditInBranch = "Edit in new branch"
    override val historyEditInBranchTitle = "Edit in a new branch?"
    override val historyEditInBranchBody = "Starts a new branch before this message. Original chat and files stay as is."
    override val historyEditInBranchConfirm = "Branch & edit"
    override val historyEditInNewChat = "Edit in new chat"
    override val historyEditInNewChatTitle = "Edit in a new chat?"
    override val historyEditInNewChatBody = "Opens a new chat with this message. Original chat stays as is."
    override val historyEditInNewChatConfirm = "New chat"
    override val historyImagesNotRestored = "Some images could not be restored. Add them again."
    override val historyRewindTitle = "Rewind files?"
    override val historyRewindBody = "Tracked files return to how they were before this message. The conversation is kept."
    override val historyChecking = "Checking checkpoint…"
    override val historyRewindUnavailable = "No file checkpoint is available for this message."
    override val historyRewindNoFiles = "No files would change."
    override val historyRewindConfirm = "Rewind files"
    override val historyRewound = "Files rewound"
    override val findPlaceholder = "Find in thread"
    override val findPrevious = "Previous match"
    override val findNext = "Next match"
    override val findClose = "Close find"
    override val findNoResults = "No results"
    override val threadOpenParent = "Open parent session"
    override val threadCopyResume = "Copy resume command"
    override val threadCopiedResume = "Copied resume command"
    override val threadCopyMarkdown = "Copy as Markdown"
    override val threadCopiedMarkdown = "Copied conversation as Markdown"
    override val threadExportMarkdown = "Share / Export Markdown"
    override val threadCopyId = "Copy session id"
    override val threadCopiedId = "Copied session ID"
    override val threadMarkUnread = "Mark unread"
    override val threadMarkRead = "Mark read"
    override val threadResumeSession = "Resume session"
    override val threadResumingSession = "Resuming session…"
    override val threadSessionResumed = "Session resumed on remote host"
    override val threadDelete = "Delete…"
    override val threadDeleteTitle = "Delete this conversation for good?"
    override val threadDeleteConfirm = "Delete"
    override val threadDeleted = "Conversation deleted"
    override val folderTitle = "Select folder"
    override val folderChoose = "Select folder"
    override val folderUp = "Up"
    override val folderDrives = "Host path or drives"
    override val folderEmpty = "Empty folder"
}

val LocalVerreStrings = staticCompositionLocalOf<VerreStrings> { ZhVerreStrings }

object VerreL10n {
    val strings: VerreStrings
        @Composable get() = LocalVerreStrings.current
}

fun resolveStrings(language: AppLanguage): VerreStrings {
    val useZh = when (language) {
        AppLanguage.ZH_CN -> true
        AppLanguage.EN_US -> false
        AppLanguage.SYSTEM -> Locale.getDefault().language.startsWith("zh", ignoreCase = true)
    }
    return if (useZh) ZhVerreStrings else EnVerreStrings
}
