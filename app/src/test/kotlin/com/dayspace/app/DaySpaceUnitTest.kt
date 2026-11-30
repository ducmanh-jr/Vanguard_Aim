package com.dayspace.app

import com.dayspace.app.data.notification.DailyNotificationManager
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DaySpaceUnitTest {

    @Test
    fun notificationDelay_isAlwaysPositiveWithin24Hours() {
        val delayEvening = DailyNotificationManager.computeDelayMillis(20, 30)
        val delayMorning = DailyNotificationManager.computeDelayMillis(7, 30)
        assertTrue("Delay must be >= 1000ms", delayEvening >= 1_000L)
        assertTrue("Delay must be <= 24h", delayEvening <= 86_400_000L)
        assertTrue("Morning delay must be >= 1000ms", delayMorning >= 1_000L)
        assertTrue("Morning delay must be <= 24h", delayMorning <= 86_400_000L)
    }

    @Test
    fun mainTabs_matchFiveOneDriveTabs() {
        assertEquals(5, MainTab.entries.size)
        assertEquals(listOf("home", "files", "plans", "photos", "me"), MainTab.entries.map { it.route })
    }

    @Test
    fun domainEnums_coverAllRequiredScopesAndPriorities() {
        assertEquals(3, TaskPriority.entries.size)
        assertEquals(3, TaskStatus.entries.size)
        assertEquals(5, GoalScope.entries.size)
    }
}
