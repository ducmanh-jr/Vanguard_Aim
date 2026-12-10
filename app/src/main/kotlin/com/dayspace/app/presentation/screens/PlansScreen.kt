package com.dayspace.app.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.ContributionSummary
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.buildContributionSummary
import com.dayspace.app.domain.model.deadlineLabel
import com.dayspace.app.domain.model.nextSuggestedTaskTitle
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.scheduledDaysSet
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withToggledStep
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.ui.components.AnimatedCheckBurst
import com.dayspace.app.ui.components.AnimatedCounterText
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.components.OneDrivePillStrip
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlansScreen(
    state: DaySpaceUiState,
    onSaveGoal: (GoalEntity) -> Unit,
    onDeleteGoal: (GoalEntity) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onToggleHabitToday: (Long, String, Boolean) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onSaveEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit = {},
    onOpenFolder: (UtilityFolderType) -> Unit,
    onSetCalendarMonthView: (Boolean) -> Unit = {},
    onSwitchAdjacentTab: (Int) -> Unit = {},
    onStartFocusSession: (TaskEntity?, Int, Boolean) -> Unit = { _, _, _ -> },
    portalFocusTarget: PortalDestination? = null,
    highlightedPortalTarget: PortalDestination? = null,
    onReportTargetRect: (PortalDestination, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val isEn = state.isEnglish
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }

    val pagerState = rememberPagerState(
        initialPage = when (portalFocusTarget) {
            is PortalDestination.PlanGoal -> 1
            is PortalDestination.PlanHabit -> 2
            else -> 0
        },
        pageCount = { 4 }
    )

    val isMonthView = state.plansCalendarMonthView
    var selectedCalendarDate by remember {
        mutableStateOf(
            if (portalFocusTarget is PortalDestination.PlanEvent) {
                state.calendarEvents.find { it.id == portalFocusTarget.eventId }?.let { ev ->
                    Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDate()
                } ?: today
            } else today
        )
    }
    var goalScopeFilter by remember { mutableStateOf("ALL") }
    var showCompletedGoals by remember { mutableStateOf(false) }

    val eventsListState = rememberLazyListState()
    val goalsListState = rememberLazyListState()
    val habitsListState = rememberLazyListState()

    val daySummaries = remember(
        state.calendarEvents,
        state.goals,
        state.tasks,
        state.habitRecords,
        zoneId
    ) {
        buildCalendarDaySummaries(
            events = state.calendarEvents,
            goals = state.goals,
            tasks = state.tasks,
            habitRecords = state.habitRecords,
            zoneId = zoneId
        )
    }

    val sortedGoals = remember(state.goals, goalScopeFilter) {
        val base = if (goalScopeFilter == "ALL") state.goals else state.goals.filter { it.scope == goalScopeFilter }
        base.sortedWith(
            compareBy<GoalEntity> { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
                .thenByDescending { it.isStarred }
                .thenByDescending { it.updatedAt }
        )
    }
    val activeGoals = remember(sortedGoals) {
        sortedGoals.filter { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
    }
    val completedGoals = remember(sortedGoals) {
        sortedGoals.filter { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
    }
    val focusGoal = remember(activeGoals) {
        activeGoals.firstOrNull { it.isStarred } ?: activeGoals.firstOrNull()
    }
    val remainingActiveGoals = remember(activeGoals, focusGoal) {
        if (focusGoal == null) activeGoals else activeGoals.filter { it.id != focusGoal.id }
    }

    LaunchedEffect(portalFocusTarget) {
        when (portalFocusTarget) {
            is PortalDestination.PlanGoal -> {
                pagerState.scrollToPage(1)
                goalScopeFilter = "ALL"
                val allSorted = state.goals.sortedWith(
                    compareBy<GoalEntity> { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
                        .thenByDescending { it.isStarred }
                        .thenByDescending { it.updatedAt }
                )
                val target = allSorted.find { it.id == portalFocusTarget.goalId }
                if (target != null) {
                    val isDone = target.status == TaskStatus.DONE.name || target.progressPercent >= 100
                    if (isDone) {
                        showCompletedGoals = true
                        val activeCount = allSorted.count { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
                        val targetHeaderIdx = if (activeCount > 0) 1 + activeCount else 1
                        goalsListState.scrollToItem(targetHeaderIdx)
                    } else {
                        val activeList = allSorted.filter { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
                        val hero = activeList.firstOrNull { it.isStarred } ?: activeList.firstOrNull()
                        if (hero?.id == target.id) {
                            goalsListState.scrollToItem(0)
                        } else {
                            val rem = activeList.filter { it.id != hero?.id }
                            val idx = rem.indexOfFirst { it.id == target.id }
                            if (idx >= 0) {
                                goalsListState.scrollToItem(2 + idx)
                            }
                        }
                    }
                }
            }
            is PortalDestination.PlanEvent -> {
                pagerState.scrollToPage(0)
                val ev = state.calendarEvents.find { it.id == portalFocusTarget.eventId }
                if (ev != null) {
                    val evDate = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDate()
                    selectedCalendarDate = evDate
                    val dayStart = evDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val dayEnd = evDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
                    val dayList = state.calendarEvents
                        .filter { it.startMillis <= dayEnd && it.endMillis >= dayStart }
                        .sortedBy { it.startMillis }
                    val idx = dayList.indexOfFirst { it.id == ev.id }
                    if (idx > 0) {
                        eventsListState.scrollToItem(1 + idx)
                    }
                }
            }
            is PortalDestination.PlanHabit -> {
                pagerState.scrollToPage(2)
                val idx = state.habits.indexOfFirst { it.id == portalFocusTarget.habitId }
                if (idx >= 0) {
                    habitsListState.scrollToItem(1 + idx)
                }
            }
            else -> Unit
        }
    }

    var detailGoalId by remember { mutableStateOf<Long?>(null) }
    var overflowGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var isCreatingGoal by remember { mutableStateOf(false) }
    var deleteGoalConfirm by remember { mutableStateOf<GoalEntity?>(null) }

    var overflowHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var isCreatingHabit by remember { mutableStateOf(false) }
    var deleteHabitConfirm by remember { mutableStateOf<HabitEntity?>(null) }

    var overflowEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var isCreatingEvent by remember { mutableStateOf(false) }
    var deleteEventConfirm by remember { mutableStateOf<CalendarEventEntity?>(null) }

    val todayEventCount = remember(state.calendarEvents, today) {
        val start = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
        state.calendarEvents.count { it.startMillis <= end && it.endMillis >= start }
    }
    val activeGoalCount = state.goals.count { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
    val starredCount = remember(state.tasks, state.goals, state.notes) {
        state.tasks.count { it.isImportant } + state.goals.count { it.isStarred } + state.notes.count { it.isStarred }
    }

    val sectionTabs = listOf(
        (if (isEn) "Calendar" else "Lịch") to todayEventCount,
        (if (isEn) "Goals" else "Mục tiêu") to activeGoalCount,
        (if (isEn) "Habits" else "Thói quen") to state.habits.size,
        (if (isEn) "Starred" else "Ưu tiên") to starredCount
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PlansSegmentedTabBar(
            sections = sectionTabs,
            selectedIndex = pagerState.currentPage,
            selectedTabFraction = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 3f),
            onSelect = { target ->
                scope.launch { pagerState.animateScrollToPage(target) }
            }
        )
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider.copy(alpha = 0.65f))

        HorizontalPager(
            state = pagerState,
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { section ->
            when (section) {
                0 -> {
                    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
                    val dayFmt = remember { DateTimeFormatter.ofPattern("dd/MM") }
                    val now = System.currentTimeMillis()
                    val dayStartMillis = selectedCalendarDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val dayEndMillis = selectedCalendarDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
                    val selectedDateKey = selectedCalendarDate.toString()

                    val dayEvents = remember(state.calendarEvents, dayStartMillis, dayEndMillis) {
                        state.calendarEvents
                            .filter { it.startMillis <= dayEndMillis && it.endMillis >= dayStartMillis }
                            .sortedBy { it.startMillis }
                    }
                    val dayGoalDeadlines = remember(state.goals, dayStartMillis, dayEndMillis) {
                        state.goals.filter { g ->
                            val end = g.endDate ?: return@filter false
                            end in dayStartMillis..dayEndMillis
                        }
                    }
                    val dayDeadlineTasks = remember(state.tasks, dayStartMillis, dayEndMillis) {
                        state.tasks.filter { t ->
                            val due = t.dueDate ?: return@filter false
                            due in dayStartMillis..dayEndMillis
                        }
                    }
                    val dayHabitDoneIds = remember(state.habitRecords, selectedDateKey) {
                        state.habitRecords
                            .filter { it.dateKey == selectedDateKey && it.completed }
                            .map { it.habitId }
                            .toSet()
                    }
                    val dayHabits = remember(state.habits, selectedCalendarDate, dayHabitDoneIds) {
                        val dow = selectedCalendarDate.dayOfWeek.value
                        state.habits.filter { h ->
                            dow in h.scheduledDaysSet() || h.id in dayHabitDoneIds
                        }
                    }

                    val selectedDateLabel = when (selectedCalendarDate) {
                        today -> if (isEn) "Today · ${selectedCalendarDate.format(dayFmt)}" else "Hôm nay · ${selectedCalendarDate.format(dayFmt)}"
                        today.plusDays(1) -> if (isEn) "Tomorrow · ${selectedCalendarDate.format(dayFmt)}" else "Ngày mai · ${selectedCalendarDate.format(dayFmt)}"
                        today.minusDays(1) -> if (isEn) "Yesterday · ${selectedCalendarDate.format(dayFmt)}" else "Hôm qua · ${selectedCalendarDate.format(dayFmt)}"
                        else -> selectedCalendarDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    }
                    val hasAnyDayContent = dayEvents.isNotEmpty() || dayGoalDeadlines.isNotEmpty() ||
                        dayDeadlineTasks.isNotEmpty() || dayHabits.isNotEmpty()
                    val summaryParts = buildList {
                        if (dayEvents.isNotEmpty()) add(if (isEn) "${dayEvents.size} events" else "${dayEvents.size} sự kiện")
                        if (dayGoalDeadlines.isNotEmpty()) add(if (isEn) "${dayGoalDeadlines.size} goals" else "${dayGoalDeadlines.size} mục tiêu")
                        if (dayDeadlineTasks.isNotEmpty()) add(if (isEn) "${dayDeadlineTasks.size} tasks" else "${dayDeadlineTasks.size} việc")
                        if (dayHabits.isNotEmpty()) {
                            val doneH = dayHabits.count { it.id in dayHabitDoneIds }
                            add(if (isEn) "$doneH/${dayHabits.size} habits" else "$doneH/${dayHabits.size} thói quen")
                        }
                    }

                    LazyColumn(
                        state = eventsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp)
                    ) {
                        item(key = "calendar_header") {
                            PlansSectionHeaderRow(
                                title = selectedDateLabel,
                                subtitle = if (summaryParts.isEmpty()) {
                                    if (isEn) "Free schedule" else "Ngày thảnh thơi"
                                } else {
                                    summaryParts.joinToString(" · ")
                                },
                                actionLabel = if (isEn) "Event" else "Sự kiện",
                                onActionClick = { isCreatingEvent = true }
                            )
                            InteractiveCalendarCard(
                                selectedDate = selectedCalendarDate,
                                isMonthView = isMonthView,
                                daySummaries = daySummaries,
                                isEnglish = isEn,
                                onSelectDate = { clickedDate ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val sameDate = clickedDate == selectedCalendarDate
                                    selectedCalendarDate = clickedDate
                                    val summary = daySummaries[clickedDate]
                                    if (sameDate && (summary?.totalCount ?: 0) > 0) {
                                        scope.launch { eventsListState.animateScrollToItem(1) }
                                    }
                                },
                                onToggleMonthView = { onSetCalendarMonthView(it) },
                                onJumpToday = { selectedCalendarDate = today }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (!hasAnyDayContent) {
                            item(key = "calendar_empty") {
                                PlansEmptyStateCard(
                                    icon = Icons.Filled.Event,
                                    title = if (isEn) "Nothing scheduled" else "Chưa có hoạt động nào ngày này",
                                    subtitle = if (isEn) {
                                        "Plan your day cleanly by adding a meeting, study block, or reminder."
                                    } else {
                                        "Thêm một lịch hẹn, kế hoạch hoặc thói quen để lấp đầy ngày đã chọn."
                                    },
                                    ctaLabel = if (isEn) "Add event" else "Thêm sự kiện",
                                    onCtaClick = { isCreatingEvent = true }
                                )
                            }
                        } else {
                            items(dayEvents, key = { "ev_${it.id}" }) { ev ->
                                val startZdt = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId)
                                val endZdt = Instant.ofEpochMilli(ev.endMillis).atZone(zoneId)
                                val startStr = if (ev.isAllDay) (if (isEn) "All day" else "Cả ngày") else startZdt.format(timeFmt)
                                val endStr = if (ev.isAllDay) "" else endZdt.format(timeFmt)
                                val isLive = now in ev.startMillis..ev.endMillis
                                val isPast = ev.endMillis < now
                                val isPortalTarget = portalFocusTarget is PortalDestination.PlanEvent &&
                                    portalFocusTarget.eventId == ev.id
                                val isHighlighted = highlightedPortalTarget is PortalDestination.PlanEvent &&
                                    highlightedPortalTarget.eventId == ev.id

                                Box(
                                    modifier = Modifier.then(
                                        if (isPortalTarget) {
                                            Modifier.onGloballyPositioned { coords ->
                                                onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                            }
                                        } else Modifier
                                    )
                                ) {
                                    TimelineEventRow(
                                        event = ev,
                                        startTimeText = startStr,
                                        endTimeText = endStr,
                                        isHappeningNow = isLive,
                                        isPast = isPast,
                                        isHighlighted = isHighlighted,
                                        onClick = { editingEvent = ev },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            overflowEvent = ev
                                        },
                                        onMoreClick = { overflowEvent = ev }
                                    )
                                }
                            }

                            items(dayGoalDeadlines, key = { "day_goal_${it.id}" }) { goal ->
                                MinimalWhiteCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                                    borderColor = DaySpaceTheme.colors.folderAmber.copy(alpha = 0.45f),
                                    cornerRadius = 14.dp,
                                    onClick = { detailGoalId = goal.id },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        overflowGoal = goal
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Flag,
                                            contentDescription = null,
                                            tint = DaySpaceTheme.colors.folderAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = goal.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = DaySpaceTheme.colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isEn) "Goal deadline" else "Hạn mục tiêu · Chạm để mở",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        AnimatedProgressRing(
                                            progressPercent = goal.progressPercent,
                                            size = 36.dp,
                                            strokeWidth = 3.2.dp
                                        )
                                    }
                                }
                            }

                            items(dayDeadlineTasks, key = { "due_${it.id}" }) { task ->
                                val isDone = task.status == TaskStatus.DONE.name
                                val isFailed = task.status == TaskStatus.FAILED.name
                                var showStatusMenu by remember(task.id) { mutableStateOf(false) }
                                val checkScale by animateFloatAsState(
                                    targetValue = if (isDone || isFailed) 1.1f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "dueCheckScale"
                                )
                                Box {
                                    MinimalWhiteCard(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                                        cornerRadius = 14.dp
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleTaskDone(task)
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        showStatusMenu = true
                                                    }
                                                )
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AnimatedCheckBurst(
                                                checked = isDone,
                                                tint = DaySpaceTheme.colors.success
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isDone -> Icons.Filled.CheckCircle
                                                        isFailed -> Icons.Filled.Cancel
                                                        else -> Icons.Filled.RadioButtonUnchecked
                                                    },
                                                    contentDescription = "Toggle task",
                                                    tint = when {
                                                        isDone -> DaySpaceTheme.colors.success
                                                        isFailed -> MaterialTheme.colorScheme.error
                                                        else -> DaySpaceTheme.colors.warning
                                                    },
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .graphicsLayer {
                                                            scaleX = checkScale
                                                            scaleY = checkScale
                                                        }
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                    color = if (isDone) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary
                                                )
                                                Text(
                                                    text = if (isEn) "Task deadline" else "Hạn chót công việc · ${task.category}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isFailed) MaterialTheme.colorScheme.error else DaySpaceTheme.colors.warning
                                                )
                                            }
                                            IconButton(
                                                onClick = { onOpenFolder(UtilityFolderType.TASKS) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.MoreVert,
                                                    contentDescription = "Tasks",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = DaySpaceTheme.colors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showStatusMenu,
                                        onDismissRequest = { showStatusMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Completed" else "Hoàn thành") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DaySpaceTheme.colors.success)
                                            },
                                            onClick = {
                                                showStatusMenu = false
                                                onSaveTask(task.copy(status = TaskStatus.DONE.name))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Failed" else "Thất bại", color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            },
                                            onClick = {
                                                showStatusMenu = false
                                                onSaveTask(task.copy(status = TaskStatus.FAILED.name))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "To do" else "Chưa làm") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            },
                                            onClick = {
                                                showStatusMenu = false
                                                onSaveTask(task.copy(status = TaskStatus.TODO.name))
                                            }
                                        )
                                    }
                                }
                            }

                            if (dayHabits.isNotEmpty()) {
                                item(key = "day_habits_card") {
                                    StarredGroupLabel(
                                        text = if (isEn) "Habits on this day" else "Thói quen trong ngày"
                                    )
                                    MinimalWhiteCard(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                        cornerRadius = 14.dp
                                    ) {
                                        Column {
                                            dayHabits.forEachIndexed { idx, habit ->
                                                if (idx > 0) {
                                                    HorizontalDivider(
                                                        thickness = 0.5.dp,
                                                        color = DaySpaceTheme.colors.divider.copy(alpha = 0.45f)
                                                    )
                                                }
                                                val doneOnDate = habit.id in dayHabitDoneIds
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onToggleHabitToday(habit.id, selectedDateKey, doneOnDate)
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (doneOnDate) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                        contentDescription = "Toggle habit",
                                                        tint = if (doneOnDate) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(
                                                        text = habit.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = if (doneOnDate) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                                                        textDecoration = if (doneOnDate) TextDecoration.LineThrough else TextDecoration.None,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = if (doneOnDate) (if (isEn) "Done" else "Đã xong") else (if (isEn) "Check" else "Chấm"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (doneOnDate) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        state = goalsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp)
                    ) {
                        item(key = "goals_header") {
                            PlansSectionHeaderRow(
                                title = if (isEn) "Plans & Goals" else "Mục tiêu & Kế hoạch",
                                subtitle = if (isEn) {
                                    "${activeGoals.size} active · ${completedGoals.size} done"
                                } else {
                                    "${activeGoals.size} đang thực hiện · ${completedGoals.size} hoàn thành"
                                },
                                actionLabel = if (isEn) "Plan" else "Mục tiêu",
                                onActionClick = { isCreatingGoal = true }
                            )
                            val scopeItems = buildList {
                                add("ALL" to (if (isEn) "All (${state.goals.size})" else "Tất cả (${state.goals.size})"))
                                GoalScope.entries.forEach { s ->
                                    add(s.name to (if (isEn) s.labelEn else s.labelVi))
                                }
                            }
                            OneDrivePillStrip(
                                items = scopeItems,
                                selectedKey = goalScopeFilter,
                                onSelect = { goalScopeFilter = it }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        if (sortedGoals.isEmpty()) {
                            item(key = "goals_empty") {
                                PlansEmptyStateCard(
                                    icon = Icons.Filled.Flag,
                                    title = if (state.goals.isEmpty()) {
                                        if (isEn) "No plans yet" else "Chưa có mục tiêu nào"
                                    } else {
                                        if (isEn) "No plans in this scope" else "Không có kế hoạch ở phạm vi này"
                                    },
                                    subtitle = if (isEn) {
                                        "Break big ambitions into daily, weekly, or monthly steps."
                                    } else {
                                        "Chia mục tiêu theo Ngày, Tuần, Tháng hoặc Năm để dễ theo dõi tiến độ."
                                    },
                                    ctaLabel = if (isEn) "Create plan" else "Tạo mục tiêu",
                                    onCtaClick = { isCreatingGoal = true }
                                )
                            }
                        } else {
                            if (focusGoal != null) {
                                item(key = "goal_hero_${focusGoal.id}") {
                                    val isPortalTarget = portalFocusTarget is PortalDestination.PlanGoal &&
                                        portalFocusTarget.goalId == focusGoal.id
                                    val isHighlighted = highlightedPortalTarget is PortalDestination.PlanGoal &&
                                        highlightedPortalTarget.goalId == focusGoal.id
                                    Box(
                                        modifier = Modifier.then(
                                            if (isPortalTarget) {
                                                Modifier.onGloballyPositioned { coords ->
                                                    onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                                }
                                            } else Modifier
                                        )
                                    ) {
                                        FocusGoalHeroCard(
                                            goal = focusGoal,
                                            isEnglish = isEn,
                                            isHighlighted = isHighlighted,
                                            onCardClick = { detailGoalId = focusGoal.id },
                                            onCardLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                overflowGoal = focusGoal
                                            },
                                            onToggleStep = { idx -> onSaveGoal(focusGoal.withToggledStep(idx)) },
                                            onMoreClick = { overflowGoal = focusGoal }
                                        )
                                    }
                                }
                            }

                            items(remainingActiveGoals, key = { "goal_${it.id}" }) { goal ->
                                val scopeLabel = GoalScope.entries.find { it.name == goal.scope }?.let {
                                    if (isEn) it.labelEn else it.labelVi
                                } ?: "Tháng"
                                val steps = remember(goal.stepsJson) { goal.parsedSteps() }
                                val isPortalTarget = portalFocusTarget is PortalDestination.PlanGoal &&
                                    portalFocusTarget.goalId == goal.id
                                val isHighlighted = highlightedPortalTarget is PortalDestination.PlanGoal &&
                                    highlightedPortalTarget.goalId == goal.id
                                val glowColor by animateColorAsState(
                                    targetValue = if (isHighlighted) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.divider.copy(alpha = 0.70f),
                                    animationSpec = tween(320),
                                    label = "goalBorderGlow"
                                )

                                MinimalWhiteCard(
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .animateContentSize(tween(240, easing = FastOutSlowInEasing))
                                        .then(
                                            if (isPortalTarget) {
                                                Modifier.onGloballyPositioned { coords ->
                                                    onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                                }
                                            } else Modifier
                                        ),
                                    borderColor = glowColor,
                                    borderWidth = if (isHighlighted) 2.dp else 0.85.dp,
                                    cornerRadius = 16.dp,
                                    onClick = { detailGoalId = goal.id },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        overflowGoal = goal
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (goal.isStarred) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Star,
                                                            contentDescription = null,
                                                            tint = DaySpaceTheme.colors.folderAmber,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = scopeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    val deadlineText = remember(goal.endDate, goal.progressPercent, goal.status, isEn) {
                                                        goal.deadlineLabel(isEn)
                                                    }
                                                    if (deadlineText != null) {
                                                        val isOverdue = deadlineText.startsWith("Quá hạn") || deadlineText.startsWith("Overdue")
                                                        Text(
                                                            text = "· $deadlineText",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isOverdue) MaterialTheme.colorScheme.error else DaySpaceTheme.colors.textSecondary
                                                        )
                                                    }
                                                    if (goal.priority == TaskPriority.HIGH.name) {
                                                        Text(
                                                            text = if (isEn) "· High" else "· Ưu tiên",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DaySpaceTheme.colors.warning
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = goal.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = DaySpaceTheme.colors.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            AnimatedProgressRing(
                                                progressPercent = goal.progressPercent,
                                                size = 42.dp,
                                                strokeWidth = 3.8.dp
                                            )
                                            IconButton(onClick = { overflowGoal = goal }, modifier = Modifier.size(28.dp)) {
                                                Icon(
                                                    Icons.Filled.MoreVert,
                                                    contentDescription = "Options",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = DaySpaceTheme.colors.textSecondary
                                                )
                                            }
                                        }

                                        if (steps.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            steps.take(3).forEachIndexed { idx, step ->
                                                GoalStepChecklistItem(
                                                    step = step,
                                                    onToggle = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSaveGoal(goal.withToggledStep(idx))
                                                    }
                                                )
                                            }
                                            if (steps.size > 3) {
                                                Text(
                                                    text = if (isEn) "+${steps.size - 3} more steps · Tap to view all" else "+${steps.size - 3} bước nữa · Chạm để xem",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(top = 2.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OneDriveProgressBar(progress = goal.progressPercent / 100f)
                                        }
                                    }
                                }
                            }

                            if (completedGoals.isNotEmpty()) {
                                item(key = "completed_goals_toggle") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showCompletedGoals = !showCompletedGoals }
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isEn) "Completed (${completedGoals.size})" else "Đã hoàn thành (${completedGoals.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DaySpaceTheme.colors.textSecondary
                                        )
                                        Icon(
                                            imageVector = if (showCompletedGoals) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            tint = DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = showCompletedGoals,
                                        enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                                        exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                                    ) {
                                        Column {
                                            completedGoals.forEach { goal ->
                                                val isPortalTarget = portalFocusTarget is PortalDestination.PlanGoal &&
                                                    portalFocusTarget.goalId == goal.id
                                                val isHighlighted = highlightedPortalTarget is PortalDestination.PlanGoal &&
                                                    highlightedPortalTarget.goalId == goal.id
                                                MinimalWhiteCard(
                                                    modifier = Modifier
                                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                                        .then(
                                                            if (isPortalTarget) {
                                                                Modifier.onGloballyPositioned { coords ->
                                                                    onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                                                }
                                                            } else Modifier
                                                        ),
                                                    borderColor = if (isHighlighted) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.divider.copy(alpha = 0.55f),
                                                    borderWidth = if (isHighlighted) 2.dp else 0.75.dp,
                                                    cornerRadius = 14.dp,
                                                    onClick = { detailGoalId = goal.id }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.CheckCircle,
                                                            contentDescription = null,
                                                            tint = DaySpaceTheme.colors.success,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = goal.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = DaySpaceTheme.colors.textSecondary,
                                                            textDecoration = TextDecoration.LineThrough,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        IconButton(onClick = { overflowGoal = goal }, modifier = Modifier.size(28.dp)) {
                                                            Icon(Icons.Filled.MoreVert, contentDescription = "Options", modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val todayKey = today.toString()
                    val last28Days = remember(today) {
                        (27 downTo 0).map { today.minusDays(it.toLong()).toString() }
                    }
                    val last7Dates = remember(today) {
                        (6 downTo 0).map { today.minusDays(it.toLong()) }
                    }
                    val doneTodayCount = remember(state.habits, state.habitRecords, todayKey) {
                        state.habits.count { h ->
                            state.habitRecords.any { it.habitId == h.id && it.dateKey == todayKey && it.completed }
                        }
                    }

                    LazyColumn(
                        state = habitsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp)
                    ) {
                        item(key = "habits_header") {
                            PlansSectionHeaderRow(
                                title = if (isEn) "Daily Habits" else "Thói quen",
                                subtitle = if (state.habits.isEmpty()) {
                                    if (isEn) "Build consistency" else "Xây dựng nhịp sống đều đặn"
                                } else {
                                    if (isEn) "${state.habits.size} active habits" else "${state.habits.size} thói quen đang theo dõi"
                                },
                                actionLabel = if (isEn) "Habit" else "Thói quen",
                                onActionClick = { isCreatingHabit = true }
                            )
                            val contributionSummary = remember(
                                state.tasks,
                                state.journals,
                                state.habitRecords,
                                state.feedPosts,
                                state.notes,
                                today
                            ) {
                                buildContributionSummary(
                                    tasks = state.tasks,
                                    journals = state.journals,
                                    habitRecords = state.habitRecords,
                                    feedPosts = state.feedPosts,
                                    notes = state.notes,
                                    weeks = 12,
                                    today = today,
                                    zoneId = zoneId
                                )
                            }
                            ContributionHeatmapCard(
                                summary = contributionSummary,
                                isEnglish = isEn,
                                onStartFocus = { mins, stopwatch -> onStartFocusSession(null, mins, stopwatch) }
                            )
                            if (state.habits.isNotEmpty()) {
                                TodayHabitSummaryCard(
                                    doneTodayCount = doneTodayCount,
                                    totalCount = state.habits.size,
                                    isEnglish = isEn
                                )
                            }
                        }

                        if (state.habits.isEmpty()) {
                            item(key = "habits_empty") {
                                PlansEmptyStateCard(
                                    icon = Icons.Filled.Repeat,
                                    title = if (isEn) "No habits yet" else "Chưa có thói quen nào",
                                    subtitle = if (isEn) {
                                        "Create a daily habit with custom weekdays and track your 7-day rhythm."
                                    } else {
                                        "Tạo thói quen lặp theo thứ trong tuần và chấm tròn nhịp 7 ngày siêu gọn."
                                    },
                                    ctaLabel = if (isEn) "Create habit" else "Tạo thói quen",
                                    onCtaClick = { isCreatingHabit = true }
                                )
                            }
                        } else {
                            items(state.habits, key = { it.id }) { habit ->
                                val habitDoneDates = remember(state.habitRecords, habit.id) {
                                    state.habitRecords
                                        .filter { it.habitId == habit.id && it.completed }
                                        .map { it.dateKey }
                                        .toSet()
                                }
                                val isPortalTarget = portalFocusTarget is PortalDestination.PlanHabit &&
                                    portalFocusTarget.habitId == habit.id
                                val isHighlighted = highlightedPortalTarget is PortalDestination.PlanHabit &&
                                    highlightedPortalTarget.habitId == habit.id

                                Box(
                                    modifier = Modifier.then(
                                        if (isPortalTarget) {
                                            Modifier.onGloballyPositioned { coords ->
                                                onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                            }
                                        } else Modifier
                                    )
                                ) {
                                    MinimalWhiteHabitCard(
                                        habit = habit,
                                        doneDates = habitDoneDates,
                                        last7Dates = last7Dates,
                                        last28Days = last28Days,
                                        today = today,
                                        isEnglish = isEn,
                                        isHighlighted = isHighlighted,
                                        onToggleDate = { dateKey, wasDone ->
                                            onToggleHabitToday(habit.id, dateKey, wasDone)
                                        },
                                        onCardClick = { editingHabit = habit },
                                        onCardLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            overflowHabit = habit
                                        },
                                        onMoreClick = { overflowHabit = habit }
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    val starredGoals = state.goals.filter { it.isStarred }
                    val starredTasks = state.tasks.filter { it.isImportant }
                    val starredNotes = state.notes.filter { it.isStarred }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp)
                    ) {
                        item(key = "starred_header") {
                            PlansSectionHeaderRow(
                                title = if (isEn) "Important & Starred" else "Mục quan trọng",
                                subtitle = if (isEn) {
                                    "$starredCount starred items across your workspace"
                                } else {
                                    "$starredCount mục đã được gắn sao ưu tiên"
                                },
                                actionLabel = if (isEn) "New Goal" else "Mục tiêu",
                                onActionClick = { isCreatingGoal = true }
                            )
                        }

                        if (starredGoals.isEmpty() && starredTasks.isEmpty() && starredNotes.isEmpty()) {
                            item(key = "starred_empty") {
                                PlansEmptyStateCard(
                                    icon = Icons.Filled.Star,
                                    title = if (isEn) "No starred items yet" else "Chưa có mục quan trọng nào",
                                    subtitle = if (isEn) {
                                        "Star key goals, urgent tasks, or pinned notes to collect them here."
                                    } else {
                                        "Gắn sao cho mục tiêu trọng tâm, việc cần gấp hoặc ghi chú để truy cập nhanh tại đây."
                                    },
                                    ctaLabel = if (isEn) "Browse Goals" else "Xem Mục tiêu",
                                    onCtaClick = { scope.launch { pagerState.animateScrollToPage(1) } }
                                )
                            }
                        } else {
                            if (starredGoals.isNotEmpty()) {
                                item(key = "st_goals_group") {
                                    StarredGroupLabel(
                                        text = if (isEn) "Priority Goals (${starredGoals.size})" else "Mục tiêu ưu tiên (${starredGoals.size})"
                                    )
                                    MinimalWhiteCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                        Column {
                                            starredGoals.forEachIndexed { i, g ->
                                                if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider.copy(alpha = 0.5f))
                                                OneDriveFileRow(
                                                    title = g.title,
                                                    subtitle = "${if (isEn) "Goal" else "Mục tiêu"} · ${g.progressPercent}%",
                                                    icon = Icons.Filled.Flag,
                                                    iconTint = MaterialTheme.colorScheme.primary,
                                                    isStarred = true,
                                                    onClick = { detailGoalId = g.id },
                                                    onMoreClick = { overflowGoal = g }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (starredTasks.isNotEmpty()) {
                                item(key = "st_tasks_group") {
                                    StarredGroupLabel(
                                        text = if (isEn) "Urgent Tasks (${starredTasks.size})" else "Việc cần gấp (${starredTasks.size})"
                                    )
                                    MinimalWhiteCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                        Column {
                                            starredTasks.forEachIndexed { i, t ->
                                                if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider.copy(alpha = 0.5f))
                                                var showStarredStatusMenu by remember(t.id) { mutableStateOf(false) }
                                                val statusText = when (t.status) {
                                                    TaskStatus.DONE.name -> if (isEn) "Done" else "Đã xong"
                                                    TaskStatus.FAILED.name -> if (isEn) "Failed" else "Thất bại"
                                                    else -> if (isEn) "Pending" else "Chưa xong"
                                                }
                                                Box {
                                                    OneDriveFileRow(
                                                        title = t.title,
                                                        subtitle = "${t.category} · $statusText",
                                                        icon = when (t.status) {
                                                            TaskStatus.DONE.name -> Icons.Filled.CheckCircle
                                                            TaskStatus.FAILED.name -> Icons.Filled.Cancel
                                                            else -> Icons.Filled.Star
                                                        },
                                                        iconTint = when (t.status) {
                                                            TaskStatus.DONE.name -> DaySpaceTheme.colors.success
                                                            TaskStatus.FAILED.name -> MaterialTheme.colorScheme.error
                                                            else -> DaySpaceTheme.colors.folderAmber
                                                        },
                                                        isStarred = true,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onToggleTaskDone(t)
                                                        },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            showStarredStatusMenu = true
                                                        },
                                                        onMoreClick = { onOpenFolder(UtilityFolderType.TASKS) }
                                                    )
                                                    DropdownMenu(
                                                        expanded = showStarredStatusMenu,
                                                        onDismissRequest = { showStarredStatusMenu = false }
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = { Text(if (isEn) "Completed" else "Hoàn thành") },
                                                            leadingIcon = {
                                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DaySpaceTheme.colors.success)
                                                            },
                                                            onClick = {
                                                                showStarredStatusMenu = false
                                                                onSaveTask(t.copy(status = TaskStatus.DONE.name))
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text(if (isEn) "Failed" else "Thất bại", color = MaterialTheme.colorScheme.error) },
                                                            leadingIcon = {
                                                                Icon(Icons.Filled.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                                            },
                                                            onClick = {
                                                                showStarredStatusMenu = false
                                                                onSaveTask(t.copy(status = TaskStatus.FAILED.name))
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text(if (isEn) "To do" else "Chưa làm") },
                                                            leadingIcon = {
                                                                Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                            },
                                                            onClick = {
                                                                showStarredStatusMenu = false
                                                                onSaveTask(t.copy(status = TaskStatus.TODO.name))
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (starredNotes.isNotEmpty()) {
                                item(key = "st_notes_group") {
                                    StarredGroupLabel(
                                        text = if (isEn) "Pinned Notes (${starredNotes.size})" else "Ghi chú ghim (${starredNotes.size})"
                                    )
                                    MinimalWhiteCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                        Column {
                                            starredNotes.forEachIndexed { i, n ->
                                                if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider.copy(alpha = 0.5f))
                                                val targetFolder = when (n.noteType) {
                                                    "SHOPPING" -> UtilityFolderType.SHOPPING
                                                    "REMINDER" -> UtilityFolderType.REMINDERS
                                                    "DOCUMENT" -> UtilityFolderType.DOCUMENTS
                                                    "SNIPPET" -> UtilityFolderType.CODE_SNIPPETS
                                                    else -> UtilityFolderType.NOTES
                                                }
                                                OneDriveFileRow(
                                                    title = n.title,
                                                    subtitle = n.folderName,
                                                    icon = Icons.Filled.Repeat,
                                                    iconTint = MaterialTheme.colorScheme.primary,
                                                    isStarred = true,
                                                    onClick = { onOpenFolder(targetFolder) },
                                                    onMoreClick = { onOpenFolder(targetFolder) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Live Goal Detail Modal Sheet (opens on card tap instead of raw AlertDialog)
    val detailGoal = detailGoalId?.let { id -> state.goals.find { it.id == id } }
    if (detailGoal != null) {
        GoalDetailModalSheet(
            goal = detailGoal,
            isEnglish = isEn,
            onDismiss = { detailGoalId = null },
            onSaveGoal = onSaveGoal,
            onToggleStar = { onSaveGoal(detailGoal.copy(isStarred = !detailGoal.isStarred)) },
            onCreateTaskFromGoal = {
                onSaveTask(
                    TaskEntity(
                        title = detailGoal.nextSuggestedTaskTitle(),
                        description = "Từ kế hoạch: ${detailGoal.title}",
                        category = "Kế hoạch",
                        priority = detailGoal.priority,
                        dueDate = System.currentTimeMillis(),
                        isImportant = detailGoal.isStarred
                    )
                )
            },
            onOpenFullEditor = { editingGoal = detailGoal },
            onDelete = { deleteGoalConfirm = detailGoal }
        )
    }

    // Goal Long-Press / Overflow Sheet
    overflowGoal?.let { goal ->
        GoalLongPressSheet(
            goal = goal,
            isEnglish = isEn,
            showOpenPlansTab = false,
            onDismiss = { overflowGoal = null },
            onUpdateProgress = { pct -> onSaveGoal(goal.withProgressPercent(pct)) },
            onToggleStar = { onSaveGoal(goal.copy(isStarred = !goal.isStarred)) },
            onEdit = { editingGoal = goal },
            onDuplicate = {
                onSaveGoal(
                    goal.copy(
                        id = 0L,
                        title = "${goal.title} (bản sao)",
                        progressPercent = 0,
                        status = TaskStatus.TODO.name
                    )
                )
            },
            onCreateTaskFromGoal = {
                onSaveTask(
                    TaskEntity(
                        title = goal.nextSuggestedTaskTitle(),
                        description = "Từ kế hoạch: ${goal.title}",
                        category = "Kế hoạch",
                        priority = goal.priority,
                        dueDate = System.currentTimeMillis(),
                        isImportant = goal.isStarred
                    )
                )
            },
            onDelete = { deleteGoalConfirm = goal }
        )
    }

    // Habit Long-Press Sheet
    overflowHabit?.let { habit ->
        val todayKey = today.toString()
        val isDoneToday = state.habitRecords.any { it.habitId == habit.id && it.dateKey == todayKey && it.completed }
        ModalBottomSheet(onDismissRequest = { overflowHabit = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(habit.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                SheetActionRow(
                    Icons.Filled.CheckCircle,
                    if (isDoneToday) "Bỏ đánh dấu hôm nay" else "Đánh dấu hoàn thành hôm nay"
                ) {
                    onToggleHabitToday(habit.id, todayKey, isDoneToday)
                    overflowHabit = null
                }
                SheetActionRow(Icons.Filled.Edit, "Chỉnh sửa thói quen") {
                    editingHabit = habit
                    overflowHabit = null
                }
                SheetActionRow(Icons.Filled.Delete, "Xóa thói quen", isDestructive = true) {
                    deleteHabitConfirm = habit
                    overflowHabit = null
                }
            }
        }
    }

    // Event Overflow Sheet
    overflowEvent?.let { ev ->
        EventLongPressSheet(
            event = ev,
            isEnglish = isEn,
            showOpenPlansTab = false,
            onDismiss = { overflowEvent = null },
            onEdit = { editingEvent = ev },
            onDuplicateTomorrow = {
                onSaveEvent(
                    ev.copy(
                        id = 0L,
                        startMillis = ev.startMillis + 86_400_000L,
                        endMillis = ev.endMillis + 86_400_000L
                    )
                )
            },
            onDelete = { deleteEventConfirm = ev }
        )
    }

    // Create / Edit Event Dialog
    if (isCreatingEvent || editingEvent != null) {
        CalendarEventEditorDialog(
            initialEvent = editingEvent,
            defaultDate = selectedCalendarDate,
            isEnglish = isEn,
            onDismiss = {
                isCreatingEvent = false
                editingEvent = null
            },
            onSave = { updated ->
                onSaveEvent(updated)
                isCreatingEvent = false
                editingEvent = null
            }
        )
    }

    // Create / Edit Goal Dialog
    if (isCreatingGoal || editingGoal != null) {
        PlanGoalEditorDialog(
            initialGoal = editingGoal,
            isEnglish = isEn,
            onDismiss = {
                isCreatingGoal = false
                editingGoal = null
            },
            onSave = { updated ->
                onSaveGoal(updated)
                isCreatingGoal = false
                editingGoal = null
            }
        )
    }

    // Create / Edit Habit Dialog
    if (isCreatingHabit || editingHabit != null) {
        HabitEditorDialog(
            initialHabit = editingHabit,
            isEnglish = isEn,
            onDismiss = {
                isCreatingHabit = false
                editingHabit = null
            },
            onSave = { updated ->
                onSaveHabit(updated)
                isCreatingHabit = false
                editingHabit = null
            }
        )
    }

    // Delete Confirmations
    deleteGoalConfirm?.let { goal ->
        AlertDialog(
            onDismissRequest = { deleteGoalConfirm = null },
            title = { Text("Xác nhận xóa mục tiêu") },
            text = { Text("Bạn có chắc muốn xóa mục tiêu \"${goal.title}\"?") },
            confirmButton = {
                Button(onClick = { onDeleteGoal(goal); deleteGoalConfirm = null }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteGoalConfirm = null }) { Text("Hủy") } }
        )
    }

    deleteHabitConfirm?.let { habit ->
        AlertDialog(
            onDismissRequest = { deleteHabitConfirm = null },
            title = { Text("Xác nhận xóa thói quen") },
            text = { Text("Bạn có chắc muốn xóa thói quen \"${habit.title}\" và toàn bộ lịch sử chuỗi ngày?") },
            confirmButton = {
                Button(onClick = { onDeleteHabit(habit); deleteHabitConfirm = null }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteHabitConfirm = null }) { Text("Hủy") } }
        )
    }

    deleteEventConfirm?.let { ev ->
        AlertDialog(
            onDismissRequest = { deleteEventConfirm = null },
            title = { Text("Xác nhận xóa sự kiện") },
            text = { Text("Bạn có chắc muốn xóa sự kiện \"${ev.title}\"?") },
            confirmButton = {
                Button(onClick = { onDeleteEvent(ev); deleteEventConfirm = null }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteEventConfirm = null }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun StarredGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = DaySpaceTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun ContributionHeatmapCard(
    summary: ContributionSummary,
    isEnglish: Boolean,
    onStartFocus: (minutes: Int, isStopwatch: Boolean) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (isDark) {
        listOf(
            Color(0xFF161B22),
            Color(0xFF0E4429),
            Color(0xFF006D32),
            Color(0xFF26A641),
            Color(0xFF39D353)
        )
    } else {
        listOf(
            Color(0xFFEBEDF0),
            Color(0xFF9BE9A8),
            Color(0xFF40C463),
            Color(0xFF30A14E),
            Color(0xFF216E39)
        )
    }

    MinimalWhiteCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEnglish) "Activity Heatmap (12 weeks)" else "Nhịp độ 12 tuần (GitHub Style)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    val summaryLine = if (isEnglish) {
                        "${summary.totalContributions} actions · ${summary.currentStreak}d streak · ${summary.totalFocusMinutes}m Deep Work"
                    } else {
                        "${summary.totalContributions} hoạt động · Chuỗi ${summary.currentStreak} ngày · ${summary.totalFocusMinutes}p Deep Work"
                    }
                    AnimatedCounterText(
                        value = summaryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }

            // 12 columns (weeks) x 7 rows (days)
            val weekColumns = remember(summary.cells) { summary.cells.chunked(7) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekColumns.forEachIndexed { colIdx, week ->
                    StaggeredItemReveal(index = colIdx) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            week.forEach { cell ->
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(palette[cell.level.coerceIn(0, 4)])
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Deep Work:",
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                listOf(25, 50, 90).forEach { mins ->
                    FilterChip(
                        selected = false,
                        onClick = { onStartFocus(mins, false) },
                        label = { Text("${mins}p") }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { onStartFocus(60, true) },
                    label = { Text(if (isEnglish) "Free" else "Tự do") }
                )
            }
        }
    }
}
