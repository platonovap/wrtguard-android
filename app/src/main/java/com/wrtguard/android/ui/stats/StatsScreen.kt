package com.wrtguard.android.ui.stats

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wrtguard.android.R
import com.wrtguard.android.ui.common.formatDuration
import com.wrtguard.android.ui.components.OfflineBanner
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: StatsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var deviceMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg.resolve(context))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState()
        Dialog(
            onDismissRequest = { showDatePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showDatePicker = false }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                        }
                        Text(
                            text = stringResource(R.string.stats_custom_dates),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TextButton(
                            enabled = pickerState.selectedStartDateMillis != null,
                            onClick = {
                                val fmt = DateTimeFormatter.ISO_LOCAL_DATE
                                val startMillis = pickerState.selectedStartDateMillis ?: return@TextButton
                                val endMillis = pickerState.selectedEndDateMillis ?: startMillis
                                val from = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate().format(fmt)
                                val to = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate().format(fmt)
                                showDatePicker = false
                                viewModel.onCustomDatesChange(from, to)
                            },
                        ) {
                            Text(stringResource(R.string.apply), maxLines = 1, softWrap = false)
                        }
                    }
                    DateRangePicker(
                        state = pickerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        ClearStatsDialog(
            selectedDevice = state.selectedDevice ?: state.byDevice.firstOrNull()?.first,
            onDismiss = { showClearDialog = false },
            onConfirm = { mode, dev, days, resetQuotas ->
                showClearDialog = false
                viewModel.clearStats(mode, dev, days, resetQuotas)
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
                actions = {
                    IconButton(
                        onClick = viewModel::flushStats,
                        enabled = !state.isFlushing && !state.isLoading,
                    ) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = stringResource(R.string.stats_flush),
                        )
                    }
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.stats_clear),
                        )
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.errorMessage != null) {
                item {
                    OfflineBanner(
                        message = state.errorMessage!!.resolve(context),
                        onRetry = viewModel::refresh,
                    )
                }
            }

            // Date filter row
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.dateFilter == StatsDateFilter.TODAY,
                        onClick = { viewModel.onDateFilterChange(StatsDateFilter.TODAY) },
                        label = { Text(stringResource(R.string.stats_today)) },
                    )
                    FilterChip(
                        selected = state.dateFilter == StatsDateFilter.YESTERDAY,
                        onClick = { viewModel.onDateFilterChange(StatsDateFilter.YESTERDAY) },
                        label = { Text(stringResource(R.string.stats_yesterday)) },
                    )
                    FilterChip(
                        selected = state.dateFilter == StatsDateFilter.LAST_7_DAYS,
                        onClick = { viewModel.onDateFilterChange(StatsDateFilter.LAST_7_DAYS) },
                        label = { Text(stringResource(R.string.stats_7days)) },
                    )
                    FilterChip(
                        selected = state.dateFilter == StatsDateFilter.ALL,
                        onClick = { viewModel.onDateFilterChange(StatsDateFilter.ALL) },
                        label = { Text(stringResource(R.string.stats_all_time)) },
                    )
                    FilterChip(
                        selected = state.dateFilter == StatsDateFilter.CUSTOM,
                        onClick = { showDatePicker = true },
                        label = {
                            val txt = if (state.dateFilter == StatsDateFilter.CUSTOM) {
                                "${state.customDateFrom}..${state.customDateTo}"
                            } else {
                                stringResource(R.string.stats_custom_dates)
                            }
                            Text(txt)
                        },
                    )
                }
            }

            // Device + Service filters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { deviceMenuExpanded = true },
                            modifier = Modifier.widthIn(max = 180.dp),
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = state.selectedDevice ?: stringResource(R.string.all_devices),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DropdownMenu(
                            expanded = deviceMenuExpanded,
                            onDismissRequest = { deviceMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.all_devices)) },
                                onClick = {
                                    deviceMenuExpanded = false
                                    viewModel.onDeviceFilterChange(null)
                                },
                            )
                            val devNames = (state.devices.map { it.displayName } + state.byDevice.map { it.first })
                                .filter { it.isNotBlank() }
                                .distinct()
                            devNames.forEach { dName ->
                                DropdownMenuItem(
                                    text = { Text(dName) },
                                    onClick = {
                                        deviceMenuExpanded = false
                                        viewModel.onDeviceFilterChange(dName)
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.serviceQuery,
                        onValueChange = viewModel::onServiceQueryChange,
                        placeholder = { Text(stringResource(R.string.search)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.isLoading && state.rows.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (state.rows.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = stringResource(R.string.stats_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                // Total summary
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(
                                R.string.stats_total,
                                formatDuration(state.totalSeconds, context),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                // Distribution by Service
                if (state.byService.isNotEmpty()) {
                    item {
                        DistributionCard(
                            title = stringResource(R.string.stats_by_service),
                            entries = state.byService,
                            totalSeconds = state.totalSeconds,
                        )
                    }
                }

                // Distribution by Device
                if (state.byDevice.isNotEmpty()) {
                    item {
                        DistributionCard(
                            title = stringResource(R.string.stats_by_device),
                            entries = state.byDevice,
                            totalSeconds = state.totalSeconds,
                        )
                    }
                }

                // Activity log rows
                item {
                    Text(
                        text = stringResource(R.string.stats_activity_log),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(state.rows) { row ->
                    val displayDate = formatIsoDateToDisplay(row.date)
                    val dur = formatDuration(row.seconds, context)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "$displayDate — ${row.device} — ${row.service}: $dur",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DistributionCard(
    title: String,
    entries: List<Pair<String, Long>>,
    totalSeconds: Long,
) {
    val context = LocalContext.current
    val denom = totalSeconds.coerceAtLeast(1L).toFloat()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            entries.forEach { (label, sec) ->
                val frac = (sec.toFloat() / denom).coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${formatDuration(sec, context)} ($pct%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ClearStatsDialog(
    selectedDevice: String?,
    onDismiss: () -> Unit,
    onConfirm: (mode: String, device: String?, days: Int?, resetQuotas: Boolean) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf("all") }
    var deviceName by rememberSaveable { mutableStateOf(selectedDevice ?: "") }
    var daysStr by rememberSaveable { mutableStateOf("30") }
    var resetQuotas by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stats_clear)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == "all", onClick = { mode = "all" })
                    Text(stringResource(R.string.stats_clear_all))
                }
                if (mode == "all") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = resetQuotas, onCheckedChange = { resetQuotas = it })
                        Text(stringResource(R.string.stats_reset_quotas), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == "device", onClick = { mode = "device" })
                    Text(stringResource(R.string.stats_clear_device))
                }
                if (mode == "device") {
                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        label = { Text(stringResource(R.string.target_hostname)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == "older_than", onClick = { mode = "older_than" })
                    Text(stringResource(R.string.stats_clear_older))
                }
                if (mode == "older_than") {
                    OutlinedTextField(
                        value = daysStr,
                        onValueChange = { daysStr = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.stats_days_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            val valid = when (mode) {
                "device" -> deviceName.isNotBlank()
                "older_than" -> (daysStr.toIntOrNull() ?: -1) >= 0
                else -> true
            }
            Button(
                enabled = valid,
                onClick = {
                    onConfirm(
                        mode,
                        deviceName.trim().ifEmpty { null },
                        daysStr.toIntOrNull(),
                        resetQuotas,
                    )
                },
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

fun formatIsoDateToDisplay(iso: String): String {
    val parts = iso.split('-')
    return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else iso
}
