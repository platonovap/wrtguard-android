package com.wrtguard.android.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.wrtguard.android.domain.model.AppPreferences
import com.wrtguard.android.domain.model.RouterProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

interface ProfileStorage {
    val profiles: StateFlow<List<RouterProfile>>
    val activeProfileId: StateFlow<String?>
    val preferences: StateFlow<AppPreferences>

    fun activeProfile(): RouterProfile?
    fun saveProfile(profile: RouterProfile, setActive: Boolean = true)
    fun setActiveProfile(id: String)
    fun deleteProfile(id: String)
    fun updateActiveToken(profileId: String, token: String?, expiresAtMs: Long)
    fun updateTrustedCert(profileId: String, sha256: String)
    fun savePreferences(prefs: AppPreferences)
}

class EncryptedProfileStorage(
    context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true },
) : ProfileStorage {

    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private val _profiles = MutableStateFlow(loadProfiles())
    override val profiles: StateFlow<List<RouterProfile>> = _profiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow(loadActiveProfileId(_profiles.value))
    override val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

    private val _preferences = MutableStateFlow(loadPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    override fun activeProfile(): RouterProfile? {
        val id = _activeProfileId.value ?: return _profiles.value.firstOrNull()
        return _profiles.value.find { it.id == id } ?: _profiles.value.firstOrNull()
    }

    override fun saveProfile(profile: RouterProfile, setActive: Boolean) {
        val resolvedId = profile.id.ifBlank { UUID.randomUUID().toString() }
        val normalized = profile.copy(id = resolvedId)
        val current = _profiles.value.toMutableList()
        val idx = current.indexOfFirst { it.id == resolvedId }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(normalized)
        }
        persistProfiles(current)
        if (setActive || _activeProfileId.value == null) {
            setActiveProfile(resolvedId)
        }
    }

    override fun setActiveProfile(id: String) {
        if (_profiles.value.any { it.id == id }) {
            prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, id).apply()
            _activeProfileId.value = id
        }
    }

    override fun deleteProfile(id: String) {
        val updated = _profiles.value.filterNot { it.id == id }
        persistProfiles(updated)
        if (_activeProfileId.value == id) {
            val nextId = updated.firstOrNull()?.id
            prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, nextId).apply()
            _activeProfileId.value = nextId
        }
    }

    override fun updateActiveToken(profileId: String, token: String?, expiresAtMs: Long) {
        val current = _profiles.value.map { p ->
            if (p.id == profileId) {
                p.copy(cachedSessionToken = token, cachedSessionExpiresAtMs = expiresAtMs)
            } else {
                p
            }
        }
        persistProfiles(current)
    }

    override fun updateTrustedCert(profileId: String, sha256: String) {
        val current = _profiles.value.map { p ->
            if (p.id == profileId) {
                p.copy(trustSelfSigned = true, trustedCertSha256 = sha256)
            } else {
                p
            }
        }
        persistProfiles(current)
    }

    override fun savePreferences(prefs: AppPreferences) {
        this.prefs.edit().putString(KEY_PREFERENCES, json.encodeToString(prefs)).apply()
        _preferences.value = prefs
    }

    private fun persistProfiles(list: List<RouterProfile>) {
        prefs.edit().putString(KEY_PROFILES, json.encodeToString(list)).apply()
        _profiles.value = list
    }

    private fun loadProfiles(): List<RouterProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<RouterProfile>>(raw) }.getOrDefault(emptyList())
    }

    private fun loadActiveProfileId(profiles: List<RouterProfile>): String? {
        val stored = prefs.getString(KEY_ACTIVE_PROFILE_ID, null)
        return if (stored != null && profiles.any { it.id == stored }) stored else profiles.firstOrNull()?.id
    }

    private fun loadPreferences(): AppPreferences {
        val raw = prefs.getString(KEY_PREFERENCES, null) ?: return AppPreferences()
        return runCatching { json.decodeFromString<AppPreferences>(raw) }.getOrDefault(AppPreferences())
    }

    companion object {
        private const val PREFS_FILE = "wrtguard_secure_prefs"
        private const val KEY_PROFILES = "router_profiles"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_PREFERENCES = "app_preferences"

        @Suppress("DEPRECATION")
        private fun createEncryptedPrefs(context: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                PREFS_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }
    }
}
