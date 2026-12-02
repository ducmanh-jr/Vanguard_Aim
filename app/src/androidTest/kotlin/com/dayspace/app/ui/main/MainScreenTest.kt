package com.dayspace.app.ui.main

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.platform.app.InstrumentationRegistry
import com.dayspace.app.MainActivity
import com.dayspace.app.data.database.DaySpaceDatabase
import com.dayspace.app.data.database.FeedPostEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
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

    private fun waitForHomeReady() {
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeTestRule.onAllNodesWithText("Trang chủ", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
    }

    @Test
    fun topNavigationTabs_areDisplayed() {
        waitForHomeReady()
        composeTestRule.onAllNodesWithText("Trang chủ", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Không gian", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Kế hoạch", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Bộ sưu tập", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tôi", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun notificationBell_opensDailyMissionsBriefingSheet() {
        waitForHomeReady()
        composeTestRule.onNodeWithContentDescription("Notifications").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Nhiệm vụ hôm nay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hãy tạo mục tiêu hôm nay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bạn hôm nay viết nhật ký chưa?").assertIsDisplayed()
    }

    @Test
    fun plansTab_switchesAndDisplaysCalendarLegend() {
        waitForHomeReady()
        composeTestRule.onAllNodesWithText("Kế hoạch", useUnmergedTree = true).onFirst().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Tháng", useUnmergedTree = true).onFirst().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sự kiện", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Thói quen", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun homeHeader_autoHidesOnScrollDownAndReappearsOnScrollUp() {
        waitForHomeReady()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = DaySpaceDatabase.getInstance(context)
        val insertedPosts = runBlocking {
            val baseTime = System.currentTimeMillis()
            (1..8).map { idx ->
                val entity = FeedPostEntity(
                    content = "Scroll verification feed item #$idx — verifying Facebook-style auto-hide header transitions smoothly without layout jumps or flickering.",
                    createdAt = baseTime - idx * 60_000L,
                    updatedAt = baseTime - idx * 60_000L
                )
                val id = db.feedPostDao().upsert(entity)
                entity.copy(id = id)
            }
        }
        try {
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                runCatching {
                    composeTestRule.onAllNodesWithText("Scroll verification feed item #1", substring = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }.getOrDefault(false)
            }
            composeTestRule.waitForIdle()

            val headerNode = composeTestRule.onNodeWithTag("home_top_header", useUnmergedTree = true)
            val tabNode = composeTestRule.onNodeWithTag("tab_plans", useUnmergedTree = true)
            val feedNode = composeTestRule.onNodeWithTag("home_feed_list", useUnmergedTree = true)

            headerNode.assertIsDisplayed()
            tabNode.assertIsDisplayed()
            val initialHeaderBounds = headerNode.fetchSemanticsNode().boundsInRoot
            val initialTabTop = tabNode.fetchSemanticsNode().boundsInRoot.top

            // Scroll down on Home feed: entire header + tab bar block slides upward out of view
            feedNode.performTouchInput {
                swipeUp(
                    startY = bottom * 0.80f,
                    endY = bottom * 0.15f,
                    durationMillis = 250
                )
            }
            composeTestRule.waitForIdle()

            headerNode.assertIsNotDisplayed()
            tabNode.assertIsNotDisplayed()

            // Small scroll up (without returning to top): entire header + tab bar block reappears immediately
            feedNode.performTouchInput {
                swipeDown(
                    startY = bottom * 0.35f,
                    endY = bottom * 0.55f,
                    durationMillis = 220
                )
            }
            composeTestRule.waitForIdle()

            headerNode.assertIsDisplayed()
            tabNode.assertIsDisplayed()
            val revealedHeaderBounds = headerNode.fetchSemanticsNode().boundsInRoot
            val revealedTabTop = tabNode.fetchSemanticsNode().boundsInRoot.top
            assertTrue(
                "Expected header to return to original position on scroll up (initialTop=${initialHeaderBounds.top}, revealedTop=${revealedHeaderBounds.top})",
                kotlin.math.abs(revealedHeaderBounds.top - initialHeaderBounds.top) < 5f
            )
            assertTrue(
                "Expected tab navigation to return to original position (initialTabTop=$initialTabTop, revealedTabTop=$revealedTabTop)",
                kotlin.math.abs(revealedTabTop - initialTabTop) < 5f
            )

            // Scroll down again: entire block hides again
            feedNode.performTouchInput {
                swipeUp(
                    startY = bottom * 0.78f,
                    endY = bottom * 0.18f,
                    durationMillis = 220
                )
            }
            composeTestRule.waitForIdle()

            headerNode.assertIsNotDisplayed()
            tabNode.assertIsNotDisplayed()

            // Return to top: header + tab bar remain visible
            feedNode.performTouchInput {
                swipeDown(
                    startY = bottom * 0.25f,
                    endY = bottom * 0.85f,
                    durationMillis = 250
                )
            }
            composeTestRule.waitForIdle()
            headerNode.assertIsDisplayed()
            tabNode.assertIsDisplayed()

            // Tap Tab Navigation while visible: existing tab switching remains intact
            tabNode.performClick()
            composeTestRule.waitForIdle()
            headerNode.assertIsDisplayed()
        } finally {
            runBlocking {
                insertedPosts.forEach { db.feedPostDao().delete(it) }
            }
        }
    }
}
