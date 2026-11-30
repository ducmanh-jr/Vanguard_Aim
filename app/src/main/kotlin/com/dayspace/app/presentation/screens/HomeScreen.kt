package com.dayspace.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.components.OneDriveSectionHeader
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    state: DaySpaceUiState,
    onOpenJournalToday: () -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    onTaskMoreClick: (TaskEntity) -> Unit,
    onOpenFolder: (UtilityFolderType) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = LocalDate.now().toString()
    val todayJournal = state.journals.find { it.dateKey == todayKey }
    val doneCount = state.tasks.count { it.status == TaskStatus.DONE.name }
    val totalCount = state.tasks.size
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
    val enabledWidgets = state.settings.homeWidgetsOrder.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val formattedDate = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", if (state.isEnglish) Locale.ENGLISH else Locale.forLanguageTag("vi-VN"))
    )
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // OneDrive "For you / On this day" style Card -> Daily Journal & Today's Progress
        if ("JOURNAL" in enabledWidgets) {
            item {
                OneDriveSectionHeader(
                    title = if (state.isEnglish) "For you" else "Dành cho bạn",
                    actionText = formattedDate.replaceFirstChar { it.uppercase() },
                    onActionClick = onOpenJournalToday
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenJournalToday),
                    color = DaySpaceTheme.colors.surfaceSubtle,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Book,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.isEnglish) "Daily Summary · Today" else "Tổng kết hôm nay",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (todayJournal != null) "Đã ghi ✓" else "Chưa ghi",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (todayJournal != null) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = todayJournal?.completedSummary?.ifBlank { null }
                                ?: "Hôm nay bạn đã làm được gì? Chạm để ghi tổng kết và 3 mục tiêu cho ngày mai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaySpaceTheme.colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tiến độ công việc: $doneCount / $totalCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OneDriveProgressBar(progress = progress)
                    }
                }
            }
        }

        // Tasks Section (OneDrive list style)
        if ("TASKS" in enabledWidgets) {
            item {
                OneDriveSectionHeader(
                    title = if (state.isEnglish) "To-do tasks" else "Việc cần làm",
                    actionText = if (state.isEnglish) "See all" else "Xem tất cả",
                    onActionClick = { onOpenFolder(UtilityFolderType.TASKS) }
                )
            }
            val topTasks = state.tasks.take(5)
            if (topTasks.isEmpty()) {
                item {
                    Text(
                        text = "Chưa có công việc nào. Chạm nút + để tạo mới.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(topTasks, key = { "home_task_${it.id}" }) { task ->
                    val isDone = task.status == TaskStatus.DONE.name
                    OneDriveFileRow(
                        title = task.title,
                        subtitle = "${task.category} · ${if (isDone) "Hoàn thành" else "Đang mở"}",
                        icon = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        iconTint = if (isDone) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        isStarred = task.isImportant,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onToggleTaskDone(task)
                        },
                        onMoreClick = { onTaskMoreClick(task) }
                    )
                }
            }
            item {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = DaySpaceTheme.colors.divider,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        // Recent Activity (OneDrive "Recent" files equivalent)
        if ("RECENT" in enabledWidgets) {
            item {
                OneDriveSectionHeader(
                    title = if (state.isEnglish) "Recent" else "Gần đây",
                    actionText = if (state.isEnglish) "My Files" else "Không gian",
                    onActionClick = { onSelectTab(MainTab.FILES) }
                )
            }
            val recentGoals = state.goals.take(2)
            items(recentGoals, key = { "home_goal_${it.id}" }) { goal ->
                OneDriveFileRow(
                    title = goal.title,
                    subtitle = "Mục tiêu · ${goal.progressPercent}% hoàn thành",
                    icon = Icons.Filled.Flag,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    isStarred = goal.isStarred,
                    onClick = { onSelectTab(MainTab.PLANS) },
                    onMoreClick = { onSelectTab(MainTab.PLANS) }
                )
            }
            val recentNotes = state.notes.take(3)
            items(recentNotes, key = { "home_note_${it.id}" }) { note ->
                OneDriveFileRow(
                    title = note.title,
                    subtitle = "${note.folderName} · ${note.tags.ifBlank { "Ghi chú" }}",
                    icon = Icons.Filled.Description,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    isStarred = note.isStarred,
                    onClick = { onOpenFolder(UtilityFolderType.NOTES) },
                    onMoreClick = { onOpenFolder(UtilityFolderType.NOTES) }
                )
            }
            if (recentGoals.isEmpty() && recentNotes.isEmpty() && state.tasks.isEmpty()) {
                item {
                    OneDriveFileRow(
                        title = "Bắt đầu với DaySpace",
                        subtitle = "Chạm nút + hoặc vào Không gian để quản lý cuộc sống",
                        icon = Icons.Filled.TaskAlt,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenJournalToday,
                        onMoreClick = { onSelectTab(MainTab.FILES) }
                    )
                }
            }
        }

        // Recent Photos strip
        if ("PHOTOS" in enabledWidgets && state.collectionImages.isNotEmpty()) {
            item {
                OneDriveSectionHeader(
                    title = if (state.isEnglish) "Recent photos" else "Ảnh gần đây",
                    actionText = if (state.isEnglish) "Photos" else "Bộ sưu tập",
                    onActionClick = { onSelectTab(MainTab.PHOTOS) }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.collectionImages.take(10), key = { "home_img_${it.id}" }) { img ->
                        DaySpaceSafeImage(
                            path = img.localFilePath,
                            contentDescription = img.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTab(MainTab.PHOTOS) }
                        )
                    }
                }
            }
        }
    }
}
