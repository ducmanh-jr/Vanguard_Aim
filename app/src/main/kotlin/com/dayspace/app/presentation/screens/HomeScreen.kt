package com.dayspace.app.presentation.screens

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.deadlineLabel
import com.dayspace.app.domain.model.nextSuggestedTaskTitle
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withToggledStep
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.presentation.components.PortalPreviewItem
import com.dayspace.app.presentation.components.SpatialPortalController
import com.dayspace.app.presentation.components.SpatialPortalPayload
import com.dayspace.app.presentation.components.longPressSheetGesture
import com.dayspace.app.presentation.components.portalHoldGesture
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

private data class ShortHoldSummarySheetData(
    val title: String,
    val openLabel: String,
    val cardKey: String,
    val onOpen: () -> Unit
)

private enum class HomeFeedFilter(val labelVi: String, val labelEn: String) {
    ALL("Tất cả", "All"),
    POSTS("Bài đăng", "Posts"),
    TASKS("Việc cần làm", "Tasks"),
    JOURNAL("Nhật ký", "Journal"),
    PLANS("Kế hoạch", "Plans"),
    NOTES("Ghi chú", "Notes"),
    FINANCE("Chi tiêu", "Expenses"),
    PHOTOS("Ảnh", "Photos")
}

private enum class PinnedNudgeAction {
    CREATE_GOAL,
    OPEN_PLANS,
    WRITE_JOURNAL
}

private data class HomePinnedNudge(
    val id: String,
    val title: String,
    val actionLabel: String,
    val action: PinnedNudgeAction
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: DaySpaceUiState,
    onOpenJournalToday: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit = { onOpenJournalToday() },
    onDeleteJournal: (DailyJournalEntity) -> Unit = {},
    onSaveFeedPost: (FeedPostEntity) -> Unit = {},
    onDeleteFeedPost: (FeedPostEntity) -> Unit = {},
    onImportRawImage: suspend (Uri) -> String? = { null },
    onToggleTaskDone: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit = {},
    onDeleteTask: (TaskEntity) -> Unit = {},
    onTaskMoreClick: (TaskEntity) -> Unit,
    onSaveGoal: (GoalEntity) -> Unit = {},
    onDeleteGoal: (GoalEntity) -> Unit = {},
    onSaveEvent: (CalendarEventEntity) -> Unit = {},
    onDeleteEvent: (CalendarEventEntity) -> Unit = {},
    onSaveNote: (NoteEntity) -> Unit = {},
    onDeleteNote: (NoteEntity) -> Unit = {},
    onOpenFolder: (UtilityFolderType) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenCreateSheet: () -> Unit = {},
    onToggleHabitToday: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    onHideFeedCard: (String) -> Unit = {},
    onRestoreHiddenFeedCards: () -> Unit = {},
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isEn = state.isEnglish
    val today = LocalDate.now()
    val todayKey = today.toString()
    val todayJournals = remember(state.journals, todayKey) {
        state.journals
            .filter { it.dateKey == todayKey }
            .sortedByDescending { it.createdAt }
    }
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
    val allUpcomingEvents = remember(state.calendarEvents, todayStartMillis) {
        state.calendarEvents
            .filter { it.endMillis >= todayStartMillis }
            .sortedBy { it.startMillis }
    }
    val upcomingEvents = remember(allUpcomingEvents) {
        allUpcomingEvents.take(3)
    }

    val todayHabitDoneIds = remember(state.habitRecords, todayKey) {
        state.habitRecords
            .filter { it.dateKey == todayKey && it.completed }
            .map { it.habitId }
            .toSet()
    }

    val hasGoalToday = remember(state.goals, todayStartMillis) {
        state.goals.any { it.startDate >= todayStartMillis || it.updatedAt >= todayStartMillis }
    }

    var dismissedNudgeIds by remember(todayKey) { mutableStateOf<Set<String>>(emptySet()) }
    val pinnedNudges = remember(
        hasGoalToday,
        state.habits.size,
        todayHabitDoneIds.size,
        todayJournals.size,
        isEn,
        dismissedNudgeIds
    ) {
        buildList {
            if (!hasGoalToday) {
                add(
                    HomePinnedNudge(
                        id = "goal_today",
                        title = if (isEn) "Create today's goal!" else "Hãy tạo mục tiêu hôm nay nào",
                        actionLabel = if (isEn) "Create" else "Tạo ngay",
                        action = PinnedNudgeAction.CREATE_GOAL
                    )
                )
            }
            if (state.habits.isNotEmpty() && todayHabitDoneIds.size < state.habits.size) {
                val remaining = state.habits.size - todayHabitDoneIds.size
                add(
                    HomePinnedNudge(
                        id = "habits_today",
                        title = if (isEn) "$remaining habit(s) left today" else "Còn $remaining thói quen hôm nay chưa xong",
                        actionLabel = if (isEn) "Open" else "Xem",
                        action = PinnedNudgeAction.OPEN_PLANS
                    )
                )
            }
            if (todayJournals.isEmpty()) {
                add(
                    HomePinnedNudge(
                        id = "journal_today",
                        title = if (isEn) "No journal entry today yet" else "Bạn chưa viết nhật ký hôm nay",
                        actionLabel = if (isEn) "Write" else "Viết ngay",
                        action = PinnedNudgeAction.WRITE_JOURNAL
                    )
                )
            }
        }.filterNot { it.id in dismissedNudgeIds }
    }

    val sortedGoals = remember(state.goals) {
        state.goals.sortedWith(
            compareBy<GoalEntity> { it.status == TaskStatus.DONE.name || it.progressPercent >= 100 }
                .thenByDescending { it.isStarred }
                .thenByDescending { it.updatedAt }
        )
    }

    val recentNotes = remember(state.notes) {
        state.notes.sortedWith(
            compareByDescending<NoteEntity> { it.isStarred }
                .thenByDescending { it.updatedAt }
        ).take(3)
    }

    val availableFilters = remember(
        state.feedPosts.size,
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
            add(HomeFeedFilter.POSTS)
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

    var editingPost by remember { mutableStateOf<FeedPostEntity?>(null) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var longPressedPost by remember { mutableStateOf<FeedPostEntity?>(null) }
    var longPressedJournal by remember { mutableStateOf<DailyJournalEntity?>(null) }
    var longPressedGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var longPressedEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var longPressedNote by remember { mutableStateOf<NoteEntity?>(null) }
    var shortHoldSummary by remember { mutableStateOf<ShortHoldSummarySheetData?>(null) }
    var showCreateTodayGoalDialog by remember { mutableStateOf(false) }
    var previewPhotoPaths by remember { mutableStateOf<List<String>>(emptyList()) }

    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // 1. Filter Strip + Pinned Today Nudges (no "Hôm nay bạn muốn gì..." block)
        item(key = "home_top_filters") {
            Spacer(modifier = Modifier.height(10.dp))
            FilterChipStrip(
                filters = availableFilters,
                selected = selectedFilter,
                isEnglish = isEn,
                onSelect = { selectedFilter = it }
            )
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }

        if (selectedFilter == HomeFeedFilter.ALL && pinnedNudges.isNotEmpty()) {
            item(key = "home_pinned_nudges") {
                PinnedNudgesCard(
                    nudges = pinnedNudges,
                    isEnglish = isEn,
                    onNudgeClick = { nudge ->
                        when (nudge.action) {
                            PinnedNudgeAction.CREATE_GOAL -> showCreateTodayGoalDialog = true
                            PinnedNudgeAction.OPEN_PLANS -> onSelectTab(MainTab.PLANS)
                            PinnedNudgeAction.WRITE_JOURNAL -> onOpenJournalToday()
                        }
                    },
                    onDismissNudge = { nudge ->
                        dismissedNudgeIds = dismissedNudgeIds + nudge.id
                    }
                )
            }
        }

        // 2. User Feed Posts (top of feed stream)
        if (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.POSTS) {
            if (state.feedPosts.isEmpty() && selectedFilter == HomeFeedFilter.POSTS) {
                item(key = "feed_posts_empty") {
                    Text(
                        text = if (isEn) {
                            "No posts yet. Tap the + button below to create a post."
                        } else {
                            "Chưa có bài đăng nào. Nhấn nút + ở góc dưới để đăng tin."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                }
            } else {
                items(state.feedPosts, key = { "feed_post_${it.id}" }) { post ->
                    UserFeedPostCard(
                        displayName = displayName,
                        initials = initials,
                        avatarPath = avatarPath,
                        post = post,
                        isEnglish = isEn,
                        onEdit = { editingPost = post },
                        onDelete = { onDeleteFeedPost(post) },
                        onLongClick = { longPressedPost = post },
                        onPhotoClick = { paths -> previewPhotoPaths = paths }
                    )
                }
            }
        }

        // 2. To-do Tasks Feed Post
        if ("TASKS" in enabledWidgets && "feed_tasks" !in state.hiddenHomeFeedKeys && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.TASKS)) {
            item(key = "feed_tasks") {
                val visibleTasks = if (selectedFilter == HomeFeedFilter.TASKS) sortedTasks else sortedTasks.take(5)
                val tasksTitle = if (isEn) "To-do · $doneCount/$totalCount" else "Việc cần làm · $doneCount/$totalCount"
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = if (totalCount == 0) {
                        if (isEn) "To-do" else "Việc cần làm"
                    } else tasksTitle,
                    showThreadLine = visibleTasks.isNotEmpty(),
                    cardKey = "feed_tasks",
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    buildPortalPayload = { rect ->
                        SpatialPortalPayload(
                            cardKey = "feed_tasks",
                            title = tasksTitle,
                            subtitle = visibleTasks.firstOrNull()?.title ?: (if (isEn) "All tasks" else "Danh sách công việc"),
                            progressPercent = (taskProgress * 100).toInt(),
                            sourceRectInRoot = rect,
                            destination = PortalDestination.FilesFolder(UtilityFolderType.TASKS),
                            previewItems = visibleTasks.take(3).map { task ->
                                PortalPreviewItem(label = task.title, isDone = task.status == TaskStatus.DONE.name)
                            },
                            onShortHoldRelease = {
                                shortHoldSummary = ShortHoldSummarySheetData(
                                    title = tasksTitle,
                                    openLabel = if (isEn) "Open all tasks" else "Mở tất cả việc cần làm",
                                    cardKey = "feed_tasks",
                                    onOpen = { onOpenFolder(UtilityFolderType.TASKS) }
                                )
                            }
                        )
                    },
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
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Hide from Home" else "Ẩn tin khỏi Trang chủ") },
                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onHideFeedCard("feed_tasks")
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

        // 4. Daily Journal Feed Posts (supports multiple entries per day)
        if ("JOURNAL" in enabledWidgets && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.JOURNAL)) {
            if (todayJournals.isNotEmpty()) {
                items(todayJournals, key = { "feed_today_journal_${it.id}" }) { entry ->
                    val timeStr = remember(entry.createdAt) {
                        formatClockTime(entry.createdAt)
                    }
                    JournalFeedPost(
                        displayName = displayName,
                        initials = initials,
                        avatarPath = avatarPath,
                        journal = entry,
                        dateLabel = if (isEn) "Journal · Today · $timeStr" else "Nhật ký · Hôm nay · $timeStr",
                        isToday = true,
                        isEnglish = isEn,
                        onEditJournal = { onOpenJournal(entry) },
                        onLongClick = { longPressedJournal = entry },
                        onPhotoClick = { paths -> previewPhotoPaths = paths },
                        onDeleteJournal = { onDeleteJournal(entry) }
                    )
                }
            }
            if (selectedFilter == HomeFeedFilter.JOURNAL) {
                val pastJournals = state.journals
                    .filter { it.dateKey != todayKey }
                    .sortedWith(compareByDescending<DailyJournalEntity> { it.dateKey }.thenByDescending { it.createdAt })
                    .take(10)
                if (todayJournals.isEmpty() && pastJournals.isEmpty()) {
                    item(key = "feed_journal_empty") {
                        Text(
                            text = if (isEn) {
                                "No journal entries yet. Tap the + button below to write one."
                            } else {
                                "Chưa có bài nhật ký nào. Nhấn nút + ở góc dưới để viết bài mới."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                } else {
                    items(pastJournals, key = { "feed_past_journal_${it.id}" }) { past ->
                        val timeStr = remember(past.createdAt) { formatClockTime(past.createdAt) }
                        JournalFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            journal = past,
                            dateLabel = if (isEn) "Journal · ${past.dateKey} · $timeStr" else "Nhật ký · ${past.dateKey} · $timeStr",
                            isToday = false,
                            isEnglish = isEn,
                            onEditJournal = { onOpenJournal(past) },
                            onLongClick = { longPressedJournal = past },
                            onPhotoClick = { paths -> previewPhotoPaths = paths },
                            onDeleteJournal = { onDeleteJournal(past) }
                        )
                    }
                }
            }
        }

        // 4. Today's Habits Feed Post
        if (state.habits.isNotEmpty() && "feed_habits" !in state.hiddenHomeFeedKeys && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.PLANS)) {
            item(key = "feed_habits") {
                val habitDoneCount = state.habits.count { it.id in todayHabitDoneIds }
                val habitMeta = if (isEn) {
                    "Habits · $habitDoneCount/${state.habits.size}"
                } else {
                    "Thói quen · $habitDoneCount/${state.habits.size}"
                }
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = habitMeta,
                    showThreadLine = false,
                    cardKey = "feed_habits",
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    buildPortalPayload = { rect ->
                        SpatialPortalPayload(
                            cardKey = "feed_habits",
                            title = habitMeta,
                            subtitle = state.habits.joinToString(" · ") { it.title },
                            progressPercent = if (state.habits.isEmpty()) 0 else (habitDoneCount * 100 / state.habits.size),
                            sourceRectInRoot = rect,
                            destination = PortalDestination.PlanHabit(state.habits.first().id),
                            previewItems = state.habits.take(3).map { habit ->
                                PortalPreviewItem(label = habit.title, isDone = habit.id in todayHabitDoneIds)
                            },
                            onShortHoldRelease = {
                                shortHoldSummary = ShortHoldSummarySheetData(
                                    title = habitMeta,
                                    openLabel = if (isEn) "Open Habits in Plans" else "Mở Thói quen trong Kế hoạch",
                                    cardKey = "feed_habits",
                                    onOpen = { onSelectTab(MainTab.PLANS) }
                                )
                            }
                        )
                    },
                    menuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Edit & manage habits" else "Sửa & quản lý thói quen") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onSelectTab(MainTab.PLANS)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Hide from Home" else "Ẩn tin khỏi Trang chủ") },
                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onHideFeedCard("feed_habits")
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
        val visibleEvents = if (selectedFilter == HomeFeedFilter.PLANS) allUpcomingEvents else upcomingEvents
        if (visibleEvents.isNotEmpty() && "feed_events" !in state.hiddenHomeFeedKeys && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.PLANS)) {
            item(key = "feed_events") {
                val firstEv = visibleEvents.first()
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = if (isEn) "Schedule · Upcoming" else "Lịch trình · Sắp tới",
                    showThreadLine = visibleEvents.size > 1,
                    cardKey = "feed_events",
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    buildPortalPayload = { rect ->
                        SpatialPortalPayload(
                            cardKey = "feed_events",
                            title = firstEv.title,
                            subtitle = if (visibleEvents.size > 1) {
                                "${firstEv.category} · +${visibleEvents.size - 1} lịch khác"
                            } else firstEv.category,
                            sourceRectInRoot = rect,
                            destination = PortalDestination.PlanEvent(firstEv.id),
                            onShortHoldRelease = { longPressedEvent = firstEv }
                        )
                    },
                    menuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(if (isEn) "View & edit schedule" else "Xem & sửa lịch trình") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onSelectTab(MainTab.PLANS)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Hide from Home" else "Ẩn tin khỏi Trang chủ") },
                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onHideFeedCard("feed_events")
                            }
                        )
                    }
                ) {
                    visibleEvents.forEachIndexed { idx, event ->
                        EventFeedRow(
                            event = event,
                            isEnglish = isEn,
                            onClick = { onSelectTab(MainTab.PLANS) }
                        )
                        if (idx < visibleEvents.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // 6. Goals / Plans Feed Posts (slim summary on Home; tap to view details in Plans, short-hold for quick menu, long-hold to fly to Plans)
        val visibleGoals = if (selectedFilter == HomeFeedFilter.PLANS) sortedGoals else sortedGoals.take(5)
        if ((("RECENT" in enabledWidgets && selectedFilter == HomeFeedFilter.ALL) || selectedFilter == HomeFeedFilter.PLANS) && visibleGoals.isNotEmpty()) {
            items(visibleGoals, key = { "feed_goal_${it.id}" }) { goal ->
                GoalFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    goal = goal,
                    isEnglish = isEn,
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    onClick = { onSelectTab(MainTab.PLANS) },
                    onLongClick = { longPressedGoal = goal },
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
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    onClick = { onOpenFolder(UtilityFolderType.NOTES) },
                    onLongClick = { longPressedNote = note },
                    onEdit = { editingNote = note },
                    onDelete = { onDeleteNote(note) }
                )
            }
        }

        // 8. Expenses Summary Feed Post
        if (state.expenses.isNotEmpty() && "feed_expenses" !in state.hiddenHomeFeedKeys && (selectedFilter == HomeFeedFilter.ALL || selectedFilter == HomeFeedFilter.FINANCE)) {
            item(key = "feed_expenses") {
                ExpenseFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    expenses = state.expenses,
                    isEnglish = isEn,
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    onShortHold = {
                        shortHoldSummary = ShortHoldSummarySheetData(
                            title = if (isEn) "Personal Expenses" else "Chi tiêu cá nhân",
                            openLabel = if (isEn) "View & edit expenses" else "Xem & sửa chi tiêu",
                            cardKey = "feed_expenses",
                            onOpen = { onOpenFolder(UtilityFolderType.EXPENSES) }
                        )
                    },
                    onHide = { onHideFeedCard("feed_expenses") },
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
                .filter { (colId, _) -> "feed_photos_${colId ?: "loose"}" !in state.hiddenHomeFeedKeys }
                .map { (colId, imgs) ->
                    val sortedImgs = imgs.sortedByDescending { it.createdAt }
                    val boardName = colId?.let { boardById[it]?.name }
                    val latestTime = sortedImgs.firstOrNull()?.createdAt ?: 0L
                    Triple(colId, boardName, sortedImgs) to latestTime
                }
                .sortedByDescending { it.second }
                .map { it.first }
                .take(10)

            items(photoPosts, key = { (colId, _, _) -> "feed_photos_${colId ?: "loose"}" }) { (colId, boardName, imgs) ->
                val feedKey = "feed_photos_${colId ?: "loose"}"
                PhotosFeedPost(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    cardKey = feedKey,
                    boardId = colId,
                    boardName = boardName,
                    images = imgs,
                    isEnglish = isEn,
                    portalController = portalController,
                    onPortalNavigate = onPortalNavigate,
                    onShortHold = {
                        shortHoldSummary = ShortHoldSummarySheetData(
                            title = boardName ?: (if (isEn) "Gallery" else "Bộ sưu tập ảnh"),
                            openLabel = if (isEn) "Open in Gallery" else "Mở trong Bộ sưu tập",
                            cardKey = feedKey,
                            onOpen = { onSelectTab(MainTab.PHOTOS) }
                        )
                    },
                    onHide = { onHideFeedCard(feedKey) },
                    onPhotoClick = { onSelectTab(MainTab.PHOTOS) }
                )
            }
        }

        if (state.hiddenHomeFeedKeys.isNotEmpty()) {
            item(key = "restore_hidden_feed") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onRestoreHiddenFeedCards) {
                        Text(
                            if (isEn) "Restore ${state.hiddenHomeFeedKeys.size} hidden feed card(s)"
                            else "Hiện lại ${state.hiddenHomeFeedKeys.size} tin đã ẩn"
                        )
                    }
                }
            }
        }
    }

    // Inline Edit & Quick Create Dialogs for Home Feed Items
    editingPost?.let { post ->
        FeedPostComposerDialog(
            initialPost = post,
            isEnglish = isEn,
            onImportImage = onImportRawImage,
            onDismiss = { editingPost = null },
            onSave = { updated ->
                onSaveFeedPost(updated)
                editingPost = null
            }
        )
    }

    if (showCreateTodayGoalDialog) {
        PlanGoalEditorDialog(
            initialGoal = GoalEntity(title = "", scope = GoalScope.DAILY.name),
            isEnglish = isEn,
            onDismiss = { showCreateTodayGoalDialog = false },
            onSave = { goal ->
                onSaveGoal(goal.copy(id = 0L))
                showCreateTodayGoalDialog = false
            }
        )
    }

    // Long-press quick action sheets for feed cards
    longPressedGoal?.let { goal ->
        GoalLongPressSheet(
            goal = goal,
            isEnglish = isEn,
            showOpenPlansTab = true,
            onDismiss = { longPressedGoal = null },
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
            onOpenPlansTab = { onSelectTab(MainTab.PLANS) },
            onDelete = { onDeleteGoal(goal) }
        )
    }

    longPressedEvent?.let { ev ->
        EventLongPressSheet(
            event = ev,
            isEnglish = isEn,
            showOpenPlansTab = true,
            onDismiss = { longPressedEvent = null },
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
            onOpenPlansTab = { onSelectTab(MainTab.PLANS) },
            onDelete = { onDeleteEvent(ev) }
        )
    }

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

    longPressedJournal?.let { journal ->
        val timeStr = formatClockTime(journal.createdAt)
        ModalBottomSheet(onDismissRequest = { longPressedJournal = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = if (isEn) "Journal · ${journal.dateKey} · $timeStr" else "Nhật ký · ${journal.dateKey} · $timeStr",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                PlanSheetRow(
                    icon = Icons.Filled.Edit,
                    label = if (isEn) "Open & edit journal" else "Mở & chỉnh sửa bài viết",
                    onClick = {
                        longPressedJournal = null
                        onOpenJournal(journal)
                    }
                )
                PlanSheetRow(
                    icon = Icons.Filled.Add,
                    label = if (isEn) "Write another entry today" else "Viết thêm bài nhật ký mới hôm nay",
                    onClick = {
                        longPressedJournal = null
                        onOpenJournalToday()
                    }
                )
                PlanSheetRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = if (isEn) "Delete journal entry" else "Xóa bài nhật ký này",
                    isDestructive = true,
                    onClick = {
                        longPressedJournal = null
                        onDeleteJournal(journal)
                    }
                )
            }
        }
    }

    longPressedPost?.let { post ->
        val paths = post.imagePaths.split("|").map { it.trim() }.filter { it.isNotBlank() && File(it).exists() }
        ModalBottomSheet(onDismissRequest = { longPressedPost = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = post.content.ifBlank { if (isEn) "Feed post" else "Bài đăng cá nhân" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                PlanSheetRow(
                    icon = Icons.Filled.Edit,
                    label = if (isEn) "Edit post" else "Sửa bài đăng",
                    onClick = {
                        longPressedPost = null
                        editingPost = post
                    }
                )
                if (paths.isNotEmpty()) {
                    PlanSheetRow(
                        icon = Icons.Filled.PhotoLibrary,
                        label = if (isEn) "View photos (${paths.size})" else "Xem ảnh (${paths.size})",
                        onClick = {
                            longPressedPost = null
                            previewPhotoPaths = paths
                        }
                    )
                }
                PlanSheetRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = if (isEn) "Delete post" else "Xóa bài đăng",
                    isDestructive = true,
                    onClick = {
                        longPressedPost = null
                        onDeleteFeedPost(post)
                    }
                )
            }
        }
    }

    longPressedNote?.let { note ->
        ModalBottomSheet(onDismissRequest = { longPressedNote = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                PlanSheetRow(
                    icon = Icons.Filled.Edit,
                    label = if (isEn) "Edit note" else "Sửa ghi chú",
                    onClick = {
                        longPressedNote = null
                        editingNote = note
                    }
                )
                PlanSheetRow(
                    icon = Icons.Filled.OpenInNew,
                    label = if (isEn) "Open Notes folder" else "Mở thư mục Ghi chú",
                    onClick = {
                        longPressedNote = null
                        onOpenFolder(UtilityFolderType.NOTES)
                    }
                )
                PlanSheetRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = if (isEn) "Delete note" else "Xóa ghi chú",
                    isDestructive = true,
                    onClick = {
                        longPressedNote = null
                        onDeleteNote(note)
                    }
                )
            }
        }
    }

    shortHoldSummary?.let { data ->
        ModalBottomSheet(onDismissRequest = { shortHoldSummary = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                PlanSheetRow(
                    icon = Icons.Filled.OpenInNew,
                    label = data.openLabel,
                    onClick = {
                        shortHoldSummary = null
                        data.onOpen()
                    }
                )
                PlanSheetRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = if (isEn) "Hide from Home" else "Ẩn tin khỏi Trang chủ",
                    isDestructive = true,
                    onClick = {
                        shortHoldSummary = null
                        onHideFeedCard(data.cardKey)
                    }
                )
            }
        }
    }

    if (previewPhotoPaths.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { previewPhotoPaths = emptyList() },
            title = { Text(if (isEn) "Attached photos" else "Ảnh bài đăng") },
            text = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(previewPhotoPaths, key = { idx, path -> "${idx}_$path" }) { _, path ->
                        DaySpaceSafeImage(
                            path = path,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .width(260.dp)
                                .heightIn(max = 360.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoPaths = emptyList() }) {
                    Text(if (isEn) "Close" else "Đóng")
                }
            }
        )
    }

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
private fun PinnedNudgesCard(
    nudges: List<HomePinnedNudge>,
    isEnglish: Boolean,
    onNudgeClick: (HomePinnedNudge) -> Unit,
    onDismissNudge: (HomePinnedNudge) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        nudges.forEach { nudge ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onNudgeClick(nudge) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = nudge.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onNudgeClick(nudge) }
                    ) {
                        Text(
                            text = nudge.actionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDismissNudge(nudge) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isEnglish) "Dismiss" else "Ẩn",
                            tint = DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
}

@Composable
private fun UserFeedPostCard(
    displayName: String,
    initials: String,
    avatarPath: String,
    post: FeedPostEntity,
    isEnglish: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit = {},
    onPhotoClick: (List<String>) -> Unit
) {
    val images = remember(post.imagePaths) {
        post.imagePaths
            .split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() && File(it).exists() }
    }
    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = formatRelativeTime(post.createdAt, isEnglish),
        showThreadLine = images.isNotEmpty(),
        onLongClick = onLongClick,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Edit post" else "Sửa bài đăng") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete post" else "Xóa bài đăng") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
                }
            )
        }
    ) {
        if (post.content.isNotBlank()) {
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = DaySpaceTheme.colors.textPrimary,
                modifier = Modifier.clickable(onClick = onEdit)
            )
        }
        if (images.isNotEmpty()) {
            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
            }
            AdaptiveMediaGallery(
                paths = images,
                onImageClick = { onPhotoClick(images) }
            )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedPostContainer(
    displayName: String,
    initials: String,
    avatarPath: String,
    metaLabel: String,
    showThreadLine: Boolean,
    cardKey: String? = null,
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    buildPortalPayload: ((Rect) -> SpatialPortalPayload)? = null,
    onLongClick: (() -> Unit)? = null,
    menuContent: @Composable (dismiss: () -> Unit) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var cardRectInRoot by remember { mutableStateOf(Rect.Zero) }
    val threadLineColor = DaySpaceTheme.colors.divider
    val haptic = LocalHapticFeedback.current
    val isCurrentlyLifted = cardKey != null && portalController?.liftedCardKey == cardKey
    val latestBuildPayload by androidx.compose.runtime.rememberUpdatedState(buildPortalPayload)
    val latestOnPortalNavigate by androidx.compose.runtime.rememberUpdatedState(onPortalNavigate)
    val latestOnLongClick by androidx.compose.runtime.rememberUpdatedState(onLongClick)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                cardRectInRoot = coords.boundsInRoot()
            }
            .graphicsLayer {
                alpha = if (isCurrentlyLifted) 0f else 1f
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    when {
                        portalController != null && buildPortalPayload != null -> {
                            Modifier.portalHoldGesture(
                                enabled = true,
                                controller = portalController,
                                buildPayload = {
                                    if (cardRectInRoot.width > 10f && cardRectInRoot.height > 10f) {
                                        latestBuildPayload?.invoke(cardRectInRoot)
                                    } else null
                                },
                                onStartGlide = { dest -> latestOnPortalNavigate(dest) }
                            )
                        }
                        onLongClick != null -> {
                            Modifier.longPressSheetGesture(enabled = true) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnLongClick?.invoke()
                            }
                        }
                        else -> Modifier
                    }
                )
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
    onLongClick: () -> Unit = {},
    onPhotoClick: (List<String>) -> Unit = { onEditJournal() },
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
        onLongClick = onLongClick,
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
                    "No content yet."
                } else {
                    "Chưa có nội dung."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = DaySpaceTheme.colors.textSecondary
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
                    onImageClick = { onPhotoClick(images) }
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
    val endZdt = remember(event.endMillis) {
        Instant.ofEpochMilli(event.endMillis).atZone(ZoneId.systemDefault())
    }
    val timeLabel = remember(event.startMillis, event.endMillis, event.isAllDay, isEnglish) {
        if (event.isAllDay) {
            if (isEnglish) "All day · ${startZdt.format(DateTimeFormatter.ofPattern("dd/MM"))}"
            else "Cả ngày · ${startZdt.format(DateTimeFormatter.ofPattern("dd/MM"))}"
        } else {
            val fmt = DateTimeFormatter.ofPattern("HH:mm")
            "${startZdt.format(fmt)}–${endZdt.format(fmt)} · ${startZdt.format(DateTimeFormatter.ofPattern("dd/MM"))}"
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
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val scopeLabel = remember(goal.scope, isEnglish) {
        val scope = GoalScope.entries.find { it.name == goal.scope }
        if (isEnglish) scope?.labelEn ?: goal.scope else scope?.labelVi ?: goal.scope
    }
    val hasImage = !goal.imagePath.isNullOrBlank() && File(goal.imagePath).exists()
    val steps = remember(goal.stepsJson) { goal.parsedSteps() }
    val deadlineStr = remember(goal.endDate, goal.progressPercent, goal.status, isEnglish) {
        goal.deadlineLabel(isEnglish)
    }
    val metaText = buildString {
        append(if (isEnglish) "Goal · $scopeLabel" else "Kế hoạch · $scopeLabel")
        if (deadlineStr != null) append(" · $deadlineStr")
    }

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = metaText,
        showThreadLine = hasImage,
        cardKey = "feed_goal_${goal.id}",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_goal_${goal.id}",
                title = goal.title,
                subtitle = buildString {
                    append(metaText)
                    if (steps.isNotEmpty()) {
                        val doneSteps = steps.count { it.done }
                        append(" · $doneSteps/${steps.size} bước")
                    }
                },
                progressPercent = goal.progressPercent,
                sourceRectInRoot = rect,
                destination = PortalDestination.PlanGoal(goal.id),
                previewItems = steps
                    .sortedBy { it.done }
                    .take(3)
                    .map { PortalPreviewItem(label = it.title, isDone = it.done) },
                onShortHoldRelease = onLongClick
            )
        },
        onLongClick = onLongClick,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Quick actions..." else "Thao tác nhanh...") },
                leadingIcon = { Icon(Icons.Filled.MoreHoriz, contentDescription = null) },
                onClick = {
                    dismiss()
                    onLongClick()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Edit plan" else "Sửa kế hoạch") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete plan" else "Xóa kế hoạch") },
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
                    maxLines = 2,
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
                val leftLabel = if (steps.isNotEmpty()) {
                    val doneSteps = steps.count { it.done }
                    if (isEnglish) "Progress · $doneSteps/${steps.size} steps"
                    else "Tiến độ · $doneSteps/${steps.size} bước"
                } else {
                    if (isEnglish) "Progress" else "Tiến độ"
                }
                Text(
                    text = leftLabel,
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
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val folderType = when (note.noteType) {
        "SHOPPING" -> UtilityFolderType.SHOPPING
        "REMINDER" -> UtilityFolderType.REMINDERS
        "DOCUMENT" -> UtilityFolderType.DOCUMENTS
        else -> UtilityFolderType.NOTES
    }
    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = "${note.folderName} · ${formatRelativeTime(note.updatedAt, isEnglish)}",
        showThreadLine = false,
        cardKey = "feed_note_${note.id}",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_note_${note.id}",
                title = note.title,
                subtitle = note.content.ifBlank { note.folderName },
                sourceRectInRoot = rect,
                destination = PortalDestination.FilesFolder(folderType),
                onShortHoldRelease = onLongClick
            )
        },
        onLongClick = onLongClick,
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
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onShortHold: () -> Unit = {},
    onHide: () -> Unit = {},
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
        cardKey = "feed_expenses",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_expenses",
                title = if (isEnglish) "Personal Expenses" else "Chi tiêu cá nhân",
                subtitle = "-${formatter.format(totalExpense)} đ · +${formatter.format(totalIncome)} đ",
                sourceRectInRoot = rect,
                destination = PortalDestination.FilesFolder(UtilityFolderType.EXPENSES),
                onShortHoldRelease = onShortHold
            )
        },
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "View & edit expenses" else "Xem & sửa chi tiêu") },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onClick()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Hide from Home" else "Ẩn tin khỏi Trang chủ") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onHide()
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
    cardKey: String,
    boardId: Long?,
    boardName: String?,
    images: List<CollectionImageEntity>,
    isEnglish: Boolean,
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onShortHold: () -> Unit = {},
    onHide: () -> Unit = {},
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
        cardKey = cardKey,
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = cardKey,
                title = boardName ?: (if (isEnglish) "Gallery" else "Bộ sưu tập ảnh"),
                subtitle = "${images.size} ảnh · $relTime",
                sourceRectInRoot = rect,
                destination = PortalDestination.GalleryTab(boardId),
                previewImagePaths = paths.take(3),
                onShortHoldRelease = onShortHold
            )
        },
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
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Hide from Home" else "Ẩn tin khỏi Trang chủ") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onHide()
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

private fun formatClockTime(timestampMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    return Instant.ofEpochMilli(timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(formatter)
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
