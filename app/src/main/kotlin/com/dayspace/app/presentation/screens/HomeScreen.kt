package com.dayspace.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.io.File
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class HomeFeedFilter(val labelVi: String, val labelEn: String) {
    ALL("Tất cả", "All"),
    TASKS("Việc cần làm", "Tasks"),
    JOURNAL("Nhật ký", "Journal"),
    PLANS("Kế hoạch", "Plans"),
    NOTES("Ghi chú", "Notes"),
    FINANCE("Chi tiêu", "Expenses"),
    PHOTOS("Ảnh", "Photos")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: DaySpaceUiState,
    onOpenJournalToday: () -> Unit,
    onOpenJournalDate: (String) -> Unit = { onOpenJournalToday() },
    onDeleteJournal: (DailyJournalEntity) -> Unit = {},
    onToggleTaskDone: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit = {},
    onDeleteTask: (TaskEntity) -> Unit = {},
    onTaskMoreClick: (TaskEntity) -> Unit,
    onSaveGoal: (GoalEntity) -> Unit = {},
    onDeleteGoal: (GoalEntity) -> Unit = {},
    onSaveNote: (NoteEntity) -> Unit = {},
    onDeleteNote: (NoteEntity) -> Unit = {},
    onOpenFolder: (UtilityFolderType) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenCreateSheet: () -> Unit = {},
    onToggleHabitToday: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val isEn = state.isEnglish
    val today = LocalDate.now()
    val todayKey = today.toString()
    val todayJournal = state.journals.find { it.dateKey == todayKey }
    val enabledWidgets = state.settings.homeWidgetsOrder
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    val displayName = state.settings.displayName.ifBlank { if (isEn) "You" else "Bạn" }
    val avatarPath = state.settings.avatarPath
    val initials = remember(displayName) {
        displayName.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.takeIf { ch -> ch.isLetterOrDigit() }?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "DS" }
    }

    val formattedDate = remember(isEn, todayKey) {
        today.format(
            DateTimeFormatter.ofPattern(
                "EEEE, dd/MM",
                if (isEn) Locale.ENGLISH else Locale.forLanguageTag("vi-VN")
            )
        ).replaceFirstChar { it.uppercase() }
    }

    val doneCount = state.tasks.count { it.status == TaskStatus.DONE.name }
    val totalCount = state.tasks.size
    val taskProgress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    val sortedTasks = remember(state.tasks) {
        state.tasks.sortedWith(
            compareBy<TaskEntity> { it.status == TaskStatus.DONE.name }
                .thenByDescending { it.isImportant }
                .thenByDescending { priorityWeight(it.priority) }
                .thenBy { it.dueDate ?: Long.MAX_VALUE }
                .thenByDescending { it.updatedAt }
        )
    }

    val todayStartMillis = remember(todayKey) {
        today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val upcomingEvents = remember(state.calendarEvents, todayStartMillis) {
        state.calendarEvents
            .filter { it.endMillis >= todayStartMillis }
            .sortedBy { it.startMillis }
            .take(3)
    }

    val todayHabitDoneIds = remember(state.habitRecords, todayKey) {
        state.habitRecords
            .filter { it.dateKey == todayKey && it.completed }
            .map { it.habitId }
            .toSet()
    }

    val activeGoals = remember(state.goals) {
        state.goals.sortedWith(
            compareByDescending<GoalEntity> { it.isStarred }
                .thenBy { it.status == TaskStatus.DONE.name }
                .thenByDescending { it.updatedAt }
        ).take(2)
    }

    val recentNotes = remember(state.notes) {
        state.notes.sortedWith(
            compareByDescending<NoteEntity> { it.isStarred }
                .thenByDescending { it.updatedAt }
        ).take(3)
    }

    val availableFilters = remember(
        state.tasks.size,
        state.journals.size,
        state.goals.size,
        state.habits.size,
        upcomingEvents.size,
        state.notes.size,
        state.expenses.size,
        state.collectionImages.size,
        enabledWidgets
    ) {
        buildList {
            add(HomeFeedFilter.ALL)
            if ("TASKS" in enabledWidgets) add(HomeFeedFilter.TASKS)
            if ("JOURNAL" in enabledWidgets) add(HomeFeedFilter.JOURNAL)
            if (state.goals.isNotEmpty() || state.habits.isNotEmpty() || upcomingEvents.isNotEmpty()) {
                add(HomeFeedFilter.PLANS)
            }
            if ("RECENT" in enabledWidgets && state.notes.isNotEmpty()) add(HomeFeedFilter.NOTES)
            if (state.expenses.isNotEmpty()) add(HomeFeedFilter.FINANCE)
            if ("PHOTOS" in enabledWidgets && state.collectionImages.isNotEmpty()) add(HomeFeedFilter.PHOTOS)
        }
    }

    var selectedFilter by remember { mutableStateOf(HomeFeedFilter.ALL) }
    if (selectedFilter !in availableFilters) {
        selectedFilter = HomeFeedFilter.ALL
    }

    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // 1. Personal Quick Composer Header
        item(key = "home_composer") {
            QuickStatusComposer(
                displayName = displayName,
                initials = initials,
                avatarPath = avatarPath,
                formattedDate = formattedDate,
                hasTodayJournal = todayJournal != null,
                isEnglish = isEn,
                onComposerClick = onOpenCreateSheet,
                onJournalClick = onOpenJournalToday
            )
            FilterChipStrip(
                filters = availableFilters,
                selected = selectedFilter,
                isEnglish = isEn,
                onSelect = { selectedFilter = it }
            )
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }

        // 2. To-do Tasks Feed Post
        if ("TASKS" in enabledWidgets && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.TASKS)) {
            item(key = "feed_tasks") {
                val visibleTasks = if (selectedFilter == HomeFeedFilter.TASKS) sortedTasks else sortedTasks.take(5)
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = if (totalCount == 0) {
                        if (isEn) "To-do" else "Việc cần làm"
                    } else {
                        if (isEn) "To-do · $doneCount/$totalCount" else "Việc cần làm · $doneCount/$totalCount"
                    },
                    showThreadLine = visibleTasks.isNotEmpty(),
                    menuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Add new task" else "Thêm việc mới") },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onOpenCreateSheet()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Open all tasks" else "Mở tất cả việc cần làm") },
                            leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onOpenFolder(UtilityFolderType.TASKS)
                            }
                        )
                    }
                ) {
                    if (visibleTasks.isEmpty()) {
                        Text(
                            text = if (isEn) {
                                "No tasks yet. Add what you want to finish today."
                            } else {
                                "Chưa có việc cần làm nào. Thêm đầu việc bạn muốn hoàn thành hôm nay."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FeedActionPill(
                            label = if (isEn) "+ New task" else "+ Thêm việc cần làm",
                            onClick = onOpenCreateSheet
                        )
                    } else {
                        visibleTasks.forEachIndexed { idx, task ->
                            val isDone = task.status == TaskStatus.DONE.name
                            FeedTaskRow(
                                task = task,
                                isDone = isDone,
                                isEnglish = isEn,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTaskDone(task)
                                },
                                onEdit = { editingTask = task },
                                onDelete = { onDeleteTask(task) }
                            )
                            if (idx < visibleTasks.lastIndex) {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isEn) {
                                    "${(taskProgress * 100).toInt()}% completed"
                                } else {
                                    "Hoàn thành ${(taskProgress * 100).toInt()}%"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (totalCount > visibleTasks.size) {
                                Text(
                                    text = if (isEn) "See all ($totalCount)" else "Xem tất cả ($totalCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DaySpaceTheme.colors.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onOpenFolder(UtilityFolderType.TASKS) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OneDriveProgressBar(progress = taskProgress)
                    }
                }
            }
        }

        // 3. Daily Journal Feed Post
        if ("JOURNAL" in enabledWidgets && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.JOURNAL)) {
            item(key = "feed_journal_today") {
                JournalFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    journal = todayJournal,
                    dateLabel = if (isEn) "Journal · Today" else "Nhật ký · Hôm nay",
                    isToday = true,
                    isEnglish = isEn,
                    onEditJournal = onOpenJournalToday,
                    onDeleteJournal = { j -> onDeleteJournal(j) }
                )
            }
            if (selectedFilter == HomeFeedFilter.JOURNAL) {
                val pastJournals = state.journals
                    .filter { it.dateKey != todayKey }
                    .sortedByDescending { it.dateKey }
                    .take(5)
                items(pastJournals, key = { "feed_past_journal_${it.id}" }) { past ->
                    JournalFeedPost(
                        displayName = displayName,
                        initials = initials,
                        avatarPath = avatarPath,
                        journal = past,
                        dateLabel = if (isEn) "Journal · ${past.dateKey}" else "Nhật ký · ${past.dateKey}",
                        isToday = false,
                        isEnglish = isEn,
                        onEditJournal = { onOpenJournalDate(past.dateKey) },
                        onDeleteJournal = { onDeleteJournal(past) }
                    )
                }
            }
        }

        // 4. Today's Habits Feed Post
        if (state.habits.isNotEmpty() && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.PLANS)) {
            item(key = "feed_habits") {
                val habitDoneCount = state.habits.count { it.id in todayHabitDoneIds }
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = if (isEn) {
                        "Habits · $habitDoneCount/${state.habits.size}"
                    } else {
                        "Thói quen · $habitDoneCount/${state.habits.size}"
                    },
                    showThreadLine = false,
                    menuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Edit & manage habits" else "Sửa & quản lý thói quen") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onSelectTab(MainTab.PLANS)
                            }
                        )
                    }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.habits.forEach { habit ->
                            val isDone = habit.id in todayHabitDoneIds
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isDone) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    DaySpaceTheme.colors.surfaceSubtle
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(
                                        width = 0.75.dp,
                                        color = if (isDone) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider,
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleHabitToday(habit.id, todayKey, isDone)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = habit.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isDone) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Upcoming Calendar Events Feed Post
        if (upcomingEvents.isNotEmpty() && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.PLANS)) {
            item(key = "feed_events") {
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = if (isEn) "Schedule · Upcoming" else "Lịch trình · Sắp tới",
                    showThreadLine = upcomingEvents.size > 1,
                    menuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(if (isEn) "View & edit schedule" else "Xem & sửa lịch trình") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onSelectTab(MainTab.PLANS)
                            }
                        )
                    }
                ) {
                    upcomingEvents.forEachIndexed { idx, event ->
                        EventFeedRow(
                            event = event,
                            isEnglish = isEn,
                            onClick = { onSelectTab(MainTab.PLANS) }
                        )
                        if (idx < upcomingEvents.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // 6. Goals Feed Posts
        if ((("RECENT" in enabledWidgets && selectedFilter == HomeFeedFilter.ALL) || selectedFilter == HomeFeedFilter.PLANS) && activeGoals.isNotEmpty()) {
            items(activeGoals, key = { "feed_goal_${it.id}" }) { goal ->
                GoalFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    goal = goal,
                    isEnglish = isEn,
                    onClick = { onSelectTab(MainTab.PLANS) },
                    onEdit = { editingGoal = goal },
                    onDelete = { onDeleteGoal(goal) }
                )
            }
        }

        // 7. Recent Notes Feed Posts
        if ((("RECENT" in enabledWidgets && selectedFilter == HomeFeedFilter.ALL) || selectedFilter == HomeFeedFilter.NOTES) && recentNotes.isNotEmpty()) {
            items(recentNotes, key = { "feed_note_${it.id}" }) { note ->
                NoteFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    note = note,
                    isEnglish = isEn,
                    onClick = { onOpenFolder(UtilityFolderType.NOTES) },
                    onEdit = { editingNote = note },
                    onDelete = { onDeleteNote(note) }
                )
            }
        }

        // 8. Expenses Summary Feed Post
        if (state.expenses.isNotEmpty() && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.FINANCE)) {
            item(key = "feed_expenses") {
                ExpenseFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    expenses = state.expenses,
                    isEnglish = isEn,
                    onClick = { onOpenFolder(UtilityFolderType.EXPENSES) }
                )
            }
        }

        // 9. Photos Feed Posts (each uploaded folder/board & loose photo batch as its own post)
        if ("PHOTOS" in enabledWidgets && state.collectionImages.isNotEmpty() && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.PHOTOS)) {
            val boardById = state.collections.associateBy { it.id }
            val photoPosts = state.collectionImages
                .groupBy { it.collectionId }
                .entries
                .map { (colId, imgs) ->
                    val sortedImgs = imgs.sortedByDescending { it.createdAt }
                    val boardName = colId?.let { boardById[it]?.name }
                    val latestTime = sortedImgs.firstOrNull()?.createdAt ?: 0L
                    Triple(colId, boardName, sortedImgs) to latestTime
                }
                .sortedByDescending { it.second }
                .map { it.first }
                .take(10)

            items(photoPosts, key = { (colId, _, _) -> "feed_photos_${colId ?: "loose"}" }) { (_, boardName, imgs) ->
                PhotosFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    boardName = boardName,
                    images = imgs,
                    isEnglish = isEn,
                    onPhotoClick = { onSelectTab(MainTab.PHOTOS) }
                )
            }
        }
    }

    // Inline Edit Dialogs for Home Feed Items
    editingTask?.let { task ->
        EditFeedTaskDialog(
            task = task,
            isEnglish = isEn,
            onDismiss = { editingTask = null },
            onSave = { updated ->
                onSaveTask(updated)
                editingTask = null
            }
        )
    }

    editingGoal?.let { goal ->
        EditFeedGoalDialog(
            goal = goal,
            isEnglish = isEn,
            onDismiss = { editingGoal = null },
            onSave = { updated ->
                onSaveGoal(updated)
                editingGoal = null
            }
        )
    }

    editingNote?.let { note ->
        EditFeedNoteDialog(
            note = note,
            isEnglish = isEn,
            onDismiss = { editingNote = null },
            onSave = { updated ->
                onSaveNote(updated)
                editingNote = null
            }
        )
    }
}

@Composable
private fun QuickStatusComposer(
    displayName: String,
    initials: String,
    avatarPath: String,
    formattedDate: String,
    hasTodayJournal: Boolean,
    isEnglish: Boolean,
    onComposerClick: () -> Unit,
    onJournalClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onComposerClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        UserFeedAvatar(
            initials = initials,
            avatarPath = avatarPath,
            size = 40.dp,
            showAddBadge = true
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "· $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (isEnglish) {
                    "What's on your mind today? Tap to add..."
                } else {
                    "Hôm nay bạn muốn ghi lại điều gì? Chạm để tạo mới..."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedActionPill(
                    label = if (hasTodayJournal) {
                        if (isEnglish) "Today's journal ✓" else "Nhật ký hôm nay ✓"
                    } else {
                        if (isEnglish) "Write journal" else "Viết nhật ký"
                    },
                    highlighted = hasTodayJournal,
                    onClick = onJournalClick
                )
                FeedActionPill(
                    label = if (isEnglish) "+ Quick add" else "+ Tạo nhanh",
                    onClick = onComposerClick
                )
            }
        }
    }
}

@Composable
private fun FilterChipStrip(
    filters: List<HomeFeedFilter>,
    selected: HomeFeedFilter,
    isEnglish: Boolean,
    onSelect: (HomeFeedFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { filter ->
            val isSelected = filter == selected
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) {
                    DaySpaceTheme.colors.textPrimary
                } else {
                    DaySpaceTheme.colors.surfaceSubtle
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(filter) }
            ) {
                Text(
                    text = if (isEnglish) filter.labelEn else filter.labelVi,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.background
                    } else {
                        DaySpaceTheme.colors.textSecondary
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun FeedPostContainer(
    displayName: String,
    initials: String,
    avatarPath: String,
    metaLabel: String,
    showThreadLine: Boolean,
    menuContent: @Composable (dismiss: () -> Unit) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val threadLineColor = DaySpaceTheme.colors.divider

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (showThreadLine) {
                        val lineX = 16.dp.toPx() + 19.dp.toPx()
                        val startY = 14.dp.toPx() + 38.dp.toPx() + 6.dp.toPx()
                        val endY = size.height - 14.dp.toPx()
                        if (endY > startY) {
                            drawLine(
                                color = threadLineColor,
                                start = Offset(lineX, startY),
                                end = Offset(lineX, endY),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                    }
                }
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier.width(40.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                UserFeedAvatar(
                    initials = initials,
                    avatarPath = avatarPath,
                    size = 38.dp,
                    showAddBadge = false
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = metaLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = "More options",
                                tint = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            menuContent { menuExpanded = false }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                content()
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
    }
}

@Composable
private fun UserFeedAvatar(
    initials: String,
    avatarPath: String,
    size: Dp,
    showAddBadge: Boolean
) {
    val hasAvatar = avatarPath.isNotBlank() && File(avatarPath).exists()
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            if (hasAvatar) {
                AsyncImage(
                    model = File(avatarPath),
                    contentDescription = "Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (showAddBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(DaySpaceTheme.colors.textPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.background,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun FeedActionPill(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            DaySpaceTheme.colors.surfaceSubtle
        },
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (highlighted) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FeedTaskRow(
    task: TaskEntity,
    isDone: Boolean,
    isEnglish: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var rowMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isDone) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.Medium,
                color = if (isDone) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val metaParts = buildList {
                add(task.category)
                if (task.priority == TaskPriority.HIGH.name && !isDone) {
                    add(if (isEnglish) "High priority" else "Ưu tiên cao")
                }
                task.dueDate?.let { due ->
                    val d = Instant.ofEpochMilli(due).atZone(ZoneId.systemDefault()).toLocalDate()
                    add(d.format(DateTimeFormatter.ofPattern("dd/MM")))
                }
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (task.isImportant) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = DaySpaceTheme.colors.folderAmber,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .size(16.dp)
            )
        }
        Box {
            IconButton(
                onClick = { rowMenuExpanded = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Task options",
                    tint = DaySpaceTheme.colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            DropdownMenu(
                expanded = rowMenuExpanded,
                onDismissRequest = { rowMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "Edit" else "Sửa") },
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    onClick = {
                        rowMenuExpanded = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "Delete" else "Xóa") },
                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                    onClick = {
                        rowMenuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun JournalFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    journal: DailyJournalEntity?,
    dateLabel: String,
    isToday: Boolean,
    isEnglish: Boolean,
    onEditJournal: () -> Unit,
    onDeleteJournal: (DailyJournalEntity) -> Unit
) {
    val images = remember(journal?.attachedImagePaths) {
        journal?.attachedImagePaths
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() && File(it).exists() }
            ?: emptyList()
    }
    val hasContent = journal != null && (
        journal.completedSummary.isNotBlank() ||
            journal.achievements.isNotBlank() ||
            journal.lessonsLearned.isNotBlank() ||
            journal.freeNotes.isNotBlank() ||
            images.isNotEmpty() ||
            journal.rating > 0
        )

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = dateLabel,
        showThreadLine = hasContent && images.isNotEmpty(),
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (journal != null) (if (isEnglish) "Edit journal" else "Sửa nhật ký") else (if (isEnglish) "Write journal" else "Viết nhật ký")) },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEditJournal()
                }
            )
            if (journal != null) {
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "Delete journal" else "Xóa nhật ký") },
                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                    onClick = {
                        dismiss()
                        onDeleteJournal(journal)
                    }
                )
            }
        }
    ) {
        if (!hasContent) {
            Text(
                text = if (isEnglish) {
                    "What memories, feelings, or lessons would you like to record today?"
                } else {
                    "Hôm nay bạn muốn ghi lại kỷ niệm, cảm nghĩ hay bài học gì?"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FeedActionPill(
                label = if (isEnglish) "Write today's journal" else "Viết nhật ký hôm nay",
                onClick = onEditJournal
            )
        } else {
            val mainText = journal.freeNotes.ifBlank {
                journal.completedSummary.ifBlank { journal.achievements }
            }
            if (mainText.isNotBlank()) {
                Text(
                    text = mainText,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onEditJournal)
                )
            }

            if (journal.lessonsLearned.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DaySpaceTheme.colors.surfaceSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEditJournal)
                ) {
                    Text(
                        text = "“${journal.lessonsLearned}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (images.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                AdaptiveMediaGallery(
                    paths = images,
                    onImageClick = onEditJournal
                )
            }

            if (journal.rating > 0 || isToday) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (journal.rating > 0) {
                        Text(
                            text = "★ ${journal.rating}/5",
                            style = MaterialTheme.typography.labelMedium,
                            color = DaySpaceTheme.colors.folderAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (isEnglish) "Open journal" else "Xem chi tiết",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onEditJournal)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EventFeedRow(
    event: CalendarEventEntity,
    isEnglish: Boolean,
    onClick: () -> Unit
) {
    val startZdt = remember(event.startMillis) {
        Instant.ofEpochMilli(event.startMillis).atZone(ZoneId.systemDefault())
    }
    val timeLabel = remember(event.startMillis, event.isAllDay, isEnglish) {
        if (event.isAllDay) {
            if (isEnglish) "All day · ${startZdt.format(DateTimeFormatter.ofPattern("dd/MM"))}"
            else "Cả ngày · ${startZdt.format(DateTimeFormatter.ofPattern("dd/MM"))}"
        } else {
            startZdt.format(DateTimeFormatter.ofPattern("HH:mm · dd/MM"))
        }
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DaySpaceTheme.colors.surfaceSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = if (event.location.isNotBlank()) "$timeLabel · ${event.location}" else timeLabel
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GoalFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    goal: GoalEntity,
    isEnglish: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val scopeLabel = remember(goal.scope, isEnglish) {
        val scope = GoalScope.entries.find { it.name == goal.scope }
        if (isEnglish) scope?.labelEn ?: goal.scope else scope?.labelVi ?: goal.scope
    }
    val hasImage = !goal.imagePath.isNullOrBlank() && File(goal.imagePath).exists()

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = if (isEnglish) "Goal · $scopeLabel" else "Mục tiêu · $scopeLabel",
        showThreadLine = hasImage,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Edit goal" else "Sửa mục tiêu") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete goal" else "Xóa mục tiêu") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
                }
            )
        }
    ) {
        Column(modifier = Modifier.clickable(onClick = onClick)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (goal.isStarred) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = DaySpaceTheme.colors.folderAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (goal.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = goal.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasImage) {
                Spacer(modifier = Modifier.height(8.dp))
                DaySpaceSafeImage(
                    path = goal.imagePath.orEmpty(),
                    contentDescription = goal.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 220.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnglish) "Progress" else "Tiến độ",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Text(
                    text = "${goal.progressPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            OneDriveProgressBar(progress = goal.progressPercent / 100f)
        }
    }
}

@Composable
private fun NoteFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    note: NoteEntity,
    isEnglish: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = "${note.folderName} · ${formatRelativeTime(note.updatedAt, isEnglish)}",
        showThreadLine = false,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Edit note" else "Sửa ghi chú") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete note" else "Xóa ghi chú") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (note.isStarred) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = DaySpaceTheme.colors.folderAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (note.tags.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = note.tags,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ExpenseFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    expenses: List<ExpenseEntity>,
    isEnglish: Boolean,
    onClick: () -> Unit
) {
    val totalExpense = remember(expenses) { expenses.filter { !it.isIncome }.sumOf { it.amount } }
    val totalIncome = remember(expenses) { expenses.filter { it.isIncome }.sumOf { it.amount } }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = if (isEnglish) "Expenses" else "Chi tiêu cá nhân",
        showThreadLine = false,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "View & edit expenses" else "Xem & sửa chi tiêu") },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onClick()
                }
            )
        }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DaySpaceTheme.colors.surfaceSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isEnglish) "Spent" else "Đã chi",
                        style = MaterialTheme.typography.labelSmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    Text(
                        text = "-${formatter.format(totalExpense)} đ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isEnglish) "Income" else "Thu nhập",
                        style = MaterialTheme.typography.labelSmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    Text(
                        text = "+${formatter.format(totalIncome)} đ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.success
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotosFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    boardName: String?,
    images: List<CollectionImageEntity>,
    isEnglish: Boolean,
    onPhotoClick: () -> Unit
) {
    val latest = images.first()
    val caption = latest.title.ifBlank { latest.description }
    val paths = remember(images) { images.take(10).map { it.localFilePath } }
    val relTime = formatRelativeTime(latest.createdAt, isEnglish)
    val metaLabel = if (boardName != null) {
        if (isEnglish) "Board \"$boardName\" · ${images.size} pins · $relTime"
        else "Bảng \"$boardName\" · ${images.size} ảnh · $relTime"
    } else {
        if (isEnglish) "Photos · ${images.size} · $relTime"
        else "Bộ sưu tập · ${images.size} ảnh · $relTime"
    }

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = metaLabel,
        showThreadLine = false,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = {
                    Text(
                        if (boardName != null) {
                            if (isEnglish) "Open board \"$boardName\"" else "Mở Bảng \"$boardName\""
                        } else {
                            if (isEnglish) "Open gallery" else "Mở bộ sưu tập"
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onPhotoClick()
                }
            )
        }
    ) {
        if (caption.isNotBlank()) {
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        AdaptiveMediaGallery(
            paths = paths,
            onImageClick = onPhotoClick
        )
    }
}

@Composable
private fun AdaptiveMediaGallery(
    paths: List<String>,
    onImageClick: () -> Unit
) {
    when (paths.size) {
        0 -> Unit
        1 -> {
            DaySpaceSafeImage(
                path = paths.first(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 280.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onImageClick)
            )
        }
        2 -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paths.forEach { path ->
                    DaySpaceSafeImage(
                        path = path,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onImageClick)
                    )
                }
            }
        }
        else -> {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(paths, key = { idx, path -> "${idx}_$path" }) { _, path ->
                    DaySpaceSafeImage(
                        path = path,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(172.dp)
                            .height(205.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onImageClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditFeedTaskDialog(
    task: TaskEntity,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var desc by remember(task.id) { mutableStateOf(task.description) }
    var category by remember(task.id) { mutableStateOf(task.category) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var isImportant by remember(task.id) { mutableStateOf(task.isImportant) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEnglish) "Edit task" else "Sửa việc cần làm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Title" else "Tên công việc") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isEnglish) "Description" else "Mô tả") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (isEnglish) "Category" else "Danh mục") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p.name,
                            onClick = { priority = p.name },
                            label = { Text(if (isEnglish) p.labelEn else p.labelVi) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEnglish) "Important" else "Quan trọng")
                    Switch(checked = isImportant, onCheckedChange = { isImportant = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        task.copy(
                            title = title.trim(),
                            description = desc.trim(),
                            category = category.ifBlank { "Cá nhân" },
                            priority = priority,
                            isImportant = isImportant
                        )
                    )
                }
            ) {
                Text(if (isEnglish) "Save" else "Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "Hủy")
            }
        }
    )
}

@Composable
private fun EditFeedGoalDialog(
    goal: GoalEntity,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (GoalEntity) -> Unit
) {
    var title by remember(goal.id) { mutableStateOf(goal.title) }
    var desc by remember(goal.id) { mutableStateOf(goal.description) }
    var progress by remember(goal.id) { mutableFloatStateOf(goal.progressPercent.toFloat()) }
    var isStarred by remember(goal.id) { mutableStateOf(goal.isStarred) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEnglish) "Edit goal" else "Sửa mục tiêu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Goal title" else "Tên mục tiêu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isEnglish) "Description" else "Mô tả") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isEnglish) "Progress: ${progress.toInt()}%" else "Tiến độ: ${progress.toInt()}%",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = progress,
                    onValueChange = { progress = it },
                    valueRange = 0f..100f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEnglish) "Starred" else "Đánh dấu sao")
                    Switch(checked = isStarred, onCheckedChange = { isStarred = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val pct = progress.toInt().coerceIn(0, 100)
                    onSave(
                        goal.copy(
                            title = title.trim(),
                            description = desc.trim(),
                            progressPercent = pct,
                            status = if (pct >= 100) TaskStatus.DONE.name else TaskStatus.IN_PROGRESS.name,
                            isStarred = isStarred
                        )
                    )
                }
            ) {
                Text(if (isEnglish) "Save" else "Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "Hủy")
            }
        }
    )
}

@Composable
private fun EditFeedNoteDialog(
    note: NoteEntity,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }
    var tags by remember(note.id) { mutableStateOf(note.tags) }
    var isStarred by remember(note.id) { mutableStateOf(note.isStarred) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEnglish) "Edit note" else "Sửa ghi chú") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Title" else "Tiêu đề") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (isEnglish) "Content" else "Nội dung") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEnglish) "Starred" else "Đánh dấu sao")
                    Switch(checked = isStarred, onCheckedChange = { isStarred = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        note.copy(
                            title = title.trim(),
                            content = content.trim(),
                            tags = tags.trim(),
                            isStarred = isStarred
                        )
                    )
                }
            ) {
                Text(if (isEnglish) "Save" else "Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "Hủy")
            }
        }
    )
}

private fun priorityWeight(priority: String): Int = when (priority) {
    TaskPriority.HIGH.name -> 3
    TaskPriority.MEDIUM.name -> 2
    else -> 1
}

private fun formatRelativeTime(timestampMillis: Long, isEnglish: Boolean): String {
    val diffMinutes = ((System.currentTimeMillis() - timestampMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMinutes < 1 -> if (isEnglish) "Just now" else "Vừa xong"
        diffMinutes < 60 -> if (isEnglish) "${diffMinutes}m" else "${diffMinutes} phút"
        diffMinutes < 1440 -> {
            val hours = diffMinutes / 60
            if (isEnglish) "${hours}h" else "${hours} giờ"
        }
        else -> {
            val days = diffMinutes / 1440
            if (isEnglish) "${days}d" else "${days} ngày"
        }
    }
}
