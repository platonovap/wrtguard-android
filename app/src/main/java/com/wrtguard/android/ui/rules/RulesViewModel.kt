package com.wrtguard.android.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wrtguard.android.R
import com.wrtguard.android.core.validation.InputValidator
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.data.remote.dto.GroupDto
import com.wrtguard.android.data.remote.dto.GroupSaveRequestDto
import com.wrtguard.android.data.remote.dto.PresetApplyRequestDto
import com.wrtguard.android.data.remote.dto.PresetDto
import com.wrtguard.android.data.remote.dto.PresetSaveRequestDto
import com.wrtguard.android.data.remote.dto.RuleDto
import com.wrtguard.android.data.remote.dto.ScheduleDto
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.ui.common.UiMessage
import com.wrtguard.android.ui.common.toUiMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RuleDraft(
    val id: String? = null,
    val name: String = "",
    val enabled: Boolean = true,
    val paused: Boolean = false,
    val emergencyBlock: Boolean = false,
    val targetType: String = "hostname",
    val targets: List<String> = emptyList(),
    val ruleType: String = "preset",
    val domains: List<String> = emptyList(),
    val regexes: List<String> = emptyList(),
    val ips: List<String> = emptyList(),
    val ports: List<String> = emptyList(),
    val presets: List<String> = emptyList(),
    val schedules: List<ScheduleDto> = emptyList(),
    val dailyLimitMin: Int = 0,
    val dohBlock: Boolean = true,
    val dotBlock: Boolean = true,
    val quicBlock: String = "blocked",
) {
    fun toDto(): RuleDto = RuleDto(
        id = id,
        name = name.trim(),
        enabled = enabled,
        paused = paused,
        emergencyBlock = emergencyBlock,
        targetType = targetType,
        targets = targets,
        ruleType = ruleType,
        domains = domains,
        regexes = regexes,
        ips = ips,
        ports = ports,
        presets = presets,
        schedules = schedules,
        dailyLimitMin = dailyLimitMin,
        dohBlock = dohBlock,
        dotBlock = dotBlock,
        quicBlock = quicBlock,
    )

    companion object {
        fun fromDto(r: RuleDto) = RuleDraft(
            id = r.id,
            name = r.name,
            enabled = r.enabled,
            paused = r.paused,
            emergencyBlock = r.emergencyBlock,
            targetType = r.targetType,
            targets = r.targets,
            ruleType = r.ruleType,
            domains = r.domains,
            regexes = r.regexes,
            ips = r.ips,
            ports = r.ports,
            presets = r.presets,
            schedules = r.schedules,
            dailyLimitMin = r.dailyLimitMin,
            dohBlock = r.dohBlock,
            dotBlock = r.dotBlock,
            quicBlock = r.quicBlock,
        )
    }
}

data class RulesUiState(
    val rules: List<RuleDto> = emptyList(),
    val presets: List<PresetDto> = emptyList(),
    val devices: List<DeviceDto> = emptyList(),
    val groups: List<GroupDto> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: UiMessage? = null,
    val editorDraft: RuleDraft? = null,
    val editorValidationError: UiMessage? = null,
)

class RulesViewModel(
    private val repository: WrtGuardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RulesUiState())
    val uiState: StateFlow<RulesUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<UiMessage>()
    val snackbarMessage: SharedFlow<UiMessage> = _snackbarMessage.asSharedFlow()

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val rulesDef = async { repository.getRules() }
            val presetsDef = async { repository.getPresets() }
            val devicesDef = async { repository.getDevices() }

            val rulesRes = rulesDef.await()
            val presetsRes = presetsDef.await()
            val devicesRes = devicesDef.await()

            val firstErr = listOfNotNull(
                (rulesRes as? NetworkResult.Error)?.toUiMessage(),
                (presetsRes as? NetworkResult.Error)?.toUiMessage(),
                (devicesRes as? NetworkResult.Error)?.toUiMessage(),
            ).firstOrNull()

            _uiState.update { state ->
                state.copy(
                    rules = (rulesRes as? NetworkResult.Success)?.data?.rules ?: state.rules,
                    presets = (presetsRes as? NetworkResult.Success)?.data?.presets ?: state.presets,
                    devices = (devicesRes as? NetworkResult.Success)?.data?.devices ?: state.devices,
                    groups = (devicesRes as? NetworkResult.Success)?.data?.groups ?: state.groups,
                    isLoading = false,
                    errorMessage = firstErr,
                )
            }
        }
    }

    fun openNewRuleEditor(preselectedTargetType: String = "hostname", preselectedTargets: List<String> = emptyList()) {
        _uiState.update {
            it.copy(
                editorDraft = RuleDraft(
                    targetType = preselectedTargetType,
                    targets = preselectedTargets,
                ),
                editorValidationError = null,
            )
        }
    }

    fun openEditRuleEditor(rule: RuleDto) {
        _uiState.update {
            it.copy(
                editorDraft = RuleDraft.fromDto(rule),
                editorValidationError = null,
            )
        }
    }

    fun closeRuleEditor() {
        _uiState.update { it.copy(editorDraft = null, editorValidationError = null) }
    }

    fun updateDraft(transform: (RuleDraft) -> RuleDraft) {
        _uiState.update { state ->
            val current = state.editorDraft ?: return@update state
            state.copy(editorDraft = transform(current), editorValidationError = null)
        }
    }

    fun validateDraftLocally(draft: RuleDraft): UiMessage? {
        val name = draft.name.trim()
        if (name.isEmpty() || name.length > 80) {
            return UiMessage.Resource(R.string.val_rule_name)
        }
        if (draft.targets.isEmpty()) {
            return UiMessage.Resource(R.string.val_empty_targets)
        }
        when (draft.targetType) {
            "mac" -> for (t in draft.targets) {
                if (InputValidator.normalizeMac(t) == null) {
                    return UiMessage.Resource(R.string.val_invalid_mac, listOf(t))
                }
            }
            "ip" -> for (t in draft.targets) {
                if (InputValidator.normalizeIpOrCidr(t) == null) {
                    return UiMessage.Resource(R.string.val_invalid_ip, listOf(t))
                }
            }
        }
        for (d in draft.domains) {
            if (InputValidator.normalizeDomainOrUrl(d) == null) {
                return UiMessage.Resource(R.string.val_invalid_domain, listOf(d))
            }
        }
        for (r in draft.regexes) {
            when (val chk = InputValidator.checkRegexSafe(r)) {
                is InputValidator.RegexCheckResult.InvalidSyntax ->
                    return UiMessage.Resource(R.string.val_invalid_regex, listOf(r))
                is InputValidator.RegexCheckResult.UnsafeRedos ->
                    return UiMessage.Resource(R.string.val_redos_regex, listOf(r))
                is InputValidator.RegexCheckResult.Valid -> Unit
            }
        }
        for (ip in draft.ips) {
            if (InputValidator.normalizeIpOrCidr(ip) == null) {
                return UiMessage.Resource(R.string.val_invalid_ip, listOf(ip))
            }
        }
        for (p in draft.ports) {
            if (InputValidator.normalizePortSpec(p) == null) {
                return UiMessage.Resource(R.string.val_invalid_port, listOf(p))
            }
        }
        if (draft.ruleType != "full_block" &&
            draft.domains.isEmpty() &&
            draft.regexes.isEmpty() &&
            draft.ips.isEmpty() &&
            draft.ports.isEmpty() &&
            draft.presets.isEmpty()
        ) {
            return UiMessage.Resource(R.string.val_empty_content)
        }
        when (InputValidator.validateSchedules(draft.schedules)) {
            InputValidator.ScheduleValidationError.EMPTY_DAYS ->
                return UiMessage.Resource(R.string.val_schedule_days)
            InputValidator.ScheduleValidationError.EQUAL_TIMES ->
                return UiMessage.Resource(R.string.val_schedule_equal)
            InputValidator.ScheduleValidationError.INVALID_FORMAT ->
                return UiMessage.Resource(R.string.val_schedule_equal)
            InputValidator.ScheduleValidationError.OVERLAP ->
                return UiMessage.Resource(R.string.val_schedule_overlap)
            null -> Unit
        }
        if (draft.dailyLimitMin !in 0..1440) {
            return UiMessage.Resource(R.string.val_daily_limit)
        }
        return null
    }

    fun saveEditorRule() {
        val draft = _uiState.value.editorDraft ?: return
        val localError = validateDraftLocally(draft)
        if (localError != null) {
            _uiState.update { it.copy(editorValidationError = localError) }
            return
        }

        val normalizedDto = draft.copy(
            domains = draft.domains.mapNotNull(InputValidator::normalizeDomainOrUrl),
            ips = draft.ips.mapNotNull(InputValidator::normalizeIpOrCidr),
            ports = draft.ports.mapNotNull(InputValidator::normalizePortSpec),
            targets = when (draft.targetType) {
                "mac" -> draft.targets.mapNotNull(InputValidator::normalizeMac)
                "ip" -> draft.targets.mapNotNull(InputValidator::normalizeIpOrCidr)
                else -> draft.targets.map(String::trim).filter(String::isNotEmpty)
            },
        ).toDto()

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, editorValidationError = null) }
            val valRes = repository.validateRule(normalizedDto)
            if (valRes is NetworkResult.Error) {
                _uiState.update {
                    it.copy(isSaving = false, editorValidationError = valRes.toUiMessage())
                }
                return@launch
            }

            val saveRes = if (normalizedDto.id.isNullOrBlank()) {
                repository.createRule(normalizedDto)
            } else {
                repository.updateRule(normalizedDto.id, normalizedDto)
            }
            when (saveRes) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, editorDraft = null) }
                    _snackbarMessage.emit(UiMessage.Resource(R.string.rule_saved))
                    refresh()
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(isSaving = false, editorValidationError = saveRes.toUiMessage())
                    }
                }
            }
        }
    }

    fun toggleRule(ruleId: String, mode: String, value: Boolean? = null) {
        viewModelScope.launch {
            when (val res = repository.toggleRule(ruleId, mode, value)) {
                is NetworkResult.Success -> refresh()
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            when (val res = repository.deleteRule(ruleId)) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.rule_deleted))
                    refresh()
                }
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }

    fun applyPreset(presetId: String, targetType: String, targets: List<String>) {
        if (targets.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val res = repository.applyPreset(
                PresetApplyRequestDto(
                    presetId = presetId,
                    targetType = targetType,
                    targets = targets,
                ),
            )
            _uiState.update { it.copy(isSaving = false) }
            when (res) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.preset_applied))
                    refresh()
                }
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }

    fun savePreset(request: PresetSaveRequestDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val res = repository.savePreset(request)
            _uiState.update { it.copy(isSaving = false) }
            when (res) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.rule_saved))
                    refresh()
                }
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }

    fun saveGroup(id: String?, name: String, members: List<String>) {
        if (name.isBlank() || members.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val res = repository.saveGroup(
                GroupSaveRequestDto(id = id, name = name.trim(), members = members),
            )
            _uiState.update { it.copy(isSaving = false) }
            when (res) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.group_saved))
                    refresh()
                }
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }

    fun deleteGroup(id: String) {
        viewModelScope.launch {
            when (val res = repository.deleteGroup(id)) {
                is NetworkResult.Success -> {
                    _snackbarMessage.emit(UiMessage.Resource(R.string.group_deleted))
                    refresh()
                }
                is NetworkResult.Error -> _snackbarMessage.emit(res.toUiMessage())
            }
        }
    }
}
