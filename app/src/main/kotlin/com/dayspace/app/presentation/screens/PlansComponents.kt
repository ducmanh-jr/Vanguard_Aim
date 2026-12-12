package com.dayspace.app.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.R
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.GoalStepItem
import com.dayspace.app.domain.model.computeHabitStreak
import com.dayspace.app.domain.model.deadlineLabel
import com.dayspace.app.domain.model.frequencySummary
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.scheduledDaysSet
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withSteps
import com.dayspace.app.domain.model.withToggledStep
import com.dayspace.app.ui.components.AnimatedCheckBurst
import com.dayspace.app.ui.components.AnimatedCounterText
import com.dayspace.app.ui.components.DaySpaceLottieAnimation
import com.dayspace.app.ui.components.LocalCelebrationOrigin
import com.dayspace.app.ui.components.bouncyPress
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

internal data class DayCalendarSummary(
    val eventCount: Int = 0,
    val goalCount: Int = 0,
    val taskCount: Int = 0,
    val habitDoneCount: Int = 0
) {
    val totalCount: Int get() = eventCount + goalCount + taskCount + habitDoneCount
}

internal fun buildCalendarDaySummaries(
    events: List<CalendarEventEntity>,
    goals: List<GoalEntity>,
    tasks: List<TaskEntity>,
    habitRecords: List<HabitRecordEntity>,
    zoneId: ZoneId = ZoneId.systemDefault()
): Map<LocalDate, DayCalendarSummary> {
    val counts = HashMap<LocalDate, IntArray>()
    fun ensure(date: LocalDate): IntArray = counts.getOrPut(date) { IntArray(4) }

    events.forEach { ev ->
        val startDate = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(ev.endMillis).atZone(zoneId).toLocalDate()
        var d = startDate
        var guard = 0
        while (!d.isAfter(endDate) && guard < 60) {
            ensure(d)[0]++
            d = d.plusDays(1)
            guard++
        }
    }
    goals.forEach { goal ->
        goal.endDate?.let { end ->
            val d = Instant.ofEpochMilli(end).atZone(zoneId).toLocalDate()
            ensure(d)[1]++
        }
    }
    tasks.forEach { task ->
        task.dueDate?.let { due ->
            val d = Instant.ofEpochMilli(due).atZone(zoneId).toLocalDate()
            ensure(d)[2]++
        }
    }
    habitRecords.forEach { rec ->
        if (rec.completed) {
            runCatching { LocalDate.parse(rec.dateKey) }.getOrNull()?.let { d ->
                ensure(d)[3]++
            }
        }
    }

    return counts.mapValues { (_, arr) ->
        DayCalendarSummary(
            eventCount = arr[0],
            goalCount = arr[1],
            taskCount = arr[2],
            habitDoneCount = arr[3]
        )
    }
}

/**
 * Pure helper generating the 6x7 or 5x7 calendar grid cells (leading nulls + days of month)
 * starting on Monday (T2) so the Month calendar matches Vietnamese weekday convention.
 */
internal fun buildMonthCalendarCells(month: YearMonth): List<LocalDate?> {
    val firstDay = month.atDay(1)
    val leadingEmpty = firstDay.dayOfWeek.value - 1 // Monday = 1 -> 0 leading
    val daysCount = month.lengthOfMonth()
    val cells = ArrayList<LocalDate?>(leadingEmpty + daysCount)
    repeat(leadingEmpty) { cells.add(null) }
    for (day in 1..daysCount) {
        cells.add(month.atDay(day))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}

/**
 * Sliding white pill segmented bar synced 1:1 with HorizontalPager offset fraction.
 */
@Composable
internal fun PlansSegmentedTabBar(
    sections: List<Pair<String, Int>>,
    selectedIndex: Int,
    selectedTabFraction: Float = selectedIndex.toFloat(),
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val count = sections.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val clampedFraction = selectedTabFraction.coerceIn(0f, (count - 1).toFloat())

            // GPU-driven continuous white pill following finger swipe 1:1
            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .height(36.dp)
                    .graphicsLayer {
                        translationX = tabWidth.toPx() * clampedFraction
                    }
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                sections.forEachIndexed { index, (label, badgeCount) ->
                    val selected = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary,
                        animationSpec = tween(200),
                        label = "tabTextColor"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(index) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (badgeCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        else DaySpaceTheme.colors.divider.copy(alpha = 0.45f)
                                    )
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "$badgeCount",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimatedProgressRing(
    progressPercent: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    strokeWidth: Dp = 4.5.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = DaySpaceTheme.colors.surfaceSubtle
) {
    val clamped = progressPercent.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = clamped * 3.6f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "ringSweep"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            if (animatedSweep > 0.5f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        Text(
            text = "$clamped%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (clamped >= 100) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textPrimary
        )
    }
}

@Composable
internal fun PlansSectionHeaderRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onActionClick,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                contentColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MinimalWhiteCard(
    modifier: Modifier = Modifier,
    borderColor: Color = DaySpaceTheme.colors.divider.copy(alpha = 0.70f),
    borderWidth: Dp = 0.85.dp,
    cornerRadius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.05f),
                spotColor = Color.Black.copy(alpha = 0.05f)
            )
            .border(width = borderWidth, color = borderColor, shape = shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .then(
                    when {
                        onClick != null && onLongClick != null -> Modifier.combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                        onClick != null -> Modifier.clickable(onClick = onClick)
                        else -> Modifier
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
internal fun PlansEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    showIcon: Boolean = false,
    modifier: Modifier = Modifier
) {
    MinimalWhiteCard(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (showIcon) 28.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showIcon) {
                Box(
                    modifier = Modifier
                        .size(78.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DaySpaceLottieAnimation(
                        rawRes = R.raw.lottie_empty_space,
                        size = 78.dp
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onCtaClick,
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.bouncyPress(0.95f)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(ctaLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun InteractiveCalendarCard(
    selectedDate: LocalDate,
    isMonthView: Boolean,
    daySummaries: Map<LocalDate, DayCalendarSummary>,
    isEnglish: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onToggleMonthView: (Boolean) -> Unit,
    onJumpToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val weekdayLabels = if (isEnglish) {
        listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    } else {
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    }
    val headerTitle = if (isEnglish) {
        "${selectedDate.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${selectedDate.year}"
    } else {
        "Tháng ${selectedDate.monthValue}, ${selectedDate.year}"
    }

    MinimalWhiteCard(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .animateContentSize(animationSpec = tween(260, easing = FastOutSlowInEasing)),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            onSelectDate(
                                if (isMonthView) selectedDate.minusMonths(1)
                                else selectedDate.minusWeeks(1)
                            )
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    IconButton(
                        onClick = {
                            onSelectDate(
                                if (isMonthView) selectedDate.plusMonths(1)
                                else selectedDate.plusWeeks(1)
                            )
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedVisibility(
                        visible = selectedDate != today,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onJumpToday)
                        ) {
                            Text(
                                text = if (isEnglish) "Today" else "Hôm nay",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DaySpaceTheme.colors.surfaceSubtle
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            listOf(false to (if (isEnglish) "Week" else "Tuần"), true to (if (isEnglish) "Month" else "Tháng")).forEach { (monthMode, lbl) ->
                                val active = isMonthView == monthMode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                        .clickable { onToggleMonthView(monthMode) }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (active) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekday labels row
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEachIndexed { idx, label ->
                    val isWeekend = idx >= 5
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isWeekend) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f) else DaySpaceTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = isMonthView to (if (isMonthView) YearMonth.from(selectedDate) else selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))),
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                },
                label = "calendarGridAnim"
            ) { (monthMode, anchorDate) ->
                if (!monthMode) {
                    val weekStart = anchorDate as LocalDate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 0..6) {
                            val d = weekStart.plusDays(i.toLong())
                            CalendarDayCell(
                                date = d,
                                isSelected = d == selectedDate,
                                isToday = d == today,
                                summary = daySummaries[d],
                                onClick = { onSelectDate(d) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    val ym = anchorDate as YearMonth
                    val cells = remember(ym) { buildMonthCalendarCells(ym) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        cells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { cellDate ->
                                    if (cellDate == null) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        CalendarDayCell(
                                            date = cellDate,
                                            isSelected = cellDate == selectedDate,
                                            isToday = cellDate == today,
                                            summary = daySummaries[cellDate],
                                            onClick = { onSelectDate(cellDate) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(8.dp))

            // Crisp semantic legend strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendDot(
                    color = MaterialTheme.colorScheme.primary,
                    label = if (isEnglish) "Event" else "Sự kiện"
                )
                CalendarLegendDot(
                    color = DaySpaceTheme.colors.folderAmber,
                    label = if (isEnglish) "Goal" else "Kế hoạch"
                )
                CalendarLegendDot(
                    color = DaySpaceTheme.colors.warning,
                    label = if (isEnglish) "Task" else "Việc làm"
                )
                CalendarLegendDot(
                    color = DaySpaceTheme.colors.success,
                    label = if (isEnglish) "Habit" else "Thói quen"
                )
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = DaySpaceTheme.colors.textSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    summary: DayCalendarSummary?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = summary?.totalCount ?: 0
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            total > 0 -> DaySpaceTheme.colors.surfaceSubtle.copy(alpha = 0.72f)
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "calDayBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "calDayScale"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    val warnColor = DaySpaceTheme.colors.warning
    val successColor = DaySpaceTheme.colors.success

    Box(
        modifier = modifier
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isSelected) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = primaryColor.copy(alpha = 0.35f),
                        spotColor = primaryColor.copy(alpha = 0.35f)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.2.dp, primaryColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                } else if (!isSelected && total > 0) {
                    Modifier.border(0.6.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                } else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        // Numeric count badge in top-right corner when day has activity
        if (total > 0) {
            val badgeText = if (total > 9) "9+" else "$total"
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 3.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isSelected) Color.White.copy(alpha = 0.24f)
                        else primaryColor.copy(alpha = 0.13f)
                    )
                    .padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    fontSize = 8.5.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else primaryColor
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${date.dayOfMonth}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected || isToday || total > 0) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> primaryColor
                    else -> DaySpaceTheme.colors.textPrimary
                }
            )
            Spacer(modifier = Modifier.height(3.dp))
            if (summary != null && summary.totalCount > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.eventCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else primaryColor)
                        )
                    }
                    if (summary.goalCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color(0xFFFFE57F) else amberColor)
                        )
                    }
                    if (summary.taskCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color(0xFFFFB085) else warnColor)
                        )
                    }
                    if (summary.habitDoneCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color(0xFFA5F3B4) else successColor)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.5.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TimelineEventRow(
    event: CalendarEventEntity,
    startTimeText: String,
    endTimeText: String,
    isHappeningNow: Boolean,
    isPast: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "liveEventPulse")
    val livePulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val glowBorder by animateColorAsState(
        targetValue = if (isHighlighted) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.divider.copy(alpha = 0.70f),
        animationSpec = tween(300),
        label = "evGlow"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Left Time Rail
        Column(
            modifier = Modifier
                .width(52.dp)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = startTimeText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isHappeningNow) FontWeight.Bold else FontWeight.SemiBold,
                color = when {
                    isHappeningNow -> MaterialTheme.colorScheme.primary
                    isPast -> DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f)
                    else -> DaySpaceTheme.colors.textPrimary
                }
            )
            if (endTimeText.isNotBlank()) {
                Text(
                    text = endTimeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary.copy(alpha = if (isPast) 0.55f else 0.85f)
                )
            }
        }

        // Timeline Node + Connector
        Column(
            modifier = Modifier
                .width(24.dp)
                .padding(top = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isHappeningNow) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                scaleX = livePulse
                                scaleY = livePulse
                            }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isHappeningNow -> MaterialTheme.colorScheme.primary
                                isPast -> DaySpaceTheme.colors.divider
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            }
                        )
                )
            }
        }

        // Right White Event Card
        MinimalWhiteCard(
            modifier = Modifier.weight(1f),
            borderColor = glowBorder,
            borderWidth = if (isHighlighted) 2.dp else 0.85.dp,
            cornerRadius = 14.dp,
            onClick = onClick,
            onLongClick = onLongClick
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = event.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (isHappeningNow) {
                            Text(
                                text = "• Live",
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.success,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPast) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (event.location.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = event.location,
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(onClick = onMoreClick, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        modifier = Modifier.size(18.dp),
                        tint = DaySpaceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FocusGoalHeroCard(
    goal: GoalEntity,
    isEnglish: Boolean,
    isHighlighted: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onToggleStep: (Int) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reportCelebrationOrigin = LocalCelebrationOrigin.current
    var mainCheckCenter by remember { mutableStateOf<Offset?>(null) }
    val steps = remember(goal.stepsJson) { goal.parsedSteps() }
    val nextStepIndex = remember(steps) { steps.indexOfFirst { !it.done } }
    val scopeLabel = GoalScope.entries.find { it.name == goal.scope }?.let {
        if (isEnglish) it.labelEn else it.labelVi
    } ?: "Tháng"
    val deadlineText = remember(goal.endDate, goal.progressPercent, goal.status, isEnglish) {
        goal.deadlineLabel(isEnglish)
    }

    val glowBorder by animateColorAsState(
        targetValue = if (isHighlighted) {
            DaySpaceTheme.colors.folderAmber
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        },
        animationSpec = tween(320),
        label = "heroGoalBorder"
    )

    MinimalWhiteCard(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .animateContentSize(tween(260, easing = FastOutSlowInEasing)),
        borderColor = glowBorder,
        borderWidth = if (isHighlighted) 2.dp else 1.dp,
        cornerRadius = 18.dp,
        onClick = onCardClick,
        onLongClick = onCardLongClick
    ) {
        Column(
            modifier = Modifier
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        radius = 480f
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    Color(0xFF06B6D4)
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (goal.isStarred) Icons.Filled.Star else Icons.Filled.Flag,
                            contentDescription = null,
                            tint = if (goal.isStarred) DaySpaceTheme.colors.folderAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isEnglish) "FOCUS PLAN · ${scopeLabel.uppercase()}" else "TIÊU ĐIỂM · ${scopeLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val doneCount = steps.count { it.done }
                    val meta = buildString {
                        if (steps.isNotEmpty()) append("$doneCount/${steps.size} ${if (isEnglish) "steps" else "bước"}")
                        if (deadlineText != null) {
                            if (isNotEmpty()) append(" · ")
                            append(deadlineText)
                        }
                    }
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                if (goal.progressPercent >= 100) {
                    DaySpaceLottieAnimation(
                        rawRes = R.raw.lottie_success_check,
                        size = 54.dp,
                        iterations = 1
                    )
                } else {
                    AnimatedProgressRing(
                        progressPercent = goal.progressPercent,
                        size = 54.dp,
                        strokeWidth = 5.dp,
                        activeColor = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onMoreClick, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        modifier = Modifier.size(18.dp),
                        tint = DaySpaceTheme.colors.textSecondary
                    )
                }
            }

            if (nextStepIndex >= 0) {
                val nextStep = steps[nextStepIndex]
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DaySpaceTheme.colors.surfaceSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleStep(nextStepIndex)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AnimatedContent(
                            targetState = nextStep.title,
                            transitionSpec = {
                                fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                            },
                            modifier = Modifier.weight(1f),
                            label = "heroNextStep"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = DaySpaceTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEnglish) "Done" else "Xong",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GoalDetailModalSheet(
    goal: GoalEntity,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSaveGoal: (GoalEntity) -> Unit,
    onToggleStar: () -> Unit,
    onCreateTaskFromGoal: () -> Unit,
    onOpenFullEditor: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reportCelebrationOrigin = LocalCelebrationOrigin.current
    var mainCheckCenter by remember { mutableStateOf<Offset?>(null) }
    val steps = remember(goal.stepsJson) { goal.parsedSteps() }
    var newStepText by remember { mutableStateOf("") }
    val scopeObj = GoalScope.entries.find { it.name == goal.scope }
    val scopeLabel = if (isEnglish) scopeObj?.labelEn ?: goal.scope else scopeObj?.labelVi ?: goal.scope
    val deadlineStr = remember(goal.endDate, goal.progressPercent, goal.status, isEnglish) {
        goal.deadlineLabel(isEnglish)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$scopeLabel${if (deadlineStr != null) " · $deadlineStr" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                }
                if (goal.progressPercent >= 100) {
                    DaySpaceLottieAnimation(
                        rawRes = R.raw.lottie_success_check,
                        size = 54.dp,
                        iterations = 1
                    )
                } else {
                    AnimatedProgressRing(
                        progressPercent = goal.progressPercent,
                        size = 54.dp,
                        strokeWidth = 5.dp,
                        activeColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (goal.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = goal.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isEnglish) "Progress (${goal.progressPercent}%)" else "Tiến độ (${goal.progressPercent}%)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary
            )
            Slider(
                value = goal.progressPercent.toFloat(),
                onValueChange = { onSaveGoal(goal.withProgressPercent(it.roundToInt())) },
                valueRange = 0f..100f
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isEnglish) "Steps (${steps.count { it.done }}/${steps.size})" else "Các bước thực hiện (${steps.count { it.done }}/${steps.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            steps.forEachIndexed { idx, step ->
                GoalStepChecklistItem(
                    step = step,
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveGoal(goal.withToggledStep(idx))
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            val submitQuickStep: () -> Unit = {
                val trimmed = newStepText.trim()
                if (trimmed.isNotBlank()) {
                    onSaveGoal(goal.withSteps(steps + GoalStepItem(trimmed, done = false)))
                    newStepText = ""
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newStepText,
                    onValueChange = { newStepText = it },
                    placeholder = { Text(if (isEnglish) "Add a quick step..." else "Thêm nhanh một bước...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickStep() }),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    enabled = newStepText.isNotBlank(),
                    onClick = submitQuickStep,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add step")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onToggleStar()
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(
                        imageVector = if (goal.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = if (goal.isStarred) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (goal.isStarred) (if (isEnglish) "Starred" else "Đã gắn sao") else (if (isEnglish) "Star" else "Gắn sao"))
                }
                OutlinedButton(
                    onClick = {
                        onCreateTaskFromGoal()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isEnglish) "Push to Tasks" else "Đẩy vào Việc làm")
                }
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenFullEditor()
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isEnglish) "Edit all" else "Sửa chi tiết")
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onDelete()
                    }
                ) {
                    Text(
                        text = if (isEnglish) "Delete" else "Xóa",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
internal fun TodayHabitSummaryCard(
    doneTodayCount: Int,
    totalCount: Int,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val pct = if (totalCount <= 0) 0 else (doneTodayCount * 100 / totalCount).coerceIn(0, 100)
    val allDone = totalCount > 0 && doneTodayCount >= totalCount
    MinimalWhiteCard(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        borderColor = if (allDone) DaySpaceTheme.colors.success.copy(alpha = 0.45f) else DaySpaceTheme.colors.divider.copy(alpha = 0.70f),
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnglish) "Today's Rhythm" else "Nhịp thói quen hôm nay",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = when {
                        allDone && isEnglish -> "All $totalCount habits completed today!"
                        allDone -> "Xuất sắc! Hoàn thành đủ $totalCount/$totalCount thói quen hôm nay"
                        isEnglish -> "$doneTodayCount of $totalCount completed · Tap a circle below"
                        else -> "Đã xong $doneTodayCount/$totalCount thói quen · Chạm vòng tròn để tích"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (allDone) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            AnimatedProgressRing(
                progressPercent = pct,
                size = 48.dp,
                strokeWidth = 4.5.dp,
                activeColor = if (allDone) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MinimalWhiteHabitCard(
    habit: HabitEntity,
    doneDates: Set<String>,
    last7Dates: List<LocalDate>,
    last28Days: List<String>,
    today: LocalDate,
    isEnglish: Boolean,
    isHighlighted: Boolean,
    onToggleDate: (String, Boolean) -> Unit,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reportCelebrationOrigin = LocalCelebrationOrigin.current
    var mainCheckCenter by remember { mutableStateOf<Offset?>(null) }
    val todayKey = today.toString()
    val scheduledDays = remember(habit.frequencyDays) { habit.scheduledDaysSet() }
    val isScheduledToday = today.dayOfWeek.value in scheduledDays
    val isDoneToday = todayKey in doneDates
    val streak = remember(doneDates, habit.frequencyDays) {
        computeHabitStreak(habit, doneDates)
    }
    val freqLabel = remember(habit.frequencyDays, isEnglish) {
        habit.frequencySummary(isEnglish)
    }
    val scheduledIn28 = remember(habit.frequencyDays, last28Days) {
        last28Days.count { dStr ->
            runCatching { LocalDate.parse(dStr).dayOfWeek.value in scheduledDays }.getOrDefault(true)
        }.coerceAtLeast(1)
    }
    val doneIn28 = remember(doneDates, last28Days) { last28Days.count { it in doneDates } }
    val ratePct = ((doneIn28 * 100f) / scheduledIn28).toInt().coerceIn(0, 100)

    val glowBorder by animateColorAsState(
        targetValue = if (isHighlighted) {
            DaySpaceTheme.colors.folderAmber
        } else if (isDoneToday) {
            DaySpaceTheme.colors.success.copy(alpha = 0.35f)
        } else {
            DaySpaceTheme.colors.divider.copy(alpha = 0.70f)
        },
        animationSpec = tween(320),
        label = "habitCardBorder"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isDoneToday) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "habitCheckBounce"
    )

    MinimalWhiteCard(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        borderColor = glowBorder,
        borderWidth = if (isHighlighted) 2.dp else 0.85.dp,
        cornerRadius = 16.dp,
        onClick = onCardClick,
        onLongClick = onCardLongClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .bouncyPress(pressedScale = 0.88f)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(
                            if (isDoneToday) DaySpaceTheme.colors.success.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        )
                        .onGloballyPositioned { mainCheckCenter = it.boundsInRoot().center }
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!isDoneToday) {
                                mainCheckCenter?.let(reportCelebrationOrigin)
                            }
                            onToggleDate(todayKey, isDoneToday)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedCheckBurst(
                        checked = isDoneToday,
                        tint = DaySpaceTheme.colors.success
                    ) {
                        Icon(
                            imageVector = if (isDoneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = "Toggle habit",
                            tint = if (isDoneToday) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = DaySpaceTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val scheduleHint = if (!isScheduledToday && !isDoneToday) {
                        if (isEnglish) " · Rest day" else " · Ngày nghỉ"
                    } else ""
                    Text(
                        text = "$freqLabel · ${if (isEnglish) "$ratePct% (28d)" else "Đều $ratePct%"}$scheduleHint",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (streak > 0) DaySpaceTheme.colors.warning.copy(alpha = 0.12f) else DaySpaceTheme.colors.surfaceSubtle
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (streak > 0) DaySpaceTheme.colors.warning else DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        AnimatedCounterText(
                            value = "$streak",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (streak > 0) DaySpaceTheme.colors.warning else DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
                IconButton(onClick = onMoreClick, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        modifier = Modifier.size(18.dp),
                        tint = DaySpaceTheme.colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clean 7-day circle rhythm strip (replaces dense 28 tiny rectangles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                last7Dates.forEach { d ->
                    val dKey = d.toString()
                    val active = dKey in doneDates
                    val isToday = d == today
                    val isScheduled = d.dayOfWeek.value in scheduledDays
                    val weekdayShort = when (d.dayOfWeek) {
                        DayOfWeek.MONDAY -> if (isEnglish) "M" else "T2"
                        DayOfWeek.TUESDAY -> if (isEnglish) "T" else "T3"
                        DayOfWeek.WEDNESDAY -> if (isEnglish) "W" else "T4"
                        DayOfWeek.THURSDAY -> if (isEnglish) "T" else "T5"
                        DayOfWeek.FRIDAY -> if (isEnglish) "F" else "T6"
                        DayOfWeek.SATURDAY -> if (isEnglish) "S" else "T7"
                        DayOfWeek.SUNDAY -> if (isEnglish) "S" else "CN"
                    }
                    val dotScale by animateFloatAsState(
                        targetValue = if (active) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "habitDotScale"
                    )
                    val dotBg by animateColorAsState(
                        targetValue = when {
                            active -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else -> DaySpaceTheme.colors.surfaceSubtle
                        },
                        animationSpec = tween(200),
                        label = "habitDotBg"
                    )

                    var dotCenter by remember { mutableStateOf<Offset?>(null) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .bouncyPress(pressedScale = 0.88f)
                            .clip(RoundedCornerShape(10.dp))
                            .onGloballyPositioned { dotCenter = it.boundsInRoot().center }
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!active) {
                                    dotCenter?.let(reportCelebrationOrigin)
                                }
                                onToggleDate(dKey, active)
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .clip(CircleShape)
                                .background(dotBg)
                                .then(
                                    if (isToday && !active) {
                                        Modifier.border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${d.dayOfMonth}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    active -> MaterialTheme.colorScheme.onPrimary
                                    isToday -> MaterialTheme.colorScheme.primary
                                    isScheduled -> DaySpaceTheme.colors.textPrimary
                                    else -> DaySpaceTheme.colors.textSecondary.copy(alpha = 0.55f)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isToday) (if (isEnglish) "Now" else "Nay") else weekdayShort,
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

