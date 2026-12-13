package com.wrtguard.android.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wrtguard.android.R
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.data.remote.dto.GroupDto
import com.wrtguard.android.data.remote.dto.PresetDto
import com.wrtguard.android.data.remote.dto.PresetSaveRequestDto
import com.wrtguard.android.data.remote.dto.RuleDto
import com.wrtguard.android.ui.components.OfflineBanner
import com.wrtguard.android.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesAndPresetsScreen(
    viewModel: RulesViewModel,
    initialTab: Int = 0,
    preselectedApplyDevice: DeviceDto? = null,
    onConsumePreselectedApply: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var deleteConfirmRule by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) }
    var applyPresetTarget by remember { mutableStateOf<PresetDto?>(null) }
    var editingPreset by remember { mutableStateOf<PresetDto?>(null) }
    var showCreatePreset by rememberSaveable { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<GroupDto?>(null) }
    var showCreateGroup by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg.resolve(context))
        }
    }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    // Full-screen edge-to-edge Rule Editor Dialog
    state.editorDraft?.let { draft ->
        Dialog(
            onDismissRequest = viewModel::closeRuleEditor,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            RuleEditorDialog(
                draft = draft,
                devices = state.devices,
                groups = state.groups,
                presets = state.presets,
                isSaving = state.isSaving,
                validationError = state.editorValidationError?.resolve(context),
                onDraftChange = viewModel::updateDraft,
                onSave = viewModel::saveEditorRule,
                onDismiss = viewModel::closeRuleEditor,
            )
        }
    }

    deleteConfirmRule?.let { (id, name) ->
        AlertDialog(
            onDismissRequest = { deleteConfirmRule = null },
            title = { Text(stringResource(R.string.delete_rule_confirm_title)) },
            text = { Text(stringResource(R.string.delete_rule_confirm_msg, name)) },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteRule(id)
                    deleteConfirmRule = null
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmRule = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    applyPresetTarget?.let { preset ->
        ApplyPresetDialog(
            preset = preset,
            devices = state.devices,
            groups = state.groups,
            defaultDevice = preselectedApplyDevice,
            onDismiss = {
                applyPresetTarget = null
                onConsumePreselectedApply()
            },
            onApply = { targetType, targets ->
                viewModel.applyPreset(preset.id, targetType, targets)
                applyPresetTarget = null
                onConsumePreselectedApply()
            },
        )
    }

    if (showCreatePreset || editingPreset != null) {
        EditPresetDialog(
            preset = editingPreset,
            onDismiss = {
                showCreatePreset = false
                editingPreset = null
            },
            onSave = { req ->
                viewModel.savePreset(req)
                showCreatePreset = false
                editingPreset = null
            },
        )
    }

    if (showCreateGroup || editingGroup != null) {
        EditGroupDialog(
            group = editingGroup,
            devices = state.devices,
            onDismiss = {
                showCreateGroup = false
                editingGroup = null
            },
            onSave = { id, name, members ->
                viewModel.saveGroup(id, name, members)
                showCreateGroup = false
                editingGroup = null
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_rules)) },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> viewModel.openNewRuleEditor()
                        1 -> showCreatePreset = true
                        2 -> showCreateGroup = true
                    }
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.tab_rules), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.tab_presets), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.tab_groups), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            if (state.isLoading && state.rules.isEmpty() && state.presets.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 -> RulesListTab(
                        rules = state.rules,
                        errorMessage = state.errorMessage?.resolve(context),
                        onRetry = viewModel::refresh,
                        onToggle = { id, enabled -> viewModel.toggleRule(id, "enabled", enabled) },
                        onEdit = viewModel::openEditRuleEditor,
                        onDelete = { rule ->
                            rule.id?.let { deleteConfirmRule = it to rule.name }
                        },
                    )
                    1 -> PresetsListTab(
                        presets = state.presets,
                        preselectedDevice = preselectedApplyDevice,
                        onApplyPreset = { preset ->
                            if (preselectedApplyDevice != null) {
                                val target = preselectedApplyDevice.hostname
                                    .ifBlank { preselectedApplyDevice.ip.ifBlank { preselectedApplyDevice.mac } }
                                val targetType = when {
                                    preselectedApplyDevice.hostname.isNotBlank() -> "hostname"
                                    preselectedApplyDevice.ip.isNotBlank() -> "ip"
                                    else -> "mac"
                                }
                                viewModel.applyPreset(preset.id, targetType, listOf(target))
                                onConsumePreselectedApply()
                            } else {
                                applyPresetTarget = preset
                            }
                        },
                        onEditPreset = { editingPreset = it },
                    )
                    2 -> GroupsListTab(
                        groups = state.groups,
                        onEditGroup = { editingGroup = it },
                        onDeleteGroup = viewModel::deleteGroup,
                    )
                }
            }
        }
    }
}

@Composable
private fun RulesListTab(
    rules: List<RuleDto>,
    errorMessage: String?,
    onRetry: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onEdit: (RuleDto) -> Unit,
    onDelete: (RuleDto) -> Unit,
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (errorMessage != null) {
            item { OfflineBanner(message = errorMessage, onRetry = onRetry) }
        }
        if (rules.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.no_rules),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(rules, key = { it.id ?: it.name }) { rule ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${rule.targetType}: ${rule.targets.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            StatusBadge(
                                status = rule.state?.status ?: if (rule.enabled) "allowed" else "disabled",
                                bonusRemainingSec = rule.state?.bonusRemainingSec ?: 0L,
                            )
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { enabled ->
                                    rule.id?.let { onToggle(it, enabled) }
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val details = buildList {
                                add(rule.ruleType)
                                if (rule.dailyLimitMin > 0) add("${rule.dailyLimitMin}m/d")
                                if (rule.schedules.isNotEmpty()) add("${rule.schedules.size} sched")
                            }.joinToString(" • ")
                            Text(
                                text = details,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row {
                                IconButton(onClick = { onEdit(rule) }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                                }
                                IconButton(onClick = { onDelete(rule) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun PresetsListTab(
    presets: List<PresetDto>,
    preselectedDevice: DeviceDto?,
    onApplyPreset: (PresetDto) -> Unit,
    onEditPreset: (PresetDto) -> Unit,
) {
    val scenarios = presets.filter { it.kind == "scenario" }
    val categories = presets.filter { it.kind == "category" && it.builtin }
    val custom = presets.filter { !it.builtin }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (preselectedDevice != null) {
            item {
                Text(
                    text = "${stringResource(R.string.apply_to_device)}: ${preselectedDevice.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (scenarios.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.preset_scenarios),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(scenarios, key = { it.id }) { p ->
                PresetCard(p, canEdit = false, onApply = { onApplyPreset(p) }, onEdit = {})
            }
        }

        if (categories.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.preset_categories),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(categories, key = { it.id }) { p ->
                PresetCard(p, canEdit = true, onApply = { onApplyPreset(p) }, onEdit = { onEditPreset(p) })
            }
        }

        if (custom.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.preset_custom),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(custom, key = { it.id }) { p ->
                PresetCard(p, canEdit = true, onApply = { onApplyPreset(p) }, onEdit = { onEditPreset(p) })
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun PresetCard(
    preset: PresetDto,
    canEdit: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = preset.name.ifBlank { preset.id },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (preset.description.isNotBlank()) {
                Text(
                    text = preset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onApply,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.apply_to_device),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (canEdit) {
                    OutlinedIconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupsListTab(
    groups: List<GroupDto>,
    onEditGroup: (GroupDto) -> Unit,
    onDeleteGroup: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (groups.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.no_groups),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(groups, key = { it.id }) { grp ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = grp.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = grp.members.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onEditGroup(grp) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        IconButton(onClick = { onDeleteGroup(grp.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplyPresetDialog(
    preset: PresetDto,
    devices: List<DeviceDto>,
    groups: List<GroupDto>,
    defaultDevice: DeviceDto?,
    onDismiss: () -> Unit,
    onApply: (String, List<String>) -> Unit,
) {
    var targetType by rememberSaveable { mutableStateOf("hostname") }
    var selectedTargets by rememberSaveable {
        mutableStateOf(
            defaultDevice?.let { listOf(it.hostname.ifBlank { it.ip.ifBlank { it.mac } }) }
                ?: emptyList(),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(preset.name.ifBlank { preset.id }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetType == "hostname",
                        onClick = { targetType = "hostname"; selectedTargets = emptyList() },
                        label = { Text(stringResource(R.string.target_hostname)) },
                    )
                    FilterChip(
                        selected = targetType == "group",
                        onClick = { targetType = "group"; selectedTargets = emptyList() },
                        label = { Text(stringResource(R.string.target_group)) },
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (targetType == "group") {
                        groups.forEach { g ->
                            val sel = g.id in selectedTargets
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    selectedTargets = if (sel) selectedTargets - g.id else selectedTargets + g.id
                                },
                                label = { Text(g.name) },
                            )
                        }
                    } else {
                        devices.forEach { d ->
                            val v = d.hostname.ifBlank { d.ip.ifBlank { d.mac } }
                            val sel = v in selectedTargets
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    selectedTargets = if (sel) selectedTargets - v else selectedTargets + v
                                },
                                label = { Text(d.displayName.ifBlank { v }) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedTargets.isNotEmpty(),
                onClick = { onApply(targetType, selectedTargets) },
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun EditPresetDialog(
    preset: PresetDto?,
    onDismiss: () -> Unit,
    onSave: (PresetSaveRequestDto) -> Unit,
) {
    var nameRu by rememberSaveable { mutableStateOf(preset?.nameRu ?: "") }
    var nameEn by rememberSaveable { mutableStateOf(preset?.nameEn ?: "") }
    var domainsText by rememberSaveable { mutableStateOf(preset?.domains?.joinToString("\n") ?: "") }
    var regexesText by rememberSaveable { mutableStateOf(preset?.regexes?.joinToString("\n") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (preset == null) R.string.create_preset else R.string.edit_preset))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameRu,
                    onValueChange = { nameRu = it },
                    label = { Text(stringResource(R.string.preset_name_ru)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text(stringResource(R.string.preset_name_en)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = domainsText,
                    onValueChange = { domainsText = it },
                    label = { Text(stringResource(R.string.rule_type_domain)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = regexesText,
                    onValueChange = { regexesText = it },
                    label = { Text(stringResource(R.string.rule_type_regex)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = nameRu.isNotBlank() || nameEn.isNotBlank(),
                onClick = {
                    val domains = domainsText.lines().map(String::trim).filter(String::isNotEmpty)
                    val regexes = regexesText.lines().map(String::trim).filter(String::isNotEmpty)
                    onSave(
                        PresetSaveRequestDto(
                            id = preset?.id,
                            nameRu = nameRu.trim().ifEmpty { null },
                            nameEn = nameEn.trim().ifEmpty { null },
                            domains = domains,
                            regexes = regexes,
                        ),
                    )
                },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditGroupDialog(
    group: GroupDto?,
    devices: List<DeviceDto>,
    onDismiss: () -> Unit,
    onSave: (String?, String, List<String>) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(group?.name ?: "") }
    var members by rememberSaveable { mutableStateOf(group?.members ?: emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_group)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.group_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.group_members), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { dev ->
                        val target = dev.hostname.ifBlank { dev.mac }
                        val sel = target in members
                        FilterChip(
                            selected = sel,
                            onClick = {
                                members = if (sel) members - target else members + target
                            },
                            label = { Text(dev.displayName.ifBlank { target }) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && members.isNotEmpty(),
                onClick = { onSave(group?.id, name.trim(), members) },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
