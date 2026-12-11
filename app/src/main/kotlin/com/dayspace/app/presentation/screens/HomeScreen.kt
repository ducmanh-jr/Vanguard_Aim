package com.dayspace.app.presentation.screens

import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.domain.model.CustomSpacePurpose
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
import com.dayspace.app.ui.components.AnimatedCheckBurst
import com.dayspace.app.ui.components.AnimatedStarRatingRow
import com.dayspace.app.ui.components.DaySpaceMotionSpecs
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.FeedMediaRenderer
import com.dayspace.app.ui.components.HomeHeaderScrollState
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.components.MarkdownAndChatGptText
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.components.RichCodeAndLinkText
import com.dayspace.app.ui.components.bouncyPress
import com.dayspace.app.ui.components.buildLinkifiedAnnotatedString
import com.dayspace.app.ui.components.decodeFeedMediaPaths
import com.dayspace.app.ui.components.extractTextLinks
import com.dayspace.app.ui.components.findUrlAtTapOffset
import com.dayspace.app.ui.components.openExternalLink
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.flow.distinctUntilChanged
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

internal sealed interface HomeFeedItem {
    val stableKey: String
    val sortTimestamp: Long
    val tieBreakerId: Long

    data class Post(val post: FeedPostEntity) : HomeFeedItem {
        override val stableKey: String = "feed_post_${post.id}"
        override val sortTimestamp: Long = post.createdAt
        override val tieBreakerId: Long = post.id
    }

    data class Journal(val entry: DailyJournalEntity) : HomeFeedItem {
        override val stableKey: String = "feed_journal_${entry.id}"
        override val sortTimestamp: Long = entry.createdAt
        override val tieBreakerId: Long = entry.id
    }

    data class Task(val task: TaskEntity) : HomeFeedItem {
        override val stableKey: String = "feed_task_${task.id}"
        override val sortTimestamp: Long = task.createdAt
        override val tieBreakerId: Long = task.id
    }

    data class Note(val note: NoteEntity) : HomeFeedItem {
        override val stableKey: String = "feed_note_${note.id}"
        override val sortTimestamp: Long = note.createdAt
        override val tieBreakerId: Long = note.id
    }

    data class Goal(val goal: GoalEntity) : HomeFeedItem {
        override val stableKey: String = "feed_goal_${goal.id}"
        override val sortTimestamp: Long = goal.createdAt
        override val tieBreakerId: Long = goal.id
    }

    data class Expense(val expense: ExpenseEntity) : HomeFeedItem {
        override val stableKey: String = "feed_expense_${expense.id}"
        override val sortTimestamp: Long = expense.createdAt
        override val tieBreakerId: Long = expense.id
    }

    data class Habit(val habit: HabitEntity) : HomeFeedItem {
        override val stableKey: String = "feed_habit_${habit.id}"
        override val sortTimestamp: Long = habit.createdAt
        override val tieBreakerId: Long = habit.id
    }

    data class Event(val event: CalendarEventEntity) : HomeFeedItem {
        override val stableKey: String = "feed_event_${event.id}"
        override val sortTimestamp: Long = event.createdAt
        override val tieBreakerId: Long = event.id
    }

    data class Photos(
        val boardId: Long?,
        val boardName: String?,
        val images: List<CollectionImageEntity>,
        override val sortTimestamp: Long
    ) : HomeFeedItem {
        override val stableKey: String = "feed_photos_${boardId ?: "loose"}"
        override val tieBreakerId: Long = boardId ?: 0L
    }
}

internal fun buildHomeFeedEntries(
    feedPosts: List<FeedPostEntity> = emptyList(),
    journals: List<DailyJournalEntity> = emptyList(),
    tasks: List<TaskEntity> = emptyList(),
    notes: List<NoteEntity> = emptyList(),
    goals: List<GoalEntity> = emptyList(),
    expenses: List<ExpenseEntity> = emptyList(),
    habits: List<HabitEntity> = emptyList(),
    events: List<CalendarEventEntity> = emptyList(),
    collections: List<CollectionEntity> = emptyList(),
    collectionImages: List<CollectionImageEntity> = emptyList(),
    enabledWidgets: Set<String> = setOf("JOURNAL", "RECENT", "TASKS", "PHOTOS"),
    hiddenKeys: Set<String> = emptySet()
): List<HomeFeedItem> {
    val entries = mutableListOf<HomeFeedItem>()

    feedPosts.forEach { post ->
        val item = HomeFeedItem.Post(post)
        if (item.stableKey !in hiddenKeys) entries += item
    }
    if ("JOURNAL" in enabledWidgets) {
        journals.forEach { journal ->
            val item = HomeFeedItem.Journal(journal)
            if (item.stableKey !in hiddenKeys) entries += item
        }
    }
    if ("TASKS" in enabledWidgets) {
        tasks.forEach { task ->
            val item = HomeFeedItem.Task(task)
            if (item.stableKey !in hiddenKeys) entries += item
        }
    }
    if ("RECENT" in enabledWidgets) {
        notes.forEach { note ->
            val item = HomeFeedItem.Note(note)
            if (item.stableKey !in hiddenKeys) entries += item
        }
        goals.forEach { goal ->
            val item = HomeFeedItem.Goal(goal)
            if (item.stableKey !in hiddenKeys) entries += item
        }
    }
    expenses.forEach { expense ->
        val item = HomeFeedItem.Expense(expense)
        if (item.stableKey !in hiddenKeys) entries += item
    }
    habits.forEach { habit ->
        val item = HomeFeedItem.Habit(habit)
        if (item.stableKey !in hiddenKeys) entries += item
    }
    events.forEach { event ->
        val item = HomeFeedItem.Event(event)
        if (item.stableKey !in hiddenKeys) entries += item
    }
    if ("PHOTOS" in enabledWidgets && collectionImages.isNotEmpty()) {
        val boardById = collections.associateBy { it.id }
        collectionImages
            .groupBy { it.collectionId }
            .forEach { (colId, imgs) ->
                val sortedImgs = imgs.sortedByDescending { it.createdAt }
                val latestTime = sortedImgs.firstOrNull()?.createdAt ?: 0L
                val item = HomeFeedItem.Photos(
                    boardId = colId,
                    boardName = colId?.let { boardById[it]?.name },
                    images = sortedImgs,
                    sortTimestamp = latestTime
                )
                if (item.stableKey !in hiddenKeys) entries += item
            }
    }

    return entries.sortedWith(
        compareByDescending<HomeFeedItem> { it.sortTimestamp }
            .thenByDescending { it.tieBreakerId }
    )
}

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
    onImportCroppedRawImage: suspend (Uri, ImageCropSpec?) -> String? = { uri, _ -> onImportRawImage(uri) },
    onCropSavedRawImage: suspend (String, ImageCropSpec) -> String? = { _, _ -> null },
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
    onDeleteHabit: (HabitEntity) -> Unit = {},
    onDeleteExpense: (ExpenseEntity) -> Unit = {},
    onOpenFolder: (UtilityFolderType) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenCreateSheet: () -> Unit = {},
    onToggleHabitToday: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    onHideFeedCard: (String) -> Unit = {},
    onSwitchHomePage: (Int) -> Unit = {},
    onDeleteCustomHomeSpace: (Int) -> Unit = {},
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    headerScrollState: HomeHeaderScrollState? = null,
    modifier: Modifier = Modifier
) {
    val isEn = state.isEnglish
    val today = LocalDate.now()
    val todayKey = today.toString()
    val enabledWidgets = state.settings.homeWidgetsOrder
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    val activeSpace = state.activeHomePage
    val activeCustomSpace = remember(activeSpace, state.customSpaces) {
        state.customSpaces.find { it.spaceId == activeSpace }
    }
    val homeFeedItems = remember(
        activeSpace,
        activeCustomSpace,
        state.feedPosts,
        state.journals,
        state.tasks,
        state.notes,
        state.goals,
        state.expenses,
        state.habits,
        state.calendarEvents,
        state.collections,
        state.collectionImages,
        enabledWidgets,
        state.hiddenHomeFeedKeys
    ) {
        val scopedPosts = state.feedPosts.filter { it.spaceId == activeSpace }
        when {
            activeSpace == 1 -> buildHomeFeedEntries(
                feedPosts = scopedPosts,
                journals = state.journals,
                tasks = state.tasks,
                notes = state.notes,
                goals = state.goals,
                expenses = state.expenses,
                habits = state.habits,
                events = state.calendarEvents,
                collections = state.collections,
                collectionImages = state.collectionImages,
                enabledWidgets = enabledWidgets,
                hiddenKeys = state.hiddenHomeFeedKeys
            )
            activeCustomSpace?.purpose == CustomSpacePurpose.TASKS -> buildHomeFeedEntries(
                feedPosts = scopedPosts,
                tasks = state.tasks,
                enabledWidgets = setOf("TASKS"),
                hiddenKeys = state.hiddenHomeFeedKeys
            )
            activeCustomSpace?.purpose == CustomSpacePurpose.NOTES -> buildHomeFeedEntries(
                feedPosts = scopedPosts,
                notes = state.notes,
                enabledWidgets = setOf("RECENT"),
                hiddenKeys = state.hiddenHomeFeedKeys
            )
            else -> buildHomeFeedEntries(
                feedPosts = scopedPosts,
                enabledWidgets = emptySet(),
                hiddenKeys = state.hiddenHomeFeedKeys
            )
        }
    }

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

    val todayHabitDoneIds = remember(state.habitRecords, todayKey) {
        state.habitRecords
            .filter { it.dateKey == todayKey && it.completed }
            .map { it.habitId }
            .toSet()
    }

    var editingPost by remember { mutableStateOf<FeedPostEntity?>(null) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var reviewingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var longPressedPost by remember { mutableStateOf<FeedPostEntity?>(null) }
    var longPressedJournal by remember { mutableStateOf<DailyJournalEntity?>(null) }
    var longPressedGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var longPressedEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var longPressedNote by remember { mutableStateOf<NoteEntity?>(null) }
    var shortHoldSummary by remember { mutableStateOf<ShortHoldSummarySheetData?>(null) }
    var previewPhotoPaths by remember { mutableStateOf<List<String>>(emptyList()) }

    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    DisposableEffect(headerScrollState, listState) {
        headerScrollState?.bindListState(listState)
        onDispose {
            headerScrollState?.unbindListState()
        }
    }
    LaunchedEffect(headerScrollState, listState) {
        if (headerScrollState != null) {
            snapshotFlow {
                !listState.isScrollInProgress &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset <= headerScrollState.nearTopThresholdPx
            }
                .distinctUntilChanged()
                .collect { atTopIdle ->
                    if (atTopIdle) {
                        headerScrollState.ensureVisibleNearTop()
                    }
                }
        }
    }
    val latestTopKey = homeFeedItems.firstOrNull()?.stableKey
    var previousTopKey by remember { mutableStateOf(latestTopKey) }
    LaunchedEffect(latestTopKey) {
        if (latestTopKey != null && latestTopKey != previousTopKey) {
            headerScrollState?.ensureVisibleNearTop()
            listState.animateScrollToItem(0)
        }
        previousTopKey = latestTopKey
    }

    val reduceMotion = LocalReduceMotion.current
    Box(modifier = modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = activeSpace,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            } else {
                (scaleIn(tween(260), initialScale = 0.94f) + fadeIn(tween(240))) togetherWith
                    (scaleOut(tween(180), targetScale = 1.03f) + fadeOut(tween(160)))
            }
        },
        label = "homeSpaceTransition"
    ) { currentSpace ->
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_feed_list")
            .then(
                if (headerScrollState != null) {
                    Modifier.nestedScroll(headerScrollState.nestedScrollConnection)
                } else {
                    Modifier
                }
            )
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        if (currentSpace != 1) {
            item(key = "home_space_switcher_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val spaceTitle = when (currentSpace) {
                        2 -> if (isEn) "Home 2 · Quotes" else "Trang 2 · Động lực"
                        3 -> if (isEn) "Home 3 · MD & AI" else "Trang 3 · MD & AI"
                        else -> activeCustomSpace?.let { "${it.name} · [${it.gestureLetter.letter}]" }
                            ?: (if (isEn) "Custom Space" else "Trang riêng")
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = spaceTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (activeCustomSpace != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onDeleteCustomHomeSpace(activeCustomSpace.spaceId) }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = if (isEn) "Delete space" else "Xóa trang",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(6.dp).size(16.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DaySpaceTheme.colors.surfaceSubtle,
                            modifier = Modifier
                                .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSwitchHomePage(1) }
                        ) {
                            Text(
                                text = if (isEn) "← Home 1" else "← Trang 1",
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
        if (homeFeedItems.isEmpty()) {
            item(key = "feed_empty_home") {
                FeedPostContainer(
                    displayName = displayName,
                    initials = initials,
                    avatarPath = avatarPath,
                    metaLabel = if (isEn) "Home" else "Trang chủ",
                    showThreadLine = false,
                    menuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Create new" else "Tạo mới") },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            onClick = {
                                dismiss()
                                onOpenCreateSheet()
                            }
                        )
                    }
                ) {
                    Text(
                        text = when {
                            activeSpace == 2 && isEn -> "No quote posts yet. Tap + to publish a new post."
                            activeSpace == 2 -> "Chưa có bài đăng nào. Nhấn + để đăng tin mới."
                            activeSpace == 3 && isEn -> "No Markdown or AI posts yet. Tap + to post .md or ChatGPT."
                            activeSpace == 3 -> "Chưa có bài viết Markdown nào. Nhấn + để đăng tin, đính kèm .md hoặc ChatGPT."
                            isEn -> "Nothing here yet. Tap + to share a post, task, journal, note, or goal."
                            else -> "Chưa có nội dung nào. Nhấn + để đăng tin, thêm việc cần làm, viết nhật ký, ghi chú hoặc mục tiêu mới."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FeedActionPill(
                        label = if (isEn) "+ Create new" else "+ Tạo mới ngay",
                        onClick = onOpenCreateSheet
                    )
                }
            }
        } else {
            items(homeFeedItems, key = { it.stableKey }) { feedItem ->
                Box(modifier = Modifier.animateItem()) {
                when (feedItem) {
                    is HomeFeedItem.Post -> {
                        val post = feedItem.post
                        UserFeedPostCard(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            post = post,
                            isEnglish = isEn,
                            forceMarkdown = post.spaceId == 3 || activeCustomSpace?.purpose == CustomSpacePurpose.MARKDOWN_ONLY,
                            onEdit = { editingPost = post },
                            onDelete = { onDeleteFeedPost(post) },
                            onLongClick = { longPressedPost = post },
                            onPhotoClick = { paths -> previewPhotoPaths = paths }
                        )
                    }

                    is HomeFeedItem.Journal -> {
                        val entry = feedItem.entry
                        val relTime = formatRelativeTime(entry.createdAt, isEn)
                        val isTodayEntry = entry.dateKey == todayKey
                        val dateLabel = if (isTodayEntry) {
                            if (isEn) "Journal · $relTime" else "Nhật ký · $relTime"
                        } else {
                            val shortDate = entry.dateKey.takeIf { it.length >= 10 }
                                ?.let { "${it.substring(8, 10)}/${it.substring(5, 7)}" }
                                ?: entry.dateKey
                            if (isEn) "Journal · $shortDate · $relTime" else "Nhật ký · $shortDate · $relTime"
                        }
                        JournalFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            journal = entry,
                            dateLabel = dateLabel,
                            isToday = isTodayEntry,
                            isEnglish = isEn,
                            onEditJournal = { onOpenJournal(entry) },
                            onLongClick = { longPressedJournal = entry },
                            onPhotoClick = { paths -> previewPhotoPaths = paths },
                            onDeleteJournal = { onDeleteJournal(entry) }
                        )
                    }

                    is HomeFeedItem.Task -> {
                        val task = feedItem.task
                        TaskItemFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            task = task,
                            isEnglish = isEn,
                            portalController = portalController,
                            onPortalNavigate = onPortalNavigate,
                            onToggle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTaskDone(task)
                            },
                            onSetStatus = { status ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSaveTask(task.copy(status = status.name))
                            },
                            onEdit = { editingTask = task },
                            onReview = { reviewingTask = task },
                            onOpenAllTasks = { onOpenFolder(UtilityFolderType.TASKS) },
                            onHide = { onHideFeedCard(feedItem.stableKey) },
                            onDelete = { onDeleteTask(task) },
                            onShortHold = {
                                shortHoldSummary = ShortHoldSummarySheetData(
                                    title = task.title,
                                    openLabel = if (isEn) "Open all tasks" else "Mở tất cả việc cần làm",
                                    cardKey = feedItem.stableKey,
                                    onOpen = { onOpenFolder(UtilityFolderType.TASKS) }
                                )
                            }
                        )
                    }

                    is HomeFeedItem.Note -> {
                        val note = feedItem.note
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

                    is HomeFeedItem.Goal -> {
                        val goal = feedItem.goal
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

                    is HomeFeedItem.Expense -> {
                        val expense = feedItem.expense
                        ExpenseItemFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            expense = expense,
                            isEnglish = isEn,
                            portalController = portalController,
                            onPortalNavigate = onPortalNavigate,
                            onOpenExpenses = { onOpenFolder(UtilityFolderType.EXPENSES) },
                            onHide = { onHideFeedCard(feedItem.stableKey) },
                            onDelete = { onDeleteExpense(expense) },
                            onShortHold = {
                                shortHoldSummary = ShortHoldSummarySheetData(
                                    title = expense.title,
                                    openLabel = if (isEn) "View & edit expenses" else "Xem & sửa chi tiêu",
                                    cardKey = feedItem.stableKey,
                                    onOpen = { onOpenFolder(UtilityFolderType.EXPENSES) }
                                )
                            }
                        )
                    }

                    is HomeFeedItem.Habit -> {
                        val habit = feedItem.habit
                        HabitItemFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            habit = habit,
                            isDoneToday = habit.id in todayHabitDoneIds,
                            isEnglish = isEn,
                            portalController = portalController,
                            onPortalNavigate = onPortalNavigate,
                            onToggleToday = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleHabitToday(habit.id, todayKey, habit.id in todayHabitDoneIds)
                            },
                            onOpenPlans = { onSelectTab(MainTab.PLANS) },
                            onHide = { onHideFeedCard(feedItem.stableKey) },
                            onDelete = { onDeleteHabit(habit) },
                            onShortHold = {
                                shortHoldSummary = ShortHoldSummarySheetData(
                                    title = habit.title,
                                    openLabel = if (isEn) "Open Habits in Plans" else "Mở Thói quen trong Kế hoạch",
                                    cardKey = feedItem.stableKey,
                                    onOpen = { onSelectTab(MainTab.PLANS) }
                                )
                            }
                        )
                    }

                    is HomeFeedItem.Event -> {
                        val event = feedItem.event
                        EventItemFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            event = event,
                            isEnglish = isEn,
                            portalController = portalController,
                            onPortalNavigate = onPortalNavigate,
                            onOpenPlans = { onSelectTab(MainTab.PLANS) },
                            onEdit = { editingEvent = event },
                            onLongClick = { longPressedEvent = event },
                            onHide = { onHideFeedCard(feedItem.stableKey) },
                            onDelete = { onDeleteEvent(event) }
                        )
                    }

                    is HomeFeedItem.Photos -> {
                        PhotosFeedPost(
                            displayName = displayName,
                            initials = initials,
                            avatarPath = avatarPath,
                            cardKey = feedItem.stableKey,
                            boardId = feedItem.boardId,
                            boardName = feedItem.boardName,
                            images = feedItem.images,
                            isEnglish = isEn,
                            portalController = portalController,
                            onPortalNavigate = onPortalNavigate,
                            onShortHold = {
                                shortHoldSummary = ShortHoldSummarySheetData(
                                    title = feedItem.boardName ?: (if (isEn) "Gallery" else "Bộ sưu tập ảnh"),
                                    openLabel = if (isEn) "Open in Gallery" else "Mở trong Bộ sưu tập",
                                    cardKey = feedItem.stableKey,
                                    onOpen = { onSelectTab(MainTab.PHOTOS) }
                                )
                            },
                            onHide = { onHideFeedCard(feedItem.stableKey) },
                            onPhotoClick = { onSelectTab(MainTab.PHOTOS) }
                        )
                    }
                }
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
            displayName = displayName,
            avatarPath = avatarPath,
            enableMarkdownTools = post.spaceId == 3 || activeCustomSpace?.purpose == CustomSpacePurpose.MARKDOWN_ONLY,
            onImportImage = onImportRawImage,
            onImportCroppedImage = onImportCroppedRawImage,
            onCropSavedFile = onCropSavedRawImage,
            onDismiss = { editingPost = null },
            onSave = { updated ->
                onSaveFeedPost(updated)
                editingPost = null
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
                    label = if (isEn) "Remove from Home" else "Xóa khỏi Trang chủ",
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

    reviewingTask?.let { task ->
        TaskReviewDialog(
            task = task,
            isEnglish = isEn,
            onDismiss = { reviewingTask = null },
            onSave = { updated ->
                onSaveTask(updated)
                reviewingTask = null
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
}

@Composable
private fun UserFeedPostCard(
    displayName: String,
    initials: String,
    avatarPath: String,
    post: FeedPostEntity,
    isEnglish: Boolean,
    forceMarkdown: Boolean = false,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit = {},
    onPhotoClick: (List<String>) -> Unit
) {
    val decodedMedia = remember(post.imagePaths) {
        decodeFeedMediaPaths(post.imagePaths)
    }
    val images = remember(decodedMedia) {
        decodedMedia.paths.filter { File(it).exists() }
    }
    var suppressLongPress by remember { mutableStateOf(false) }
    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = formatRelativeTime(post.createdAt, isEnglish),
        showThreadLine = images.isNotEmpty(),
        onLongClick = { if (!suppressLongPress) onLongClick() },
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
            if (forceMarkdown || post.spaceId == 3) {
                MarkdownAndChatGptText(
                    text = post.content,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = DaySpaceTheme.colors.textPrimary,
                    isEnglish = isEnglish,
                    onWebViewTouchActive = { suppressLongPress = it }
                )
            } else if (post.spaceId == 2 && post.content.contains("\n\n— ")) {
                val quoteBody = post.content.substringBeforeLast("\n\n— ").trim()
                val author = post.content.substringAfterLast("\n\n— ").trim()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = quoteBody,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "— $author",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                ExpandableFeedText(
                    text = post.content,
                    collapsedMaxLines = 5,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = DaySpaceTheme.colors.textPrimary,
                    isEnglish = isEnglish,
                    onClickWhenNotExpanded = onEdit
                )
            }
        }
        if (images.isNotEmpty()) {
            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
            }
            FeedMediaRenderer(
                paths = images,
                layout = decodedMedia.layout,
                onImageClick = { onPhotoClick(images) }
            )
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
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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
                ExpandableFeedText(
                    text = mainText,
                    collapsedMaxLines = 5,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = DaySpaceTheme.colors.textPrimary,
                    isEnglish = isEnglish,
                    onClickWhenNotExpanded = onEditJournal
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
                    ExpandableFeedText(
                        text = "“${journal.lessonsLearned}”",
                        collapsedMaxLines = 3,
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        isEnglish = isEnglish,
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
    val metaText = if (isEnglish) {
        "Goal · $scopeLabel · ${formatRelativeTime(goal.createdAt, isEnglish)}"
    } else {
        "Kế hoạch · $scopeLabel · ${formatRelativeTime(goal.createdAt, isEnglish)}"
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
                ExpandableFeedText(
                    text = goal.description,
                    collapsedMaxLines = 2,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaySpaceTheme.colors.textSecondary,
                    isEnglish = isEnglish
                )
            }
            if (deadlineStr != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = deadlineStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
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
        "SNIPPET" -> UtilityFolderType.CODE_SNIPPETS
        else -> UtilityFolderType.NOTES
    }
    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = "${note.folderName} · ${formatRelativeTime(note.createdAt, isEnglish)}",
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
                ExpandableFeedText(
                    text = note.content,
                    collapsedMaxLines = 4,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = DaySpaceTheme.colors.textPrimary,
                    isEnglish = isEnglish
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
private fun TaskItemFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    task: TaskEntity,
    isEnglish: Boolean,
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onToggle: () -> Unit,
    onSetStatus: (TaskStatus) -> Unit = {},
    onEdit: () -> Unit,
    onReview: () -> Unit = {},
    onOpenAllTasks: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit,
    onShortHold: () -> Unit = {}
) {
    val isDone = task.status == TaskStatus.DONE.name
    val isFailed = task.status == TaskStatus.FAILED.name
    val isFinished = isDone || isFailed
    val hasReview = task.reviewRating > 0 || task.reviewComment.isNotBlank()
    var showStatusMenu by remember { mutableStateOf(false) }
    val relTime = formatRelativeTime(task.createdAt, isEnglish)
    val metaText = if (isEnglish) "Task · $relTime" else "Công việc · $relTime"

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = metaText,
        showThreadLine = false,
        cardKey = "feed_task_${task.id}",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_task_${task.id}",
                title = task.title,
                subtitle = metaText,
                sourceRectInRoot = rect,
                destination = PortalDestination.FilesFolder(UtilityFolderType.TASKS),
                onShortHoldRelease = onShortHold
            )
        },
        onLongClick = onShortHold,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = {
                    Text(
                        if (isDone) {
                            if (isEnglish) "Mark incomplete" else "Đánh dấu chưa xong"
                        } else {
                            if (isEnglish) "Mark done" else "Đánh dấu hoàn thành"
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        if (isDone) Icons.Filled.RadioButtonUnchecked else Icons.Filled.CheckCircle,
                        contentDescription = null
                    )
                },
                onClick = {
                    dismiss()
                    onToggle()
                }
            )
            if (!isFailed) {
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "Mark failed" else "Đánh dấu thất bại") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Cancel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        dismiss()
                        onSetStatus(TaskStatus.FAILED)
                    }
                )
            }
            if (isFinished) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (hasReview) {
                                if (isEnglish) "Edit review" else "Sửa đánh giá"
                            } else {
                                if (isEnglish) "Review task" else "Đánh giá công việc"
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = DaySpaceTheme.colors.folderAmber
                        )
                    },
                    onClick = {
                        dismiss()
                        onReview()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Edit task" else "Sửa công việc") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Open all tasks" else "Mở tất cả việc cần làm") },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onOpenAllTasks()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Remove from Home" else "Ẩn khỏi Trang chủ") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onHide()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete task" else "Xóa công việc") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DaySpaceTheme.colors.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyPress(0.985f)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = onToggle,
                        onLongClick = { showStatusMenu = true }
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                contentDescription = null,
                                tint = when {
                                    isDone -> DaySpaceTheme.colors.success
                                    isFailed -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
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
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = DaySpaceTheme.colors.folderAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (isFinished) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = DaySpaceTheme.colors.divider.copy(alpha = 0.6f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onReview)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (hasReview) {
                                    if (task.reviewRating > 0) {
                                        repeat(5) { idx ->
                                            Icon(
                                                imageVector = if (idx < task.reviewRating) Icons.Filled.Star else Icons.Filled.StarOutline,
                                                contentDescription = null,
                                                tint = if (idx < task.reviewRating) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.textSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (isEnglish) "Edit review" else "Sửa đánh giá",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.StarOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isEnglish) "Rate & comment" else "Đánh giá",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (task.reviewComment.isNotBlank()) {
                                ExpandableFeedText(
                                    text = task.reviewComment,
                                    collapsedMaxLines = 2,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textSecondary,
                                    isEnglish = isEnglish
                                )
                            }
                        }
                    }
                }
            }
            DropdownMenu(
                expanded = showStatusMenu,
                onDismissRequest = { showStatusMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "Completed" else "Hoàn thành") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = DaySpaceTheme.colors.success
                        )
                    },
                    onClick = {
                        showStatusMenu = false
                        onSetStatus(TaskStatus.DONE)
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "Failed" else "Thất bại", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Cancel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        showStatusMenu = false
                        onSetStatus(TaskStatus.FAILED)
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isEnglish) "To do" else "Chưa làm") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        showStatusMenu = false
                        onSetStatus(TaskStatus.TODO)
                    }
                )
            }
        }
    }
}

@Composable
private fun ExpenseItemFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    expense: ExpenseEntity,
    isEnglish: Boolean,
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onOpenExpenses: () -> Unit,
    onHide: () -> Unit = {},
    onDelete: () -> Unit = {},
    onShortHold: () -> Unit = {}
) {
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }
    val amountPrefix = if (expense.isIncome) "+" else "-"
    val amountText = "$amountPrefix${formatter.format(expense.amount)} đ"
    val typeLabel = if (expense.isIncome) {
        if (isEnglish) "Income" else "Thu nhập"
    } else {
        if (isEnglish) "Expense" else "Chi tiêu"
    }
    val metaText = "$typeLabel · ${formatRelativeTime(expense.createdAt, isEnglish)}"

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = metaText,
        showThreadLine = false,
        cardKey = "feed_expense_${expense.id}",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_expense_${expense.id}",
                title = expense.title,
                subtitle = "$amountText · ${expense.category}",
                sourceRectInRoot = rect,
                destination = PortalDestination.FilesFolder(UtilityFolderType.EXPENSES),
                onShortHoldRelease = onShortHold
            )
        },
        onLongClick = onShortHold,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "View & edit expenses" else "Xem & sửa chi tiêu") },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onOpenExpenses()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Remove from Home" else "Ẩn khỏi Trang chủ") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onHide()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete record" else "Xóa ghi nhận") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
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
                .clickable(onClick = onOpenExpenses)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = if (expense.note.isNotBlank()) {
                        "${expense.category} · ${expense.note}"
                    } else {
                        expense.category
                    }
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (expense.isIncome) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun HabitItemFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    habit: HabitEntity,
    isDoneToday: Boolean,
    isEnglish: Boolean,
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onToggleToday: () -> Unit,
    onOpenPlans: () -> Unit,
    onHide: () -> Unit = {},
    onDelete: () -> Unit = {},
    onShortHold: () -> Unit = {}
) {
    val metaText = if (isEnglish) {
        "Habit · ${formatRelativeTime(habit.createdAt, isEnglish)}"
    } else {
        "Thói quen · ${formatRelativeTime(habit.createdAt, isEnglish)}"
    }

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = metaText,
        showThreadLine = false,
        cardKey = "feed_habit_${habit.id}",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_habit_${habit.id}",
                title = habit.title,
                subtitle = metaText,
                sourceRectInRoot = rect,
                destination = PortalDestination.PlanHabit(habit.id),
                onShortHoldRelease = onShortHold
            )
        },
        onLongClick = onShortHold,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = {
                    Text(
                        if (isDoneToday) {
                            if (isEnglish) "Unmark today" else "Bỏ hoàn thành hôm nay"
                        } else {
                            if (isEnglish) "Mark done today" else "Hoàn thành hôm nay"
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        if (isDoneToday) Icons.Filled.RadioButtonUnchecked else Icons.Filled.CheckCircle,
                        contentDescription = null
                    )
                },
                onClick = {
                    dismiss()
                    onToggleToday()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Open in Plans" else "Mở trong Kế hoạch") },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onOpenPlans()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Remove from Home" else "Ẩn khỏi Trang chủ") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onHide()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete habit" else "Xóa thói quen") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
                }
            )
        }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DaySpaceTheme.colors.surfaceSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .bouncyPress(0.985f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleToday)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedCheckBurst(
                    checked = isDoneToday,
                    tint = DaySpaceTheme.colors.success
                ) {
                    Icon(
                        imageVector = if (isDoneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isDoneToday) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isDoneToday) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (isDoneToday) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                        textDecoration = if (isDoneToday) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (habit.description.isNotBlank()) {
                        Text(
                            text = habit.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary,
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
private fun EventItemFeedPost(
    displayName: String,
    initials: String,
    avatarPath: String,
    event: CalendarEventEntity,
    isEnglish: Boolean,
    portalController: SpatialPortalController? = null,
    onPortalNavigate: (PortalDestination) -> Unit = {},
    onOpenPlans: () -> Unit,
    onEdit: () -> Unit,
    onLongClick: () -> Unit = {},
    onHide: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val metaText = if (isEnglish) {
        "Event · ${formatRelativeTime(event.createdAt, isEnglish)}"
    } else {
        "Sự kiện · ${formatRelativeTime(event.createdAt, isEnglish)}"
    }

    FeedPostContainer(
        displayName = displayName,
        initials = initials,
        avatarPath = avatarPath,
        metaLabel = metaText,
        showThreadLine = false,
        cardKey = "feed_event_${event.id}",
        portalController = portalController,
        onPortalNavigate = onPortalNavigate,
        buildPortalPayload = { rect ->
            SpatialPortalPayload(
                cardKey = "feed_event_${event.id}",
                title = event.title,
                subtitle = metaText,
                sourceRectInRoot = rect,
                destination = PortalDestination.PlanEvent(event.id),
                onShortHoldRelease = onLongClick
            )
        },
        onLongClick = onLongClick,
        menuContent = { dismiss ->
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Edit event" else "Sửa sự kiện") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    dismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Open in Plans" else "Mở trong Kế hoạch") },
                leadingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    dismiss()
                    onOpenPlans()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Remove from Home" else "Ẩn khỏi Trang chủ") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onHide()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEnglish) "Delete event" else "Xóa sự kiện") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                    dismiss()
                    onDelete()
                }
            )
        }
    ) {
        EventFeedRow(
            event = event,
            isEnglish = isEnglish,
            onClick = onOpenPlans
        )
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
                text = { Text(if (isEnglish) "Remove from Home" else "Xóa khỏi Trang chủ") },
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

@Composable
private fun TaskReviewDialog(
    task: TaskEntity,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    var rating by remember(task.id) { mutableStateOf(task.reviewRating) }
    var comment by remember(task.id) { mutableStateOf(task.reviewComment) }
    val isFailed = task.status == TaskStatus.FAILED.name

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEnglish) "Task Review" else "Đánh giá công việc") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isFailed) {
                        if (isEnglish) "Status: Failed" else "Trạng thái: Thất bại"
                    } else {
                        if (isEnglish) "Status: Completed" else "Trạng thái: Hoàn thành"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isFailed) MaterialTheme.colorScheme.error else DaySpaceTheme.colors.success
                )
                AnimatedStarRatingRow(
                    rating = rating,
                    onSelect = { star -> rating = if (rating == star) 0 else star },
                    starSize = 28.dp
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(if (isEnglish) "Comment" else "Bình luận") },
                    placeholder = {
                        Text(if (isEnglish) "Write a short reflection..." else "Viết vài dòng đánh giá...")
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = rating > 0 || comment.isNotBlank(),
                onClick = {
                    onSave(
                        task.copy(
                            reviewRating = rating,
                            reviewComment = comment.trim()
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
private fun ExpandableFeedText(
    text: String,
    collapsedMaxLines: Int,
    style: TextStyle,
    color: Color,
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
    onClickWhenNotExpanded: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary
    var expanded by remember(text) { mutableStateOf(false) }
    var hasOverflow by remember(text) { mutableStateOf(false) }
    val hasCodeMarkdown = remember(text) { text.contains("```") || text.contains("`") }
    val hasLinks = remember(text) { extractTextLinks(text).isNotEmpty() }
    val annotatedText = remember(text, linkColor, hasLinks, hasCodeMarkdown) {
        if (!hasCodeMarkdown && hasLinks) buildLinkifiedAnnotatedString(text, linkColor) else null
    }
    var textLayoutResult by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = modifier.animateContentSize(
            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220)
        )
    ) {
        if (hasCodeMarkdown) {
            RichCodeAndLinkText(
                text = text,
                style = style,
                color = color,
                isEnglish = isEnglish,
                collapsedMaxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
                onOverflowChange = { overflow ->
                    if (!expanded) {
                        hasOverflow = overflow
                    }
                },
                onClickWhenNotLink = onClickWhenNotExpanded
            )
        } else if (annotatedText != null) {
            Text(
                text = annotatedText,
                style = style,
                color = color,
                maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    textLayoutResult = result
                    if (!expanded) {
                        hasOverflow = result.hasVisualOverflow
                    }
                },
                modifier = Modifier.pointerInput(annotatedText, onClickWhenNotExpanded, isEnglish) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation()
                        if (up != null && !up.isConsumed) {
                            val clickedUrl = textLayoutResult?.let { layout ->
                                findUrlAtTapOffset(annotatedText, layout, up.position)
                            }
                            if (clickedUrl != null) {
                                up.consume()
                                val opened = openExternalLink(context, clickedUrl)
                                if (!opened) {
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "Unable to open link" else "Không thể mở liên kết",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else if (onClickWhenNotExpanded != null) {
                                up.consume()
                                onClickWhenNotExpanded()
                            }
                        }
                    }
                }
            )
        } else {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!expanded) {
                        hasOverflow = result.hasVisualOverflow
                    }
                },
                modifier = if (onClickWhenNotExpanded != null) {
                    Modifier.clickable(onClick = onClickWhenNotExpanded)
                } else {
                    Modifier
                }
            )
        }
        if (hasOverflow || expanded) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (expanded) {
                    if (isEnglish) "See less" else "Thu gọn"
                } else {
                    if (isEnglish) "See more" else "Xem thêm"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp, horizontal = 2.dp)
            )
        }
    }
}

private fun formatClockTime(timestampMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    return Instant.ofEpochMilli(timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(formatter)
}

private fun formatRelativeTime(timestampMillis: Long, isEnglish: Boolean): String =
    formatHomeRelativeTime(timestampMillis, isEnglish)

internal fun formatHomeRelativeTime(
    timestampMillis: Long,
    isEnglish: Boolean,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val diffMinutes = ((nowMillis - timestampMillis) / 60_000L).coerceAtLeast(0L)
    if (diffMinutes < 1) return if (isEnglish) "Just now" else "Vừa xong"
    if (diffMinutes < 60) return if (isEnglish) "${diffMinutes}m" else "${diffMinutes} phút"
    if (diffMinutes < 1440) {
        val hours = diffMinutes / 60
        return if (isEnglish) "${hours}h" else "${hours} giờ"
    }
    val days = diffMinutes / 1440
    if (days < 2) {
        return if (isEnglish) "${days}d" else "${days} ngày"
    }
    val zone = ZoneId.systemDefault()
    val targetDate = Instant.ofEpochMilli(timestampMillis).atZone(zone).toLocalDate()
    val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val pattern = if (targetDate.year == nowDate.year) "dd/MM" else "dd/MM/yyyy"
    return targetDate.format(DateTimeFormatter.ofPattern(pattern))
}
