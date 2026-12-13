package com.wrtguard.android.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wrtguard.android.BuildConfig
import com.wrtguard.android.R
import com.wrtguard.android.data.remote.dto.SystemSettingsUpdateDto
import com.wrtguard.android.domain.model.AppLanguage
import com.wrtguard.android.domain.model.AppThemeMode
import com.wrtguard.android.ui.components.OfflineBanner

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onAddRouter: () -> Unit,
    onEditRouter: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var showLogsDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshSystemStatus()
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg.resolve(context))
        }
    }

    if (showLogsDialog) {
        LogsViewerDialog(
            state = state,
            onDismiss = { showLogsDialog = false },
            onRefresh = { viewModel.loadLogs() },
            onSelectLevel = { lvl -> viewModel.loadLogs(level = lvl) },
            onSelectLines = { cnt -> viewModel.loadLogs(lines = cnt) },
            onClearLogs = viewModel::clearLogs,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                actions = {
                    IconButton(onClick = viewModel::refreshSystemStatus) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Router Profiles
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.section_router_profile),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = onAddRouter,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.add),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        state.profiles.forEach { profile ->
                            val isActive = profile.id == state.activeProfile?.id
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = isActive,
                                    onClick = { viewModel.selectProfile(profile.id) },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${profile.protocol.name.lowercase()}://${profile.host}:${profile.port}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onEditRouter(profile.id) }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_router))
                                }
                                if (state.profiles.size > 1) {
                                    IconButton(onClick = { viewModel.deleteProfile(profile.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.delete_router),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Router Environment Info
            state.systemStatus?.let { status ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.router_env_status),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.env_wrtguard_ver, status.version),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(
                                    R.string.env_openwrt,
                                    status.openwrt.distribRelease,
                                    status.openwrt.distribArch,
                                    status.openwrt.pkgMgr,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            EnvStatusRow(
                                ok = status.environment.fw4Active,
                                text = stringResource(R.string.env_fw4_ok),
                            )
                            EnvStatusRow(
                                ok = status.environment.dnsmasqNftset,
                                text = stringResource(
                                    if (status.environment.dnsmasqNftset) R.string.env_dnsmasq_ok else R.string.env_dnsmasq_warn,
                                ),
                            )
                            if (status.environment.forkopDetected) {
                                EnvStatusRow(
                                    ok = status.environment.compatible,
                                    text = stringResource(R.string.env_forkop_detected),
                                )
                            }
                        }
                    }
                }

                // Router Global WrtGuard Settings
                item {
                    val s = status.settings
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.section_router_settings),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            SettingSwitchRow(
                                label = stringResource(R.string.setting_global_enabled),
                                checked = s.enabled,
                                enabled = !state.isSavingRouterSettings,
                                onCheckedChange = {
                                    viewModel.updateRouterSettings(SystemSettingsUpdateDto(enabled = it))
                                },
                            )
                            SettingSwitchRow(
                                label = stringResource(R.string.setting_dns_intercept),
                                checked = s.dnsIntercept,
                                enabled = !state.isSavingRouterSettings,
                                onCheckedChange = {
                                    viewModel.updateRouterSettings(SystemSettingsUpdateDto(dnsIntercept = it))
                                },
                            )
                            SettingSwitchRow(
                                label = stringResource(R.string.block_doh),
                                checked = s.blockDoh,
                                enabled = !state.isSavingRouterSettings,
                                onCheckedChange = {
                                    viewModel.updateRouterSettings(SystemSettingsUpdateDto(blockDoh = it))
                                },
                            )
                            SettingSwitchRow(
                                label = stringResource(R.string.block_dot),
                                checked = s.blockDot,
                                enabled = !state.isSavingRouterSettings,
                                onCheckedChange = {
                                    viewModel.updateRouterSettings(SystemSettingsUpdateDto(blockDot = it))
                                },
                            )
                            SettingSwitchRow(
                                label = stringResource(R.string.setting_forkop_compat),
                                checked = s.forkopCompat,
                                enabled = !state.isSavingRouterSettings,
                                onCheckedChange = {
                                    viewModel.updateRouterSettings(SystemSettingsUpdateDto(forkopCompat = it))
                                },
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = stringResource(R.string.setting_stats_max_kb, s.statsMaxKb),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(256, 512, 1024, 2048, 4096).forEach { kb ->
                                    FilterChip(
                                        selected = s.statsMaxKb == kb,
                                        enabled = !state.isSavingRouterSettings,
                                        onClick = {
                                            viewModel.updateRouterSettings(SystemSettingsUpdateDto(statsMaxKb = kb))
                                        },
                                        label = { Text(stringResource(R.string.stats_kb_value, kb)) },
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = stringResource(R.string.setting_log_level),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "off" to R.string.log_level_off,
                                    "error" to R.string.log_level_error,
                                    "warn" to R.string.log_level_warn,
                                    "info" to R.string.log_level_info,
                                    "debug" to R.string.log_level_debug,
                                ).forEach { (lvl, labelRes) ->
                                    FilterChip(
                                        selected = s.logLevel == lvl,
                                        enabled = !state.isSavingRouterSettings,
                                        onClick = {
                                            viewModel.updateRouterSettings(SystemSettingsUpdateDto(logLevel = lvl))
                                        },
                                        label = { Text(stringResource(labelRes)) },
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.setting_log_max_kb, s.logMaxKb),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(64, 128, 256, 512, 1024).forEach { kb ->
                                    FilterChip(
                                        selected = s.logMaxKb == kb,
                                        enabled = !state.isSavingRouterSettings,
                                        onClick = {
                                            viewModel.updateRouterSettings(SystemSettingsUpdateDto(logMaxKb = kb))
                                        },
                                        label = { Text(stringResource(R.string.stats_kb_value, kb)) },
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.setting_log_rotate_count, s.logRotateCount),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0, 1, 3, 5).forEach { cnt ->
                                    FilterChip(
                                        selected = s.logRotateCount == cnt,
                                        enabled = !state.isSavingRouterSettings,
                                        onClick = {
                                            viewModel.updateRouterSettings(SystemSettingsUpdateDto(logRotateCount = cnt))
                                        },
                                        label = { Text(cnt.toString()) },
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    showLogsDialog = true
                                    viewModel.loadLogs()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Article, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.view_router_logs))
                            }
                        }
                    }
                }
            }

            // App Preferences
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.section_app_prefs),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(stringResource(R.string.app_language), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AppLanguage.SYSTEM to R.string.lang_system,
                                AppLanguage.RU to R.string.lang_ru,
                                AppLanguage.EN to R.string.lang_en,
                            ).forEach { (lang, labelRes) ->
                                FilterChip(
                                    selected = state.preferences.language == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = { Text(stringResource(labelRes)) },
                                )
                            }
                        }

                        Text(stringResource(R.string.app_theme), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AppThemeMode.SYSTEM to R.string.theme_system,
                                AppThemeMode.LIGHT to R.string.theme_light,
                                AppThemeMode.DARK to R.string.theme_dark,
                            ).forEach { (mode, labelRes) ->
                                FilterChip(
                                    selected = state.preferences.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(stringResource(labelRes)) },
                                )
                            }
                        }

                        Text(
                            stringResource(R.string.auto_refresh_interval),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 15, 30, 60).forEach { sec ->
                                val label = if (sec == 0) {
                                    stringResource(R.string.interval_off)
                                } else {
                                    stringResource(R.string.interval_sec, sec)
                                }
                                FilterChip(
                                    selected = state.preferences.autoRefreshSeconds == sec,
                                    onClick = { viewModel.setAutoRefreshSeconds(sec) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            // Updates (Router + Android App)
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.section_updates),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(stringResource(R.string.update_source), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.updateSourceMode == UpdateSourceMode.DIRECT,
                                onClick = { viewModel.onUpdateSourceModeChange(UpdateSourceMode.DIRECT) },
                                label = { Text(stringResource(R.string.update_direct)) },
                            )
                            FilterChip(
                                selected = state.updateSourceMode == UpdateSourceMode.MIRROR,
                                onClick = { viewModel.onUpdateSourceModeChange(UpdateSourceMode.MIRROR) },
                                label = { Text(stringResource(R.string.update_mirror)) },
                            )
                            FilterChip(
                                selected = state.updateSourceMode == UpdateSourceMode.PROXY,
                                onClick = { viewModel.onUpdateSourceModeChange(UpdateSourceMode.PROXY) },
                                label = { Text(stringResource(R.string.update_proxy)) },
                            )
                        }

                        if (state.updateSourceMode == UpdateSourceMode.MIRROR) {
                            OutlinedTextField(
                                value = state.mirrorUrl,
                                onValueChange = viewModel::onMirrorUrlChange,
                                label = { Text(stringResource(R.string.mirror_url_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else if (state.updateSourceMode == UpdateSourceMode.PROXY) {
                            OutlinedTextField(
                                value = state.proxyUrl,
                                onValueChange = viewModel::onProxyUrlChange,
                                label = { Text(stringResource(R.string.proxy_url_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = viewModel::checkRouterUpdate,
                                enabled = !state.isCheckingRouterUpdate && !state.isApplyingRouterUpdate,
                            ) {
                                if (state.isCheckingRouterUpdate) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = stringResource(R.string.check_router_update),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Button(
                                onClick = viewModel::applyRouterUpdate,
                                enabled = !state.isApplyingRouterUpdate && !state.isCheckingRouterUpdate,
                            ) {
                                if (state.isApplyingRouterUpdate) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = stringResource(R.string.apply_router_update),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        state.routerUpdateCheck?.let { chk ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val msg = if (chk.updateAvailable) {
                                    stringResource(
                                        R.string.router_update_available,
                                        chk.currentVersion,
                                        chk.latestVersion,
                                    )
                                } else {
                                    stringResource(R.string.router_up_to_date, chk.currentVersion)
                                }
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        state.routerUpdateStartedLog?.let { logPath ->
                            Text(
                                text = stringResource(R.string.router_update_started, logPath),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Text(
                            text = stringResource(R.string.app_version_info, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        FilledTonalButton(
                            onClick = viewModel::checkAppUpdate,
                            enabled = !state.isCheckingAppUpdate,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.isCheckingAppUpdate) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.check_app_update))
                        }

                        val appRelease = state.appUpdateRelease
                        val appAvailable = state.appUpdateAvailable
                        if (appRelease != null && appAvailable != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = if (appAvailable) {
                                        stringResource(R.string.app_update_available, appRelease.tagName.removePrefix("v"))
                                    } else {
                                        stringResource(R.string.app_up_to_date, BuildConfig.VERSION_NAME)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (appAvailable && appRelease.htmlUrl.isNotBlank()) {
                                    val apkUrl = appRelease.assets
                                        .firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                                        ?.browserDownloadUrl
                                        ?: appRelease.htmlUrl
                                    OutlinedButton(onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl))
                                        context.startActivity(intent)
                                    }) {
                                        Text(
                                            text = stringResource(R.string.open_release_page),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun EnvStatusRow(ok: Boolean, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LogsViewerDialog(
    state: SettingsUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSelectLevel: (String?) -> Unit,
    onSelectLines: (Int) -> Unit,
    onClearLogs: () -> Unit,
) {
    val context = LocalContext.current
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.logs_clear_confirm_title)) },
            text = { Text(stringResource(R.string.logs_clear_confirm_msg)) },
            confirmButton = {
                Button(onClick = {
                    showClearConfirm = false
                    onClearLogs()
                }) {
                    Text(stringResource(R.string.logs_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.logs_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showClearConfirm = true },
                            enabled = !state.isLoadingLogs && !state.isClearingLogs,
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.logs_clear))
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = !state.isLoadingLogs,
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                        }
                    },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf<Pair<String?, Int>>(
                            null to R.string.logs_filter_all,
                            "error" to R.string.log_level_error,
                            "warn" to R.string.log_level_warn,
                            "info" to R.string.log_level_info,
                            "debug" to R.string.log_level_debug,
                        ).forEach { (lvl, labelRes) ->
                            FilterChip(
                                selected = state.logsLevelFilter == lvl,
                                enabled = !state.isLoadingLogs,
                                onClick = { onSelectLevel(lvl) },
                                label = { Text(stringResource(labelRes)) },
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(100, 200, 500, 1000).forEach { cnt ->
                            FilterChip(
                                selected = state.logsLinesLimit == cnt,
                                enabled = !state.isLoadingLogs,
                                onClick = { onSelectLines(cnt) },
                                label = { Text(stringResource(R.string.logs_lines_chip, cnt)) },
                            )
                        }
                    }
                    state.logs?.let { logs ->
                        Text(
                            text = stringResource(
                                R.string.logs_meta_info,
                                logs.logFile.ifBlank { "/tmp/wrtguard/wrtguard.log" },
                                logs.sizeBytes,
                                logs.totalLines,
                                logs.rotatedFiles.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()

                state.logsError?.let { err ->
                    Column(modifier = Modifier.padding(16.dp)) {
                        OfflineBanner(
                            message = err.resolve(context),
                            onRetry = onRefresh,
                        )
                    }
                }

                if (state.isLoadingLogs && state.logs == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    val lines = state.logs?.lines.orEmpty()
                    if (lines.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.logs_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(lines) { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
