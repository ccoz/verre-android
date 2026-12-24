package dev.verre.mobile.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dev.verre.mobile.MainActivity
import dev.verre.mobile.R
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiAgentOptions
import dev.verre.mobile.ffi.FfiAlertKind
import dev.verre.mobile.ffi.FfiAppInfo
import dev.verre.mobile.ffi.FfiClientListener
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiConnectionState
import dev.verre.mobile.ffi.FfiException
import dev.verre.mobile.ffi.FfiFilePreview
import dev.verre.mobile.ffi.FfiFsList
import dev.verre.mobile.ffi.FfiGitDiff
import dev.verre.mobile.ffi.FfiGitStatus
import dev.verre.mobile.ffi.FfiImageAttachment
import dev.verre.mobile.ffi.FfiLocalAlert
import dev.verre.mobile.ffi.FfiMentionTarget
import dev.verre.mobile.ffi.FfiMessageEditEntry
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ffi.FfiRawEntry
import dev.verre.mobile.ffi.FfiRemoteStatus
import dev.verre.mobile.ffi.FfiRewindFilesResult
import dev.verre.mobile.ffi.FfiSearchHit
import dev.verre.mobile.ffi.FfiThreadFindMatch
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadSummary
import dev.verre.mobile.ffi.FfiThreadTimeline
import dev.verre.mobile.ffi.FfiVoiceStatus
import dev.verre.mobile.ffi.VerreMobileClient
import dev.verre.mobile.ffi.generateClientMessageId
import dev.verre.mobile.ffi.pairWithServer
import dev.verre.mobile.ffi.parsePairingLink
import dev.verre.mobile.ffi.probeServerHealth
import dev.verre.mobile.service.VerreMonitorService
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingSend(
    val threadId: String?,
    val agentId: String?,
    val cwd: String?,
    val text: String,
    val files: List<String>,
    val options: Map<String, String>,
    val clientMessageId: String,
    val deliveryUnknown: Boolean = false,
)

data class SideQuestionEntry(
    val id: Long,
    val question: String,
    val answer: String? = null,
    val error: String? = null,
)

data class SessionUiState(
    val savedHosts: List<SavedHost> = emptyList(),
    val activeHost: SavedHost? = null,
    val connectionState: FfiConnectionState = FfiConnectionState.Disconnected,
    val appInfo: FfiAppInfo? = null,
    val agents: List<FfiAgentInfo> = emptyList(),
    val projects: List<FfiProject> = emptyList(),
    val threads: List<FfiThreadSummary> = emptyList(),
    val voiceStatus: FfiVoiceStatus? = null,
    val pendingSend: PendingSend? = null,
    val backgroundMonitorEnabled: Boolean = false,
    val powerMode: BackgroundPowerMode = BackgroundPowerMode.SMART_SAVER,
    val notificationsEnabled: Boolean = true,
    val notifyApprovals: Boolean = true,
    val notifyCompleted: Boolean = true,
    val notifyFailed: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val bannerError: String? = null,
)

class VerreSessionManager(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val hostStore = HostStore(appContext)

    private val _state = MutableStateFlow(
        SessionUiState(
            savedHosts = hostStore.listHosts(),
            activeHost = hostStore.activeHost(),
            backgroundMonitorEnabled = hostStore.backgroundMonitorEnabled(),
            powerMode = hostStore.backgroundPowerMode(),
            notificationsEnabled = hostStore.notificationsEnabled(),
            notifyApprovals = hostStore.notifyApprovals(),
            notifyCompleted = hostStore.notifyCompleted(),
            notifyFailed = hostStore.notifyFailed(),
            hapticsEnabled = hostStore.hapticsEnabled(),
            appearanceMode = hostStore.appearanceMode(),
            appLanguage = hostStore.appLanguage(),
        ),
    )
    val state: StateFlow<SessionUiState> = _state.asStateFlow()

    /**
     * Kept separate from [SessionUiState] so high-frequency streaming token updates only recompose
     * the active conversation screen rather than the navigation host and thread list.
     */
    private val _timelines = MutableStateFlow<Map<String, FfiThreadTimeline>>(emptyMap())
    private val _sideQuestions = MutableStateFlow<Map<String, List<SideQuestionEntry>>>(emptyMap())
    private var nextSideQuestionId = 1L

    fun timelineSnapshot(threadId: String): FfiThreadTimeline? = _timelines.value[threadId]

    fun timelineFlow(threadId: String): Flow<FfiThreadTimeline?> =
        _timelines.map { it[threadId] }.distinctUntilChanged()

    fun sideQuestionsFlow(threadId: String): Flow<List<SideQuestionEntry>> =
        _sideQuestions.map { it[threadId].orEmpty() }.distinctUntilChanged()

    @Volatile
    private var client: VerreMobileClient? = null

    @Volatile
    private var appVisible: Boolean = false

    @Volatile
    private var suspendedForPower: Boolean = false

    @Volatile
    private var monitorServiceRunning: Boolean = false

    private var backgroundSleepJob: Job? = null

    private val connectivityCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (!suspendedForPower) {
                client?.probeConnection(resetBackoff = true)
            }
        }
    }

    init {
        createNotificationChannels()
        registerNetworkCallback()
        hostStore.activeHost()?.let { host ->
            connectToHost(host)
        }
    }

    fun setAppVisible(visible: Boolean) {
        appVisible = visible
        if (visible) {
            backgroundSleepJob?.cancel()
            backgroundSleepJob = null
            if (suspendedForPower) {
                suspendedForPower = false
                _state.value.activeHost?.let { host -> connectToHost(host) }
            } else {
                client?.setVisible(true)
                client?.probeConnection(resetBackoff = false)
            }
            if (_state.value.powerMode == BackgroundPowerMode.ALWAYS_CONNECTED && client != null) {
                startOrUpdateMonitorService(activeTaskCount())
            } else if (monitorServiceRunning || VerreMonitorService.isRunning()) {
                stopMonitorService()
            }
        } else {
            client?.setVisible(false)
            evaluateBackgroundPowerPolicy()
        }
    }

    fun onMonitorServiceStopped() {
        monitorServiceRunning = false
    }

    fun pauseFromNotification() {
        backgroundSleepJob?.cancel()
        backgroundSleepJob = null
        suspendedForPower = true
        disconnectInternal()
        _state.update { it.copy(connectionState = FfiConnectionState.Disconnected) }
    }

    fun trimMemory(aggressive: Boolean) {
        val keep = if (aggressive) 1 else 2
        _timelines.update { current ->
            if (current.size <= keep) current
            else current.entries.toList().takeLast(keep).associateTo(LinkedHashMap()) { it.key to it.value }
        }
    }

    private fun isZhLocale(language: AppLanguage = _state.value.appLanguage): Boolean = when (language) {
        AppLanguage.ZH_CN -> true
        AppLanguage.EN_US -> false
        AppLanguage.SYSTEM -> Locale.getDefault().language.startsWith("zh", ignoreCase = true)
    }

    private fun activeTaskCount(threads: List<FfiThreadSummary> = _state.value.threads): Int =
        threads.count {
            !it.archived && (it.status == FfiThreadStatus.RUNNING || it.status == FfiThreadStatus.AWAITING_INPUT)
        }

    private fun startOrUpdateMonitorService(activeRuns: Int) {
        val hostName = _state.value.activeHost?.displayName.orEmpty()
        val isZh = isZhLocale()
        if (VerreMonitorService.isRunning()) {
            monitorServiceRunning = true
            VerreMonitorService.updateIfRunning(appContext, hostName, activeRuns, isZh)
        } else if (appVisible) {
            // Android 12-15 forbids starting a foreground service from background or Application.onCreate().
            monitorServiceRunning = VerreMonitorService.start(appContext, hostName, activeRuns, isZh)
        }
    }

    private fun stopMonitorService() {
        monitorServiceRunning = false
        VerreMonitorService.stop(appContext)
    }

    private fun evaluateBackgroundPowerPolicy() {
        backgroundSleepJob?.cancel()
        backgroundSleepJob = null
        if (appVisible || client == null) return

        val st = _state.value
        val activeRuns = activeTaskCount(st.threads)
        when (st.powerMode) {
            BackgroundPowerMode.ALWAYS_CONNECTED -> {
                // Only update if already started while in foreground; never invoke startForegroundService() from background.
                if (VerreMonitorService.isRunning()) {
                    VerreMonitorService.updateIfRunning(
                        appContext,
                        st.activeHost?.displayName.orEmpty(),
                        activeRuns,
                        isZhLocale(st.appLanguage),
                    )
                }
            }
            BackgroundPowerMode.FOREGROUND_ONLY -> {
                stopMonitorService()
                backgroundSleepJob = scope.launch {
                    delay(FOREGROUND_ONLY_GRACE_MS)
                    if (!appVisible && _state.value.powerMode == BackgroundPowerMode.FOREGROUND_ONLY) {
                        suspendedForPower = true
                        disconnectInternal()
                        _state.update { it.copy(connectionState = FfiConnectionState.Disconnected) }
                    }
                }
            }
            BackgroundPowerMode.SMART_SAVER -> {
                if (activeRuns == 0) {
                    backgroundSleepJob = scope.launch {
                        delay(SMART_SAVER_IDLE_GRACE_MS)
                        if (!appVisible &&
                            _state.value.powerMode == BackgroundPowerMode.SMART_SAVER &&
                            activeTaskCount() == 0
                        ) {
                            suspendedForPower = true
                            disconnectInternal()
                            _state.update { it.copy(connectionState = FfiConnectionState.Disconnected) }
                        }
                    }
                }
            }
        }
    }

    fun clearBannerError() {
        _state.update { it.copy(bannerError = null) }
    }

    suspend fun checkHealth(rawUrl: String): Result<String> = runCatching {
        val parsed = parsePairingLink(rawUrl)
        val info = probeServerHealth(parsed.origin)
        info.version
    }

    suspend fun pairAndConnect(
        rawUrl: String,
        code: String,
        deviceName: String,
        proposedSession: String?,
        customName: String? = null,
    ): Result<SavedHost> = runCatching {
        val parsed = parsePairingLink(rawUrl)
        val effectiveCode = code.trim().ifEmpty { parsed.code.orEmpty() }
        require(effectiveCode.isNotEmpty()) { "Enter a pairing code" }

        val auth = pairWithServer(
            serverUrl = parsed.origin,
            code = effectiveCode,
            deviceName = deviceName.trim().ifEmpty { Build.MODEL ?: "Android" },
            proposedSession = proposedSession,
        )
        val label = parsed.origin
            .removePrefix("https://")
            .removePrefix("http://")
        val normalizedCustomName = customName?.trim()?.ifEmpty { null }
        val host = SavedHost(
            origin = parsed.origin,
            label = label,
            sessionToken = auth.session,
            isHttps = parsed.isHttps,
            customName = normalizedCustomName,
        )
        val updatedHosts = hostStore.upsertHost(host)
        val storedHost = updatedHosts.firstOrNull { it.origin == host.origin } ?: host
        _state.update {
            it.copy(
                savedHosts = updatedHosts,
                activeHost = storedHost,
                bannerError = null,
            )
        }
        connectToHost(storedHost)
        storedHost
    }

    fun renameHost(origin: String, customName: String?) {
        val renamed = hostStore.renameHost(origin, customName) ?: return
        _state.update { current ->
            current.copy(
                savedHosts = hostStore.listHosts(),
                activeHost = if (current.activeHost?.origin == origin) renamed else current.activeHost,
            )
        }
    }

    fun getDraft(threadId: String): ThreadDraft {
        val origin = _state.value.activeHost?.origin ?: return ThreadDraft()
        return hostStore.getDraft(origin, threadId)
    }

    fun saveDraft(threadId: String, text: String, files: List<String>) {
        val origin = _state.value.activeHost?.origin ?: return
        scope.launch { hostStore.saveDraft(origin, threadId, text, files) }
    }

    fun clearDraft(threadId: String) {
        val origin = _state.value.activeHost?.origin ?: return
        scope.launch { hostStore.clearDraft(origin, threadId) }
    }

    fun connectToHost(host: SavedHost) {
        disconnectInternal()
        hostStore.setActiveOrigin(host.origin)
        _timelines.value = emptyMap()
        _state.update {
            it.copy(
                activeHost = host,
                savedHosts = hostStore.listHosts(),
                connectionState = FfiConnectionState.Connecting,
                appInfo = null,
                agents = emptyList(),
                projects = emptyList(),
                threads = emptyList(),
                voiceStatus = null,
                pendingSend = null,
                bannerError = null,
            )
        }

        val listener = object : FfiClientListener {
            override fun onConnectionChanged(state: FfiConnectionState) {
                _state.update { it.copy(connectionState = state) }
                when (state) {
                    is FfiConnectionState.Connected -> {
                        scope.launch {
                            refreshVoiceStatus()
                            recoverPendingSendIfNeeded()
                        }
                    }
                    is FfiConnectionState.Unauthorized -> {
                        hostStore.removeHost(host.origin)
                        _state.update {
                            it.copy(
                                savedHosts = hostStore.listHosts(),
                                activeHost = null,
                                bannerError = "Session revoked or expired: ${state.message}",
                            )
                        }
                    }
                    else -> Unit
                }
            }

            override fun onAppInfo(info: FfiAppInfo) {
                val latestStored = hostStore.listHosts().firstOrNull { it.origin == host.origin } ?: host
                val reportedHost = info.hostname.trim()
                val meaningfulHost = reportedHost.takeIf {
                    it.isNotEmpty() &&
                        !it.equals("localhost", ignoreCase = true) &&
                        it != "127.0.0.1" &&
                        it != "::1"
                }
                val fallbackOriginLabel = latestStored.origin
                    .removePrefix("https://")
                    .removePrefix("http://")
                val nextLabel = meaningfulHost
                    ?: latestStored.label.takeUnless { it.equals("localhost", ignoreCase = true) }
                    ?: fallbackOriginLabel
                val updatedHost = latestStored.copy(label = nextLabel)
                val refreshed = hostStore.upsertHost(updatedHost)
                val active = refreshed.firstOrNull { it.origin == host.origin } ?: updatedHost
                _state.update {
                    it.copy(
                        appInfo = info,
                        activeHost = active,
                        savedHosts = refreshed,
                    )
                }
            }

            override fun onAgentsUpdated(agents: List<FfiAgentInfo>) {
                _state.update { it.copy(agents = agents) }
            }

            override fun onAgentOptionsInvalidated(agentId: String) {
                // UI screens observing agents/options reload on demand.
            }

            override fun onProjectsUpdated(projects: List<FfiProject>) {
                _state.update { it.copy(projects = projects) }
            }

            override fun onThreadsUpdated(threads: List<FfiThreadSummary>) {
                _state.update { it.copy(threads = threads) }
                if (!appVisible) {
                    evaluateBackgroundPowerPolicy()
                } else if (monitorServiceRunning) {
                    startOrUpdateMonitorService(activeTaskCount(threads))
                }
            }

            override fun onTimelineUpdated(snapshot: FfiThreadTimeline) {
                putTimelineBounded(snapshot.thread.id, snapshot)
            }

            override fun onAlert(alert: FfiLocalAlert) {
                if (!appVisible) {
                    postAlertNotification(alert)
                }
            }
        }

        runCatching {
            val mobileClient = VerreMobileClient.connect(
                serverUrl = host.origin,
                sessionToken = host.sessionToken,
                clientName = "verre-android/${Build.MODEL ?: "android"}",
                listener = listener,
            )
            mobileClient.setVisible(appVisible)
            suspendedForPower = false
            client = mobileClient
            if (appVisible && _state.value.powerMode == BackgroundPowerMode.ALWAYS_CONNECTED) {
                startOrUpdateMonitorService(activeTaskCount())
            } else if (_state.value.powerMode != BackgroundPowerMode.ALWAYS_CONNECTED) {
                stopMonitorService()
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    connectionState = FfiConnectionState.Disconnected,
                    bannerError = err.message ?: "Failed to connect",
                )
            }
        }
    }

    fun disconnectAndForget(origin: String) {
        if (_state.value.activeHost?.origin == origin) {
            disconnectInternal()
        }
        hostStore.removeHost(origin)
        _state.update {
            it.copy(
                savedHosts = hostStore.listHosts(),
                activeHost = hostStore.activeHost(),
            )
        }
    }

    suspend fun revokeCurrentDevice(): Result<Unit> = runCatching {
        val active = _state.value.activeHost ?: return@runCatching
        client?.remoteRevokeSelf()
        disconnectAndForget(active.origin)
    }

    fun setBackgroundMonitorEnabled(enabled: Boolean) {
        setBackgroundPowerMode(
            if (enabled) BackgroundPowerMode.ALWAYS_CONNECTED else BackgroundPowerMode.SMART_SAVER,
        )
    }

    fun setBackgroundPowerMode(mode: BackgroundPowerMode) {
        hostStore.setBackgroundPowerMode(mode)
        _state.update {
            it.copy(
                powerMode = mode,
                backgroundMonitorEnabled = mode == BackgroundPowerMode.ALWAYS_CONNECTED,
            )
        }
        if (mode == BackgroundPowerMode.ALWAYS_CONNECTED && client != null && appVisible) {
            startOrUpdateMonitorService(activeTaskCount())
        } else if (appVisible) {
            stopMonitorService()
        } else {
            evaluateBackgroundPowerPolicy()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        hostStore.setNotificationsEnabled(enabled)
        _state.update { it.copy(notificationsEnabled = enabled) }
    }

    fun setNotifyApprovals(enabled: Boolean) {
        hostStore.setNotifyApprovals(enabled)
        _state.update { it.copy(notifyApprovals = enabled) }
    }

    fun setNotifyCompleted(enabled: Boolean) {
        hostStore.setNotifyCompleted(enabled)
        _state.update { it.copy(notifyCompleted = enabled) }
    }

    fun setNotifyFailed(enabled: Boolean) {
        hostStore.setNotifyFailed(enabled)
        _state.update { it.copy(notifyFailed = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hostStore.setHapticsEnabled(enabled)
        _state.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        hostStore.setAppearanceMode(mode)
        _state.update { it.copy(appearanceMode = mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        hostStore.setAppLanguage(language)
        _state.update { it.copy(appLanguage = language) }
    }

    suspend fun refreshAll() {
        client?.refreshAll()
        refreshVoiceStatus()
    }

    suspend fun refreshAgents() {
        runCatching { client?.refreshAgents() }
            .onFailure { reportError(it) }
    }

    suspend fun openThread(threadId: String): Result<FfiThreadTimeline> = runCatching {
        val c = requireClient()
        val tl = c.openThread(threadId, 120u)
        putTimelineBounded(threadId, tl)
        tl
    }

    suspend fun closeThread(threadId: String) {
        runCatching { client?.closeThread(threadId) }
    }

    private fun putTimelineBounded(threadId: String, snapshot: FfiThreadTimeline) {
        _timelines.update { current ->
            val next = LinkedHashMap<String, FfiThreadTimeline>(current.size + 1)
            for ((k, v) in current) {
                if (k != threadId) next[k] = v
            }
            next[threadId] = snapshot
            while (next.size > MAX_CACHED_TIMELINES) {
                val oldestKey = next.keys.firstOrNull() ?: break
                next.remove(oldestKey)
            }
            next
        }
    }

    suspend fun loadOlderItems(threadId: String): Result<Boolean> = runCatching {
        requireClient().loadOlderItems(threadId, 100u)
    }

    suspend fun startThread(
        agentId: String,
        cwd: String,
        text: String,
        files: List<String>,
        images: List<FfiImageAttachment>,
        options: Map<String, String>,
    ): Result<FfiThreadSummary> {
        val msgId = generateClientMessageId()
        val pending = PendingSend(
            threadId = null,
            agentId = agentId,
            cwd = cwd,
            text = text,
            files = files,
            options = options,
            clientMessageId = msgId,
        )
        _state.update { it.copy(pendingSend = pending) }
        return runCatching {
            val summary = requireClient().startThread(
                agentId = agentId,
                cwd = cwd,
                text = text,
                files = files,
                images = images,
                options = options,
                clientMessageId = msgId,
                recoverOnly = false,
            )
            _state.update { it.copy(pendingSend = null) }
            summary
        }.onFailure { err ->
            if (err is FfiException.Disconnected || err is FfiException.Timeout) {
                reportError("Connection interrupted while starting thread. Will check delivery on reconnect.")
            } else {
                _state.update { it.copy(pendingSend = null) }
                reportError(err)
            }
        }
    }

    suspend fun sendMessage(
        threadId: String,
        text: String,
        files: List<String>,
        images: List<FfiImageAttachment>,
    ): Result<Unit> {
        val msgId = generateClientMessageId()
        val pending = PendingSend(
            threadId = threadId,
            agentId = null,
            cwd = null,
            text = text,
            files = files,
            options = emptyMap(),
            clientMessageId = msgId,
        )
        _state.update { it.copy(pendingSend = pending) }
        return runCatching {
            requireClient().sendMessage(
                threadId = threadId,
                text = text,
                files = files,
                images = images,
                clientMessageId = msgId,
                recoverOnly = false,
            )
            _state.update { it.copy(pendingSend = null) }
        }.onFailure { err ->
            if (err is FfiException.Disconnected || err is FfiException.Timeout) {
                reportError("Connection lost while sending. Verre will verify delivery on reconnect.")
            } else {
                _state.update { it.copy(pendingSend = null) }
                reportError(err)
            }
        }
    }

    fun dismissPendingSend() {
        _state.update { it.copy(pendingSend = null) }
    }

    private suspend fun recoverPendingSendIfNeeded() {
        val pending = _state.value.pendingSend ?: return
        val c = client ?: return
        runCatching {
            if (pending.threadId != null) {
                c.sendMessage(
                    threadId = pending.threadId,
                    text = pending.text,
                    files = pending.files,
                    images = emptyList(),
                    clientMessageId = pending.clientMessageId,
                    recoverOnly = true,
                )
            } else if (pending.agentId != null && pending.cwd != null) {
                c.startThread(
                    agentId = pending.agentId,
                    cwd = pending.cwd,
                    text = pending.text,
                    files = pending.files,
                    images = emptyList(),
                    options = pending.options,
                    clientMessageId = pending.clientMessageId,
                    recoverOnly = true,
                )
            }
            _state.update { it.copy(pendingSend = null, bannerError = null) }
        }.onFailure { err ->
            if (err is FfiException.DeliveryUnknown) {
                _state.update {
                    it.copy(
                        pendingSend = pending.copy(deliveryUnknown = true),
                        bannerError = "Could not confirm last message delivery. Check history before resending.",
                    )
                }
            }
        }
    }

    suspend fun cancelQueued(threadId: String, queueId: String) {
        runCatching { requireClient().cancelQueued(threadId, queueId) }
            .onFailure { reportError(it) }
    }

    suspend fun interruptThread(threadId: String) {
        runCatching { requireClient().interruptThread(threadId) }
            .onFailure { reportError(it) }
    }

    suspend fun setThreadOption(
        threadId: String,
        optionId: String,
        value: String,
    ): Result<List<FfiConfigOption>> = runCatching {
        requireClient().setThreadOption(threadId, optionId, value)
    }.onFailure { reportError(it) }

    suspend fun respondPermission(threadId: String, requestId: String, optionId: String) {
        runCatching { requireClient().respondPermission(threadId, requestId, optionId) }
            .onFailure { reportError(it) }
    }

    suspend fun respondQuestions(
        threadId: String,
        requestId: String,
        answers: Map<String, List<String>>,
    ) {
        runCatching { requireClient().respondQuestions(threadId, requestId, answers) }
            .onFailure { reportError(it) }
    }

    suspend fun cancelRequest(threadId: String, requestId: String) {
        runCatching { requireClient().cancelRequest(threadId, requestId) }
            .onFailure { reportError(it) }
    }

    suspend fun updateThread(
        threadId: String,
        title: String? = null,
        archived: Boolean? = null,
        pinned: Boolean? = null,
    ): Result<FfiThreadSummary> = runCatching {
        requireClient().updateThread(threadId, title, archived, pinned)
    }.onFailure { reportError(it) }

    suspend fun detachThread(threadId: String, force: Boolean = false): Result<Unit> = runCatching {
        requireClient().detachThread(threadId, force)
    }

    suspend fun acknowledgeFailure(threadId: String, failureId: String): Result<FfiThreadSummary> =
        runCatching {
            requireClient().acknowledgeFailure(threadId, failureId)
        }.onFailure { reportError(it) }

    suspend fun forkThread(
        threadId: String,
        turnId: String? = null,
    ): Result<FfiThreadSummary> = runCatching {
        requireClient().forkThread(threadId, turnId)
    }.onFailure { reportError(it) }

    suspend fun rollbackThread(
        threadId: String,
        beforeTurnId: String,
        lastSeenUserMessageId: String,
        allowBackgroundRelease: Boolean = false,
    ): Result<FfiThreadTimeline> = runCatching {
        val tl = requireClient().rollbackThread(
            threadId = threadId,
            beforeTurnId = beforeTurnId,
            lastSeenUserMessageId = lastSeenUserMessageId,
            allowBackgroundRelease = allowBackgroundRelease,
        )
        putTimelineBounded(threadId, tl)
        tl
    }

    suspend fun rewindFiles(
        threadId: String,
        userMessageId: String,
        dryRun: Boolean,
    ): Result<FfiRewindFilesResult> = runCatching {
        requireClient().rewindFiles(threadId, userMessageId, dryRun)
    }

    fun askSideQuestion(threadId: String, question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val entryId = nextSideQuestionId++
        _sideQuestions.update { current ->
            val list = current[threadId].orEmpty() + SideQuestionEntry(id = entryId, question = trimmed)
            current + (threadId to list)
        }
        scope.launch {
            val result = runCatching { requireClient().askSideQuestion(threadId, trimmed) }
            _sideQuestions.update { current ->
                val updated = current[threadId].orEmpty().map { entry ->
                    if (entry.id != entryId) {
                        entry
                    } else {
                        result.fold(
                            onSuccess = { ans -> entry.copy(answer = ans) },
                            onFailure = { err -> entry.copy(error = err.message ?: "Side question failed") },
                        )
                    }
                }
                current + (threadId to updated)
            }
        }
    }

    fun clearSideQuestions(threadId: String) {
        _sideQuestions.update { it - threadId }
    }

    suspend fun findInThread(threadId: String, query: String): Result<List<FfiThreadFindMatch>> =
        runCatching {
            if (query.isBlank()) emptyList() else requireClient().findInThread(threadId, query)
        }

    fun resolveMessageEdits(
        threadId: String,
        canRollback: Boolean,
        canForkAtTurn: Boolean,
    ): List<FfiMessageEditEntry> {
        val c = client ?: return emptyList()
        return runCatching { c.resolveMessageEdits(threadId, canRollback, canForkAtTurn) }
            .getOrDefault(emptyList())
    }

    fun exportThreadMarkdown(threadId: String, agentName: String): String? {
        val c = client ?: return null
        return runCatching { c.exportThreadMarkdown(threadId, agentName) }.getOrNull()
    }

    suspend fun deleteThreadPreview(threadId: String): Result<List<String>> = runCatching {
        requireClient().deleteThreadPreview(threadId)
    }

    suspend fun deleteThread(threadId: String, childIds: List<String>): Result<Unit> = runCatching {
        requireClient().deleteThread(threadId, childIds)
        _timelines.update { it - threadId }
        _state.update { st -> st.copy(threads = st.threads.filterNot { it.id == threadId }) }
    }.onFailure { reportError(it) }

    suspend fun archiveProjectThreads(path: String): Result<UInt> = runCatching {
        requireClient().archiveProjectThreads(path)
    }.onFailure { reportError(it) }

    suspend fun remoteStatus(): Result<FfiRemoteStatus> = runCatching {
        requireClient().remoteStatus()
    }

    suspend fun remoteRevokeDevice(deviceId: String): Result<FfiRemoteStatus> = runCatching {
        requireClient().remoteRevokeDevice(deviceId)
    }.onFailure { reportError(it) }

    suspend fun fetchWorkspacePdf(cwd: String, path: String): Result<ByteArray> = runCatching {
        requireClient().fetchWorkspacePdf(cwd, path)
    }

    suspend fun rawLog(threadId: String): Result<List<FfiRawEntry>> = runCatching {
        requireClient().rawLog(threadId, 300u)
    }

    suspend fun searchThreads(query: String): Result<List<FfiSearchHit>> = runCatching {
        if (query.isBlank()) emptyList() else requireClient().searchThreads(query, 40u)
    }

    suspend fun agentOptions(
        agentId: String,
        cwd: String?,
        selected: Map<String, String> = emptyMap(),
        prepare: Boolean = false,
    ): Result<FfiAgentOptions> = runCatching {
        requireClient().agentOptions(agentId, cwd, selected, prepare)
    }

    suspend fun agentMentions(agentId: String, cwd: String): Result<List<FfiMentionTarget>> =
        runCatching { requireClient().agentMentions(agentId, cwd) }

    suspend fun listDirectory(path: String?): Result<FfiFsList> = runCatching {
        requireClient().listDirectory(path)
    }

    suspend fun addProject(path: String): Result<FfiProject> = runCatching {
        requireClient().addProject(path)
    }

    suspend fun updateProject(
        path: String,
        name: String? = null,
        pinned: Boolean? = null,
        hidden: Boolean? = null,
    ): Result<FfiProject> = runCatching {
        requireClient().updateProject(path, name, pinned, hidden)
    }.onFailure { reportError(it) }

    /**
     * Removes a manually added empty project from Verre, or hides a project discovered from
     * session history so it no longer appears on the home list.
     * Returns `true` if permanently removed, or `false` if hidden.
     */
    suspend fun removeOrHideProject(project: FfiProject): Result<Boolean> = runCatching {
        val c = requireClient()
        if (project.added && project.rootThreadCount == 0u) {
            try {
                c.removeProject(project.path)
                return@runCatching true
            } catch (_: FfiException.Other) {
                // Archived/internal sessions may still point at this folder; fall back to hiding.
                c.updateProject(project.path, name = null, pinned = null, hidden = true)
                return@runCatching false
            }
        }
        c.updateProject(project.path, name = null, pinned = null, hidden = true)
        false
    }.onFailure { reportError(it) }

    suspend fun findFiles(cwd: String, query: String): Result<List<String>> = runCatching {
        requireClient().findFiles(cwd, query, 25u)
    }

    suspend fun gitStatus(cwd: String): Result<FfiGitStatus> = runCatching {
        requireClient().gitStatus(cwd)
    }

    suspend fun gitDiff(cwd: String, path: String): Result<FfiGitDiff> = runCatching {
        requireClient().gitDiff(cwd, path)
    }

    suspend fun readWorkspaceFile(cwd: String, path: String): Result<FfiFilePreview> = runCatching {
        requireClient().readWorkspaceFile(cwd, path)
    }

    suspend fun voiceWarmup(contextTerms: List<String>? = null) {
        runCatching { client?.voiceWarmup(contextTerms) }
    }

    suspend fun voiceTranscribe(
        pcm16Bytes: ByteArray,
        contextTerms: List<String>? = null,
    ): Result<String> = runCatching {
        val c = requireClient()
        val raw = c.voiceTranscribePcm16(pcm16Bytes, null, contextTerms)
        if (_state.value.voiceStatus?.cleanup == true && raw.isNotBlank()) {
            runCatching { c.voiceCleanup(raw, contextTerms) }.getOrDefault(raw)
        } else {
            raw
        }
    }.onFailure { reportError(it) }

    private suspend fun refreshVoiceStatus() {
        runCatching { client?.voiceStatus() }
            .onSuccess { status -> _state.update { it.copy(voiceStatus = status) } }
    }

    private fun disconnectInternal() {
        client?.disconnect()
        client?.close()
        client = null
        stopMonitorService()
    }

    private fun requireClient(): VerreMobileClient =
        client ?: throw IllegalStateException("Not connected to a Verre host")

    private fun reportError(err: Throwable) {
        reportError(err.message ?: err.javaClass.simpleName)
    }

    private fun reportError(message: String) {
        _state.update { it.copy(bannerError = message) }
    }

    private fun registerNetworkCallback() {
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.registerDefaultNetworkCallback(connectivityCallback)
        }
    }

    private fun createNotificationChannels() {
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val isZh = isZhLocale()
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_APPROVALS,
                    if (isZh) "审批与提问确认" else "Approvals & Questions",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = if (isZh) "Agent 需要你批准权限或回答问题时立即提醒" else "Urgent alerts when an agent needs your approval or answer"
                    enableVibration(true)
                },
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERTS,
                    if (isZh) "对话完成与失败提醒" else "Completed & Failed Runs",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = if (isZh) "远程会话完成或出错时通知" else "Notifications when a remote conversation finishes or fails"
                },
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_MONITOR,
                    if (isZh) "后台连接状态" else "Background Connection",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    setShowBadge(false)
                    setSound(null, null)
                },
            )
        }
    }

    private fun postAlertNotification(alert: FfiLocalAlert) {
        val st = _state.value
        if (!st.notificationsEnabled) return
        val allowed = when (alert.kind) {
            FfiAlertKind.NEEDS_INPUT -> st.notifyApprovals
            FfiAlertKind.COMPLETED -> st.notifyCompleted
            FfiAlertKind.FAILED -> st.notifyFailed
        }
        if (!allowed) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val isZh = isZhLocale(st.appLanguage)
        val (channelId, priority, subtitle) = when (alert.kind) {
            FfiAlertKind.NEEDS_INPUT -> Triple(
                CHANNEL_APPROVALS,
                NotificationCompat.PRIORITY_HIGH,
                if (isZh) "需要你审批确认或回答问题" else "Waiting for approval or answer",
            )
            FfiAlertKind.COMPLETED -> Triple(
                CHANNEL_ALERTS,
                NotificationCompat.PRIORITY_DEFAULT,
                if (isZh) "对话已完成" else "Turn finished",
            )
            FfiAlertKind.FAILED -> Triple(
                CHANNEL_ALERTS,
                NotificationCompat.PRIORITY_HIGH,
                if (isZh) "会话执行失败" else "Run failed",
            )
        }
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_THREAD_ID, alert.threadId)
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            alert.threadId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            val notification = NotificationCompat.Builder(appContext, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(alert.title.ifBlank { alert.agentId })
                .setContentText(subtitle)
                .setPriority(priority)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(alert.threadId.hashCode(), notification)
        }
    }

    companion object {
        const val CHANNEL_APPROVALS = "verre_approvals"
        const val CHANNEL_ALERTS = "verre_alerts"
        const val CHANNEL_MONITOR = "verre_monitor"
        private const val MAX_CACHED_TIMELINES = 8
        private const val SMART_SAVER_IDLE_GRACE_MS = 45_000L
        private const val FOREGROUND_ONLY_GRACE_MS = 5_000L
    }
}
