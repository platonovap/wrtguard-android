package com.wrtguard.android.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wrtguard.android.R
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.data.remote.dto.StatsClearRequestDto
import com.wrtguard.android.data.remote.dto.StatsRowDto
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.ui.common.UiMessage
import com.wrtguard.android.ui.common.toUiMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class StatsDateFilter {
    TODAY,
    YESTERDAY,
    LAST_7_DAYS,
    ALL,
    CUSTOM,
}

data class StatsUiState(
    val dateFilter: StatsDateFilter = StatsDateFilter.TODAY,
    val customDateFrom: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val customDateTo: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val selectedDevice: String? = null,
    val serviceQuery: String = "",
    val devices: List<DeviceDto> = emptyList(),
    val totalSeconds: Long = 0L,
    val rows: List<StatsRowDto> = emptyList(),
    val byService: List<Pair<String, Long>> = emptyList(),
    val byDevice: List<Pair<String, Long>> = emptyList(),
    val isLoading: Boolean = false,
    val isFlushing: Boolean = false,
    val errorMessage: UiMessage? = null,
)

class StatsViewModel(
    private val repository: WrtGuardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<UiMessage>()
    val snackbarMessage: SharedFlow<UiMessage> = _snackbarMessage.asSharedFlow()

    fun refresh() {
        val state = _uiState.value
        val today = LocalDate.now()
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
        val (from, to) = when (state.dateFilter) {
            StatsDateFilter.TODAY -> today.format(fmt) to today.format(fmt)
            StatsDateFilter.YESTERDAY -> {
                val y = today.minusDays(1).format(fmt)
                y to y
            }
            StatsDateFilter.LAST_7_DAYS -> today.minusDays(6).format(fmt) to today.format(fmt)
            StatsDateFilter.ALL -> null to null
            StatsDateFilter.CUSTOM -> state.customDateFrom.ifBlank { null } to state.customDateTo.ifBlank { null }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val devRes = repository.getDevices()
            if (devRes is NetworkResult.Success) {
                _uiState.update { it.copy(devices = devRes.data.devices) }
            }
            when (
                val res = repository.getStats(
                    dateFrom = from,
                    dateTo = to,
                    device = state.selectedDevice?.takeIf { it.isNotBlank() },
                    service = state.serviceQuery.trim().takeIf { it.isNotBlank() },
                )
            ) {
                is NetworkResult.Success -> {
                    val data = res.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            totalSeconds = data.totalSeconds,
                            rows = data.rows,
                            byService = data.byService.entries
                                .sortedByDescending { e -> e.value }
                                .map { e -> e.key to e.value },
                            byDevice = data.byDevice.entries
                                .sortedByDescending { e -> e.value }
                                .map { e -> e.key to e.value },
                            errorMessage = null,
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = res.toUiMessage())
                    }
                }
            }
        }
    }

    fun onDateFilterChange(filter: StatsDateFilter) {
        _uiState.update { it.copy(dateFilter = filter) }
        if (filter != StatsDateFilter.CUSTOM) {
            refresh()
        }
    }

    fun onCustomDatesChange(from: String, to: String) {
        _uiState.update {
            it.copy(dateFilter = StatsDateFilter.CUSTOM, customDateFrom = from, customDateTo = to)
        }
        refresh()
    }

    fun onDeviceFilterChange(device: String?) {
        _uiState.update { it.copy(selectedDevice = device) }
        refresh()
    }

    fun onServiceQueryChange(query: String) {
        _uiState.update { it.copy(serviceQuery = query) }
    }

    fun clearStats(mode: String, device: String? = null, days: Int? = null, resetQuotas: Boolean = false) {
        viewModelScope.launch {
            val req = StatsClearRequestDto(
                mode = mode,
                resetQuotas = if (mode == "all") resetQuotas else null,
                device = if (mode == "device") device else null,
                days = if (mode == "older_than") days else null,
            )
            when (val res = repository.clearStats(req)) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.stats_cleared))
                    refresh()
                }
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }

    fun flushStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFlushing = true) }
            when (val res = repository.flushStats()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isFlushing = false) }
                    _snackbarMessage.emit(UiMessage.Resource(R.string.stats_flushed))
                    refresh()
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isFlushing = false) }
                    _snackbarMessage.emit(res.toUiMessage())
                }
            }
        }
    }
}
