package dev.verre.mobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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
) {
    val isEmpty: Boolean
        get() = text.isEmpty() && files.isEmpty()
}

/**
 * Stores paired remote Verre host credentials in Android Keystore-backed EncryptedSharedPreferences
 * and bounded per-thread composer drafts in local SharedPreferences.
 */
class HostStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val draftPrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(DRAFT_PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun listHosts(): List<SavedHost> {
        val raw = prefs.getString(KEY_HOSTS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<SavedHost>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.lastConnectedAt }
    }

    fun activeOrigin(): String? = prefs.getString(KEY_ACTIVE_ORIGIN, null)

    fun activeHost(): SavedHost? {
        val origin = activeOrigin() ?: return listHosts().firstOrNull()
        return listHosts().firstOrNull { it.origin == origin } ?: listHosts().firstOrNull()
    }

    fun upsertHost(host: SavedHost) {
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
        prefs.edit()
            .putString(KEY_HOSTS, json.encodeToString(updated))
            .putString(KEY_ACTIVE_ORIGIN, merged.origin)
            .apply()
    }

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
            prefs.edit()
                .putString(KEY_HOSTS, json.encodeToString(updated))
                .apply()
        }
        return renamed
    }

    fun setActiveOrigin(origin: String?) {
        prefs.edit().putString(KEY_ACTIVE_ORIGIN, origin).apply()
    }

    fun removeHost(origin: String) {
        val remaining = listHosts().filterNot { it.origin == origin }
        val nextActive = if (activeOrigin() == origin) remaining.firstOrNull()?.origin else activeOrigin()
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

    @Synchronized
    fun getDraft(origin: String, threadId: String): ThreadDraft {
        val key = draftKey(origin, threadId)
        return loadDraftMap()[key] ?: ThreadDraft()
    }

    @Synchronized
    fun saveDraft(origin: String, threadId: String, text: String, files: List<String>) {
        val key = draftKey(origin, threadId)
        val map = loadDraftMap().toMutableMap()
        if (text.isEmpty() && files.isEmpty()) {
            if (map.remove(key) != null) {
                persistDraftMap(map)
            }
            return
        }
        map[key] = ThreadDraft(
            text = text,
            files = files.distinct(),
            updatedAt = System.currentTimeMillis(),
        )
        if (map.size > MAX_DRAFTS) {
            val trimmed = map.entries
                .sortedByDescending { it.value.updatedAt }
                .take(MAX_DRAFTS)
                .associate { it.key to it.value }
            persistDraftMap(trimmed)
        } else {
            persistDraftMap(map)
        }
    }

    @Synchronized
    fun clearDraft(origin: String, threadId: String) {
        val key = draftKey(origin, threadId)
        val map = loadDraftMap().toMutableMap()
        if (map.remove(key) != null) {
            persistDraftMap(map)
        }
    }

    @Synchronized
    private fun clearDraftsForOrigin(origin: String) {
        val prefix = "$origin::"
        val map = loadDraftMap()
        val filtered = map.filterKeys { !it.startsWith(prefix) }
        if (filtered.size != map.size) {
            persistDraftMap(filtered)
        }
    }

    private fun draftKey(origin: String, threadId: String): String = "$origin::$threadId"

    private fun loadDraftMap(): Map<String, ThreadDraft> {
        val raw = draftPrefs.getString(KEY_DRAFTS, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, ThreadDraft>>(raw) }
            .getOrDefault(emptyMap())
    }

    private fun persistDraftMap(map: Map<String, ThreadDraft>) {
        draftPrefs.edit()
            .putString(KEY_DRAFTS, json.encodeToString(map))
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "verre_secure_hosts"
        const val KEY_HOSTS = "hosts_v1"
        const val KEY_ACTIVE_ORIGIN = "active_origin"
        const val KEY_BG_MONITOR = "bg_monitor_enabled"
        const val DRAFT_PREFS_NAME = "verre_composer_drafts"
        const val KEY_DRAFTS = "drafts_v1"
        const val MAX_DRAFTS = 50
    }
}
