package com.dayspace.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.notification.DailyNotificationManager
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.data.storage.computeCropPixelRect
import com.dayspace.app.domain.model.DevToolboxEngine
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.GoalStepItem
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.SearchEntityScope
import com.dayspace.app.domain.model.SearchStatusScope
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.buildContributionSummary
import com.dayspace.app.domain.model.buildDailyActivitySummary
import com.dayspace.app.domain.model.buildDailyStandupMarkdown
import com.dayspace.app.domain.model.buildMarkdownVaultEntries
import com.dayspace.app.domain.model.computeHabitStreak
import com.dayspace.app.domain.model.deadlineLabel
import com.dayspace.app.domain.model.parseSearchQuery
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withSteps
import com.dayspace.app.domain.model.withToggledStep
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.presentation.components.PortalPreviewItem
import com.dayspace.app.presentation.components.SpatialPortalController
import com.dayspace.app.presentation.screens.PIN_DIGIT_HOLD_INITIAL_DELAY_MS
import com.dayspace.app.presentation.screens.PIN_DIGIT_HOLD_REPEAT_INTERVAL_MS
import com.dayspace.app.presentation.screens.computeHoldRepeatCount
import com.dayspace.app.presentation.components.SpatialPortalPayload
import com.dayspace.app.presentation.components.SpatialPortalPhase
import com.dayspace.app.presentation.isValidSavedPin
import com.dayspace.app.presentation.normalizePinInput
import com.dayspace.app.presentation.screens.HomeFeedItem
import com.dayspace.app.presentation.screens.buildCalendarDaySummaries
import com.dayspace.app.presentation.screens.buildHomeFeedEntries
import com.dayspace.app.presentation.screens.buildMonthCalendarCells
import com.dayspace.app.presentation.screens.formatHomeRelativeTime
import androidx.compose.ui.graphics.Color
import com.dayspace.app.ui.components.DailyMissionType
import com.dayspace.app.ui.components.FeedMediaLayoutStyle
import com.dayspace.app.ui.components.HomeHeaderScrollState
import com.dayspace.app.ui.components.RichTextBlock
import com.dayspace.app.ui.components.URL_ANNOTATION_TAG
import com.dayspace.app.ui.components.buildDailyNotificationMissions
import com.dayspace.app.ui.components.buildLinkifiedAnnotatedString
import com.dayspace.app.ui.components.computeStaggerDelayMillis
import com.dayspace.app.ui.components.decodeFeedMediaPaths
import com.dayspace.app.ui.components.encodeFeedMediaPaths
import com.dayspace.app.ui.components.extractTextLinks
import com.dayspace.app.ui.components.highlightCodeSnippet
import com.dayspace.app.ui.components.normalizeExternalUrl
import com.dayspace.app.ui.components.parseMarkdownCodeBlocks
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
        assertEquals(4, TaskStatus.entries.size)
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
    fun homeFeed_sortsAllCreatableItemsChronologicallyAndPreservesStarredOrder() {
        val post = FeedPostEntity(id = 1L, content = "Old post", createdAt = 1_000L)
        val starredOlderNote = NoteEntity(
            id = 2L,
            title = "Starred older note",
            isStarred = true,
            createdAt = 2_000L,
            updatedAt = 2_000L
        )
        val pastJournal = DailyJournalEntity(
            id = 3L,
            dateKey = "2026-12-01",
            freeNotes = "Past journal",
            createdAt = 3_000L
        )
        val task = TaskEntity(id = 4L, title = "Newest task", createdAt = 8_000L)
        val todayJournal = DailyJournalEntity(
            id = 5L,
            dateKey = "2026-12-02",
            freeNotes = "Today journal",
            createdAt = 9_000L
        )
        val newerNote = NoteEntity(
            id = 6L,
            title = "Fresh quick note",
            isStarred = false,
            createdAt = 7_000L,
            updatedAt = 7_000L
        )
        val goal = GoalEntity(
            id = 7L,
            title = "Goal",
            isStarred = true,
            createdAt = 6_000L,
            updatedAt = 6_000L
        )
        val expense1 = ExpenseEntity(
            id = 8L,
            title = "Lunch",
            amount = 50_000.0,
            createdAt = 5_000L
        )
        val expense2 = ExpenseEntity(
            id = 9L,
            title = "Coffee",
            amount = 30_000.0,
            createdAt = 10_000L
        )
        val habit = HabitEntity(id = 10L, title = "Read", createdAt = 4_000L)
        val event = CalendarEventEntity(
            id = 11L,
            title = "Sync",
            startMillis = 50_000L,
            endMillis = 53_600L,
            createdAt = 3_500L
        )
        val board = CollectionEntity(id = 12L, name = "Travel")
        val photo = CollectionImageEntity(
            id = 13L,
            collectionId = 12L,
            localFilePath = "/tmp/a.jpg",
            createdAt = 2_500L
        )

        val feed = buildHomeFeedEntries(
            feedPosts = listOf(post),
            journals = listOf(pastJournal, todayJournal),
            tasks = listOf(task),
            notes = listOf(starredOlderNote, newerNote),
            goals = listOf(goal),
            expenses = listOf(expense1, expense2),
            habits = listOf(habit),
            events = listOf(event),
            collections = listOf(board),
            collectionImages = listOf(photo)
        )

        assertEquals(
            listOf(
                "feed_expense_9",
                "feed_journal_5",
                "feed_task_4",
                "feed_note_6",
                "feed_goal_7",
                "feed_expense_8",
                "feed_habit_10",
                "feed_event_11",
                "feed_journal_3",
                "feed_photos_12",
                "feed_note_2",
                "feed_post_1"
            ),
            feed.map { it.stableKey }
        )
        assertTrue(feed.first() is HomeFeedItem.Expense)

        val filtered = buildHomeFeedEntries(
            feedPosts = listOf(post),
            journals = listOf(todayJournal),
            tasks = listOf(task),
            enabledWidgets = setOf("TASKS"),
            hiddenKeys = setOf("feed_task_4")
        )
        assertEquals(listOf("feed_post_1"), filtered.map { it.stableKey })
    }

    @Test
    fun homeHeaderScrollState_movesEdgeToEdgeWithFeedAndSnapsCleanly() {
        val state = HomeHeaderScrollState(
            initialHeaderHeightPx = 300f,
            nearTopThresholdPx = 8f
        )

        // Initial state: header at 0, content directly below header at +300
        assertEquals(0f, state.headerTranslationY(), 0.01f)
        assertEquals(300f, state.contentTranslationY(), 0.01f)

        // Scrolling down consumes up to header height 1:1 and keeps content joined edge-to-edge
        val consumed1 = state.consumePreScroll(-120f)
        assertEquals(-120f, consumed1.y, 0.01f)
        assertEquals(-120f, state.headerTranslationY(), 0.01f)
        assertEquals(180f, state.contentTranslationY(), 0.01f)

        // Scrolling past header height consumes only the remaining 180px and leaves rest for feed
        val consumed2 = state.consumePreScroll(-300f)
        assertEquals(-180f, consumed2.y, 0.01f)
        assertEquals(-300f, state.headerTranslationY(), 0.01f)
        assertEquals(0f, state.contentTranslationY(), 0.01f)

        // Scrolling up mid-feed reveals 1:1 without overlapping feed (content shifts down together)
        val consumedUp = state.consumePreScroll(120f)
        assertEquals(120f, consumedUp.y, 0.01f)
        assertEquals(-180f, state.headerTranslationY(), 0.01f)
        assertEquals(120f, state.contentTranslationY(), 0.01f)

        // Releasing after >25% upward reveal snaps cleanly open
        state.settleSnapIfNeeded()
        assertEquals(0f, state.headerTranslationY(), 0.01f)
        assertEquals(300f, state.contentTranslationY(), 0.01f)

        // Scrolling down >25% and releasing snaps cleanly hidden
        state.consumePreScroll(-100f)
        assertEquals(-100f, state.headerTranslationY(), 0.01f)
        state.settleSnapIfNeeded()
        assertEquals(-300f, state.headerTranslationY(), 0.01f)
        assertEquals(0f, state.contentTranslationY(), 0.01f)

        // Near-top reset restores visibility
        state.ensureVisibleNearTop()
        assertEquals(0f, state.headerTranslationY(), 0.01f)
        assertEquals(300f, state.contentTranslationY(), 0.01f)
    }

    @Test
    fun homeRelativeTime_showsDateAfterTwoDaysAndYearAfterOneYear() {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.of(2026, 12, 4).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val oneDayAgo = LocalDate.of(2026, 12, 3).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals("1 ngày", formatHomeRelativeTime(oneDayAgo, isEnglish = false, nowMillis = now))
        assertEquals("1d", formatHomeRelativeTime(oneDayAgo, isEnglish = true, nowMillis = now))

        val twoDaysAgo = LocalDate.of(2026, 12, 2).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals("02/12", formatHomeRelativeTime(twoDaysAgo, isEnglish = false, nowMillis = now))

        val lastYear = LocalDate.of(2025, 11, 20).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals("20/11/2025", formatHomeRelativeTime(lastYear, isEnglish = false, nowMillis = now))
    }

    @Test
    fun collectionImage_pinningDefaultsToFalseAndTogglesCleanly() {
        val img = CollectionImageEntity(localFilePath = "/tmp/sample.jpg")
        assertFalse(img.isPinned)
        val pinned = img.copy(isPinned = true)
        assertTrue(pinned.isPinned)
    }

    @Test
    fun pinHelpers_normalizeDigitsValidateSixDigitsAndAllowCancellation() {
        assertEquals("123456", normalizePinInput("12a34-56789"))
        assertEquals("", normalizePinInput("abc"))
        assertTrue(isValidSavedPin("040905"))
        assertFalse(isValidSavedPin("12345"))
        assertFalse(isValidSavedPin("12345a"))
        // Clearing PIN ("") represents canceling/disabling password lock
        assertFalse(isValidSavedPin(normalizePinInput("")))
    }

    @Test
    fun feedLinks_extractsTikTokFacebookAndWebUrlsCleanly() {
        val prose = "Xem video hay https://vt.tiktok.com/ZSF12345/, hoặc bài facebook.com/dayspace/posts/123! " +
            "Tham khảo (https://en.wikipedia.org/wiki/Kotlin_(programming_language)) và liên hệ user@facebook.com."
        val links = extractTextLinks(prose)

        assertEquals(3, links.size)
        assertEquals("https://vt.tiktok.com/ZSF12345/", links[0].rawText)
        assertEquals("https://vt.tiktok.com/ZSF12345/", links[0].normalizedUrl)
        assertEquals("facebook.com/dayspace/posts/123", links[1].rawText)
        assertEquals("https://facebook.com/dayspace/posts/123", links[1].normalizedUrl)
        assertEquals(
            "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
            links[2].rawText
        )

        val annotated = buildLinkifiedAnnotatedString(prose, Color(0xFF0F6CBD))
        val annotations = annotated.getStringAnnotations(URL_ANNOTATION_TAG, 0, annotated.length)
        assertEquals(3, annotations.size)
        assertEquals("https://facebook.com/dayspace/posts/123", annotations[1].item)
    }

    @Test
    fun normalizeExternalUrl_addsHttpsWhenSchemeMissingAndPreservesHttp() {
        assertEquals("https://www.google.com/search?q=dayspace", normalizeExternalUrl("www.google.com/search?q=dayspace"))
        assertEquals("https://fb.watch/xyz987/", normalizeExternalUrl("HTTPS://fb.watch/xyz987/"))
        assertEquals("http://example.com/path", normalizeExternalUrl("HTTP://example.com/path"))
    }

    @Test
    fun feedLinks_detectsBareDeveloperDomainsWithoutScheme() {
        val prose = "Repo: github.com/ducmanh-jr/Vanguard_Aim, issue tại stackoverflow.com/questions/123 và design figma.com/file/abc."
        val links = extractTextLinks(prose)
        assertEquals(3, links.size)
        assertEquals("https://github.com/ducmanh-jr/Vanguard_Aim", links[0].normalizedUrl)
        assertEquals("https://stackoverflow.com/questions/123", links[1].normalizedUrl)
        assertEquals("https://figma.com/file/abc", links[2].normalizedUrl)
    }

    @Test
    fun devToolboxEngine_jsonJwtCodecEpochRegexAndGeneratorsWorkOffline() {
        // JSON format & minify & error location
        val formatted = DevToolboxEngine.formatJson("""{"app":"DaySpace","ok":true,"nums":[1,2]}""").getOrThrow()
        assertTrue(formatted.contains("\n  \"app\": \"DaySpace\""))
        val minified = DevToolboxEngine.minifyJson(formatted).getOrThrow()
        assertEquals("""{"app":"DaySpace","ok":true,"nums":[1,2]}""", minified)
        val badJson = DevToolboxEngine.formatJson("{\n  \"a\": \n}")
        assertTrue(badJson.isFailure)
        assertTrue(badJson.exceptionOrNull()?.message?.contains("line") == true)

        // JWT decode (active vs expired)
        val header = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val activePayload = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"dev-1","exp":2000}""".toByteArray())
        val jwtActive = DevToolboxEngine.decodeJwt("$header.$activePayload.sig", nowEpochSeconds = 1000L).getOrThrow()
        assertEquals(false, jwtActive.isExpired)
        assertEquals("dev-1", jwtActive.subject)

        val jwtExpired = DevToolboxEngine.decodeJwt("Bearer $header.$activePayload.sig", nowEpochSeconds = 3000L).getOrThrow()
        assertEquals(true, jwtExpired.isExpired)

        // Base64 & URL codec
        val b64 = DevToolboxEngine.encodeBase64("DaySpace Dev 🚀")
        assertEquals("DaySpace Dev 🚀", DevToolboxEngine.decodeBase64(b64).getOrThrow())
        val urlEnc = DevToolboxEngine.encodeUrl("a=1&b=hello world")
        assertEquals("a=1&b=hello world", DevToolboxEngine.decodeUrl(urlEnc).getOrThrow())

        // Epoch seconds & millis
        val secRes = DevToolboxEngine.convertEpoch("1700000000").getOrThrow()
        assertEquals(1700000000L, secRes.epochSeconds)
        assertEquals(1700000000000L, secRes.epochMillis)
        val msRes = DevToolboxEngine.convertEpoch("1700000000123").getOrThrow()
        assertEquals(1700000000L, msRes.epochSeconds)

        // Regex tester
        val matches = DevToolboxEngine.evaluateRegex("""v(\d+)\.(\d+)""", "Release V1.35 and v2.0", ignoreCase = true).getOrThrow()
        assertEquals(2, matches.size)
        assertEquals(listOf("1", "35"), matches[0].groups)

        // Generators & SHA-256
        assertEquals(36, DevToolboxEngine.generateUuidV4().length)
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            DevToolboxEngine.sha256Hex("abc")
        )
        assertEquals(24, DevToolboxEngine.generateStrongPassword(24, true).length)
    }

    @Test
    fun codeMarkdown_parsesFencedAndUnclosedBlocksAndHighlightsSyntax() {
        val md = "Intro text\n```kotlin\nval x = 42 // comment\n```\nOutro"
        val blocks = parseMarkdownCodeBlocks(md)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is RichTextBlock.Prose)
        val codeBlock = blocks[1] as RichTextBlock.CodeBlock
        assertEquals("kotlin", codeBlock.language)
        assertEquals("val x = 42 // comment", codeBlock.code)
        assertTrue(blocks[2] is RichTextBlock.Prose)

        val unclosed = parseMarkdownCodeBlocks("```sql\nSELECT * FROM tasks")
        assertEquals(1, unclosed.size)
        assertEquals("sql", (unclosed[0] as RichTextBlock.CodeBlock).language)

        val highlighted = highlightCodeSnippet(codeBlock.code, "kotlin", isDark = false)
        assertEquals(codeBlock.code, highlighted.text)
        assertTrue(highlighted.spanStyles.size >= 3)
    }

    @Test
    fun devWorkflowHelpers_standupHeatmapCommandPaletteAndVaultExportWork() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.of(2026, 12, 10)
        val todayNoon = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val doneTask = TaskEntity(
            id = 1L,
            title = "Fix PIN unlock stutter",
            status = TaskStatus.DONE.name,
            focusMinutes = 50,
            updatedAt = todayNoon
        )
        val todoTask = TaskEntity(
            id = 2L,
            title = "Write DevToolbox tests",
            status = TaskStatus.IN_PROGRESS.name,
            isImportant = true,
            updatedAt = todayNoon
        )
        val failedTask = TaskEntity(
            id = 3L,
            title = "Deploy staging",
            status = TaskStatus.FAILED.name,
            updatedAt = todayNoon
        )
        val journal = DailyJournalEntity(
            id = 1L,
            dateKey = today.toString(),
            completedSummary = "Shipped v1.0.35",
            difficulties = "Gradle daemon slow",
            tomorrowGoal1 = "Finish v1.0.36"
        )

        val standup = buildDailyStandupMarkdown(
            dateKey = today.toString(),
            tasks = listOf(doneTask, todoTask, failedTask),
            journals = listOf(journal),
            isEnglish = true,
            zoneId = zone
        )
        assertTrue(standup.contains("Fix PIN unlock stutter (50m Deep Work)"))
        assertTrue(standup.contains("[WIP] Write DevToolbox tests"))
        assertTrue(standup.contains("Gradle daemon slow"))

        val heatmap = buildContributionSummary(
            tasks = listOf(doneTask),
            journals = listOf(journal),
            habitRecords = listOf(HabitRecordEntity(habitId = 1L, dateKey = today.minusDays(1).toString(), completed = true)),
            feedPosts = emptyList(),
            notes = emptyList(),
            weeks = 12,
            today = today,
            zoneId = zone
        )
        assertEquals(84, heatmap.cells.size)
        assertTrue(heatmap.cells.all { it.level in 0..4 })
        assertEquals(50, heatmap.totalFocusMinutes)
        assertTrue(heatmap.currentStreak >= 2)

        val parsed = parseSearchQuery("@code #kotlin is:starred coroutines flow")
        assertEquals(SearchEntityScope.CODE, parsed.scope)
        assertEquals(listOf("kotlin"), parsed.tags)
        assertTrue(parsed.onlyStarred)
        assertEquals(listOf("coroutines", "flow"), parsed.freeTerms)

        val parsedTodo = parseSearchQuery("@task is:todo")
        assertEquals(SearchEntityScope.TASK, parsedTodo.scope)
        assertEquals(SearchStatusScope.TODO, parsedTodo.status)

        val parsedLink = parseSearchQuery("@link")
        assertEquals(SearchEntityScope.LINK, parsedLink.scope)

        val snippet = NoteEntity(
            id = 10L,
            title = "Git Reset",
            content = "```bash\ngit reset --hard HEAD~1\n```",
            noteType = "SNIPPET",
            tags = "#git #bash",
            isStarred = true,
            createdAt = todayNoon
        )
        val vault = buildMarkdownVaultEntries(
            notes = listOf(snippet),
            journals = listOf(journal),
            tasks = listOf(doneTask, todoTask),
            zoneId = zone
        )
        assertTrue(vault.containsKey("snippets/git-reset.md"))
        assertTrue(vault["snippets/git-reset.md"]!!.contains("tags: [git, bash]"))
        assertTrue(vault.containsKey("journals/2026-12-10.md"))
        assertTrue(vault.containsKey("tasks/tasks-summary.md"))
    }

    @Test
    fun motionHelpers_staggerDelaysCapAndRespectReduceMotionAndLottieAssetsValidJson() {
        assertEquals(0L, computeStaggerDelayMillis(0, reduceMotion = false))
        assertEquals(96L, computeStaggerDelayMillis(3, reduceMotion = false))
        assertEquals(224L, computeStaggerDelayMillis(25, reduceMotion = false))
        assertEquals(0L, computeStaggerDelayMillis(5, reduceMotion = true))

        val emptyJson = java.io.File("src/main/res/raw/lottie_empty_space.json")
            .takeIf { it.exists() }
            ?: java.io.File("app/src/main/res/raw/lottie_empty_space.json")
        val checkJson = java.io.File("src/main/res/raw/lottie_success_check.json")
            .takeIf { it.exists() }
            ?: java.io.File("app/src/main/res/raw/lottie_success_check.json")

        assertTrue("lottie_empty_space.json must exist", emptyJson.exists())
        assertTrue("lottie_success_check.json must exist", checkJson.exists())
        assertTrue(DevToolboxEngine.formatJson(emptyJson.readText()).isSuccess)
        assertTrue(DevToolboxEngine.formatJson(checkJson.readText()).isSuccess)
    }

    @Test
    fun pinKeypadHoldRepeat_usesTwoStageFastCadenceUpToSixDigits() {
        assertEquals(300L, PIN_DIGIT_HOLD_INITIAL_DELAY_MS)
        assertEquals(180L, PIN_DIGIT_HOLD_REPEAT_INTERVAL_MS)
        assertEquals(1, computeHoldRepeatCount(holdDurationMillis = 0L))
        assertEquals(1, computeHoldRepeatCount(holdDurationMillis = 299L))
        assertEquals(2, computeHoldRepeatCount(holdDurationMillis = 300L))
        assertEquals(2, computeHoldRepeatCount(holdDurationMillis = 479L))
        assertEquals(3, computeHoldRepeatCount(holdDurationMillis = 480L))
        assertEquals(4, computeHoldRepeatCount(holdDurationMillis = 660L))
        assertEquals(5, computeHoldRepeatCount(holdDurationMillis = 840L))
        assertEquals(6, computeHoldRepeatCount(holdDurationMillis = 1_020L))
        assertEquals(6, computeHoldRepeatCount(holdDurationMillis = 5_000L))
        assertEquals(2, computeHoldRepeatCount(holdDurationMillis = 2_000L, remainingSlots = 2))
        assertEquals(0, computeHoldRepeatCount(holdDurationMillis = 2_000L, remainingSlots = 0))
    }
}
