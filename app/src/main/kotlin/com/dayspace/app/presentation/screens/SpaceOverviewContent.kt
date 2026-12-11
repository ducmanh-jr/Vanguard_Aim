package com.dayspace.app.presentation.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.usage.PhoneUsageRepository
import com.dayspace.app.domain.model.DailyUsageSummary
import com.dayspace.app.domain.model.FocusGrade
import com.dayspace.app.domain.model.FocusScoreCalculator
import com.dayspace.app.domain.model.FocusScoreResult
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UsageEvaluation
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.formatUsageDuration
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.DaySpaceMotionSpecs
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SpaceOverviewContent(
    state: DaySpaceUiState,
    onOpenFolder: (UtilityFolderType) -> Unit,
    onNavigatePlans: () -> Unit,
    onOpenJournalToday: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit
) {
    val isEn = state.isEnglish
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasUsagePerm by remember { mutableStateOf(PhoneUsageRepository.hasUsageStatsPermission(context)) }
    var todayUsage by remember { mutableStateOf<DailyUsageSummary?>(null) }
    var showBreathingPause by remember { mutableStateOf(false) }

    val todayKey = remember { LocalDate.now().toString() }
    val todayHabitRecords = remember(state.habitRecords, todayKey) {
        state.habitRecords.filter { it.dateKey == todayKey }
    }
    val focusScore = remember(todayUsage, state.tasks, todayHabitRecords, state.habits.size) {
        FocusScoreCalculator.calculate(
            screenTimeMillis = if (hasUsagePerm) todayUsage?.totalMillis else null,
            tasks = state.tasks,
            habitRecordsToday = todayHabitRecords,
            totalHabitsCount = state.habits.size
        )
    }

    if (showBreathingPause) {
        MindfulBreathingDialog(
            isEnglish = isEn,
            onDismiss = { showBreathingPause = false }
        )
    }

    fun loadUsageIfAllowed() {
        val granted = PhoneUsageRepository.hasUsageStatsPermission(context)
        hasUsagePerm = granted
        if (granted) {
            scope.launch {
                todayUsage = PhoneUsageRepository.loadDailyUsage(context, dayOffset = 0, isEnglish = isEn)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                loadUsageIfAllowed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        loadUsageIfAllowed()
    }

    val openFolderOrPlans: (UtilityFolderType) -> Unit = { folder ->
        if (folder == UtilityFolderType.GOALS) onNavigatePlans() else onOpenFolder(folder)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Quick-Jump Pill Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickOrder = listOf(
                    UtilityFolderType.SCREEN_TIME,
                    UtilityFolderType.TASKS,
                    UtilityFolderType.EXPENSES,
                    UtilityFolderType.JOURNALS,
                    UtilityFolderType.GOALS,
                    UtilityFolderType.NOTES,
                    UtilityFolderType.SHOPPING,
                    UtilityFolderType.REMINDERS,
                    UtilityFolderType.DOCUMENTS,
                    UtilityFolderType.CODE_SNIPPETS,
                    UtilityFolderType.DEV_TOOLS
                )
                quickOrder.forEach { folder ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DaySpaceTheme.colors.surfaceSubtle,
                        modifier = Modifier
                            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { openFolderOrPlans(folder) }
                    ) {
                        Text(
                            text = if (isEn) folder.titleEn else folder.titleVi,
                            style = MaterialTheme.typography.labelMedium,
                            color = DaySpaceTheme.colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 2. Focus Score & Mindful Pause Hero
        item {
            StaggeredItemReveal(index = 0) {
                FocusScoreHeroCard(
                    result = focusScore,
                    isEnglish = isEn,
                    onStartBreathing = { showBreathingPause = true }
                )
            }
        }

        // 3. Hero Bento: Screen Time & Wake/Sleep Live Widget
        item {
            StaggeredItemReveal(index = 1) {
                ScreenTimeOverviewCard(
                    hasPermission = hasUsagePerm,
                    summary = todayUsage,
                    isEnglish = isEn,
                    onGrantPermission = { PhoneUsageRepository.openUsageAccessSettings(context) },
                    onOpenDetail = { onOpenFolder(UtilityFolderType.SCREEN_TIME) }
                )
            }
        }

        // 4. Two-Column Bento: Tasks (Interactive) + Expenses
        item {
            StaggeredItemReveal(index = 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TasksOverviewCard(
                        tasks = state.tasks,
                        isEnglish = isEn,
                        onToggleTask = onToggleTaskDone,
                        onOpenDetail = { onOpenFolder(UtilityFolderType.TASKS) },
                        modifier = Modifier.weight(1f)
                    )
                    ExpensesOverviewCard(
                        expenses = state.expenses,
                        isEnglish = isEn,
                        onOpenDetail = { onOpenFolder(UtilityFolderType.EXPENSES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Journals & Goals Overview
        item {
            StaggeredItemReveal(index = 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JournalsOverviewCard(
                        journals = state.journals,
                        isEnglish = isEn,
                        onOpenToday = onOpenJournalToday,
                        onOpenJournal = onOpenJournal,
                        onOpenDetail = { onOpenFolder(UtilityFolderType.JOURNALS) },
                        modifier = Modifier.weight(1f)
                    )
                    GoalsOverviewCard(
                        goalsCount = state.goals.size,
                        topGoalTitle = state.goals.firstOrNull()?.title,
                        topGoalProgress = state.goals.firstOrNull()?.let { g ->
                            (g.progressPercent / 100f).coerceIn(0f, 1f)
                        } ?: 0f,
                        isEnglish = isEn,
                        onOpenDetail = onNavigatePlans,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Notes, Shopping, Reminders Compact Grid
        item {
            StaggeredItemReveal(index = 4) {
                NotesAndRemindersOverviewCard(
                    notes = state.notes,
                    isEnglish = isEn,
                    onOpenFolder = onOpenFolder
                )
            }
        }

        // 7. Knowledge & Dev Tools Strip
        item {
            StaggeredItemReveal(index = 5) {
                DeveloperAndDocsStrip(
                    notes = state.notes,
                    isEnglish = isEn,
                    onOpenFolder = onOpenFolder
                )
            }
        }
    }
}

@Composable
private fun BentoCardHeader(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onActionClick)
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun ScreenTimeOverviewCard(
    hasPermission: Boolean,
    summary: DailyUsageSummary?,
    isEnglish: Boolean,
    onGrantPermission: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val detailLabel = if (isEnglish) "Details" else "Chi tiết"
    val evalColor = when (summary?.evaluation) {
        UsageEvaluation.LOW -> DaySpaceTheme.colors.success
        UsageEvaluation.MODERATE -> MaterialTheme.colorScheme.primary
        UsageEvaluation.HIGH -> DaySpaceTheme.colors.warning
        UsageEvaluation.EXCESSIVE -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            BentoCardHeader(
                icon = Icons.Filled.PhoneAndroid,
                iconTint = evalColor,
                title = if (isEnglish) "Today's Screen Time" else "Thời gian dùng hôm nay",
                actionLabel = detailLabel,
                onActionClick = onOpenDetail
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (!hasPermission) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) {
                            "Enable Usage Access to see live screen time & sleep rhythm."
                        } else {
                            "Bật quyền truy cập để xem thời gian dùng máy & giờ dậy/ngủ."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onGrantPermission)
                    ) {
                        Text(
                            text = if (isEnglish) "Enable" else "Cấp quyền",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            } else if (summary == null) {
                Text(
                    text = if (isEnglish) "Loading usage data..." else "Đang tải dữ liệu...",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            } else {
                val zoneId = ZoneId.systemDefault()
                val fmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
                val wakeStr = summary.wakeUpTimeMillis?.let {
                    Instant.ofEpochMilli(it).atZone(zoneId).toLocalTime().format(fmt)
                } ?: "--:--"
                val offStr = summary.sleepTimeMillis?.let {
                    Instant.ofEpochMilli(it).atZone(zoneId).toLocalTime().format(fmt)
                } ?: "--:--"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatUsageDuration(summary.totalMillis, isEnglish),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.evaluation == UsageEvaluation.EXCESSIVE) evalColor else DaySpaceTheme.colors.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = evalColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isEnglish) summary.evaluation.labelEn else summary.evaluation.labelVi,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = evalColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WbSunny, null, tint = DaySpaceTheme.colors.folderAmber, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(wakeStr, style = MaterialTheme.typography.labelSmall, color = DaySpaceTheme.colors.textSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bedtime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(offStr, style = MaterialTheme.typography.labelSmall, color = DaySpaceTheme.colors.textSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mini Bullet Bar
                val progress = ((summary.totalMillis / 3_600_000f) / 8f).coerceIn(0f, 1f)
                val barBg = DaySpaceTheme.colors.divider.copy(alpha = 0.5f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                ) {
                    drawRoundRect(barBg, size = size, cornerRadius = CornerRadius(3.dp.toPx()))
                    if (progress > 0f) {
                        drawRoundRect(
                            color = evalColor,
                            size = Size((size.width * progress).coerceAtLeast(6.dp.toPx()), size.height),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                    }
                }

                if (summary.apps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        summary.apps.take(3).forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.background,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(0.5.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(10.dp))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DaySpaceTheme.colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatUsageDuration(app.totalMillis, isEnglish),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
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

@Composable
private fun TasksOverviewCard(
    tasks: List<TaskEntity>,
    isEnglish: Boolean,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val doneCount = tasks.count { it.status == TaskStatus.DONE.name }
    val pendingTasks = tasks.filter { it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
    val progress = if (tasks.isNotEmpty()) doneCount.toFloat() / tasks.size.toFloat() else 0f

    Surface(
        modifier = modifier
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BentoCardHeader(
                icon = Icons.Filled.CheckCircle,
                iconTint = DaySpaceTheme.colors.success,
                title = if (isEnglish) "Tasks" else "Công việc",
                actionLabel = if (isEnglish) "All" else "Chi tiết",
                onActionClick = onOpenDetail
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isEnglish) "$doneCount/${tasks.size} done" else "$doneCount/${tasks.size} đã xong",
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = DaySpaceTheme.colors.success,
                trackColor = DaySpaceTheme.colors.divider.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (pendingTasks.isEmpty()) {
                Text(
                    text = if (isEnglish) "All caught up!" else "Đã xong hết!",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            } else {
                pendingTasks.take(2).forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleTask(task) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpensesOverviewCard(
    expenses: List<ExpenseEntity>,
    isEnglish: Boolean,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalAmount = expenses.sumOf { it.amount }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

    Surface(
        modifier = modifier
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BentoCardHeader(
                icon = Icons.Filled.AttachMoney,
                iconTint = DaySpaceTheme.colors.warning,
                title = if (isEnglish) "Expenses" else "Chi tiêu",
                actionLabel = if (isEnglish) "All" else "Chi tiết",
                onActionClick = onOpenDetail
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${formatter.format(totalAmount)} đ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isEnglish) "${expenses.size} entries" else "${expenses.size} giao dịch",
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            expenses.take(2).forEach { exp ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = exp.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatter.format(exp.amount),
                        style = MaterialTheme.typography.labelSmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalsOverviewCard(
    journals: List<DailyJournalEntity>,
    isEnglish: Boolean,
    onOpenToday: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = journals.firstOrNull()
    Surface(
        modifier = modifier
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BentoCardHeader(
                icon = Icons.Filled.Book,
                iconTint = MaterialTheme.colorScheme.primary,
                title = if (isEnglish) "Journals" else "Nhật ký",
                actionLabel = if (isEnglish) "All" else "Chi tiết",
                onActionClick = onOpenDetail
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isEnglish) "${journals.size} entries" else "${journals.size} trang viết",
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            val previewText = latest?.let { j ->
                j.completedSummary.ifBlank { j.achievements.ifBlank { j.freeNotes.ifBlank { j.dateKey } } }
            } ?: if (isEnglish) "Write today's reflection" else "Chạm để viết nhật ký hôm nay"
            Text(
                text = previewText,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (latest != null) onOpenJournal(latest) else onOpenToday()
                    }
            )
        }
    }
}

@Composable
private fun GoalsOverviewCard(
    goalsCount: Int,
    topGoalTitle: String?,
    topGoalProgress: Float,
    isEnglish: Boolean,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BentoCardHeader(
                icon = Icons.Filled.Flag,
                iconTint = DaySpaceTheme.colors.folderAmber,
                title = if (isEnglish) "Goals" else "Mục tiêu",
                actionLabel = if (isEnglish) "Plans" else "Chi tiết",
                onActionClick = onOpenDetail
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isEnglish) "$goalsCount active" else "$goalsCount mục tiêu",
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = topGoalTitle ?: if (isEnglish) "No goals yet" else "Chưa có mục tiêu",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { topGoalProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = DaySpaceTheme.colors.folderAmber,
                trackColor = DaySpaceTheme.colors.divider.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun NotesAndRemindersOverviewCard(
    notes: List<NoteEntity>,
    isEnglish: Boolean,
    onOpenFolder: (UtilityFolderType) -> Unit
) {
    val noteCount = notes.count { it.noteType == "NOTE" }
    val shopCount = notes.count { it.noteType == "SHOPPING" }
    val remCount = notes.count { it.noteType == "REMINDER" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactCountTile(
            icon = Icons.Filled.Description,
            tint = MaterialTheme.colorScheme.primary,
            title = if (isEnglish) "Notes" else "Ghi chú",
            countText = "$noteCount",
            onClick = { onOpenFolder(UtilityFolderType.NOTES) },
            modifier = Modifier.weight(1f)
        )
        CompactCountTile(
            icon = Icons.Filled.ShoppingCart,
            tint = DaySpaceTheme.colors.success,
            title = if (isEnglish) "Shopping" else "Mua sắm",
            countText = "$shopCount",
            onClick = { onOpenFolder(UtilityFolderType.SHOPPING) },
            modifier = Modifier.weight(1f)
        )
        CompactCountTile(
            icon = Icons.Filled.NotificationsActive,
            tint = DaySpaceTheme.colors.warning,
            title = if (isEnglish) "Reminders" else "Nhắc nhở",
            countText = "$remCount",
            onClick = { onOpenFolder(UtilityFolderType.REMINDERS) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DeveloperAndDocsStrip(
    notes: List<NoteEntity>,
    isEnglish: Boolean,
    onOpenFolder: (UtilityFolderType) -> Unit
) {
    val docCount = notes.count { it.noteType == "DOCUMENT" }
    val snipCount = notes.count { it.noteType == "SNIPPET" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactCountTile(
            icon = Icons.Filled.Description,
            tint = DaySpaceTheme.colors.folderAmber,
            title = if (isEnglish) "Docs" else "Tài liệu",
            countText = "$docCount",
            onClick = { onOpenFolder(UtilityFolderType.DOCUMENTS) },
            modifier = Modifier.weight(1f)
        )
        CompactCountTile(
            icon = Icons.Filled.Code,
            tint = MaterialTheme.colorScheme.primary,
            title = "Snippets",
            countText = "$snipCount",
            onClick = { onOpenFolder(UtilityFolderType.CODE_SNIPPETS) },
            modifier = Modifier.weight(1f)
        )
        CompactCountTile(
            icon = Icons.Filled.Terminal,
            tint = DaySpaceTheme.colors.success,
            title = if (isEnglish) "Dev Tools" else "Dev Tools",
            countText = "5",
            onClick = { onOpenFolder(UtilityFolderType.DEV_TOOLS) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CompactCountTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    countText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BentoSquishSurface(
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DaySpaceTheme.colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = countText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DaySpaceTheme.colors.textPrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoSquishSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.96f else 1f,
        animationSpec = DaySpaceMotionSpecs.SnappySpring,
        label = "bentoSquish"
    )

    LaunchedEffect(isPressed) {
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = DaySpaceTheme.colors.surfaceSubtle,
        content = content
    )
}

@Composable
private fun FocusScoreHeroCard(
    result: FocusScoreResult,
    isEnglish: Boolean,
    onStartBreathing: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val scoreColor = when (result.grade) {
        FocusGrade.EXCELLENT -> DaySpaceTheme.colors.success
        FocusGrade.GOOD -> MaterialTheme.colorScheme.primary
        FocusGrade.FAIR -> DaySpaceTheme.colors.warning
        FocusGrade.NEEDS_REST -> MaterialTheme.colorScheme.error
    }
    val ringAnim = remember(result.score) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(result.score, reduceMotion) {
        if (reduceMotion) ringAnim.snapTo(1f)
        else ringAnim.animateTo(1f, DaySpaceMotionSpecs.SoftSpring)
    }
    val trackColor = DaySpaceTheme.colors.divider.copy(alpha = 0.5f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 6.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = (result.score / 100f) * 360f * ringAnim.value,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${result.score}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isEnglish) "Focus Score" else "Điểm Cân Bằng",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = scoreColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (isEnglish) result.grade.labelEn else result.grade.labelVi,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scoreColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isEnglish) {
                        "Screen ${result.screenPoints}/40 · Tasks ${result.taskPoints}/35 · Habits ${result.habitFocusPoints}/25"
                    } else {
                        "Màn hình ${result.screenPoints}/40 · Việc ${result.taskPoints}/35 · Thói quen ${result.habitFocusPoints}/25"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onStartBreathing)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isEnglish) "Breathe" else "Thở 12s",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MindfulBreathingDialog(
    isEnglish: Boolean,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val breathScale = remember { Animatable(0.45f) }
    var phaseText by remember { mutableStateOf(if (isEnglish) "Inhale slowly..." else "Hít vào chậm rãi...") }

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        phaseText = if (isEnglish) "Inhale (4s)..." else "Hít vào (4 giây)..."
        breathScale.animateTo(1f, tween(4000))

        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        phaseText = if (isEnglish) "Hold (4s)..." else "Giữ hơi nhẹ (4 giây)..."
        delay(4000)

        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        phaseText = if (isEnglish) "Exhale (4s)..." else "Thở ra từ từ (4 giây)..."
        breathScale.animateTo(0.45f, tween(4000))

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        phaseText = if (isEnglish) "Mindful reset complete" else "Đã cân bằng lại tâm trí"
    }

    val ringColor = MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEnglish) "Mindful Pause" else "Khoảng lặng tập trung",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(148.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = (size.minDimension / 2f) * breathScale.value
                        drawCircle(color = ringColor.copy(alpha = 0.18f), radius = r)
                        drawCircle(color = ringColor.copy(alpha = 0.55f), radius = r * 0.65f)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Done" else "Xong")
            }
        }
    )
}
