package com.dayspace.app.ui.main

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.dayspace.app.MainActivity
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

    companion object {
        @JvmStatic
        @BeforeClass
        fun grantPermissions() {
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
                "pm grant com.dayspace.app android.permission.POST_NOTIFICATIONS"
            ).close()
        }
    }

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun topNavigationTabs_areDisplayed() {
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeTestRule.onAllNodesWithText("Trang chủ", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        composeTestRule.onAllNodesWithText("Trang chủ", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Không gian", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Kế hoạch", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Bộ sưu tập", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tôi", useUnmergedTree = true).assertIsDisplayed()
    }
}
