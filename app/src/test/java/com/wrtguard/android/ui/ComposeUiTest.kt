package com.wrtguard.android.ui

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wrtguard.android.data.remote.RouterClientFactory
import com.wrtguard.android.data.repository.FakeProfileStorage
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.ui.components.QuotaProgressBlock
import com.wrtguard.android.ui.components.StatusBadge
import com.wrtguard.android.ui.connect.ConnectScreen
import com.wrtguard.android.ui.connect.ConnectViewModel
import com.wrtguard.android.ui.theme.WrtGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `ConnectScreen displays default 192_168_1_1 host`() {
        val storage = FakeProfileStorage()
        val vm = ConnectViewModel(storage, WrtGuardRepository(storage, RouterClientFactory()))

        composeRule.setContent {
            WrtGuardTheme {
                ConnectScreen(
                    viewModel = vm,
                    canNavigateBack = false,
                    onBack = {},
                    onConnected = {},
                )
            }
        }

        composeRule.onNodeWithText("192.168.1.1").assertIsDisplayed()
        composeRule.onNodeWithText("Connect to Router").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ru")
    fun `StatusBadge and QuotaProgressBlock render Russian localization`() {
        composeRule.setContent {
            WrtGuardTheme {
                Column {
                    StatusBadge(status = "bonus", bonusRemainingSec = 1800L)
                    QuotaProgressBlock(
                        usedSec = 4800L,
                        limitSec = 7200L,
                        remainingSec = 2400L,
                        bonusRemainingSec = 0L,
                        blocking = false,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Бонус +30 мин").assertIsDisplayed()
        composeRule.onNodeWithText("Использовано 1ч 20м / Осталось 40м").assertIsDisplayed()
    }
}
