package com.dayspace.app.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayspace.app.R
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.DevTemplate
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.AnimatedCounterText
import com.dayspace.app.ui.components.DaySpaceLottieAnimation
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.components.OneDriveFolderRow
import com.dayspace.app.ui.components.OneDrivePillStrip
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.components.RichCodeAndLinkText
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.text.NumberFormat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilesScreen(
    state: DaySpaceUiState,
    onOpenFolder: (UtilityFolderType?) -> Unit,
    onOpenJournalToday: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit,
    onDeleteJournal: (DailyJournalEntity) -> Unit,
    onNavigatePlans: () -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    onToggleTaskImportant: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onSaveNote: (NoteEntity) -> Unit,
    onTrashNote: (NoteEntity) -> Unit,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onStartFocusTask: (TaskEntity) -> Unit = {},
    onCopyDailyStandup: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var sortAsc by remember { mutableStateOf(false) }
    var taskFilter by remember { mutableStateOf("ALL") }
    var snippetFilter by remember { mutableStateOf("ALL") }
    var creatingSnippet by remember { mutableStateOf(false) }
    var overflowTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteConfirmTask by remember { mutableStateOf<TaskEntity?>(null) }

    var overflowNote by remember { mutableStateOf<NoteEntity?>(null) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

    var overflowExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deleteConfirmExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    var overflowJournal by remember { mutableStateOf<DailyJournalEntity?>(null) }
    var deleteConfirmJournal by remember { mutableStateOf<DailyJournalEntity?>(null) }

    val openFolder = state.openFolder
    val isEn = state.isEnglish

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // OneDrive Drill-in Subheader (Breadcrumb + Sort) — hidden at overview root to avoid redundant chrome
        if (openFolder != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onOpenFolder(null) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isEnglish) openFolder.titleEn else openFolder.titleVi,
                        style = MaterialTheme.typography.titleMedium,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                }
                val isSortableFolder = openFolder != UtilityFolderType.DEV_TOOLS &&
                    openFolder != UtilityFolderType.SCREEN_TIME
                if (isSortableFolder) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { sortAsc = !sortAsc }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp), tint = DaySpaceTheme.colors.textSecondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (sortAsc) "A-Z" else if (isEn) "Latest" else "Mới nhất",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }

        AnimatedContent(
            targetState = openFolder,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally(tween(220)) { it / 5 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(220)) { -it / 5 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(140)))
                }
            },
            label = "folderDrillTransition"
        ) { targetFolder ->
            when (targetFolder) {
            null -> {
                SpaceOverviewContent(
                    state = state,
                    onOpenFolder = { folder -> onOpenFolder(folder) },
                    onNavigatePlans = onNavigatePlans,
                    onOpenJournalToday = onOpenJournalToday,
                    onOpenJournal = onOpenJournal,
                    onToggleTaskDone = onToggleTaskDone,
                    onOpenSearch = onOpenSearch
                )
            }

            UtilityFolderType.TASKS -> {
                val filteredTasks = state.tasks
                    .filter {
                        when (taskFilter) {
                            "TODO" -> it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name
                            "DONE" -> it.status == TaskStatus.DONE.name
                            "FAILED" -> it.status == TaskStatus.FAILED.name
                            "IMPORTANT" -> it.isImportant
                            else -> true
                        }
                    }
                    .let { list -> if (sortAsc) list.sortedBy { it.title.lowercase() } else list }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        FlowRow(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to (if (isEn) "All" else "Tất cả"),
                                "TODO" to (if (isEn) "To do" else "Chưa xong"),
                                "DONE" to (if (isEn) "Done" else "Hoàn thành"),
                                "FAILED" to (if (isEn) "Failed" else "Thất bại"),
                                "IMPORTANT" to (if (isEn) "Important" else "Quan trọng")
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = taskFilter == key,
                                    onClick = { taskFilter = key },
                                    label = { Text(label) }
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = onCopyDailyStandup,
                                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(if (isEn) "Copy Standup" else "Copy Standup") }
                            )
                        }
                    }
                    if (filteredTasks.isEmpty()) {
                        item { EmptyFolderHint(if (isEn) "No tasks in this view yet." else "Chưa có công việc nào trong mục này.") }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            val isDone = task.status == TaskStatus.DONE.name
                            val isFailed = task.status == TaskStatus.FAILED.name
                            var showStatusMenu by remember(task.id) { mutableStateOf(false) }
                            val priEntry = TaskPriority.entries.find { it.name == task.priority }
                            val priLabel = if (isEn) (priEntry?.labelEn ?: "Medium") else (priEntry?.labelVi ?: "Trung bình")
                            val statusLabel = when {
                                isDone -> if (isEn) "Done" else "Đã xong"
                                isFailed -> if (isEn) "Failed" else "Thất bại"
                                else -> if (isEn) "Pending" else "Chưa xong"
                            }
                            val focusBadge = if (task.focusMinutes > 0) " · ${task.focusMinutes}p Deep Work" else ""
                            Box(modifier = Modifier.animateItem()) {
                                OneDriveFileRow(
                                    title = task.title,
                                    subtitle = if (isEn) {
                                        "${task.category} · Priority: $priLabel · $statusLabel$focusBadge"
                                    } else {
                                        "${task.category} · Ưu tiên: $priLabel · $statusLabel$focusBadge"
                                    },
                                    icon = when {
                                        isDone -> Icons.Filled.CheckCircle
                                        isFailed -> Icons.Filled.Cancel
                                        else -> Icons.Filled.RadioButtonUnchecked
                                    },
                                    iconTint = when {
                                        isDone -> DaySpaceTheme.colors.success
                                        isFailed -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    isStarred = task.isImportant,
                                    onClick = { onToggleTaskDone(task) },
                                    onLongClick = { showStatusMenu = true },
                                    onMoreClick = { overflowTask = task }
                                )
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
                    }
                }
            }

            UtilityFolderType.JOURNALS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        OneDriveFileRow(
                            title = if (isEn) "Write new journal entry" else "Viết bài nhật ký mới",
                            subtitle = if (isEn) "Capture today's moments (multiple entries/day)" else "Ghi lại khoảnh khắc hôm nay (hỗ trợ nhiều bài/ngày)",
                            icon = Icons.Filled.Book,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenJournalToday,
                            onMoreClick = onOpenJournalToday
                        )
                        OneDriveFileRow(
                            title = if (isEn) "Copy Daily Standup (Markdown)" else "Sao chép Daily Standup (Markdown)",
                            subtitle = if (isEn) "Summarize Done, Today & Blockers for Slack/Teams" else "Tổng hợp Đã làm, Hôm nay & Vướng mắc chỉ với 1 chạm",
                            icon = Icons.Filled.ContentCopy,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onCopyDailyStandup,
                            onMoreClick = onCopyDailyStandup
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    }
                    items(state.journals, key = { it.id }) { j ->
                        val timeStr = Instant.ofEpochMilli(j.createdAt)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                            .format(DateTimeFormatter.ofPattern("HH:mm"))
                        OneDriveFileRow(
                            title = if (isEn) "Journal ${j.dateKey} · $timeStr" else "Nhật ký ${j.dateKey} · $timeStr",
                            subtitle = j.completedSummary.ifBlank { j.freeNotes.ifBlank { if (isEn) "Tap to view or edit" else "Chạm để xem hoặc chỉnh sửa" } },
                            icon = Icons.Filled.Book,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            isStarred = j.rating >= 4,
                            onClick = { onOpenJournal(j) },
                            onMoreClick = { overflowJournal = j }
                        )
                    }
                }
            }

            UtilityFolderType.EXPENSES -> {
                val zoneId = remember { ZoneId.systemDefault() }
                val currentMonth = remember { YearMonth.now() }
                var expenseFilter by remember { mutableStateOf("ALL") } // ALL, EXPENSE, INCOME
                val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

                val monthList = remember(state.expenses, currentMonth, zoneId) {
                    state.expenses.filter { exp ->
                        !exp.note.startsWith("[PLANNED]") &&
                            YearMonth.from(Instant.ofEpochMilli(exp.dateMillis).atZone(zoneId).toLocalDate()) == currentMonth
                    }
                }
                val plannedExpenses = remember(state.expenses) {
                    state.expenses.filter { it.note.startsWith("[PLANNED]") }
                        .sortedByDescending { it.createdAt }
                }
                val totalPlanned = remember(plannedExpenses) { plannedExpenses.sumOf { it.amount } }
                val totalExpense = remember(monthList) { monthList.filter { !it.isIncome }.sumOf { it.amount } }
                val totalIncome = remember(monthList) { monthList.filter { it.isIncome }.sumOf { it.amount } }
                val balance = totalIncome - totalExpense
                val spendRatio = if (totalIncome > 0.0) (totalExpense / totalIncome).toFloat().coerceIn(0f, 1f) else if (totalExpense > 0.0) 1f else 0f
                val todayOfMonth = remember { java.time.LocalDate.now().dayOfMonth.coerceAtLeast(1) }
                val daysInMonth = remember(currentMonth) { currentMonth.lengthOfMonth() }
                val avgDailySpend = totalExpense / todayOfMonth
                val projectedMonthTotal = (avgDailySpend * daysInMonth) + totalPlanned

                val categoryBreakdown = remember(monthList) {
                    monthList
                        .filter { !it.isIncome }
                        .groupBy { it.category.ifBlank { if (isEn) "Other" else "Khác" } }
                        .map { (cat, list) -> cat to list.sumOf { it.amount } }
                        .sortedByDescending { it.second }
                        .take(5)
                }

                val filteredExpenses = remember(state.expenses, expenseFilter, sortAsc) {
                    val actualOnly = state.expenses.filter { !it.note.startsWith("[PLANNED]") }
                    val base = when (expenseFilter) {
                        "EXPENSE" -> actualOnly.filter { !it.isIncome }
                        "INCOME" -> actualOnly.filter { it.isIncome }
                        else -> actualOnly
                    }
                    if (sortAsc) base.sortedBy { it.title.lowercase() }
                    else base.sortedByDescending { it.dateMillis }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Monthly Overview Card + Quick Add Buttons
                    item(key = "expense_summary") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isEn) "Month ${currentMonth.monthValue}/${currentMonth.year}" else "Tháng ${currentMonth.monthValue}/${currentMonth.year}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DaySpaceTheme.colors.textSecondary
                                        )
                                        AnimatedCounterText(
                                            value = "${if (balance >= 0) "+" else "-"}${nf.format(kotlin.math.abs(balance))}đ",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = if (balance >= 0) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    editingExpense = ExpenseEntity(
                                                        id = 0L,
                                                        title = "",
                                                        amount = 0.0,
                                                        isIncome = false,
                                                        category = if (isEn) "Food" else "Ăn uống"
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = if (isEn) "Expense" else "Chi",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = DaySpaceTheme.colors.success.copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    editingExpense = ExpenseEntity(
                                                        id = 0L,
                                                        title = "",
                                                        amount = 0.0,
                                                        isIncome = true,
                                                        category = if (isEn) "Salary" else "Thu nhập"
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, tint = DaySpaceTheme.colors.success, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = if (isEn) "Income" else "Thu",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = DaySpaceTheme.colors.success
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(if (isEn) "Income" else "Tổng thu", style = MaterialTheme.typography.labelSmall, color = DaySpaceTheme.colors.textSecondary)
                                        Text("+${nf.format(totalIncome)}đ", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, color = DaySpaceTheme.colors.success)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(if (isEn) "Spent" else "Tổng chi", style = MaterialTheme.typography.labelSmall, color = DaySpaceTheme.colors.textSecondary)
                                        Text("-${nf.format(totalExpense)}đ", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                                    }
                                }

                                OneDriveProgressBar(
                                    progress = spendRatio,
                                    color = if (spendRatio > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Upcoming & Projected Spending Card
                    item(key = "expense_forecast") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(0.5.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.75f), RoundedCornerShape(16.dp)),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isEn) "Projected & Upcoming" else "Chi tiêu dự đoán sắp tới",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DaySpaceTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Est. month-end: ~${nf.format(projectedMonthTotal.toLong())}đ · Avg ${nf.format(avgDailySpend.toLong())}đ/day"
                                            } else {
                                                "Dự kiến cuối tháng: ~${nf.format(projectedMonthTotal.toLong())}đ · TB ${nf.format(avgDailySpend.toLong())}đ/ngày"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (totalIncome > 0.0 && projectedMonthTotal > totalIncome) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                DaySpaceTheme.colors.textSecondary
                                            }
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                editingExpense = ExpenseEntity(
                                                    id = 0L,
                                                    title = "",
                                                    amount = 0.0,
                                                    isIncome = false,
                                                    category = if (isEn) "Bills" else "Hóa đơn",
                                                    note = "[PLANNED]"
                                                )
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = if (isEn) "Plan" else "Dự kiến",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                if (plannedExpenses.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                    plannedExpenses.forEach { planned ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { editingExpense = planned }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = planned.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = DaySpaceTheme.colors.textPrimary
                                                )
                                                Text(
                                                    text = "${planned.category} · ${nf.format(planned.amount)}đ",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                    color = DaySpaceTheme.colors.textSecondary
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = DaySpaceTheme.colors.success.copy(alpha = 0.14f),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            onSaveExpense(
                                                                planned.copy(
                                                                    note = planned.note.removePrefix("[PLANNED]").trim(),
                                                                    dateMillis = System.currentTimeMillis()
                                                                )
                                                            )
                                                        }
                                                ) {
                                                    Text(
                                                        text = if (isEn) "Paid" else "Đã chi",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = DaySpaceTheme.colors.success,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { deleteConfirmExpense = planned },
                                                    modifier = Modifier.size(26.dp)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(15.dp), tint = DaySpaceTheme.colors.textSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Category Breakdown Chart
                    if (categoryBreakdown.isNotEmpty() && totalExpense > 0.0) {
                        item(key = "expense_categories") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (isEn) "Top spending categories" else "Phân bổ chi tiêu tháng",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DaySpaceTheme.colors.textPrimary
                                    )
                                    val barColors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        Color(0xFF06B6D4),
                                        Color(0xFFF59E0B),
                                        Color(0xFF6366F1),
                                        DaySpaceTheme.colors.textSecondary
                                    )
                                    categoryBreakdown.forEachIndexed { idx, (cat, amt) ->
                                        val frac = (amt / totalExpense).toFloat().coerceIn(0f, 1f)
                                        val pct = (frac * 100f).toInt()
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(cat, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = DaySpaceTheme.colors.textPrimary)
                                                Text("${nf.format(amt)}đ ($pct%)", style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
                                            }
                                            OneDriveProgressBar(
                                                progress = frac,
                                                color = barColors[idx % barColors.size]
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "expense_filters") {
                        OneDrivePillStrip(
                            items = listOf(
                                "ALL" to (if (isEn) "All (${state.expenses.size})" else "Tất cả (${state.expenses.size})"),
                                "EXPENSE" to (if (isEn) "Expenses" else "Chi tiêu"),
                                "INCOME" to (if (isEn) "Income" else "Thu nhập")
                            ),
                            selectedKey = expenseFilter,
                            onSelect = { expenseFilter = it }
                        )
                    }

                    if (filteredExpenses.isEmpty()) {
                        item(key = "expense_empty") {
                            EmptyFolderHint(if (isEn) "No transactions yet. Tap + Expense or + Income above." else "Chưa có khoản thu/chi nào. Chạm + Chi hoặc + Thu ở trên để thêm.")
                        }
                    } else {
                        items(filteredExpenses, key = { it.id }) { exp ->
                            val dateStr = remember(exp.dateMillis) {
                                Instant.ofEpochMilli(exp.dateMillis).atZone(zoneId).toLocalDate()
                                    .format(DateTimeFormatter.ofPattern("dd/MM"))
                            }
                            OneDriveFileRow(
                                title = "${exp.title} (${if (exp.isIncome) "+" else "-"}${nf.format(exp.amount)}đ)",
                                subtitle = "${exp.category} · $dateStr${if (exp.note.isNotBlank()) " · ${exp.note}" else ""}",
                                icon = Icons.Filled.AttachMoney,
                                iconTint = if (exp.isIncome) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.error,
                                iconContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                onClick = { editingExpense = exp },
                                onMoreClick = { overflowExpense = exp }
                            )
                        }
                    }
                }
            }

            UtilityFolderType.DEV_TOOLS -> {
                DevToolboxContent(
                    isEnglish = isEn,
                    onSaveAsSnippet = { title, content, tags ->
                        onSaveNote(
                            NoteEntity(
                                title = title,
                                content = content,
                                noteType = "SNIPPET",
                                folderName = "Code Snippets",
                                tags = tags
                            )
                        )
                    }
                )
            }

            UtilityFolderType.SCREEN_TIME -> {
                PhoneUsageContent(isEnglish = isEn)
            }

            UtilityFolderType.CODE_SNIPPETS -> {
                val allSnippets = state.notes.filter { it.noteType == "SNIPPET" }
                val filteredSnippets = allSnippets.filter { snip ->
                    when (snippetFilter) {
                        "ALL" -> true
                        else -> snip.tags.contains(snippetFilter, ignoreCase = true) ||
                            snip.content.contains("```$snippetFilter", ignoreCase = true) ||
                            snip.title.contains(snippetFilter, ignoreCase = true)
                    }
                }.let { list -> if (sortAsc) list.sortedBy { it.title.lowercase() } else list }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        OneDriveFileRow(
                            title = if (isEn) "New Code Snippet" else "Tạo Code Snippet mới",
                            subtitle = if (isEn) "Syntax highlighting + 1-tap copy" else "Tô màu cú pháp + nút Copy 1 chạm",
                            icon = Icons.Filled.Code,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            onClick = { creatingSnippet = true },
                            onMoreClick = { creatingSnippet = true }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("ALL" to (if (isEn) "All" else "Tất cả"), "kotlin" to "Kotlin", "sql" to "SQL", "bash" to "Bash", "json" to "JSON", "python" to "Python", "git" to "Git", "bug" to "#bug")
                                .forEach { (key, label) ->
                                    FilterChip(
                                        selected = snippetFilter == key,
                                        onClick = { snippetFilter = key },
                                        label = { Text(label) }
                                    )
                                }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    }
                    if (filteredSnippets.isEmpty()) {
                        item {
                            EmptyFolderHint(
                                if (isEn) "No code snippets yet. Tap above to save your commands & fixes."
                                else "Chưa có Code Snippet nào. Chạm phía trên để lưu lệnh hay dùng & đoạn fix bug."
                            )
                        }
                    } else {
                        items(filteredSnippets, key = { it.id }) { snippet ->
                            Column(modifier = Modifier.fillMaxWidth().animateItem()) {
                                OneDriveFileRow(
                                    title = snippet.title,
                                    subtitle = snippet.tags.ifBlank { "Code Snippets" },
                                    icon = Icons.Filled.Code,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    isStarred = snippet.isStarred,
                                    onClick = { editingNote = snippet },
                                    onMoreClick = { overflowNote = snippet }
                                )
                                if (snippet.content.isNotBlank()) {
                                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                                        RichCodeAndLinkText(
                                            text = snippet.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.textPrimary,
                                            isEnglish = isEn,
                                            collapsedMaxLines = 5,
                                            onClickWhenNotLink = { editingNote = snippet }
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                            }
                        }
                    }
                }
            }

            else -> {
                val targetType = when (openFolder) {
                    UtilityFolderType.SHOPPING -> "SHOPPING"
                    UtilityFolderType.REMINDERS -> "REMINDER"
                    UtilityFolderType.DOCUMENTS -> "DOCUMENT"
                    else -> "NOTE"
                }
                val itemsList = state.notes.filter { it.noteType == targetType }
                val icon = when (openFolder) {
                    UtilityFolderType.SHOPPING -> Icons.Filled.ShoppingCart
                    UtilityFolderType.REMINDERS -> Icons.Filled.NotificationsActive
                    else -> Icons.Filled.Description
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (itemsList.isEmpty()) {
                        item { EmptyFolderHint(if (isEn) "This folder is empty. Tap + to create an item." else "Thư mục trống. Chạm nút + để thêm nội dung mới.") }
                    } else {
                        items(itemsList, key = { it.id }) { note ->
                            OneDriveFileRow(
                                title = note.title,
                                subtitle = note.content.ifBlank { note.tags.ifBlank { note.folderName } },
                                icon = icon,
                                iconTint = MaterialTheme.colorScheme.primary,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                isStarred = note.isStarred,
                                onClick = { editingNote = note },
                                onMoreClick = { overflowNote = note }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    // 3-dot Overflow Bottom Sheet for Task
    overflowTask?.let { task ->
        ModalBottomSheet(onDismissRequest = { overflowTask = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                SheetActionRow(Icons.Filled.CheckCircle, if (task.status == TaskStatus.DONE.name) (if (isEn) "Mark as pending" else "Đánh dấu chưa xong") else (if (isEn) "Mark as done" else "Đánh dấu hoàn thành")) {
                    onToggleTaskDone(task)
                    overflowTask = null
                }
                if (task.status != TaskStatus.FAILED.name) {
                    SheetActionRow(Icons.Filled.Cancel, if (isEn) "Mark as failed" else "Đánh dấu thất bại") {
                        onSaveTask(task.copy(status = TaskStatus.FAILED.name))
                        overflowTask = null
                    }
                }
                SheetActionRow(if (task.isImportant) Icons.Filled.StarOutline else Icons.Filled.Star, if (task.isImportant) (if (isEn) "Remove star" else "Bỏ gắn sao") else (if (isEn) "Mark important" else "Đánh dấu quan trọng")) {
                    onToggleTaskImportant(task)
                    overflowTask = null
                }
                SheetActionRow(Icons.Filled.PlayArrow, if (isEn) "Start Deep Work (25m)" else "Bắt đầu Deep Work (25 phút)") {
                    onStartFocusTask(task)
                    overflowTask = null
                }
                SheetActionRow(Icons.Filled.Edit, if (isEn) "Edit" else "Chỉnh sửa") {
                    editingTask = task
                    overflowTask = null
                }
                SheetActionRow(Icons.Filled.Delete, if (isEn) "Delete task" else "Xóa công việc", isDestructive = true) {
                    deleteConfirmTask = task
                    overflowTask = null
                }
            }
        }
    }

    // 3-dot Overflow Bottom Sheet for Note/Utility
    overflowNote?.let { note ->
        ModalBottomSheet(onDismissRequest = { overflowNote = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                SheetActionRow(Icons.Filled.Star, if (note.isStarred) (if (isEn) "Unstar" else "Bỏ gắn sao") else (if (isEn) "Star" else "Gắn sao")) {
                    onSaveNote(note.copy(isStarred = !note.isStarred))
                    overflowNote = null
                }
                SheetActionRow(Icons.Filled.Edit, if (isEn) "Edit" else "Chỉnh sửa") {
                    editingNote = note
                    overflowNote = null
                }
                SheetActionRow(Icons.Filled.Delete, if (isEn) "Move to Trash" else "Chuyển vào Thùng rác", isDestructive = true) {
                    onTrashNote(note)
                    overflowNote = null
                }
            }
        }
    }

    // 3-dot Overflow Bottom Sheet for Expense
    overflowExpense?.let { exp ->
        ModalBottomSheet(onDismissRequest = { overflowExpense = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(exp.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                SheetActionRow(Icons.Filled.Edit, if (isEn) "Edit" else "Chỉnh sửa") {
                    editingExpense = exp
                    overflowExpense = null
                }
                SheetActionRow(Icons.Filled.Delete, if (isEn) "Delete transaction" else "Xóa giao dịch", isDestructive = true) {
                    deleteConfirmExpense = exp
                    overflowExpense = null
                }
            }
        }
    }

    // 3-dot Overflow Bottom Sheet for Journal
    overflowJournal?.let { journal ->
        ModalBottomSheet(onDismissRequest = { overflowJournal = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(if (isEn) "Journal ${journal.dateKey}" else "Nhật ký ${journal.dateKey}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                SheetActionRow(Icons.Filled.Edit, if (isEn) "Open / Edit journal" else "Mở / Chỉnh sửa nhật ký") {
                    onOpenJournal(journal)
                    overflowJournal = null
                }
                SheetActionRow(Icons.Filled.Delete, if (isEn) "Delete journal" else "Xóa nhật ký", isDestructive = true) {
                    deleteConfirmJournal = journal
                    overflowJournal = null
                }
            }
        }
    }

    // Confirm Delete Journal Dialog
    deleteConfirmJournal?.let { journal ->
        AlertDialog(
            onDismissRequest = { deleteConfirmJournal = null },
            title = { Text(if (isEn) "Delete journal" else "Xác nhận xóa nhật ký") },
            text = { Text(if (isEn) "Delete journal for ${journal.dateKey}?" else "Bạn có chắc muốn xóa nhật ký ngày ${journal.dateKey}?") },
            confirmButton = {
                Button(onClick = { onDeleteJournal(journal); deleteConfirmJournal = null }) { Text(if (isEn) "Delete" else "Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmJournal = null }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Confirm Delete Expense Dialog
    deleteConfirmExpense?.let { exp ->
        AlertDialog(
            onDismissRequest = { deleteConfirmExpense = null },
            title = { Text(if (isEn) "Delete transaction" else "Xác nhận xóa giao dịch") },
            text = { Text(if (isEn) "Delete \"${exp.title}\"?" else "Bạn có chắc muốn xóa khoản \"${exp.title}\"?") },
            confirmButton = {
                Button(onClick = { onDeleteExpense(exp); deleteConfirmExpense = null }) { Text(if (isEn) "Delete" else "Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmExpense = null }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Confirm Delete Task Dialog
    deleteConfirmTask?.let { task ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTask = null },
            title = { Text(if (isEn) "Confirm deletion" else "Xác nhận xóa") },
            text = { Text(if (isEn) "Delete task \"${task.title}\"?" else "Bạn có chắc muốn xóa công việc \"${task.title}\"?") },
            confirmButton = {
                Button(onClick = {
                    onDeleteTask(task)
                    deleteConfirmTask = null
                }) { Text(if (isEn) "Delete" else "Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTask = null }) { Text(if (isEn) "Cancel" else "Hủy") }
            }
        )
    }

    // Edit Task Dialog
    editingTask?.let { task ->
        var title by remember(task.id) { mutableStateOf(task.title) }
        var desc by remember(task.id) { mutableStateOf(task.description) }
        var category by remember(task.id) { mutableStateOf(task.category) }
        var priority by remember(task.id) { mutableStateOf(task.priority) }
        var status by remember(task.id) { mutableStateOf(task.status) }
        var isImportant by remember(task.id) { mutableStateOf(task.isImportant) }
        AlertDialog(
            onDismissRequest = { editingTask = null },
            title = { Text(if (isEn) "Edit task" else "Chỉnh sửa công việc") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isEn) "Title" else "Tiêu đề") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isEn) "Description" else "Mô tả") }, minLines = 2)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(if (isEn) "Category" else "Danh mục") }, singleLine = true)
                    Text(if (isEn) "Priority" else "Mức ưu tiên", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(selected = priority == p.name, onClick = { priority = p.name }, label = { Text(if (isEn) p.labelEn else p.labelVi) })
                        }
                    }
                    Text(if (isEn) "Status" else "Trạng thái", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskStatus.entries.forEach { s ->
                            FilterChip(selected = status == s.name, onClick = { status = s.name }, label = { Text(if (isEn) s.labelEn else s.labelVi) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "Mark as important" else "Đánh dấu quan trọng")
                        Switch(checked = isImportant, onCheckedChange = { isImportant = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveTask(task.copy(title = title.trim(), description = desc.trim(), category = category.trim(), priority = priority, status = status, isImportant = isImportant))
                        editingTask = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { editingTask = null }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Create Code Snippet Dialog
    if (creatingSnippet) {
        var title by remember { mutableStateOf("") }
        var lang by remember { mutableStateOf("kotlin") }
        var code by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("#kotlin") }
        AlertDialog(
            onDismissRequest = { creatingSnippet = false },
            title = { Text(if (isEn) "New Code Snippet" else "Tạo Code Snippet mới") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isEn) "Title" else "Tiêu đề (vd: Git reset hard)") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("kotlin", "bash", "sql", "json", "python", "ts").forEach { l ->
                            FilterChip(
                                selected = lang == l,
                                onClick = {
                                    lang = l
                                    if (!tags.contains(l, true)) tags = "#$l"
                                },
                                label = { Text(l.uppercase()) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(if (isEn) "Code or Markdown" else "Dán code hoặc Markdown") },
                        minLines = 5,
                        maxLines = 10,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && code.isNotBlank(),
                    onClick = {
                        val trimmed = code.trim()
                        val finalBody = if (trimmed.contains("```")) trimmed else "```$lang\n$trimmed\n```"
                        onSaveNote(
                            NoteEntity(
                                title = title.trim(),
                                content = finalBody,
                                noteType = "SNIPPET",
                                folderName = "Code Snippets",
                                tags = tags.trim()
                            )
                        )
                        creatingSnippet = false
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { creatingSnippet = false }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Edit Note Dialog
    editingNote?.let { note ->
        var title by remember(note.id) { mutableStateOf(note.title) }
        var content by remember(note.id) { mutableStateOf(note.content) }
        var tags by remember(note.id) { mutableStateOf(note.tags) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text(if (isEn) "Edit item" else "Chỉnh sửa nội dung") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DevTemplate.entries.forEach { tpl ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    if (title.isBlank()) title = tpl.titleSuggestion(isEn)
                                    content = tpl.bodyTemplate(isEn)
                                    if (tags.isBlank()) tags = tpl.defaultTags
                                },
                                label = { Text(if (isEn) tpl.labelEn else tpl.labelVi) }
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isEn) "Title" else "Tiêu đề") }, singleLine = true)
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text(if (isEn) "Content" else "Nội dung") },
                        minLines = 4,
                        maxLines = 10,
                        textStyle = TextStyle(fontFamily = if (note.noteType == "SNIPPET") FontFamily.Monospace else FontFamily.Default, fontSize = 14.sp)
                    )
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text(if (isEn) "Tags" else "Thẻ (tag)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveNote(note.copy(title = title.trim(), content = content.trim(), tags = tags.trim()))
                        editingNote = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { editingNote = null }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Edit / Quick-Add Expense Dialog
    editingExpense?.let { exp ->
        var title by remember(exp.id, exp.isIncome) { mutableStateOf(exp.title) }
        var amountText by remember(exp.id, exp.isIncome) {
            mutableStateOf(
                if (exp.amount <= 0.0) ""
                else if (exp.amount % 1.0 == 0.0) exp.amount.toLong().toString()
                else exp.amount.toString()
            )
        }
        var category by remember(exp.id, exp.isIncome) { mutableStateOf(exp.category) }
        var isIncome by remember(exp.id, exp.isIncome) { mutableStateOf(exp.isIncome) }
        val categoryPresets = if (isIncome) {
            if (isEn) listOf("Salary", "Bonus", "Freelance", "Other") else listOf("Lương", "Thưởng", "Làm thêm", "Khác")
        } else {
            if (isEn) listOf("Food", "Transport", "Shopping", "Bills", "Health", "Other") else listOf("Ăn uống", "Di chuyển", "Mua sắm", "Hóa đơn", "Sức khỏe", "Khác")
        }
        val quickAmounts = listOf(20_000L to "20k", 50_000L to "50k", 100_000L to "100k", 200_000L to "200k", 500_000L to "500k")

        Dialog(
            onDismissRequest = { editingExpense = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                exp.note.startsWith("[PLANNED]") -> if (isEn) "Upcoming planned expense" else "Khoản chi dự kiến sắp tới"
                                exp.id == 0L -> if (isEn) "New transaction" else "Ghi chép thu / chi"
                                else -> if (isEn) "Edit transaction" else "Chỉnh sửa giao dịch"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        IconButton(onClick = { editingExpense = null }) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                false to (if (isEn) "Expense" else "Khoản chi"),
                                true to (if (isEn) "Income" else "Khoản thu")
                            ).forEach { (incomeFlag, label) ->
                                val selected = isIncome == incomeFlag
                                val activeColor = if (incomeFlag) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.error
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) activeColor.copy(alpha = 0.12f) else DaySpaceTheme.colors.surfaceSubtle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (selected) 1.5.dp else 0.75.dp,
                                            color = if (selected) activeColor else DaySpaceTheme.colors.divider,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { isIncome = incomeFlag }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) activeColor else DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text(if (isEn) "Amount (VND)" else "Số tiền (đ)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickAmounts.forEach { (amt, label) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = DaySpaceTheme.colors.surfaceSubtle,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(14.dp))
                                        .clickable { amountText = amt.toString() }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(if (isEn) "Title (e.g. Lunch, Coffee...)" else "Tên khoản (vd: Ăn trưa, Cà phê...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = if (isEn) "Category" else "Danh mục",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categoryPresets.forEach { cat ->
                                val selected = category == cat
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else DaySpaceTheme.colors.surfaceSubtle,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 1.25.dp else 0.75.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            category = cat
                                            if (title.isBlank()) title = cat
                                        }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else DaySpaceTheme.colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { editingExpense = null }) {
                            Text(if (isEn) "Cancel" else "Hủy")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val parsedAmount = amountText.replace(",", "").replace(".", "").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                        Button(
                            enabled = title.isNotBlank() && parsedAmount != null,
                            onClick = {
                                if (parsedAmount != null) {
                                    onSaveExpense(
                                        exp.copy(
                                            title = title.trim(),
                                            amount = parsedAmount,
                                            isIncome = isIncome,
                                            category = category.trim().ifBlank { if (isEn) "Other" else "Khác" }
                                        )
                                    )
                                }
                                editingExpense = null
                            }
                        ) {
                            Text(if (isEn) "Save" else "Lưu")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else DaySpaceTheme.colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun EmptyFolderHint(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DaySpaceLottieAnimation(
            rawRes = R.raw.lottie_empty_space,
            size = 84.dp
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = DaySpaceTheme.colors.textSecondary
        )
    }
}
