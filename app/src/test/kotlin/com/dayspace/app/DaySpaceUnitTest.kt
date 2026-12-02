package com.dayspace.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.notification.DailyNotificationManager
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.data.storage.computeCropPixelRect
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
import com.dayspace.app.presentation.screens.HomeTopStreamItem
import com.dayspace.app.presentation.screens.buildCalendarDaySummaries
import com.dayspace.app.presentation.screens.buildMonthCalendarCells
import com.dayspace.app.presentation.screens.buildTopHomeStreamEntries
import com.dayspace.app.ui.components.DailyMissionType
import com.dayspace.app.ui.components.FeedMediaLayoutStyle
import com.dayspace.app.ui.components.HomeHeaderScrollState
import com.dayspace.app.ui.components.buildDailyNotificationMissions
import com.dayspace.app.ui.components.decodeFeedMediaPaths
import com.dayspace.app.ui.components.encodeFeedMediaPaths
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun dailyNotificationMissions_countsDownFrom3To0AsMissionsComplete() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 1)
        val todayKey = today.toString()
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val midDay = todayStart + 10_000L

        // Initially 0/3 done -> count == 3
        val step0 = buildDailyNotificationMissions(
            goals = emptyList(),
            journals = emptyList(),
            tasks = listOf(TaskEntity(id = 1L, title = "Write spec", status = TaskStatus.TODO.name, updatedAt = todayStart - 10_000L)),
            todayKey = todayKey,
            todayStartMillis = todayStart,
            isEnglish = false
        )
        assertEquals(3, step0.size)
        assertEquals(3, step0.count { !it.isCompleted })

        // Complete today's goal -> 2 left
        val todayGoal = GoalEntity(id = 10L, title = "Ship update", startDate = midDay, updatedAt = midDay)
        val step1 = buildDailyNotificationMissions(
            goals = listOf(todayGoal),
            journals = emptyList(),
            tasks = listOf(TaskEntity(id = 1L, title = "Write spec", status = TaskStatus.TODO.name, updatedAt = todayStart - 10_000L)),
            todayKey = todayKey,
            todayStartMillis = todayStart,
            isEnglish = false
        )
        assertEquals(2, step1.count { !it.isCompleted })
        assertTrue(step1.first { it.type == DailyMissionType.GOAL_TODAY }.isCompleted)

        // Complete a task today -> 1 left
        val doneTaskToday = TaskEntity(id = 1L, title = "Write spec", status = TaskStatus.DONE.name, updatedAt = midDay)
        val step2 = buildDailyNotificationMissions(
            goals = listOf(todayGoal),
            journals = emptyList(),
            tasks = listOf(doneTaskToday),
            todayKey = todayKey,
            todayStartMillis = todayStart,
            isEnglish = false
        )
        assertEquals(1, step2.count { !it.isCompleted })
        assertTrue(step2.first { it.type == DailyMissionType.TASKS_TODAY }.isCompleted)

        // Write today's journal -> 0 left (3/3 complete!)
        val todayJournal = DailyJournalEntity(id = 20L, dateKey = todayKey, freeNotes = "Done!")
        val step3 = buildDailyNotificationMissions(
            goals = listOf(todayGoal),
            journals = listOf(todayJournal),
            tasks = listOf(doneTaskToday),
            todayKey = todayKey,
            todayStartMillis = todayStart,
            isEnglish = false
        )
        assertEquals(0, step3.count { !it.isCompleted })
        assertTrue(step3.all { it.isCompleted })
    }

    @Test
    fun cropPixelRect_computesCenteredAndPannedRegionsAccurately() {
        // Landscape 1600x1200 -> 1:1 center crop should yield 1200x1200 starting at x=200, y=0
        val squareCenter = computeCropPixelRect(1600, 1200, ImageCropSpec(aspectRatio = 1f))
        assertEquals(1200, squareCenter.width)
        assertEquals(1200, squareCenter.height)
        assertEquals(200, squareCenter.left)
        assertEquals(0, squareCenter.top)

        // Panning image right (+1f) shifts crop window to left edge (x=0)
        val pannedRight = computeCropPixelRect(1600, 1200, ImageCropSpec(aspectRatio = 1f, panXFraction = 1f))
        assertEquals(0, pannedRight.left)
        assertEquals(1200, pannedRight.width)

        // Zoomed 2x portrait 4:5 (0.8f) stays inside bounds
        val zoomed = computeCropPixelRect(1000, 1000, ImageCropSpec(aspectRatio = 0.8f, panXFraction = -1f, panYFraction = -1f, zoom = 2f))
        assertEquals(400, zoomed.width)
        assertEquals(500, zoomed.height)
        assertEquals(600, zoomed.left)
        assertEquals(500, zoomed.top)
    }

    @Test
    fun feedMediaEncoding_preservesStaggeredStackCarouselAndGridLayouts() {
        val rawTwo = encodeFeedMediaPaths(listOf("/a.jpg", "/b.jpg"), FeedMediaLayoutStyle.STAGGERED)
        val decodedTwo = decodeFeedMediaPaths(rawTwo)
        assertEquals(FeedMediaLayoutStyle.STAGGERED, decodedTwo.layout)
        assertEquals(listOf("/a.jpg", "/b.jpg"), decodedTwo.paths)

        val rawStack = encodeFeedMediaPaths(listOf("/1.jpg", "/2.jpg", "/3.jpg"), FeedMediaLayoutStyle.STACK)
        val decodedStack = decodeFeedMediaPaths(rawStack)
        assertEquals(FeedMediaLayoutStyle.STACK, decodedStack.layout)
        assertEquals(listOf("/1.jpg", "/2.jpg", "/3.jpg"), decodedStack.paths)

        val single = encodeFeedMediaPaths(listOf("/solo.jpg"), FeedMediaLayoutStyle.GRID)
        assertEquals("/solo.jpg", single)

        val legacy = decodeFeedMediaPaths("/x.jpg|/y.jpg")
        assertEquals(FeedMediaLayoutStyle.GRID, legacy.layout)
        assertEquals(listOf("/x.jpg", "/y.jpg"), legacy.paths)
    }

    @Test
    fun homeTopStream_placesNewestTodayJournalAtTopAndExcludesPastDays() {
        val today = "2026-12-02"
        val yesterday = "2026-12-01"
        val olderPost = FeedPostEntity(id = 1L, content = "Morning update", createdAt = 1_000L)
        val earlierJournal = DailyJournalEntity(id = 2L, dateKey = today, freeNotes = "First entry", createdAt = 1_500L)
        val newestJournal = DailyJournalEntity(id = 3L, dateKey = today, freeNotes = "Just written", createdAt = 3_000L)
        val yesterdayJournal = DailyJournalEntity(id = 4L, dateKey = yesterday, freeNotes = "Yesterday", createdAt = 9_999L)
        val midPost = FeedPostEntity(id = 5L, content = "Noon update", createdAt = 2_000L)

        val stream = buildTopHomeStreamEntries(
            feedPosts = listOf(olderPost, midPost),
            journals = listOf(earlierJournal, yesterdayJournal, newestJournal),
            todayKey = today,
            includeJournals = true
        )

        assertEquals(
            listOf(
                "feed_today_journal_3",
                "feed_post_5",
                "feed_today_journal_2",
                "feed_post_1"
            ),
            stream.map { it.stableKey }
        )
        assertTrue(stream.first() is HomeTopStreamItem.Journal)

        val withoutJournals = buildTopHomeStreamEntries(
            feedPosts = listOf(olderPost, midPost),
            journals = listOf(earlierJournal, newestJournal),
            todayKey = today,
            includeJournals = false
        )
        assertEquals(listOf("feed_post_5", "feed_post_1"), withoutJournals.map { it.stableKey })
    }

    @Test
    fun homeHeaderScrollState_hidesOnScrollDownRevealsOnScrollUpAndResetsAtTop() {
        var topScrollPx = 0f
        val state = HomeHeaderScrollState(
            initialHeaderHeightPx = 180f,
            hideThresholdPx = 30f,
            showThresholdPx = 24f,
            nearTopThresholdPx = 8f
        ).apply {
            bindTopScrollProvider { topScrollPx }
        }

        // Initial state: visible with 0 translation
        assertTrue(state.isHeaderVisible)
        assertEquals(0f, state.currentTranslationY(), 0.01f)

        // Small noisy scroll down (< hideThresholdPx) must not hide
        topScrollPx = 20f
        state.onScrollConsumed(-20f)
        assertTrue(state.isHeaderVisible)

        // Small noisy reversal (< showThresholdPx) followed by real scroll down hides header
        topScrollPx = 15f
        state.onScrollConsumed(5f)
        assertTrue(state.isHeaderVisible)

        topScrollPx = 60f
        state.onScrollConsumed(-45f)
        assertFalse(state.isHeaderVisible)

        // Noisy tiny upward jitter (< showThresholdPx) while scrolled down must not flicker
        topScrollPx = 500f
        state.onScrollConsumed(10f)
        assertFalse(state.isHeaderVisible)

        // Meaningful upward scroll reveals immediately without needing to reach top
        topScrollPx = 470f
        state.onScrollConsumed(30f)
        assertTrue(state.isHeaderVisible)

        // Reversing again hides again
        topScrollPx = 510f
        state.onScrollConsumed(-40f)
        assertFalse(state.isHeaderVisible)

        // Returning near top (<= nearTopThresholdPx) always restores visibility
        topScrollPx = 4f
        state.onListStateChanged(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 4, isScrollInProgress = false)
        assertTrue(state.isHeaderVisible)
        assertEquals(0f, state.currentTranslationY(), 0.01f)

        // Idle stop inside header height (< headerHeightPx) avoids leaving a half-clipped header
        topScrollPx = 500f
        state.onScrollConsumed(-40f)
        assertFalse(state.isHeaderVisible)
        topScrollPx = 90f
        state.onListStateChanged(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 90, isScrollInProgress = false)
        assertTrue(state.isHeaderVisible)
    }
}
