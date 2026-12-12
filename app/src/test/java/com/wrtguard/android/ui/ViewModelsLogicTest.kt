package com.wrtguard.android.ui

import com.wrtguard.android.data.remote.RouterClientFactory
import com.wrtguard.android.data.repository.FakeProfileStorage
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.ui.rules.RuleDraft
import com.wrtguard.android.ui.rules.RulesViewModel
import com.wrtguard.android.ui.settings.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewModelsLogicTest {

    @Test
    fun `RulesViewModel validateDraftLocally catches empty targets and ReDoS`() {
        val storage = FakeProfileStorage()
        val repo = WrtGuardRepository(storage, RouterClientFactory())
        val vm = RulesViewModel(repo)

        val emptyTargets = RuleDraft(name = "Kids", ruleType = "full_block", targets = emptyList())
        assertNotNull(vm.validateDraftLocally(emptyTargets))

        val badRegex = RuleDraft(
            name = "Kids",
            targets = listOf("notebook"),
            ruleType = "regex",
            regexes = listOf("(a+)+"),
        )
        assertNotNull(vm.validateDraftLocally(badRegex))

        val validFullBlock = RuleDraft(
            name = "Bedtime",
            targets = listOf("notebook"),
            ruleType = "full_block",
            dailyLimitMin = 120,
        )
        assertNull(vm.validateDraftLocally(validFullBlock))
    }

    @Test
    fun `SettingsViewModel compareSemVer compares versions accurately`() {
        assertTrue(SettingsViewModel.compareSemVer("1.0.1", "1.0.0") > 0)
        assertTrue(SettingsViewModel.compareSemVer("2.0.0", "1.9.9") > 0)
        assertEquals(0, SettingsViewModel.compareSemVer("1.0.0", "1.0.0"))
        assertTrue(SettingsViewModel.compareSemVer("1.0.0", "1.1.0") < 0)
    }
}
