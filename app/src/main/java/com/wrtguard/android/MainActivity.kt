package com.wrtguard.android

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wrtguard.android.data.remote.dto.DeviceDto
import com.wrtguard.android.ui.connect.ConnectScreen
import com.wrtguard.android.ui.connect.ConnectViewModel
import com.wrtguard.android.ui.dashboard.DashboardScreen
import com.wrtguard.android.ui.dashboard.DashboardViewModel
import com.wrtguard.android.ui.rules.RulesAndPresetsScreen
import com.wrtguard.android.ui.rules.RulesViewModel
import com.wrtguard.android.ui.settings.SettingsScreen
import com.wrtguard.android.ui.settings.SettingsViewModel
import com.wrtguard.android.ui.stats.StatsScreen
import com.wrtguard.android.ui.stats.StatsViewModel
import com.wrtguard.android.ui.theme.WrtGuardTheme

enum class MainTab(val labelRes: Int, val icon: ImageVector) {
    DASHBOARD(R.string.nav_dashboard, Icons.Default.Devices),
    RULES(R.string.nav_rules, Icons.AutoMirrored.Filled.Rule),
    STATS(R.string.nav_stats, Icons.Default.BarChart),
    SETTINGS(R.string.nav_settings, Icons.Default.Settings),
}

class MainActivity : AppCompatActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as WrtGuardApplication).container
        val storage = container.profileStorage
        val repository = container.repository

        setContent {
            val prefs by storage.preferences.collectAsStateWithLifecycle()
            val profiles by storage.profiles.collectAsStateWithLifecycle()
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass

            val connectVm = remember { ConnectViewModel(storage, repository) }
            val dashboardVm = remember { DashboardViewModel(storage, repository) }
            val rulesVm = remember { RulesViewModel(repository) }
            val statsVm = remember { StatsViewModel(repository) }
            val settingsVm = remember { SettingsViewModel(storage, repository) }

            var showConnectScreen by rememberSaveable { mutableStateOf(profiles.isEmpty()) }
            var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
            var rulesInitialTab by rememberSaveable { mutableIntStateOf(0) }
            var preselectedPresetDevice by remember { mutableStateOf<DeviceDto?>(null) }

            WrtGuardTheme(themeMode = prefs.themeMode) {
                if (showConnectScreen || profiles.isEmpty()) {
                    ConnectScreen(
                        viewModel = connectVm,
                        canNavigateBack = profiles.isNotEmpty(),
                        onBack = { showConnectScreen = false },
                        onConnected = {
                            showConnectScreen = false
                            currentTab = MainTab.DASHBOARD
                            dashboardVm.refresh(showLoading = true)
                        },
                    )
                } else {
                    MainAdaptiveShell(
                        widthSizeClass = widthSizeClass,
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            currentTab = tab
                            if (tab == MainTab.RULES) {
                                rulesInitialTab = 0
                            }
                        },
                    ) { modifier ->
                        Box(modifier = modifier) {
                            when (currentTab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    viewModel = dashboardVm,
                                    onAddRuleForDevice = { dev ->
                                        val targetType = when {
                                            dev.hostname.isNotBlank() -> "hostname"
                                            dev.ip.isNotBlank() -> "ip"
                                            else -> "mac"
                                        }
                                        val targetVal = dev.hostname.ifBlank { dev.ip.ifBlank { dev.mac } }
                                        rulesVm.refresh()
                                        rulesVm.openNewRuleEditor(targetType, listOf(targetVal))
                                        rulesInitialTab = 0
                                        currentTab = MainTab.RULES
                                    },
                                    onApplyPresetForDevice = { dev ->
                                        preselectedPresetDevice = dev
                                        rulesInitialTab = 1
                                        currentTab = MainTab.RULES
                                    },
                                    onAddNewRouter = {
                                        connectVm.loadProfile(null)
                                        showConnectScreen = true
                                    },
                                    onOpenRuleEditor = { ruleId ->
                                        val existing = rulesVm.uiState.value.rules.find { it.id == ruleId }
                                        if (existing != null) {
                                            rulesVm.openEditRuleEditor(existing)
                                        } else {
                                            rulesVm.refresh()
                                        }
                                        rulesInitialTab = 0
                                        currentTab = MainTab.RULES
                                    },
                                )
                                MainTab.RULES -> RulesAndPresetsScreen(
                                    viewModel = rulesVm,
                                    initialTab = rulesInitialTab,
                                    preselectedApplyDevice = preselectedPresetDevice,
                                    onConsumePreselectedApply = { preselectedPresetDevice = null },
                                )
                                MainTab.STATS -> StatsScreen(viewModel = statsVm)
                                MainTab.SETTINGS -> SettingsScreen(
                                    viewModel = settingsVm,
                                    onAddRouter = {
                                        connectVm.loadProfile(null)
                                        showConnectScreen = true
                                    },
                                    onEditRouter = { profileId ->
                                        connectVm.loadProfile(profileId)
                                        showConnectScreen = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAdaptiveShell(
    widthSizeClass: WindowWidthSizeClass,
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    if (useRail) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail {
                MainTab.entries.forEach { tab ->
                    NavigationRailItem(
                        selected = currentTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = {
                            Text(
                                text = stringResource(tab.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            content(Modifier.weight(1f).fillMaxSize())
        }
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            },
        ) { innerPadding ->
            val bottomInset = innerPadding.calculateBottomPadding()
            content(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomInset)
                    .consumeWindowInsets(WindowInsets(bottom = bottomInset)),
            )
        }
    }
}
