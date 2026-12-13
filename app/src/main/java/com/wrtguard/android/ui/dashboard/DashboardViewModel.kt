package com.wrtguard.android.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wrtguard.android.R
import com.wrtguard.android.data.local.ProfileStorage
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.data.remote.dto.GroupDto
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.domain.model.ErrorType
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.domain.model.RouterProfile
import com.wrtguard.android.ui.common.UiMessage
import com.wrtguard.android.ui.common.toUiMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class DeviceFilter {
    ALL,
    CONTROLLED,
    BLOCKED,
    ONLINE,
}

data class DashboardUiState(
    val profiles: List<RouterProfile> = emptyList(),
    val activeProfile: RouterProfile? = null,
    val devices: List<DeviceDto> = emptyList(),
    val groups: List<GroupDto> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: DeviceFilter = DeviceFilter.ALL,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: UiMessage? = null,
    val busyRuleIds: Set<String> = emptySet(),
) {
    val filteredDevices: List<DeviceDto>
        get() {
            val q = searchQuery.trim().lowercase()
            return devices.filter { d ->
                val matchesFilter = when (selectedFilter) {
                    DeviceFilter.ALL -> true
                    DeviceFilter.CONTROLLED -> d.rules.isNotEmpty()
                    DeviceFilter.BLOCKED -> d.rules.any { it.blocking } ||
                        d.status in listOf("active_blocked", "schedule_blocked", "quota_exceeded", "emergency")
                    DeviceFilter.ONLINE -> d.online
                }
                val matchesQuery = q.isEmpty() ||
                    d.displayName.lowercase().contains(q) ||
                    d.hostname.lowercase().contains(q) ||
                    d.ip.lowercase().contains(q) ||
                    d.mac.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
        }

    val controlledCount: Int get() = devices.count { it.rules.isNotEmpty() }
    val onlineCount: Int get() = devices.count { it.online }
    val blockedCount: Int get() = devices.count { d -> d.rules.any { it.blocking } }
}

class DashboardViewModel(
    private val storage: ProfileStorage,
    private val repository: WrtGuardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<UiMessage>()
    val snackbarMessage: SharedFlow<UiMessage> = _snackbarMessage.asSharedFlow()

    private var pollingJob: Job? = null
    private var hasLoadedOnce: Boolean = false

    init {
        viewModelScope.launch {
            combine(storage.profiles, storage.activeProfileId) { profiles, activeId ->
                profiles to profiles.find { it.id == activeId }
            }.collect { (profiles, active) ->
                val changedProfile = _uiState.value.activeProfile?.id != active?.id
                _uiState.update { it.copy(profiles = profiles, activeProfile = active) }
                if (active != null && (changedProfile || !hasLoadedOnce)) {
                    hasLoadedOnce = true
                    refresh(showLoading = true)
                }
            }
        }

        viewModelScope.launch {
            storage.preferences.collect { prefs ->
                restartPolling(prefs.autoRefreshSeconds)
            }
        }
    }

    private fun restartPolling(intervalSec: Int) {
        pollingJob?.cancel()
        if (intervalSec <= 0) return
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(intervalSec * 1000L)
                if (storage.activeProfile() != null && !_uiState.value.isLoading) {
                    refresh(showLoading = false)
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterChange(filter: DeviceFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun switchProfile(profileId: String) {
        storage.setActiveProfile(profileId)
    }

    fun refresh(showLoading: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = showLoading && it.devices.isEmpty(),
                    isRefreshing = !showLoading || it.devices.isNotEmpty(),
                )
            }
            when (val res = repository.getDevices()) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            devices = res.data.devices,
                            groups = res.data.groups,
                            isLoading = false,
                            isRefreshing = false,
                            isOffline = false,
                            errorMessage = null,
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isOffline = res.type == ErrorType.UNREACHABLE || res.type == ErrorType.TIMEOUT,
                            errorMessage = res.toUiMessage(),
                        )
                    }
                }
            }
        }
    }

    fun toggleRuleMode(ruleId: String, mode: String, value: Boolean? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyRuleIds = it.busyRuleIds + ruleId) }
            when (val res = repository.toggleRule(ruleId, mode, value)) {
                is NetworkResult.Success -> {
                    refresh(showLoading = false)
                }
                is NetworkResult.Error -> {
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
            _uiState.update { it.copy(busyRuleIds = it.busyRuleIds - ruleId) }
        }
    }

    fun grantBonus(ruleId: String, minutes: Int) {
        if (minutes !in 1..1440) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyRuleIds = it.busyRuleIds + ruleId) }
            when (val res = repository.grantBonus(ruleId, minutes)) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.bonus_granted, listOf(minutes)))
                    refresh(showLoading = false)
                }
                is NetworkResult.Error -> {
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
            _uiState.update { it.copy(busyRuleIds = it.busyRuleIds - ruleId) }
        }
    }
}
