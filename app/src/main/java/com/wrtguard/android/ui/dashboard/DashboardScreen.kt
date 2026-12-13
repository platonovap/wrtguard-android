package com.wrtguard.android.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wrtguard.android.R
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.data.remote.dto.DeviceRuleSummaryDto
import com.wrtguard.android.ui.components.CustomBonusDialog
import com.wrtguard.android.ui.components.OfflineBanner
import com.wrtguard.android.ui.components.QuotaProgressBlock
import com.wrtguard.android.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddRuleForDevice: (DeviceDto) -> Unit,
    onApplyPresetForDevice: (DeviceDto) -> Unit,
    onAddNewRouter: () -> Unit,
    onOpenRuleEditor: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()

    var bonusTargetRuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var profileMenuOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg.resolve(context))
        }
    }

    bonusTargetRuleId?.let { ruleId ->
        CustomBonusDialog(
            onDismiss = { bonusTargetRuleId = null },
            onConfirm = { mins ->
                bonusTargetRuleId = null
                viewModel.grantBonus(ruleId, mins)
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dashboard_title)) },
                actions = {
                    if (state.profiles.isNotEmpty()) {
                        Box {
                            AssistChip(
                                onClick = { profileMenuOpen = true },
                                label = {
                                    Text(
                                        text = state.activeProfile?.name ?: "",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Router,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                            DropdownMenu(
                                expanded = profileMenuOpen,
                                onDismissRequest = { profileMenuOpen = false },
                            ) {
                                state.profiles.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${p.name} (${p.host})") },
                                        onClick = {
                                            profileMenuOpen = false
                                            viewModel.switchProfile(p.id)
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.add_router)) },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    onClick = {
                                        profileMenuOpen = false
                                        onAddNewRouter()
                                    },
                                )
                            }
                        }
                    }
                    IconButton(onClick = { viewModel.refresh(showLoading = false) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.refresh),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                state.devices.firstOrNull()?.let(onAddRuleForDevice)
            }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_rule))
            }
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refresh(showLoading = false) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isLoading && state.devices.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val filtered = state.filteredDevices
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 330.dp),
                    state = gridState,
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (state.errorMessage != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            OfflineBanner(
                                message = state.errorMessage!!.resolve(context),
                                onRetry = { viewModel.refresh(showLoading = true) },
                            )
                        }
                    }

                    // Summary metrics strip
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SummaryPill(stringResource(R.string.summary_controlled, state.controlledCount))
                            SummaryPill(stringResource(R.string.summary_online, state.onlineCount))
                            SummaryPill(
                                text = stringResource(R.string.summary_blocked, state.blockedCount),
                                highlightError = state.blockedCount > 0,
                            )
                        }
                    }

                    // Search & Filter chips
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::onSearchQueryChange,
                                placeholder = { Text(stringResource(R.string.search_devices_hint)) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = null)
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = state.selectedFilter == DeviceFilter.ALL,
                                    onClick = { viewModel.onFilterChange(DeviceFilter.ALL) },
                                    label = { Text(stringResource(R.string.filter_all)) },
                                )
                                FilterChip(
                                    selected = state.selectedFilter == DeviceFilter.CONTROLLED,
                                    onClick = { viewModel.onFilterChange(DeviceFilter.CONTROLLED) },
                                    label = { Text(stringResource(R.string.filter_controlled)) },
                                )
                                FilterChip(
                                    selected = state.selectedFilter == DeviceFilter.BLOCKED,
                                    onClick = { viewModel.onFilterChange(DeviceFilter.BLOCKED) },
                                    label = { Text(stringResource(R.string.filter_blocked)) },
                                )
                                FilterChip(
                                    selected = state.selectedFilter == DeviceFilter.ONLINE,
                                    onClick = { viewModel.onFilterChange(DeviceFilter.ONLINE) },
                                    label = { Text(stringResource(R.string.filter_online)) },
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp),
                                )
                                Text(
                                    text = stringResource(R.string.no_devices),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.mac.ifBlank { it.displayName } }) { device ->
                            DeviceCard(
                                device = device,
                                busyRuleIds = state.busyRuleIds,
                                onToggleEnabled = { ruleId, enabled ->
                                    viewModel.toggleRuleMode(ruleId, "enabled", enabled)
                                },
                                onTogglePause = { ruleId, paused ->
                                    viewModel.toggleRuleMode(ruleId, "paused", paused)
                                },
                                onToggleEmergency = { ruleId, emergency ->
                                    viewModel.toggleRuleMode(ruleId, "emergency_block", emergency)
                                },
                                onGrantBonus = { ruleId, mins ->
                                    viewModel.grantBonus(ruleId, mins)
                                },
                                onOpenCustomBonus = { ruleId ->
                                    bonusTargetRuleId = ruleId
                                },
                                onAddRule = { onAddRuleForDevice(device) },
                                onApplyPreset = { onApplyPresetForDevice(device) },
                                onOpenRule = onOpenRuleEditor,
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(text: String, highlightError: Boolean = false) {
    androidx.compose.material3.Surface(
        color = if (highlightError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        shape = RoundedCornerShape(20.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlightError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceCard(
    device: DeviceDto,
    busyRuleIds: Set<String>,
    onToggleEnabled: (String, Boolean) -> Unit,
    onTogglePause: (String, Boolean) -> Unit,
    onToggleEmergency: (String, Boolean) -> Unit,
    onGrantBonus: (String, Int) -> Unit,
    onOpenCustomBonus: (String) -> Unit,
    onAddRule: () -> Unit,
    onApplyPreset: () -> Unit,
    onOpenRule: (String) -> Unit,
) {
    val primaryRule = device.rules.firstOrNull()
    val bonusSec = device.rules.maxOfOrNull { it.bonusRemainingSec } ?: 0L

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header: online indicator + device name + overall status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (device.online) Color(0xFF2E7D32) else Color(0xFF9E9E9E)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.displayName.ifBlank { device.hostname.ifBlank { device.mac } },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildString {
                        if (device.ip.isNotBlank()) append(device.ip)
                        if (device.mac.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(device.mac)
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                StatusBadge(
                    status = device.status,
                    bonusRemainingSec = bonusSec,
                )
            }

            if (device.rules.isEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilledTonalButton(onClick = onApplyPreset) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.apply_preset_for_device),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    OutlinedButton(onClick = onAddRule) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.add_rule_for_device),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            } else {
                device.rules.forEachIndexed { idx, rule ->
                    if (idx > 0) HorizontalDivider()
                    DeviceRuleRow(
                        rule = rule,
                        isBusy = rule.id in busyRuleIds,
                        onToggleEnabled = { onToggleEnabled(rule.id, it) },
                        onTogglePause = { onTogglePause(rule.id, it) },
                        onToggleEmergency = { onToggleEmergency(rule.id, it) },
                        onGrantBonus = { mins -> onGrantBonus(rule.id, mins) },
                        onOpenCustomBonus = { onOpenCustomBonus(rule.id) },
                        onOpenRule = { onOpenRule(rule.id) },
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(onClick = onApplyPreset) {
                        Text(
                            text = stringResource(R.string.apply_preset_for_device),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    TextButton(onClick = onAddRule) {
                        Text(
                            text = stringResource(R.string.add_rule_for_device),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceRuleRow(
    rule: DeviceRuleSummaryDto,
    isBusy: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onToggleEmergency: (Boolean) -> Unit,
    onGrantBonus: (Int) -> Unit,
    onOpenCustomBonus: () -> Unit,
    onOpenRule: () -> Unit,
) {
    val isEmergency = rule.status == "emergency"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = onOpenRule,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            StatusBadge(status = rule.status, bonusRemainingSec = rule.bonusRemainingSec)
            Switch(
                checked = rule.enabled,
                enabled = !isBusy,
                onCheckedChange = onToggleEnabled,
            )
        }

        QuotaProgressBlock(
            usedSec = rule.usedSec,
            limitSec = rule.limitSec,
            remainingSec = rule.remainingSec,
            bonusRemainingSec = rule.bonusRemainingSec,
            blocking = rule.blocking,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilledTonalButton(
                onClick = { onGrantBonus(30) },
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(stringResource(R.string.bonus_30m), maxLines = 1, softWrap = false)
            }
            FilledTonalButton(
                onClick = { onGrantBonus(60) },
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(stringResource(R.string.bonus_1h), maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onOpenCustomBonus,
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Default.MoreTime, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.bonus_custom), maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { onTogglePause(!rule.paused) },
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = if (rule.paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        if (rule.paused) R.string.resume_rules_action else R.string.pause_rules_action,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            OutlinedButton(
                onClick = { onToggleEmergency(!isEmergency) },
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = null,
                    tint = if (isEmergency) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        if (isEmergency) R.string.emergency_unblock_action else R.string.emergency_block_action,
                    ),
                    color = if (isEmergency) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
