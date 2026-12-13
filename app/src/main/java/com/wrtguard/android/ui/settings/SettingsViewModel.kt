package com.wrtguard.android.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wrtguard.android.BuildConfig
import com.wrtguard.android.R
import com.wrtguard.android.data.local.ProfileStorage
import com.wrtguard.android.data.remote.dto.GitHubReleaseDto
import com.wrtguard.android.data.remote.dto.LogsResponseDto
import com.wrtguard.android.data.remote.dto.SystemSettingsUpdateDto
import com.wrtguard.android.data.remote.dto.SystemStatusResponseDto
import com.wrtguard.android.data.remote.dto.UpdateCheckResponseDto
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.domain.model.AppLanguage
import com.wrtguard.android.domain.model.AppPreferences
import com.wrtguard.android.domain.model.AppThemeMode
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.domain.model.RouterProfile
import com.wrtguard.android.ui.common.UiMessage
import com.wrtguard.android.ui.common.toUiMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UpdateSourceMode {
    DIRECT,
    MIRROR,
    PROXY,
}

data class SettingsUiState(
    val profiles: List<RouterProfile> = emptyList(),
    val activeProfile: RouterProfile? = null,
    val preferences: AppPreferences = AppPreferences(),
    val systemStatus: SystemStatusResponseDto? = null,
    val isLoadingStatus: Boolean = false,
    val isSavingRouterSettings: Boolean = false,
    val updateSourceMode: UpdateSourceMode = UpdateSourceMode.MIRROR,
    val mirrorUrl: String = RouterProfile.DEFAULT_MIRROR_URL,
    val proxyUrl: String = "",
    val isCheckingRouterUpdate: Boolean = false,
    val isApplyingRouterUpdate: Boolean = false,
    val routerUpdateCheck: UpdateCheckResponseDto? = null,
    val routerUpdateStartedLog: String? = null,
    val isCheckingAppUpdate: Boolean = false,
    val appUpdateRelease: GitHubReleaseDto? = null,
    val appUpdateAvailable: Boolean? = null,
    val logs: LogsResponseDto? = null,
    val isLoadingLogs: Boolean = false,
    val isClearingLogs: Boolean = false,
    val logsError: UiMessage? = null,
    val logsLinesLimit: Int = 200,
    val logsLevelFilter: String? = null,
)

class SettingsViewModel(
    private val storage: ProfileStorage,
    private val repository: WrtGuardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<UiMessage>()
    val snackbarMessage: SharedFlow<UiMessage> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                storage.profiles,
                storage.activeProfileId,
                storage.preferences,
            ) { profiles, activeId, prefs ->
                Triple(profiles, profiles.find { it.id == activeId }, prefs)
            }.collect { (profiles, active, prefs) ->
                _uiState.update {
                    it.copy(
                        profiles = profiles,
                        activeProfile = active,
                        preferences = prefs,
                        mirrorUrl = prefs.updateMirrorUrl,
                        proxyUrl = prefs.updateProxyUrl,
                    )
                }
            }
        }
    }

    fun refreshSystemStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStatus = true) }
            when (val res = repository.getSystemStatus()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isLoadingStatus = false, systemStatus = res.data) }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoadingStatus = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }

    fun selectProfile(id: String) {
        storage.setActiveProfile(id)
        refreshSystemStatus()
    }

    fun deleteProfile(id: String) {
        storage.deleteProfile(id)
    }

    fun setThemeMode(mode: AppThemeMode) {
        val updated = _uiState.value.preferences.copy(themeMode = mode)
        storage.savePreferences(updated)
    }

    fun setLanguage(lang: AppLanguage) {
        val updated = _uiState.value.preferences.copy(language = lang)
        storage.savePreferences(updated)
        val locales = if (lang.tag == null) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(lang.tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun setAutoRefreshSeconds(seconds: Int) {
        val updated = _uiState.value.preferences.copy(autoRefreshSeconds = seconds)
        storage.savePreferences(updated)
    }

    fun updateRouterSettings(update: SystemSettingsUpdateDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRouterSettings = true) }
            when (val res = repository.updateSystemSettings(update)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isSavingRouterSettings = false, systemStatus = res.data) }
                    _snackbarMessage.emit(UiMessage.Resource(R.string.router_settings_saved))
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isSavingRouterSettings = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }

    fun onUpdateSourceModeChange(mode: UpdateSourceMode) {
        _uiState.update { it.copy(updateSourceMode = mode) }
    }

    fun onMirrorUrlChange(url: String) {
        _uiState.update { it.copy(mirrorUrl = url) }
        storage.savePreferences(_uiState.value.preferences.copy(updateMirrorUrl = url))
    }

    fun onProxyUrlChange(url: String) {
        _uiState.update { it.copy(proxyUrl = url) }
        storage.savePreferences(_uiState.value.preferences.copy(updateProxyUrl = url))
    }

    private fun effectiveMirrorAndProxy(): Pair<String, String> {
        val state = _uiState.value
        return when (state.updateSourceMode) {
            UpdateSourceMode.DIRECT -> "" to ""
            UpdateSourceMode.MIRROR -> state.mirrorUrl.trim() to ""
            UpdateSourceMode.PROXY -> "" to state.proxyUrl.trim()
        }
    }

    fun checkRouterUpdate() {
        val (mirror, proxy) = effectiveMirrorAndProxy()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingRouterUpdate = true,
                    routerUpdateCheck = null,
                    routerUpdateStartedLog = null,
                )
            }
            when (val res = repository.checkRouterUpdate(mirror, proxy)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isCheckingRouterUpdate = false, routerUpdateCheck = res.data) }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isCheckingRouterUpdate = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }

    fun applyRouterUpdate() {
        val (mirror, proxy) = effectiveMirrorAndProxy()
        val targetVersion = _uiState.value.routerUpdateCheck?.latestVersion?.takeIf { it.isNotBlank() } ?: ""
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingRouterUpdate = true) }
            when (val res = repository.applyRouterUpdate(mirror, proxy, targetVersion)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isApplyingRouterUpdate = false,
                            routerUpdateStartedLog = res.data.logPath,
                        )
                    }
                    _snackbarMessage.emit(
                        UiMessage.Resource(R.string.router_update_started, listOf(res.data.logPath)),
                    )
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isApplyingRouterUpdate = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }

    fun checkAppUpdate() {
        val mirror = if (_uiState.value.updateSourceMode == UpdateSourceMode.MIRROR) {
            _uiState.value.mirrorUrl.trim()
        } else {
            ""
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAppUpdate = true, appUpdateAvailable = null) }
            when (val res = repository.checkAndroidAppUpdate(mirror)) {
                is NetworkResult.Success -> {
                    val latestTag = res.data.tagName.removePrefix("v").trim()
                    val current = BuildConfig.VERSION_NAME.substringBefore('-').trim()
                    val hasUpdate = latestTag.isNotEmpty() && compareSemVer(latestTag, current) > 0
                    _uiState.update {
                        it.copy(
                            isCheckingAppUpdate = false,
                            appUpdateRelease = res.data,
                            appUpdateAvailable = hasUpdate,
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isCheckingAppUpdate = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }

    fun loadLogs(
        lines: Int = _uiState.value.logsLinesLimit,
        level: String? = _uiState.value.logsLevelFilter,
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingLogs = true,
                    logsError = null,
                    logsLinesLimit = lines,
                    logsLevelFilter = level,
                )
            }
            when (val res = repository.getLogs(lines = lines, level = level)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingLogs = false,
                            logs = res.data,
                            logsError = null,
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingLogs = false,
                            logsError = res.toUiMessage(),
                        )
                    }
                }
            }
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingLogs = true) }
            when (val res = repository.clearLogs()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isClearingLogs = false) }
                    _snackbarMessage.emit(UiMessage.Resource(R.string.logs_cleared))
                    loadLogs()
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isClearingLogs = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }

    companion object {
        fun compareSemVer(a: String, b: String): Int {
            val pa = a.split('.').map { it.toIntOrNull() ?: 0 }
            val pb = b.split('.').map { it.toIntOrNull() ?: 0 }
            val max = maxOf(pa.size, pb.size)
            for (i in 0 until max) {
                val va = pa.getOrElse(i) { 0 }
                val vb = pb.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }
    }
}
