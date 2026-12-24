package dev.verre.mobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class AppearanceMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppLanguage {
    SYSTEM,
    ZH_CN,
    EN_US,
}

enum class BackgroundPowerMode {
    SMART_SAVER,
    ALWAYS_CONNECTED,
    FOREGROUND_ONLY,
}

@Serializable
data class SavedHost(
    val origin: String,
    val label: String,
    val sessionToken: String,
    val isHttps: Boolean,
    val lastConnectedAt: Long = System.currentTimeMillis(),
    val customName: String? = null,
) {
    val displayName: String
        get() = customName?.trim()?.takeIf { it.isNotEmpty() } ?: label
}

@Serializable
data class ThreadDraft(
    val text: String = "",
    val files: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Stores paired remote Verre host credentials in Android Keystore-backed EncryptedSharedPreferences
 * and bounded per-thread composer drafts in local SharedPreferences.
 */
class HostStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences by lazy {
        createEncryptedPrefs()
    }

    private fun createEncryptedPrefs(): SharedPreferences {
        fun build(): SharedPreferences {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                appContext,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }
        return runCatching { build() }.getOrElse {
            // Recover cleanly if OEM Android 15 Keystore state becomes unreadable after an update.
            runCatching { appContext.deleteSharedPreferences(PREFS_NAME) }
            runCatching { build() }.getOrElse {
                appContext.getSharedPreferences(PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
            }
        }
    }

    private val draftPrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(DRAFT_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private var cachedHosts: List<SavedHost>? = null
    private var cachedActiveOrigin: String? = null
    private var activeOriginLoaded: Boolean = false
    private var cachedDrafts: MutableMap<String, ThreadDraft>? = null

    @Synchronized
    fun listHosts(): List<SavedHost> {
        cachedHosts?.let { return it }
        val raw = prefs.getString(KEY_HOSTS, null)
        val loaded = if (raw == null) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<SavedHost>>(raw) }
                .getOrDefault(emptyList())
                .sortedByDescending { it.lastConnectedAt }
        }
        cachedHosts = loaded
        return loaded
    }

    @Synchronized
    fun activeOrigin(): String? {
        if (!activeOriginLoaded) {
            cachedActiveOrigin = prefs.getString(KEY_ACTIVE_ORIGIN, null)
            activeOriginLoaded = true
        }
        return cachedActiveOrigin
    }

    @Synchronized
    fun activeHost(): SavedHost? {
        val hosts = listHosts()
        val origin = activeOrigin() ?: return hosts.firstOrNull()
        return hosts.firstOrNull { it.origin == origin } ?: hosts.firstOrNull()
    }

    @Synchronized
    fun upsertHost(host: SavedHost): List<SavedHost> {
        val currentList = listHosts()
        val previous = currentList.firstOrNull { it.origin == host.origin }
        val preservedCustomName = host.customName?.trim()?.ifEmpty { null }
            ?: previous?.customName?.trim()?.ifEmpty { null }
        val merged = host.copy(
            lastConnectedAt = System.currentTimeMillis(),
            customName = preservedCustomName,
        )
        val remaining = currentList.filterNot { it.origin == host.origin }
        val updated = listOf(merged) + remaining
        cachedHosts = updated
        cachedActiveOrigin = merged.origin
        activeOriginLoaded = true
        prefs.edit()
            .putString(KEY_HOSTS, json.encodeToString(updated))
            .putString(KEY_ACTIVE_ORIGIN, merged.origin)
            .apply()
        return updated
    }

    @Synchronized
    fun renameHost(origin: String, customName: String?): SavedHost? {
        val normalized = customName?.trim()?.ifEmpty { null }
        val currentList = listHosts()
        var renamed: SavedHost? = null
        val updated = currentList.map { host ->
            if (host.origin == origin) {
                host.copy(customName = normalized).also { renamed = it }
            } else {
                host
            }
        }
        if (renamed != null) {
            cachedHosts = updated
            prefs.edit()
                .putString(KEY_HOSTS, json.encodeToString(updated))
                .apply()
        }
        return renamed
    }

    @Synchronized
    fun setActiveOrigin(origin: String?) {
        cachedActiveOrigin = origin
        activeOriginLoaded = true
        prefs.edit().putString(KEY_ACTIVE_ORIGIN, origin).apply()
    }

    @Synchronized
    fun removeHost(origin: String) {
        val remaining = listHosts().filterNot { it.origin == origin }
        val currentActive = activeOrigin()
        val nextActive = if (currentActive == origin) remaining.firstOrNull()?.origin else currentActive
        cachedHosts = remaining
        cachedActiveOrigin = nextActive
        activeOriginLoaded = true
        prefs.edit()
            .putString(KEY_HOSTS, json.encodeToString(remaining))
            .putString(KEY_ACTIVE_ORIGIN, nextActive)
            .apply()
        clearDraftsForOrigin(origin)
    }

    fun backgroundMonitorEnabled(): Boolean = prefs.getBoolean(KEY_BG_MONITOR, false)

    fun setBackgroundMonitorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BG_MONITOR, enabled).apply()
    }

    fun backgroundPowerMode(): BackgroundPowerMode {
        val raw = draftPrefs.getString(KEY_POWER_MODE, null)
        if (raw != null) {
            return runCatching { BackgroundPowerMode.valueOf(raw) }.getOrDefault(BackgroundPowerMode.SMART_SAVER)
        }
        return if (backgroundMonitorEnabled()) {
            BackgroundPowerMode.ALWAYS_CONNECTED
        } else {
            BackgroundPowerMode.SMART_SAVER
        }
    }

    fun setBackgroundPowerMode(mode: BackgroundPowerMode) {
        draftPrefs.edit().putString(KEY_POWER_MODE, mode.name).apply()
        setBackgroundMonitorEnabled(mode == BackgroundPowerMode.ALWAYS_CONNECTED)
    }

    fun notificationsEnabled(): Boolean = draftPrefs.getBoolean(KEY_NOTIF_ENABLED, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        draftPrefs.edit().putBoolean(KEY_NOTIF_ENABLED, enabled).apply()
    }

    fun notifyApprovals(): Boolean = draftPrefs.getBoolean(KEY_NOTIFY_APPROVALS, true)

    fun setNotifyApprovals(enabled: Boolean) {
        draftPrefs.edit().putBoolean(KEY_NOTIFY_APPROVALS, enabled).apply()
    }

    fun notifyCompleted(): Boolean = draftPrefs.getBoolean(KEY_NOTIFY_COMPLETED, true)

    fun setNotifyCompleted(enabled: Boolean) {
        draftPrefs.edit().putBoolean(KEY_NOTIFY_COMPLETED, enabled).apply()
    }

    fun notifyFailed(): Boolean = draftPrefs.getBoolean(KEY_NOTIFY_FAILED, true)

    fun setNotifyFailed(enabled: Boolean) {
        draftPrefs.edit().putBoolean(KEY_NOTIFY_FAILED, enabled).apply()
    }

    fun hapticsEnabled(): Boolean = draftPrefs.getBoolean(KEY_HAPTICS, true)

    fun setHapticsEnabled(enabled: Boolean) {
        draftPrefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun appearanceMode(): AppearanceMode {
        val raw = draftPrefs.getString(KEY_APPEARANCE, null) ?: return AppearanceMode.SYSTEM
        return runCatching { AppearanceMode.valueOf(raw) }.getOrDefault(AppearanceMode.SYSTEM)
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        draftPrefs.edit().putString(KEY_APPEARANCE, mode.name).apply()
    }

    fun appLanguage(): AppLanguage {
        val raw = draftPrefs.getString(KEY_LANGUAGE, null) ?: return AppLanguage.SYSTEM
        return runCatching { AppLanguage.valueOf(raw) }.getOrDefault(AppLanguage.SYSTEM)
    }

    fun setAppLanguage(language: AppLanguage) {
        draftPrefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    @Synchronized
    fun getDraft(origin: String, threadId: String): ThreadDraft {
        val key = draftKey(origin, threadId)
        return loadDraftMap()[key] ?: ThreadDraft()
    }

    @Synchronized
    fun saveDraft(origin: String, threadId: String, text: String, files: List<String>) {
        val key = draftKey(origin, threadId)
        val map = loadDraftMap()
        if (text.isEmpty() && files.isEmpty()) {
            if (map.remove(key) != null) {
                persistDraftMap(map)
            }
            return
        }
        val dedupFiles = files.distinct()
        val existing = map[key]
        if (existing != null && existing.text == text && existing.files == dedupFiles) {
            return
        }
        map[key] = ThreadDraft(
            text = text,
            files = dedupFiles,
            updatedAt = System.currentTimeMillis(),
        )
        if (map.size > MAX_DRAFTS) {
            val trimmed = map.entries
                .sortedByDescending { it.value.updatedAt }
                .take(MAX_DRAFTS)
                .associateTo(LinkedHashMap()) { it.key to it.value }
            cachedDrafts = trimmed
            persistDraftMap(trimmed)
        } else {
            persistDraftMap(map)
        }
    }

    @Synchronized
    fun clearDraft(origin: String, threadId: String) {
        val key = draftKey(origin, threadId)
        val map = loadDraftMap()
        if (map.remove(key) != null) {
            persistDraftMap(map)
        }
    }

    @Synchronized
    private fun clearDraftsForOrigin(origin: String) {
        val prefix = "$origin::"
        val map = loadDraftMap()
        val removed = map.keys.removeAll { it.startsWith(prefix) }
        if (removed) {
            persistDraftMap(map)
        }
    }

    private fun draftKey(origin: String, threadId: String): String = "$origin::$threadId"

    private fun loadDraftMap(): MutableMap<String, ThreadDraft> {
        cachedDrafts?.let { return it }
        val raw = draftPrefs.getString(KEY_DRAFTS, null)
        val loaded = if (raw == null) {
            LinkedHashMap()
        } else {
            runCatching { json.decodeFromString<Map<String, ThreadDraft>>(raw) }
                .getOrDefault(emptyMap())
                .toMutableMap()
        }
        cachedDrafts = loaded
        return loaded
    }

    private fun persistDraftMap(map: Map<String, ThreadDraft>) {
        draftPrefs.edit()
            .putString(KEY_DRAFTS, json.encodeToString(map))
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "verre_secure_hosts"
        const val PREFS_FALLBACK_NAME = "verre_hosts_fallback"
        const val KEY_HOSTS = "hosts_v1"
        const val KEY_ACTIVE_ORIGIN = "active_origin"
        const val KEY_BG_MONITOR = "bg_monitor_enabled"
        const val DRAFT_PREFS_NAME = "verre_composer_drafts"
        const val KEY_DRAFTS = "drafts_v1"
        const val KEY_APPEARANCE = "appearance_mode_v1"
        const val KEY_LANGUAGE = "app_language_v1"
        const val KEY_POWER_MODE = "bg_power_mode_v1"
        const val KEY_NOTIF_ENABLED = "notifications_enabled_v1"
        const val KEY_NOTIFY_APPROVALS = "notify_approvals_v1"
        const val KEY_NOTIFY_COMPLETED = "notify_completed_v1"
        const val KEY_NOTIFY_FAILED = "notify_failed_v1"
        const val KEY_HAPTICS = "haptics_enabled_v1"
        const val MAX_DRAFTS = 50
    }
}
