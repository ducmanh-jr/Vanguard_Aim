package com.dayspace.app.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.dayspace.app.ui.components.RichCodeAndLinkText
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.text.NumberFormat
import java.time.Instant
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
        // OneDrive My Files Subheader (Breadcrumb + Sort)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (openFolder != null) {
                    IconButton(
                        onClick = { onOpenFolder(null) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = when {
                        openFolder == null -> if (state.isEnglish) "My Space" else "Không gian của tôi"
                        state.isEnglish -> openFolder.titleEn
                        else -> openFolder.titleVi
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = DaySpaceTheme.colors.textPrimary
                )
            }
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
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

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
                // Root My Files: Folders first, then recent files (1:1 OneDrive structure)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    val folderCounts = mapOf(
                        UtilityFolderType.TASKS to if (isEn) "${state.tasks.size} tasks" else "${state.tasks.size} công việc",
                        UtilityFolderType.JOURNALS to if (isEn) "${state.journals.size} journals" else "${state.journals.size} nhật ký",
                        UtilityFolderType.GOALS to if (isEn) "${state.goals.size} goals" else "${state.goals.size} mục tiêu",
                        UtilityFolderType.NOTES to if (isEn) "${state.notes.count { it.noteType == "NOTE" }} notes" else "${state.notes.count { it.noteType == "NOTE" }} ghi chú",
                        UtilityFolderType.SHOPPING to if (isEn) "${state.notes.count { it.noteType == "SHOPPING" }} items" else "${state.notes.count { it.noteType == "SHOPPING" }} mục mua sắm",
                        UtilityFolderType.EXPENSES to if (isEn) "${state.expenses.size} entries" else "${state.expenses.size} giao dịch",
                        UtilityFolderType.REMINDERS to if (isEn) "${state.notes.count { it.noteType == "REMINDER" }} reminders" else "${state.notes.count { it.noteType == "REMINDER" }} việc cần nhớ",
                        UtilityFolderType.DOCUMENTS to if (isEn) "${state.notes.count { it.noteType == "DOCUMENT" }} docs" else "${state.notes.count { it.noteType == "DOCUMENT" }} tài liệu",
                        UtilityFolderType.CODE_SNIPPETS to if (isEn) "${state.notes.count { it.noteType == "SNIPPET" }} snippets" else "${state.notes.count { it.noteType == "SNIPPET" }} đoạn code",
                        UtilityFolderType.DEV_TOOLS to if (isEn) "JSON · JWT · Regex · Epoch · UUID" else "JSON · JWT · Regex · Epoch · UUID",
                        UtilityFolderType.SCREEN_TIME to if (isEn) "Daily chart · Wake & Sleep · Per app" else "Biểu đồ ngày · Giờ dậy/ngủ · Theo app"
                    )

                    itemsIndexed(UtilityFolderType.entries) { idx, folder ->
                        StaggeredItemReveal(index = idx) {
                            OneDriveFolderRow(
                                title = if (state.isEnglish) folder.titleEn else folder.titleVi,
                                subtitle = folderCounts[folder] ?: "",
                                onClick = {
                                    when (folder) {
                                        UtilityFolderType.GOALS -> onNavigatePlans()
                                        else -> onOpenFolder(folder)
                                    }
                                },
                                onMoreClick = {
                                    when (folder) {
                                        UtilityFolderType.GOALS -> onNavigatePlans()
                                        else -> onOpenFolder(folder)
                                    }
                                }
                            )
                        }
                    }
                }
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
                val totalExpense = state.expenses.filter { !it.isIncome }.sumOf { it.amount }
                val totalIncome = state.expenses.filter { it.isIncome }.sumOf { it.amount }
                val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            color = DaySpaceTheme.colors.surfaceSubtle,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(if (isEn) "Income" else "Tổng thu", style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
                                    AnimatedCounterText(
                                        value = "+${nf.format(totalIncome)}đ",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DaySpaceTheme.colors.success,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(if (isEn) "Spent" else "Tổng chi", style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
                                    AnimatedCounterText(
                                        value = "-${nf.format(totalExpense)}đ",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    if (state.expenses.isEmpty()) {
                        item { EmptyFolderHint(if (isEn) "No transactions yet. Tap + to add one." else "Chưa có khoản thu/chi nào. Chạm nút + để thêm.") }
                    } else {
                        items(state.expenses, key = { it.id }) { exp ->
                            OneDriveFileRow(
                                title = "${exp.title} (${if (exp.isIncome) "+" else "-"}${nf.format(exp.amount)}đ)",
                                subtitle = "${exp.category} · ${exp.note.ifBlank { if (isEn) "No notes" else "Không có ghi chú" }}",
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

    // Edit Expense Dialog
    editingExpense?.let { exp ->
        var title by remember(exp.id) { mutableStateOf(exp.title) }
        var amountText by remember(exp.id) { mutableStateOf(if (exp.amount % 1.0 == 0.0) exp.amount.toLong().toString() else exp.amount.toString()) }
        var category by remember(exp.id) { mutableStateOf(exp.category) }
        var isIncome by remember(exp.id) { mutableStateOf(exp.isIncome) }
        AlertDialog(
            onDismissRequest = { editingExpense = null },
            title = { Text(if (isEn) "Edit transaction" else "Chỉnh sửa giao dịch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text(if (isEn) "Expense" else "Chi tiêu") })
                        FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text(if (isEn) "Income" else "Thu nhập") })
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isEn) "Item" else "Tên khoản") }, singleLine = true)
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text(if (isEn) "Amount" else "Số tiền") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(if (isEn) "Category" else "Danh mục") }, singleLine = true)
                }
            },
            confirmButton = {
                val parsedAmount = amountText.replace(",", ".").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                Button(
                    enabled = title.isNotBlank() && parsedAmount != null,
                    onClick = {
                        if (parsedAmount != null) {
                            onSaveExpense(exp.copy(title = title.trim(), amount = parsedAmount, isIncome = isIncome, category = category.trim()))
                        }
                        editingExpense = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { editingExpense = null }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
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
