package com.dayspace.app.presentation.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.computeHabitStreak
import com.dayspace.app.domain.model.deadlineLabel
import com.dayspace.app.domain.model.frequencySummary
import com.dayspace.app.domain.model.nextSuggestedTaskTitle
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.scheduledDaysSet
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withToggledStep
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.components.OneDrivePillStrip
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    portalFocusTarget: PortalDestination? = null,
    highlightedPortalTarget: PortalDestination? = null,
    onReportTargetRect: (PortalDestination, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val isEn = state.isEnglish
    var selectedSection by remember {
        mutableIntStateOf(
            when (portalFocusTarget) {
                is PortalDestination.PlanGoal -> 1
                is PortalDestination.PlanHabit -> 2
                else -> 0
            }
        )
    } // 0: Lịch, 1: Mục tiêu, 2: Thói quen, 3: Quan trọng
    var calendarMode by remember {
        mutableStateOf(
            if (portalFocusTarget is PortalDestination.PlanEvent) {
                if (state.calendarEvents.any { it.id == portalFocusTarget.eventId }) "DAY" else "MONTH"
            } else "DAY"
        )
    } // DAY, WEEK, MONTH
    var selectedCalendarDate by remember {
        mutableStateOf(
            if (portalFocusTarget is PortalDestination.PlanEvent) {
                state.calendarEvents.find { it.id == portalFocusTarget.eventId }?.let { ev ->
                    Instant.ofEpochMilli(ev.startMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                } ?: LocalDate.now()
            } else LocalDate.now()
        )
    }
    var goalScopeFilter by remember { mutableStateOf("ALL") } // ALL or GoalScope.name
    val haptic = LocalHapticFeedback.current
    val eventsListState = rememberLazyListState()
    val goalsListState = rememberLazyListState()
    val habitsListState = rememberLazyListState()

    val sortedGoalsAll = remember(state.goals, goalScopeFilter) {
        val base = if (goalScopeFilter == "ALL") state.goals else state.goals.filter { it.scope == goalScopeFilter }
        base.sortedWith(
            compareBy<GoalEntity> { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
                .thenByDescending { it.isStarred }
                .thenByDescending { it.updatedAt }
        )
    }

    LaunchedEffect(portalFocusTarget) {
        when (portalFocusTarget) {
            is PortalDestination.PlanGoal -> {
                selectedSection = 1
                goalScopeFilter = "ALL"
                val allSorted = state.goals.sortedWith(
                    compareBy<GoalEntity> { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
                        .thenByDescending { it.isStarred }
                        .thenByDescending { it.updatedAt }
                )
                val idx = allSorted.indexOfFirst { it.id == portalFocusTarget.goalId }
                if (idx > 1) {
                    goalsListState.scrollToItem(idx + 1) // +1 for scope strip header
                }
            }
            is PortalDestination.PlanEvent -> {
                selectedSection = 0
                val ev = state.calendarEvents.find { it.id == portalFocusTarget.eventId }
                if (ev != null) {
                    calendarMode = "DAY"
                    selectedCalendarDate = Instant.ofEpochMilli(ev.startMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                } else {
                    calendarMode = "MONTH"
                }
            }
            is PortalDestination.PlanHabit -> {
                selectedSection = 2
                val idx = state.habits.indexOfFirst { it.id == portalFocusTarget.habitId }
                if (idx > 0) {
                    habitsListState.scrollToItem(idx)
                }
            }
            else -> Unit
        }
    }

    var overflowGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var deleteGoalConfirm by remember { mutableStateOf<GoalEntity?>(null) }

    var overflowHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var deleteHabitConfirm by remember { mutableStateOf<HabitEntity?>(null) }

    var overflowEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var deleteEventConfirm by remember { mutableStateOf<CalendarEventEntity?>(null) }

    val sections = if (state.isEnglish) {
        listOf("Calendar", "Goals", "Habits", "Starred")
    } else {
        listOf("Lịch cá nhân", "Mục tiêu", "Thói quen", "Quan trọng")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        OneDrivePillStrip(
            items = sections.mapIndexed { index, title -> index.toString() to title },
            selectedKey = selectedSection.toString(),
            onSelect = { selectedSection = it.toIntOrNull() ?: 0 }
        )
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        when (selectedSection) {
            0 -> {
                val zoneId = ZoneId.systemDefault()
                val sdf = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
                val dayMonthFmt = remember { DateTimeFormatter.ofPattern("dd/MM") }
                val now = System.currentTimeMillis()
                val today = LocalDate.now()

                val rangeStartMillis: Long
                val rangeEndMillis: Long
                when (calendarMode) {
                    "DAY" -> {
                        rangeStartMillis = selectedCalendarDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                        rangeEndMillis = selectedCalendarDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
                    }
                    "WEEK" -> {
                        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                        val weekEnd = weekStart.plusDays(7)
                        rangeStartMillis = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
                        rangeEndMillis = weekEnd.atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
                    }
                    else -> {
                        val monthStart = today.withDayOfMonth(1)
                        val monthEnd = monthStart.plusMonths(1)
                        rangeStartMillis = monthStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
                        rangeEndMillis = monthEnd.atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
                    }
                }

                val filteredEvents = state.calendarEvents.filter { ev ->
                    ev.startMillis <= rangeEndMillis && ev.endMillis >= rangeStartMillis
                }.sortedBy { it.startMillis }

                val deadlineTasks = state.tasks.filter { task ->
                    val due = task.dueDate ?: return@filter false
                    when (calendarMode) {
                        "DAY" -> due in rangeStartMillis..rangeEndMillis
                        "WEEK" -> due in rangeStartMillis..rangeEndMillis
                        else -> true
                    }
                }

                LazyColumn(
                    state = eventsListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        OneDrivePillStrip(
                            items = listOf(
                                "DAY" to (if (isEn) "Day" else "Theo ngày"),
                                "WEEK" to (if (isEn) "Week" else "Tuần này"),
                                "MONTH" to (if (isEn) "Month" else "Tháng này")
                            ),
                            selectedKey = calendarMode,
                            onSelect = { calendarMode = it }
                        )
                    }
                    if (calendarMode == "DAY") {
                        item(key = "cal_day_strip") {
                            val dayOptions = remember(today) {
                                (-1..5).map { today.plusDays(it.toLong()) }
                            }
                            OneDrivePillStrip(
                                items = dayOptions.map { d ->
                                    val lbl = when (d) {
                                        today.minusDays(1) -> if (isEn) "Yesterday" else "Hôm qua"
                                        today -> if (isEn) "Today" else "Hôm nay"
                                        today.plusDays(1) -> if (isEn) "Tomorrow" else "Ngày mai"
                                        else -> d.format(dayMonthFmt)
                                    }
                                    d.toString() to lbl
                                },
                                selectedKey = selectedCalendarDate.toString(),
                                onSelect = { selectedCalendarDate = runCatching { LocalDate.parse(it) }.getOrDefault(today) }
                            )
                        }
                    }
                    if (filteredEvents.isEmpty() && deadlineTasks.isEmpty()) {
                        item {
                            Text(
                                text = if (isEn) {
                                    "No scheduled events or deadlines in this range. Tap + to add."
                                } else {
                                    "Chưa có lịch trình hoặc hạn công việc trong khoảng này. Chạm nút + để thêm sự kiện."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(filteredEvents, key = { "ev_${it.id}" }) { ev ->
                            val startZdt = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId)
                            val endZdt = Instant.ofEpochMilli(ev.endMillis).atZone(zoneId)
                            val timePart = if (ev.isAllDay) {
                                "${startZdt.format(dayMonthFmt)} · ${if (isEn) "All day" else "Cả ngày"}"
                            } else {
                                "${startZdt.format(dayMonthFmt)} · ${startZdt.format(timeFmt)}–${endZdt.format(timeFmt)}"
                            }
                            val statusTag = when {
                                now in ev.startMillis..ev.endMillis -> if (isEn) " · Happening now" else " · Đang diễn ra"
                                ev.endMillis < now -> if (isEn) " · Past" else " · Đã qua"
                                else -> ""
                            }
                            val locPart = if (ev.location.isNotBlank()) " · ${ev.location}" else ""
                            val isPortalTarget = portalFocusTarget is PortalDestination.PlanEvent &&
                                portalFocusTarget.eventId == ev.id
                            val isHighlighted = highlightedPortalTarget is PortalDestination.PlanEvent &&
                                highlightedPortalTarget.eventId == ev.id
                            val highlightBorderColor by animateColorAsState(
                                targetValue = if (isHighlighted) DaySpaceTheme.colors.folderAmber else Color.Transparent,
                                animationSpec = tween(300),
                                label = "eventHighlight"
                            )
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (isPortalTarget) {
                                            Modifier.onGloballyPositioned { coords ->
                                                onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                            }
                                        } else Modifier
                                    )
                                    .border(
                                        width = if (isHighlighted) 2.dp else 0.dp,
                                        color = highlightBorderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .combinedClickable(
                                    onClick = { editingEvent = ev },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        overflowEvent = ev
                                    }
                                )
                            ) {
                                OneDriveFileRow(
                                    title = ev.title,
                                    subtitle = "${ev.category} · $timePart$locPart$statusTag",
                                    icon = Icons.Filled.Event,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    onClick = { editingEvent = ev },
                                    onMoreClick = { overflowEvent = ev }
                                )
                            }
                        }
                        items(deadlineTasks, key = { "due_${it.id}" }) { task ->
                            OneDriveFileRow(
                                title = "Hạn: ${task.title}",
                                subtitle = "Công việc · ${sdf.format(Date(task.dueDate ?: now))}",
                                icon = Icons.Filled.Flag,
                                iconTint = DaySpaceTheme.colors.warning,
                                isStarred = task.isImportant,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTaskDone(task)
                                },
                                onMoreClick = { onOpenFolder(UtilityFolderType.TASKS) }
                            )
                        }
                    }
                }
            }

            1 -> {
                val filteredGoals = sortedGoalsAll
                val doneGoalsCount = state.goals.count { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
                val activeGoalsCount = state.goals.size - doneGoalsCount

                LazyColumn(
                    state = goalsListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item(key = "goals_scope_strip") {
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
                        if (state.goals.isNotEmpty()) {
                            Text(
                                text = if (isEn) {
                                    "$activeGoalsCount in progress · $doneGoalsCount completed · Long-press a plan for quick actions"
                                } else {
                                    "$activeGoalsCount đang thực hiện · $doneGoalsCount hoàn thành · Nhấn giữ kế hoạch để thao tác nhanh"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (filteredGoals.isEmpty()) {
                        item {
                            Text(
                                text = if (state.goals.isEmpty()) {
                                    "Chưa có kế hoạch hay mục tiêu nào. Chạm nút + để tạo mục tiêu ngày/tuần/tháng/năm."
                                } else {
                                    "Không có kế hoạch nào trong phạm vi đã chọn."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(filteredGoals, key = { it.id }) { goal ->
                            val scopeLabel = GoalScope.entries.find { it.name == goal.scope }?.let {
                                if (isEn) it.labelEn else it.labelVi
                            } ?: "Tháng"
                            val steps = remember(goal.stepsJson) { goal.parsedSteps() }
                            val isPortalTarget = portalFocusTarget is PortalDestination.PlanGoal &&
                                portalFocusTarget.goalId == goal.id
                            val isHighlighted = highlightedPortalTarget is PortalDestination.PlanGoal &&
                                highlightedPortalTarget.goalId == goal.id
                            val glowColor by animateColorAsState(
                                targetValue = if (isHighlighted) DaySpaceTheme.colors.folderAmber else Color.Transparent,
                                animationSpec = tween(320),
                                label = "goalHighlight"
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .then(
                                        if (isPortalTarget) {
                                            Modifier.onGloballyPositioned { coords ->
                                                onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                            }
                                        } else Modifier
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isHighlighted) 2.dp else 0.dp,
                                        color = glowColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .combinedClickable(
                                        onClick = { editingGoal = goal },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            overflowGoal = goal
                                        }
                                    ),
                                color = DaySpaceTheme.colors.surfaceSubtle,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (goal.isStarred) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = DaySpaceTheme.colors.folderAmber,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = goal.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = DaySpaceTheme.colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "$scopeLabel · ${goal.progressPercent}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = { overflowGoal = goal },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.MoreVert,
                                                contentDescription = "Options",
                                                modifier = Modifier.size(18.dp),
                                                tint = DaySpaceTheme.colors.textSecondary
                                            )
                                        }
                                    }
                                    val deadlineText = remember(goal.endDate, goal.progressPercent, goal.status, isEn) {
                                        goal.deadlineLabel(isEn)
                                    }
                                    val isHighPriority = goal.priority == TaskPriority.HIGH.name && goal.progressPercent < 100
                                    if (isHighPriority || deadlineText != null) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (isHighPriority) {
                                                Text(
                                                    text = if (isEn) "High priority" else "Ưu tiên cao",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DaySpaceTheme.colors.warning
                                                )
                                            }
                                            if (deadlineText != null) {
                                                val isOverdue = deadlineText.startsWith("Quá hạn") || deadlineText.startsWith("Overdue")
                                                Text(
                                                    text = deadlineText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    if (goal.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(goal.description, style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
                                    }
                                    if (steps.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        steps.take(4).forEachIndexed { idx, step ->
                                            GoalStepChecklistItem(
                                                step = step,
                                                onToggle = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSaveGoal(goal.withToggledStep(idx))
                                                }
                                            )
                                        }
                                        if (steps.size > 4) {
                                            Text(
                                                text = if (isEn) "+${steps.size - 4} more steps..." else "+${steps.size - 4} bước khác...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OneDriveProgressBar(progress = goal.progressPercent / 100f)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val today = LocalDate.now()
                val todayKey = today.toString()
                val last28Days = remember {
                    (27 downTo 0).map { LocalDate.now().minusDays(it.toLong()).toString() }
                }
                val last7Dates = remember {
                    (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
                }
                LazyColumn(
                    state = habitsListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (state.habits.isEmpty()) {
                        item {
                            Text(
                                text = "Chưa có thói quen nào. Chạm nút + để tạo thói quen hằng ngày.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(state.habits, key = { it.id }) { habit ->
                            val habitDoneDates = state.habitRecords
                                .filter { it.habitId == habit.id && it.completed }
                                .map { it.dateKey }
                                .toSet()
                            val scheduledDays = remember(habit.frequencyDays) { habit.scheduledDaysSet() }
                            val isScheduledToday = today.dayOfWeek.value in scheduledDays
                            val isDoneToday = todayKey in habitDoneDates
                            val streak = remember(habitDoneDates, habit.frequencyDays) {
                                computeHabitStreak(habit, habitDoneDates)
                            }
                            val freqLabel = remember(habit.frequencyDays, isEn) {
                                habit.frequencySummary(isEn)
                            }
                            val scheduledIn28 = last28Days.count { dStr ->
                                runCatching { LocalDate.parse(dStr).dayOfWeek.value in scheduledDays }.getOrDefault(true)
                            }.coerceAtLeast(1)
                            val doneIn28 = last28Days.count { it in habitDoneDates }
                            val ratePct = ((doneIn28 * 100f) / scheduledIn28).toInt().coerceIn(0, 100)

                            val isPortalTarget = portalFocusTarget is PortalDestination.PlanHabit &&
                                portalFocusTarget.habitId == habit.id
                            val isHighlighted = highlightedPortalTarget is PortalDestination.PlanHabit &&
                                highlightedPortalTarget.habitId == habit.id
                            val habitGlowColor by animateColorAsState(
                                targetValue = if (isHighlighted) DaySpaceTheme.colors.folderAmber else Color.Transparent,
                                animationSpec = tween(320),
                                label = "habitHighlight"
                            )

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .then(
                                        if (isPortalTarget) {
                                            Modifier.onGloballyPositioned { coords ->
                                                onReportTargetRect(portalFocusTarget, coords.boundsInRoot())
                                            }
                                        } else Modifier
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isHighlighted) 2.dp else 0.dp,
                                        color = habitGlowColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .combinedClickable(
                                        onClick = { editingHabit = habit },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            overflowHabit = habit
                                        }
                                    ),
                                color = DaySpaceTheme.colors.surfaceSubtle,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleHabitToday(habit.id, todayKey, isDoneToday)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isDoneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = "Toggle habit",
                                                tint = if (isDoneToday) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(habit.title, style = MaterialTheme.typography.bodyLarge, color = DaySpaceTheme.colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                            val scheduleHint = if (!isScheduledToday && !isDoneToday) {
                                                if (isEn) " · Rest day" else " · Ngày nghỉ"
                                            } else ""
                                            Text(
                                                text = "$freqLabel · Chuỗi $streak · $ratePct% (28 ngày)$scheduleHint",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DaySpaceTheme.colors.textSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = DaySpaceTheme.colors.warning, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("$streak", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.warning)
                                        }
                                        IconButton(onClick = { overflowHabit = habit }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "Options", modifier = Modifier.size(18.dp), tint = DaySpaceTheme.colors.textSecondary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    // Interactive 7-day quick check-in / backfill strip
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        last7Dates.forEach { d ->
                                            val dKey = d.toString()
                                            val active = dKey in habitDoneDates
                                            val label = if (d == today) (if (isEn) "Now" else "Nay") else d.dayOfMonth.toString()
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (active) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleHabitToday(habit.id, dKey, active)
                                                    }
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) MaterialTheme.colorScheme.onPrimary else DaySpaceTheme.colors.textSecondary,
                                                    modifier = Modifier.padding(vertical = 5.dp),
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        last28Days.forEach { d ->
                                            val active = d in habitDoneDates
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (active) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val starredTasks = state.tasks.filter { it.isImportant }
                val starredGoals = state.goals.filter { it.isStarred }
                val starredNotes = state.notes.filter { it.isStarred }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (starredTasks.isEmpty() && starredGoals.isEmpty() && starredNotes.isEmpty()) {
                        item {
                            Text(
                                text = "Chưa có mục nào được gắn sao.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                    items(starredTasks, key = { "st_t_${it.id}" }) { t ->
                        OneDriveFileRow(
                            title = t.title,
                            subtitle = "Công việc · ${t.category} · ${if (t.status == TaskStatus.DONE.name) "Đã xong" else "Chưa xong"}",
                            icon = Icons.Filled.Star,
                            iconTint = DaySpaceTheme.colors.folderAmber,
                            isStarred = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTaskDone(t)
                            },
                            onMoreClick = { onOpenFolder(UtilityFolderType.TASKS) }
                        )
                    }
                    items(starredGoals, key = { "st_g_${it.id}" }) { g ->
                        OneDriveFileRow(
                            title = g.title,
                            subtitle = "Mục tiêu · ${g.progressPercent}%",
                            icon = Icons.Filled.Flag,
                            iconTint = MaterialTheme.colorScheme.primary,
                            isStarred = true,
                            onClick = { editingGoal = g },
                            onMoreClick = { editingGoal = g }
                        )
                    }
                    items(starredNotes, key = { "st_n_${it.id}" }) { n ->
                        val targetFolder = when (n.noteType) {
                            "SHOPPING" -> UtilityFolderType.SHOPPING
                            "REMINDER" -> UtilityFolderType.REMINDERS
                            "DOCUMENT" -> UtilityFolderType.DOCUMENTS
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
        val todayKey = LocalDate.now().toString()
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

    // Edit Event Dialog (full date/time/duration/category/location/notes)
    editingEvent?.let { ev ->
        CalendarEventEditorDialog(
            initialEvent = ev,
            isEnglish = isEn,
            onDismiss = { editingEvent = null },
            onSave = { updated ->
                onSaveEvent(updated)
                editingEvent = null
            }
        )
    }

    // Edit Goal Dialog (full fields + deadline + milestone steps)
    editingGoal?.let { goal ->
        PlanGoalEditorDialog(
            initialGoal = goal,
            isEnglish = isEn,
            onDismiss = { editingGoal = null },
            onSave = { updated ->
                onSaveGoal(updated)
                editingGoal = null
            }
        )
    }

    // Edit Habit Dialog (with repeat schedule days)
    editingHabit?.let { habit ->
        HabitEditorDialog(
            initialHabit = habit,
            isEnglish = isEn,
            onDismiss = { editingHabit = null },
            onSave = { updated ->
                onSaveHabit(updated)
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
