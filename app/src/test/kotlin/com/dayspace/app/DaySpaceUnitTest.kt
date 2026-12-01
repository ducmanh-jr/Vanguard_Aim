package com.dayspace.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.dayspace.app.data.database.CollectionImageEntity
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
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.presentation.components.PortalPreviewItem
import com.dayspace.app.presentation.components.SpatialPortalController
import com.dayspace.app.presentation.components.SpatialPortalPayload
import com.dayspace.app.presentation.components.SpatialPortalPhase
import com.dayspace.app.presentation.screens.buildCalendarDaySummaries
import com.dayspace.app.presentation.screens.buildMonthCalendarCells
import com.dayspace.app.presentation.screens.photos.LaneAnchor
import com.dayspace.app.presentation.screens.photos.VisibleGridSlot
import com.dayspace.app.presentation.screens.photos.buildExploreGridLayoutPlan
import com.dayspace.app.presentation.screens.photos.resolveBoundaryLaneAnchors
import java.time.LocalDate
import java.time.YearMonth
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

    @Test
    fun exploreLayoutPlan_mergesLoosePinsAndSeparatesFolderRegions() {
        val images = listOf(
            CollectionImageEntity(id = 1L, localFilePath = "/1.jpg", collectionId = null),
            CollectionImageEntity(id = 2L, localFilePath = "/2.jpg", collectionId = null),
            CollectionImageEntity(id = 3L, localFilePath = "/3.jpg", collectionId = 10L),
            CollectionImageEntity(id = 4L, localFilePath = "/4.jpg", collectionId = 10L),
            CollectionImageEntity(id = 5L, localFilePath = "/5.jpg", collectionId = 10L),
            CollectionImageEntity(id = 6L, localFilePath = "/6.jpg", collectionId = 10L),
            CollectionImageEntity(id = 7L, localFilePath = "/7.jpg", collectionId = 20L),
            CollectionImageEntity(id = 8L, localFilePath = "/8.jpg", collectionId = 20L),
            CollectionImageEntity(id = 9L, localFilePath = "/9.jpg", collectionId = 20L),
            CollectionImageEntity(id = 10L, localFilePath = "/10.jpg", collectionId = 20L)
        )
        val plan = buildExploreGridLayoutPlan(images, enableFolderGrouping = true)
        assertEquals(10, plan.items.size)
        assertEquals(3, plan.regionCount)
        assertEquals(listOf(0, 0, 1, 1, 1, 1, 2, 2, 2, 2), plan.items.map { it.regionIndex })
        assertEquals(false, plan.items[0].isFolderRegion)
        assertEquals(true, plan.items[2].isFolderRegion)
        assertEquals(true, plan.items[6].isFolderRegion)

        val favoritesPlan = buildExploreGridLayoutPlan(images, enableFolderGrouping = false)
        assertEquals(1, favoritesPlan.regionCount)
    }

    @Test
    fun boundaryLaneAnchors_computeStaggeredMidpointsAcrossLanes() {
        val lane0 = listOf(
            VisibleGridSlot(itemIndex = 0, lane = 0, regionIndex = 0, left = 4f, right = 100f, top = 4f, bottom = 200f),
            VisibleGridSlot(itemIndex = 2, lane = 0, regionIndex = 1, left = 4f, right = 100f, top = 206f, bottom = 360f)
        )
        val lane1 = listOf(
            VisibleGridSlot(itemIndex = 1, lane = 1, regionIndex = 0, left = 106f, right = 202f, top = 4f, bottom = 310f),
            VisibleGridSlot(itemIndex = 3, lane = 1, regionIndex = 1, left = 106f, right = 202f, top = 316f, bottom = 450f)
        )
        val lane2 = listOf(
            VisibleGridSlot(itemIndex = 4, lane = 2, regionIndex = 1, left = 208f, right = 304f, top = 4f, bottom = 190f)
        )

        val anchors = resolveBoundaryLaneAnchors(
            byLane = arrayOf(lane0, lane1, lane2),
            gridColumns = 3,
            boundaryIndex = 0,
            gapPx = 6f
        )

        assertEquals(LaneAnchor.Horizontal(203f), anchors[0])
        assertEquals(LaneAnchor.Horizontal(313f), anchors[1])
        assertEquals(LaneAnchor.EdgeAnchor(1f, isAbove = true), anchors[2])
    }

    @Test
    fun spatialPortalController_handlesCancelZoneScrubAndFullLandingLifecycle() {
        val controller = SpatialPortalController()
        var shortHoldCalls = 0
        val dest = PortalDestination.PlanGoal(42L)
        val payload = SpatialPortalPayload(
            cardKey = "feed_goal_42",
            title = "Ship v1.0.22",
            subtitle = "2/4 bước",
            progressPercent = 50,
            sourceRectInRoot = Rect(16f, 200f, 360f, 340f),
            destination = dest,
            previewItems = listOf(PortalPreviewItem("Build APK", isDone = false)),
            onShortHoldRelease = { shortHoldCalls++ }
        )

        // Lift -> drag down into cancel zone -> release should NOT invoke shortHoldRelease
        controller.startLift(payload)
        assertEquals(SpatialPortalPhase.LIFTED, controller.phase)
        controller.updateLiftGesture(Offset(0f, 180f), manualScrub = 0.7f, cancelZone = true)
        assertTrue(controller.isCancelZone)
        assertEquals(0f, controller.manualScrubProgress, 0.001f)
        controller.releaseBeforeFlight()
        assertEquals(SpatialPortalPhase.IDLE, controller.phase)
        assertEquals(0, shortHoldCalls)

        // Lift -> release outside cancel zone DOES invoke shortHoldRelease
        controller.startLift(payload)
        controller.updateLiftGesture(Offset(40f, 0f), manualScrub = 0.35f, cancelZone = false)
        assertEquals(0.35f, controller.effectiveScrubProgress, 0.001f)
        controller.releaseBeforeFlight()
        assertEquals(1, shortHoldCalls)

        // Full flight lifecycle: LIFTED -> GLIDING -> LANDING -> IDLE with highlight
        var navigatedTo: PortalDestination? = null
        controller.startLift(payload)
        controller.startWorldGlide { navigatedTo = it }
        assertEquals(SpatialPortalPhase.GLIDING, controller.phase)
        assertEquals(dest, navigatedTo)
        assertTrue(controller.isWorldGliding)

        val targetRect = Rect(16f, 150f, 360f, 310f)
        controller.reportDestinationRect(dest, targetRect)
        assertEquals(targetRect, controller.destinationRectInRoot)

        controller.beginLanding()
        assertEquals(SpatialPortalPhase.LANDING, controller.phase)

        controller.finishLanding()
        assertEquals(SpatialPortalPhase.IDLE, controller.phase)
        assertEquals(dest, controller.highlightedDestination)
        assertEquals(null, controller.liftedCardKey)
    }

    @Test
    fun monthCalendarCells_alignToMondayAndCoverEntireMonth() {
        // Dec 2026 starts on Tuesday (2026-12-01 = DayOfWeek.TUESDAY) -> 1 leading null, 31 days
        val dec2026 = buildMonthCalendarCells(YearMonth.of(2026, 12))
        assertEquals(0, dec2026.size % 7)
        assertEquals(null, dec2026.first())
        assertEquals(LocalDate.of(2026, 12, 1), dec2026[1])
        assertEquals(31, dec2026.filterNotNull().size)
        assertEquals(LocalDate.of(2026, 12, 31), dec2026.filterNotNull().last())
    }

    @Test
    fun calendarDaySummaries_countsEventsGoalsTasksAndHabitsPerDay() {
        val zone = ZoneId.of("UTC")
        val d1 = LocalDate.of(2026, 12, 5)
        val d2 = LocalDate.of(2026, 12, 6)
        val ev = com.dayspace.app.data.database.CalendarEventEntity(
            id = 1L,
            title = "Workshop",
            startMillis = d1.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
            endMillis = d2.atTime(17, 0).atZone(zone).toInstant().toEpochMilli()
        )
        val goal = GoalEntity(
            id = 2L,
            title = "Finish module",
            endDate = d1.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        )
        val task = TaskEntity(
            id = 3L,
            title = "Send report",
            dueDate = d1.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        )
        val habitRec = HabitRecordEntity(habitId = 4L, dateKey = d1.toString(), completed = true)

        val map = buildCalendarDaySummaries(
            events = listOf(ev),
            goals = listOf(goal),
            tasks = listOf(task),
            habitRecords = listOf(habitRec),
            zoneId = zone
        )

        val sum1 = map[d1]!!
        assertEquals(1, sum1.eventCount)
        assertEquals(1, sum1.goalCount)
        assertEquals(1, sum1.taskCount)
        assertEquals(1, sum1.habitDoneCount)
        assertEquals(4, sum1.totalCount)

        val sum2 = map[d2]!!
        assertEquals(1, sum2.eventCount)
        assertEquals(1, sum2.totalCount)
    }
}
