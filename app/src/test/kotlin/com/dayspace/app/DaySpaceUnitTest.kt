package com.dayspace.app

import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.notification.DailyNotificationManager
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.GoalStepItem
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.buildDailyActivitySummary
import com.dayspace.app.domain.model.computeHabitStreak
import com.dayspace.app.domain.model.deadlineLabel
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withSteps
import com.dayspace.app.domain.model.withToggledStep
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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

    @Test
    fun multipleJournalsSameDay_retainDistinctIdsAndTimestamps() {
        val morning = DailyJournalEntity(
            id = 1L,
            dateKey = "2026-12-01",
            freeNotes = "Morning entry",
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val evening = DailyJournalEntity(
            id = 2L,
            dateKey = "2026-12-01",
            freeNotes = "Evening entry",
            createdAt = 2000L,
            updatedAt = 2000L
        )
        assertEquals(morning.dateKey, evening.dateKey)
        assertNotEquals(morning.id, evening.id)
        assertTrue(evening.createdAt > morning.createdAt)
    }

    @Test
    fun feedPost_supportsTextAndMultipleImages() {
        val post = FeedPostEntity(
            content = "Weekend walk",
            imagePaths = "/tmp/a.jpg|/tmp/b.jpg"
        )
        val paths = post.imagePaths.split("|").filter { it.isNotBlank() }
        assertEquals("Weekend walk", post.content)
        assertEquals(2, paths.size)
    }

    @Test
    fun goalSteps_autoRecalculateProgressAndStatus() {
        val goal = GoalEntity(title = "Launch v1").withSteps(
            listOf(
                GoalStepItem("Step 1", done = false),
                GoalStepItem("Step 2", done = false)
            )
        )
        assertEquals(0, goal.progressPercent)
        assertEquals(TaskStatus.TODO.name, goal.status)
        assertEquals(2, goal.parsedSteps().size)

        val halfway = goal.withToggledStep(0)
        assertEquals(50, halfway.progressPercent)
        assertEquals(TaskStatus.IN_PROGRESS.name, halfway.status)

        val complete = halfway.withToggledStep(1)
        assertEquals(100, complete.progressPercent)
        assertEquals(TaskStatus.DONE.name, complete.status)

        val manual = goal.withProgressPercent(75)
        assertEquals(75, manual.progressPercent)
        assertEquals(TaskStatus.IN_PROGRESS.name, manual.status)
    }

    @Test
    fun habitStreak_respectsScheduledWeekdaysAcrossWeekend() {
        val weekdayHabit = HabitEntity(
            id = 1L,
            title = "Deep work",
            frequencyDays = "1,2,3,4,5"
        )
        // Monday 2026-12-07; Fri 2026-12-04 & Thu 2026-12-03 done; Sat/Sun skipped as rest days
        val monday = LocalDate.of(2026, 12, 7)
        val doneDates = setOf("2026-12-03", "2026-12-04", "2026-12-07")
        assertEquals(3, computeHabitStreak(weekdayHabit, doneDates, today = monday))
    }

    @Test
    fun goalDeadline_formatsDueTodayAndOverdue() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 1)
        val dueTodayMillis = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        val overdueMillis = today.minusDays(2).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val goalToday = GoalEntity(title = "G1", endDate = dueTodayMillis)
        val goalOverdue = GoalEntity(title = "G2", endDate = overdueMillis)

        assertEquals("Hạn hôm nay", goalToday.deadlineLabel(isEnglish = false, today = today, zoneId = zone))
        assertEquals("Quá hạn 2 ngày", goalOverdue.deadlineLabel(isEnglish = false, today = today, zoneId = zone))
    }

    @Test
    fun dailyActivitySummary_aggregatesTasksHabitsAndExpenses() {
        val zone = ZoneId.of("UTC")
        val dateKey = "2026-12-01"
        val dayMillis = LocalDate.parse(dateKey).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val summary = buildDailyActivitySummary(
            dateKey = dateKey,
            tasks = listOf(
                TaskEntity(title = "T1", status = TaskStatus.DONE.name),
                TaskEntity(title = "T2", status = TaskStatus.TODO.name)
            ),
            habits = listOf(HabitEntity(id = 10L, title = "Đọc sách")),
            habitRecords = listOf(HabitRecordEntity(habitId = 10L, dateKey = dateKey, completed = true)),
            events = emptyList(),
            expenses = listOf(ExpenseEntity(title = "Cafe", amount = 45000.0, isIncome = false, dateMillis = dayMillis)),
            isEnglish = false,
            zoneId = zone
        )
        assertTrue(summary.contains("1/2"))
        assertTrue(summary.contains("Đọc sách"))
        assertTrue(summary.contains("45"))
    }
}
