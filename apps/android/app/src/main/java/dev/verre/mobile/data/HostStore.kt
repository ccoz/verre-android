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
)

/**
 * Stores paired remote Verre host credentials in Android Keystore-backed EncryptedSharedPreferences.
 * Credentials never leave the device except when authenticating to their matching host.
 */
class HostStore(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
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
        val existing = listHosts().filterNot { it.origin == host.origin }
        val updated = listOf(host.copy(lastConnectedAt = System.currentTimeMillis())) + existing
        prefs.edit()
            .putString(KEY_HOSTS, json.encodeToString(updated))
            .putString(KEY_ACTIVE_ORIGIN, host.origin)
            .apply()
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
    }

    fun backgroundMonitorEnabled(): Boolean = prefs.getBoolean(KEY_BG_MONITOR, false)

    fun setBackgroundMonitorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BG_MONITOR, enabled).apply()
    }

    private companion object {
        const val PREFS_NAME = "verre_secure_hosts"
        const val KEY_HOSTS = "hosts_v1"
        const val KEY_ACTIVE_ORIGIN = "active_origin"
        const val KEY_BG_MONITOR = "bg_monitor_enabled"
    }
}
