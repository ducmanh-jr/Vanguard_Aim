package com.dayspace.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlansScreen(
    state: DaySpaceUiState,
    onSaveGoal: (GoalEntity) -> Unit,
    onDeleteGoal: (GoalEntity) -> Unit,
    onToggleHabitToday: (Long, String, Boolean) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0: Lịch, 1: Mục tiêu, 2: Thói quen, 3: Quan trọng
    var calendarMode by remember { mutableStateOf("MONTH") } // DAY, WEEK, MONTH
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }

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
        // OneDrive Shared-style horizontal borderless Fluent 2 pills
        com.dayspace.app.ui.components.OneDrivePillStrip(
            items = sections.mapIndexed { index, title -> index.toString() to title },
            selectedKey = selectedSection.toString(),
            onSelect = { selectedSection = it.toIntOrNull() ?: 0 }
        )
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        when (selectedSection) {
            0 -> {
                // Calendar View: Day / Week / Month
                val sdf = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                val now = System.currentTimeMillis()
                val filteredEvents = state.calendarEvents.filter { ev ->
                    when (calendarMode) {
                        "DAY" -> ev.startMillis in (now - 86_400_000L)..(now + 86_400_000L)
                        "WEEK" -> ev.startMillis in (now - 86_400_000L)..(now + 7 * 86_400_000L)
                        else -> true
                    }
                }
                val deadlineTasks = state.tasks.filter { it.dueDate != null }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        FlowRow(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("DAY" to "Ngày", "WEEK" to "Tuần", "MONTH" to "Tháng").forEach { (k, label) ->
                                FilterChip(
                                    selected = calendarMode == k,
                                    onClick = { calendarMode = k },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    if (filteredEvents.isEmpty() && deadlineTasks.isEmpty()) {
                        item {
                            Text(
                                text = "Chưa có lịch trình hoặc hạn công việc nào. Chạm nút + để thêm sự kiện.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(filteredEvents, key = { "ev_${it.id}" }) { ev ->
                            OneDriveFileRow(
                                title = ev.title,
                                subtitle = "${ev.category} · ${sdf.format(Date(ev.startMillis))}${if (ev.location.isNotBlank()) " · ${ev.location}" else ""}",
                                icon = Icons.Filled.Event,
                                iconTint = MaterialTheme.colorScheme.primary,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                onClick = {},
                                onMoreClick = { onDeleteEvent(ev) }
                            )
                        }
                        items(deadlineTasks, key = { "due_${it.id}" }) { task ->
                            OneDriveFileRow(
                                title = "Hạn: ${task.title}",
                                subtitle = "Công việc · ${sdf.format(Date(task.dueDate ?: now))}",
                                icon = Icons.Filled.Flag,
                                iconTint = DaySpaceTheme.colors.warning,
                                iconContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                isStarred = task.isImportant,
                                onClick = {},
                                onMoreClick = {}
                            )
                        }
                    }
                }
            }

            1 -> {
                // Personal Goals
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (state.goals.isEmpty()) {
                        item {
                            Text(
                                text = "Chưa có mục tiêu nào. Chạm nút + để tạo mục tiêu ngày/tuần/tháng/năm.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(state.goals, key = { it.id }) { goal ->
                            val scopeLabel = GoalScope.entries.find { it.name == goal.scope }?.labelVi ?: "Tháng"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { editingGoal = goal },
                                color = DaySpaceTheme.colors.surfaceSubtle,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = goal.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = DaySpaceTheme.colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$scopeLabel · ${goal.progressPercent}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { onDeleteGoal(goal) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = DaySpaceTheme.colors.textSecondary)
                                        }
                                    }
                                    if (goal.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(goal.description, style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { goal.progressPercent / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Habit Tracker + Streak + 28-day Heatmap
                val todayKey = LocalDate.now().toString()
                val last28Days = remember {
                    (27 downTo 0).map { LocalDate.now().minusDays(it.toLong()).toString() }
                }
                LazyColumn(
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
                            val isDoneToday = todayKey in habitDoneDates
                            val streak = generateSequence(LocalDate.now()) { it.minusDays(1) }
                                .takeWhile { it.toString() in habitDoneDates }
                                .count()

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                color = DaySpaceTheme.colors.surfaceSubtle,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onToggleHabitToday(habit.id, todayKey, isDoneToday) },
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
                                            Text(habit.title, style = MaterialTheme.typography.bodyLarge, color = DaySpaceTheme.colors.textPrimary)
                                            Text(
                                                text = "Chuỗi: $streak ngày · Tổng: ${habitDoneDates.size} lần",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DaySpaceTheme.colors.textSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = DaySpaceTheme.colors.warning, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("$streak", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.warning)
                                        }
                                        IconButton(onClick = { onDeleteHabit(habit) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = DaySpaceTheme.colors.textSecondary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    // 28-day Calendar Heatmap
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        last28Days.forEach { d ->
                                            val active = d in habitDoneDates
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(10.dp)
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
                // Starred / Important items across Tasks, Goals, Notes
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
                            subtitle = "Công việc · ${t.category}",
                            icon = Icons.Filled.Star,
                            iconTint = DaySpaceTheme.colors.folderAmber,
                            iconContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            isStarred = true,
                            onClick = {},
                            onMoreClick = {}
                        )
                    }
                    items(starredGoals, key = { "st_g_${it.id}" }) { g ->
                        OneDriveFileRow(
                            title = g.title,
                            subtitle = "Mục tiêu · ${g.progressPercent}%",
                            icon = Icons.Filled.Flag,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            isStarred = true,
                            onClick = { editingGoal = g },
                            onMoreClick = { editingGoal = g }
                        )
                    }
                    items(starredNotes, key = { "st_n_${it.id}" }) { n ->
                        OneDriveFileRow(
                            title = n.title,
                            subtitle = n.folderName,
                            icon = Icons.Filled.Repeat,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            isStarred = true,
                            onClick = {},
                            onMoreClick = {}
                        )
                    }
                }
            }
        }
    }

    // Update Goal progress dialog
    editingGoal?.let { goal ->
        var title by remember(goal.id) { mutableStateOf(goal.title) }
        var progress by remember(goal.id) { mutableIntStateOf(goal.progressPercent) }
        AlertDialog(
            onDismissRequest = { editingGoal = null },
            title = { Text("Cập nhật mục tiêu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên mục tiêu") }, singleLine = true)
                    Text("Tiến độ: $progress%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = progress.toFloat(),
                        onValueChange = { progress = it.roundToInt() },
                        valueRange = 0f..100f
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveGoal(goal.copy(title = title.trim(), progressPercent = progress))
                        editingGoal = null
                    }
                ) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { editingGoal = null }) { Text("Hủy") } }
        )
    }
}
