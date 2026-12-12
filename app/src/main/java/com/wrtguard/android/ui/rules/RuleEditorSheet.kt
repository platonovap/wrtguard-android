package com.wrtguard.android.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wrtguard.android.R
import com.wrtguard.android.core.validation.InputValidator
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.data.remote.dto.GroupDto
import com.wrtguard.android.data.remote.dto.PresetDto
import com.wrtguard.android.data.remote.dto.ScheduleDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuleEditorDialog(
    draft: RuleDraft,
    devices: List<DeviceDto>,
    groups: List<GroupDto>,
    presets: List<PresetDto>,
    isSaving: Boolean,
    validationError: String?,
    onDraftChange: ((RuleDraft) -> RuleDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var manualTargetInput by rememberSaveable { mutableStateOf("") }
    var targetSearch by rememberSaveable { mutableStateOf("") }
    var domainInput by rememberSaveable { mutableStateOf("") }
    var regexInput by rememberSaveable { mutableStateOf("") }
    var ipInput by rememberSaveable { mutableStateOf("") }
    var portInput by rememberSaveable { mutableStateOf("") }
    var inlineFieldError by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddSchedule by rememberSaveable { mutableStateOf(false) }

    if (showAddSchedule) {
        AddScheduleDialog(
            onDismiss = { showAddSchedule = false },
            onAdd = { newSchedule ->
                onDraftChange { it.copy(schedules = it.schedules + newSchedule) }
                showAddSchedule = false
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (draft.id == null) R.string.new_rule else R.string.edit_rule,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                },
                actions = {
                    TextButton(onClick = onSave, enabled = !isSaving) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.save))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val activeError = validationError ?: inlineFieldError
            if (activeError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = activeError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            OutlinedTextField(
                value = draft.name,
                onValueChange = { v -> onDraftChange { it.copy(name = v.take(80)) } },
                label = { Text(stringResource(R.string.rule_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.rule_enabled), style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = draft.enabled,
                    onCheckedChange = { enabled -> onDraftChange { it.copy(enabled = enabled) } },
                )
            }

            HorizontalDivider()

            // Target type & targets
            Text(stringResource(R.string.target_type), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "hostname" to R.string.target_hostname,
                    "mac" to R.string.target_mac,
                    "ip" to R.string.target_ip,
                    "group" to R.string.target_group,
                ).forEach { (typeKey, labelRes) ->
                    FilterChip(
                        selected = draft.targetType == typeKey,
                        onClick = {
                            onDraftChange { it.copy(targetType = typeKey, targets = emptyList()) }
                            inlineFieldError = null
                        },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }

            Text(stringResource(R.string.select_targets), style = MaterialTheme.typography.labelLarge)
            if (draft.targetType == "group") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { grp ->
                        val selected = grp.id in draft.targets
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onDraftChange {
                                    val next = if (selected) it.targets - grp.id else it.targets + grp.id
                                    it.copy(targets = next)
                                }
                            },
                            label = { Text(grp.name) },
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = targetSearch,
                    onValueChange = { targetSearch = it },
                    placeholder = { Text(stringResource(R.string.search_devices_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val query = targetSearch.trim().lowercase()
                val matchingDevices = devices.filter { d ->
                    query.isEmpty() ||
                        d.displayName.lowercase().contains(query) ||
                        d.hostname.lowercase().contains(query) ||
                        d.ip.lowercase().contains(query) ||
                        d.mac.lowercase().contains(query)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    matchingDevices.forEach { dev ->
                        val targetValue = when (draft.targetType) {
                            "mac" -> dev.mac
                            "ip" -> dev.ip
                            else -> dev.hostname.ifBlank { dev.ip.ifBlank { dev.mac } }
                        }
                        if (targetValue.isNotBlank()) {
                            val label = buildString {
                                append(dev.displayName.ifBlank { targetValue })
                                if (dev.displayName != targetValue) append(" ($targetValue)")
                            }
                            val selected = targetValue in draft.targets
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onDraftChange {
                                        val next = if (selected) {
                                            it.targets - targetValue
                                        } else {
                                            (it.targets + targetValue).distinct()
                                        }
                                        it.copy(targets = next)
                                    }
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                // Manual target entry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = manualTargetInput,
                        onValueChange = { manualTargetInput = it; inlineFieldError = null },
                        placeholder = { Text(stringResource(R.string.manual_target_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val raw = manualTargetInput.trim()
                            if (raw.isEmpty()) return@Button
                            val normalized = when (draft.targetType) {
                                "mac" -> InputValidator.normalizeMac(raw).also {
                                    if (it == null) inlineFieldError = context.getString(R.string.val_invalid_mac, raw)
                                }
                                "ip" -> InputValidator.normalizeIpOrCidr(raw).also {
                                    if (it == null) inlineFieldError = context.getString(R.string.val_invalid_ip, raw)
                                }
                                else -> raw
                            }
                            if (normalized != null) {
                                onDraftChange { it.copy(targets = (it.targets + normalized).distinct()) }
                                manualTargetInput = ""
                                inlineFieldError = null
                            }
                        },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                    }
                }
            }

            if (draft.targets.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    draft.targets.forEach { t ->
                        InputChip(
                            selected = true,
                            onClick = { onDraftChange { it.copy(targets = it.targets - t) } },
                            label = { Text(t) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        )
                    }
                }
            }

            HorizontalDivider()

            // Rule Type
            Text(stringResource(R.string.rule_type), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "preset" to R.string.rule_type_preset,
                    "domain" to R.string.rule_type_domain,
                    "regex" to R.string.rule_type_regex,
                    "ip_port" to R.string.rule_type_ip_port,
                    "full_block" to R.string.rule_type_full,
                ).forEach { (rType, labelRes) ->
                    FilterChip(
                        selected = draft.ruleType == rType,
                        onClick = { onDraftChange { it.copy(ruleType = rType) } },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }

            if (draft.ruleType == "preset") {
                Text(stringResource(R.string.select_presets), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.filter { it.kind == "category" || !it.builtin }.forEach { preset ->
                        val selected = preset.id in draft.presets
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onDraftChange {
                                    val next = if (selected) it.presets - preset.id else it.presets + preset.id
                                    it.copy(presets = next)
                                }
                            },
                            label = { Text(preset.name.ifBlank { preset.id }) },
                        )
                    }
                }
            }

            if (draft.ruleType == "domain" || draft.ruleType == "preset") {
                ChipInputSection(
                    title = stringResource(R.string.rule_type_domain),
                    hint = stringResource(R.string.domains_hint),
                    input = domainInput,
                    onInputChange = { domainInput = it; inlineFieldError = null },
                    items = draft.domains,
                    onAdd = { raw ->
                        val norm = InputValidator.normalizeDomainOrUrl(raw)
                        if (norm == null) {
                            inlineFieldError = context.getString(R.string.val_invalid_domain, raw)
                            false
                        } else {
                            onDraftChange { it.copy(domains = (it.domains + norm).distinct()) }
                            true
                        }
                    },
                    onRemove = { item -> onDraftChange { it.copy(domains = it.domains - item) } },
                )
            }

            if (draft.ruleType == "regex" || draft.ruleType == "preset") {
                ChipInputSection(
                    title = stringResource(R.string.rule_type_regex),
                    hint = stringResource(R.string.regexes_hint),
                    input = regexInput,
                    onInputChange = { regexInput = it; inlineFieldError = null },
                    items = draft.regexes,
                    onAdd = { raw ->
                        when (val chk = InputValidator.checkRegexSafe(raw)) {
                            is InputValidator.RegexCheckResult.Valid -> {
                                onDraftChange { it.copy(regexes = (it.regexes + chk.pattern).distinct()) }
                                true
                            }
                            is InputValidator.RegexCheckResult.InvalidSyntax -> {
                                inlineFieldError = context.getString(R.string.val_invalid_regex, raw)
                                false
                            }
                            is InputValidator.RegexCheckResult.UnsafeRedos -> {
                                inlineFieldError = context.getString(R.string.val_redos_regex, raw)
                                false
                            }
                        }
                    },
                    onRemove = { item -> onDraftChange { it.copy(regexes = it.regexes - item) } },
                )
            }

            if (draft.ruleType == "ip_port" || draft.ruleType == "preset") {
                ChipInputSection(
                    title = "IP / CIDR",
                    hint = stringResource(R.string.ips_hint),
                    input = ipInput,
                    onInputChange = { ipInput = it; inlineFieldError = null },
                    items = draft.ips,
                    onAdd = { raw ->
                        val norm = InputValidator.normalizeIpOrCidr(raw)
                        if (norm == null) {
                            inlineFieldError = context.getString(R.string.val_invalid_ip, raw)
                            false
                        } else {
                            onDraftChange { it.copy(ips = (it.ips + norm).distinct()) }
                            true
                        }
                    },
                    onRemove = { item -> onDraftChange { it.copy(ips = it.ips - item) } },
                )
                ChipInputSection(
                    title = stringResource(R.string.router_port),
                    hint = stringResource(R.string.ports_hint),
                    input = portInput,
                    onInputChange = { portInput = it; inlineFieldError = null },
                    items = draft.ports,
                    onAdd = { raw ->
                        val norm = InputValidator.normalizePortSpec(raw)
                        if (norm == null) {
                            inlineFieldError = context.getString(R.string.val_invalid_port, raw)
                            false
                        } else {
                            onDraftChange { it.copy(ports = (it.ports + norm).distinct()) }
                            true
                        }
                    },
                    onRemove = { item -> onDraftChange { it.copy(ports = it.ports - item) } },
                )
            }

            HorizontalDivider()

            // Schedules
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.schedules_title), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { showAddSchedule = true }) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.add_schedule))
                }
            }

            draft.schedules.forEachIndexed { idx, sched ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val daysText = sched.days.sorted().joinToString(", ") { dayShortLabel(it, context) }
                        Text(
                            text = "$daysText • ${sched.start}–${sched.end}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                onDraftChange {
                                    it.copy(schedules = it.schedules.filterIndexed { i, _ -> i != idx })
                                }
                            },
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            }

            HorizontalDivider()

            // Daily Limit (Hours + Minutes)
            Text(stringResource(R.string.daily_limit_title), style = MaterialTheme.typography.titleSmall)
            val hours = draft.dailyLimitMin / 60
            val mins = draft.dailyLimitMin % 60
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = hours.toString(),
                    onValueChange = { raw ->
                        val h = (raw.filter(Char::isDigit).toIntOrNull() ?: 0).coerceIn(0, 24)
                        val total = (h * 60 + mins).coerceAtMost(1440)
                        onDraftChange { it.copy(dailyLimitMin = total) }
                    },
                    label = { Text(stringResource(R.string.daily_limit_hours)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = mins.toString(),
                    onValueChange = { raw ->
                        val m = (raw.filter(Char::isDigit).toIntOrNull() ?: 0).coerceIn(0, 59)
                        val total = (hours * 60 + m).coerceAtMost(1440)
                        onDraftChange { it.copy(dailyLimitMin = total) }
                    },
                    label = { Text(stringResource(R.string.daily_limit_minutes)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(R.string.daily_limit_unlimited),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider()

            // Anti-bypass settings
            Text(stringResource(R.string.anti_bypass_title), style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.block_doh), modifier = Modifier.weight(1f))
                Switch(
                    checked = draft.dohBlock,
                    onCheckedChange = { v -> onDraftChange { it.copy(dohBlock = v) } },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.block_dot), modifier = Modifier.weight(1f))
                Switch(
                    checked = draft.dotBlock,
                    onCheckedChange = { v -> onDraftChange { it.copy(dotBlock = v) } },
                )
            }
            Text(stringResource(R.string.quic_policy), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "blocked" to R.string.quic_blocked,
                    "all" to R.string.quic_all,
                    "off" to R.string.quic_off,
                ).forEach { (qVal, labelRes) ->
                    FilterChip(
                        selected = draft.quicBlock == qVal,
                        onClick = { onDraftChange { it.copy(quicBlock = qVal) } },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipInputSection(
    title: String,
    hint: String,
    input: String,
    onInputChange: (String) -> Unit,
    items: List<String>,
    onAdd: (String) -> Boolean,
    onRemove: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = { Text(hint) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty() && onAdd(trimmed)) {
                        onInputChange("")
                    }
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
            }
        }
        if (items.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { item ->
                    InputChip(
                        selected = true,
                        onClick = { onRemove(item) },
                        label = { Text(item) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddScheduleDialog(
    onDismiss: () -> Unit,
    onAdd: (ScheduleDto) -> Unit,
) {
    var selectedDays by rememberSaveable { mutableStateOf(listOf(1, 2, 3, 4, 5)) }
    var startHour by rememberSaveable { mutableStateOf(21) }
    var startMin by rememberSaveable { mutableStateOf(30) }
    var endHour by rememberSaveable { mutableStateOf(7) }
    var endMin by rememberSaveable { mutableStateOf(0) }
    var pickingStart by rememberSaveable { mutableStateOf<Boolean?>(null) }

    val context = LocalContext.current

    if (pickingStart != null) {
        val isStart = pickingStart!!
        val pickerState = rememberTimePickerState(
            initialHour = if (isStart) startHour else endHour,
            initialMinute = if (isStart) startMin else endMin,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { pickingStart = null },
            title = {
                Text(stringResource(if (isStart) R.string.schedule_start else R.string.schedule_end))
            },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(onClick = {
                    if (isStart) {
                        startHour = pickerState.hour
                        startMin = pickerState.minute
                    } else {
                        endHour = pickerState.hour
                        endMin = pickerState.minute
                    }
                    pickingStart = null
                }) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    val startStr = "%02d:%02d".format(startHour, startMin)
    val endStr = "%02d:%02d".format(endHour, endMin)
    val isValid = selectedDays.isNotEmpty() && startStr != endStr

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_schedule)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.schedule_days), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        val active = day in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active) selectedDays - day else (selectedDays + day).sorted()
                            },
                            label = { Text(dayShortLabel(day, context)) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.schedule_start), style = MaterialTheme.typography.labelSmall)
                            Text(startStr, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingStart = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.schedule_end), style = MaterialTheme.typography.labelSmall)
                            Text(endStr, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                onClick = {
                    onAdd(ScheduleDto(days = selectedDays, start = startStr, end = endStr))
                },
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

fun dayShortLabel(day: Int, context: android.content.Context): String {
    return when (day) {
        1 -> context.getString(R.string.day_1)
        2 -> context.getString(R.string.day_2)
        3 -> context.getString(R.string.day_3)
        4 -> context.getString(R.string.day_4)
        5 -> context.getString(R.string.day_5)
        6 -> context.getString(R.string.day_6)
        7 -> context.getString(R.string.day_7)
        else -> day.toString()
    }
}
