package com.dayspace.app.presentation.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.GoalStepItem
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.nextSuggestedTaskTitle
import com.dayspace.app.domain.model.parsedSteps
import com.dayspace.app.domain.model.scheduledDaysSet
import com.dayspace.app.domain.model.withProgressPercent
import com.dayspace.app.domain.model.withSteps
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalLongPressSheet(
    goal: GoalEntity,
    isEnglish: Boolean,
    showOpenPlansTab: Boolean = false,
    onDismiss: () -> Unit,
    onUpdateProgress: (Int) -> Unit,
    onToggleStar: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onCreateTaskFromGoal: (() -> Unit)? = null,
    onOpenPlansTab: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val scopeObj = GoalScope.entries.find { it.name == goal.scope }
                    val scopeLabel = if (isEnglish) scopeObj?.labelEn ?: goal.scope else scopeObj?.labelVi ?: goal.scope
                    Text(
                        text = "$scopeLabel · ${goal.progressPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25, 50, 75, 100).forEach { pct ->
                    val label = if (pct == 100) {
                        if (isEnglish) "100% Done" else "100% Xong"
                    } else {
                        "$pct%"
                    }
                    FilterChip(
                        selected = goal.progressPercent == pct,
                        onClick = {
                            onUpdateProgress(pct)
                            onDismiss()
                        },
                        label = { Text(label) }
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

            if (onCreateTaskFromGoal != null) {
                val suggested = goal.nextSuggestedTaskTitle()
                PlanSheetRow(
                    icon = Icons.Filled.AddTask,
                    label = if (isEnglish) "Add to today's tasks: $suggested" else "Đẩy thành việc hôm nay: $suggested",
                    onClick = {
                        onCreateTaskFromGoal()
                        onDismiss()
                    }
                )
            }
            PlanSheetRow(
                icon = if (goal.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                label = if (goal.isStarred) {
                    if (isEnglish) "Remove star" else "Bỏ gắn sao quan trọng"
                } else {
                    if (isEnglish) "Star this plan" else "Gắn sao quan trọng"
                },
                onClick = {
                    onToggleStar()
                    onDismiss()
                }
            )
            PlanSheetRow(
                icon = Icons.Filled.Edit,
                label = if (isEnglish) "Edit plan & steps" else "Chỉnh sửa kế hoạch & các bước",
                onClick = {
                    onDismiss()
                    onEdit()
                }
            )
            PlanSheetRow(
                icon = Icons.Filled.ContentCopy,
                label = if (isEnglish) "Duplicate plan" else "Nhân đôi thành kế hoạch mới",
                onClick = {
                    onDuplicate()
                    onDismiss()
                }
            )
            if (showOpenPlansTab && onOpenPlansTab != null) {
                PlanSheetRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    label = if (isEnglish) "Open in Plans tab" else "Mở trong tab Kế hoạch",
                    onClick = {
                        onDismiss()
                        onOpenPlansTab()
                    }
                )
            }
            PlanSheetRow(
                icon = Icons.Filled.Delete,
                label = if (isEnglish) "Delete plan" else "Xóa kế hoạch",
                isDestructive = true,
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventLongPressSheet(
    event: CalendarEventEntity,
    isEnglish: Boolean,
    showOpenPlansTab: Boolean = false,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDuplicateTomorrow: () -> Unit,
    onOpenPlansTab: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            PlanSheetRow(
                icon = Icons.Filled.Edit,
                label = if (isEnglish) "Edit event" else "Chỉnh sửa sự kiện",
                onClick = {
                    onDismiss()
                    onEdit()
                }
            )
            PlanSheetRow(
                icon = Icons.Filled.ContentCopy,
                label = if (isEnglish) "Duplicate to tomorrow" else "Nhân đôi sang ngày mai",
                onClick = {
                    onDuplicateTomorrow()
                    onDismiss()
                }
            )
            if (showOpenPlansTab && onOpenPlansTab != null) {
                PlanSheetRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    label = if (isEnglish) "Open schedule in Plans" else "Mở Lịch trong Kế hoạch",
                    onClick = {
                        onDismiss()
                        onOpenPlansTab()
                    }
                )
            }
            PlanSheetRow(
                icon = Icons.Filled.Delete,
                label = if (isEnglish) "Delete event" else "Xóa sự kiện",
                isDestructive = true,
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

@Composable
fun PlanSheetRow(
    icon: ImageVector,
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
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GoalStepChecklistItem(
    step: GoalStepItem,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (step.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (step.done) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = step.title,
            style = MaterialTheme.typography.bodySmall,
            color = if (step.done) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
            textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanGoalEditorDialog(
    initialGoal: GoalEntity?,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (GoalEntity) -> Unit
) {
    val context = LocalContext.current
    val zoneId = ZoneId.systemDefault()
    var title by remember(initialGoal?.id) { mutableStateOf(initialGoal?.title ?: "") }
    var desc by remember(initialGoal?.id) { mutableStateOf(initialGoal?.description ?: "") }
    var scope by remember(initialGoal?.id) { mutableStateOf(initialGoal?.scope ?: GoalScope.MONTHLY.name) }
    var priority by remember(initialGoal?.id) { mutableStateOf(initialGoal?.priority ?: TaskPriority.MEDIUM.name) }
    var endDateMillis by remember(initialGoal?.id) { mutableStateOf(initialGoal?.endDate) }
    var progress by remember(initialGoal?.id) { mutableIntStateOf(initialGoal?.progressPercent ?: 0) }
    var isStarred by remember(initialGoal?.id) { mutableStateOf(initialGoal?.isStarred ?: false) }
    var steps by remember(initialGoal?.id) { mutableStateOf(initialGoal?.parsedSteps() ?: emptyList()) }
    var newStepText by remember { mutableStateOf("") }

    val endDateStr = remember(endDateMillis) {
        endDateMillis?.let {
            Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initialGoal != null && initialGoal.id > 0L && isEnglish -> "Update plan"
                    initialGoal != null && initialGoal.id > 0L -> "Cập nhật kế hoạch"
                    isEnglish -> "New plan"
                    else -> "Tạo kế hoạch mới"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Plan title" else "Tên kế hoạch / mục tiêu") },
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
                    text = if (isEnglish) "Timeframe" else "Phạm vi thời gian",
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalScope.entries.forEach { s ->
                        FilterChip(
                            selected = scope == s.name,
                            onClick = { scope = s.name },
                            label = { Text(if (isEnglish) s.labelEn else s.labelVi) }
                        )
                    }
                }
                Text(
                    text = if (isEnglish) {
                        "Deadline: ${endDateStr ?: "None"}"
                    } else {
                        "Hạn hoàn thành: ${endDateStr ?: "Không giới hạn"}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val today = LocalDate.now()
                    val toEndMillis: (LocalDate) -> Long = { d ->
                        d.atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
                    }
                    FilterChip(
                        selected = endDateMillis == null,
                        onClick = { endDateMillis = null },
                        label = { Text(if (isEnglish) "No limit" else "Không hạn") }
                    )
                    FilterChip(
                        selected = endDateStr == today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        onClick = { endDateMillis = toEndMillis(today) },
                        label = { Text(if (isEnglish) "Today" else "Hôm nay") }
                    )
                    FilterChip(
                        selected = endDateStr == today.plusDays(7).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        onClick = { endDateMillis = toEndMillis(today.plusDays(7)) },
                        label = { Text(if (isEnglish) "+7 days" else "+7 ngày") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val initDate = endDateMillis?.let {
                                Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                            } ?: today
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    endDateMillis = toEndMillis(LocalDate.of(y, m + 1, d))
                                },
                                initDate.year,
                                initDate.monthValue - 1,
                                initDate.dayOfMonth
                            ).show()
                        },
                        label = { Text(if (isEnglish) "Pick date..." else "Chọn ngày...") }
                    )
                }

                Text(
                    text = if (isEnglish) "Priority" else "Mức ưu tiên",
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p.name,
                            onClick = { priority = p.name },
                            label = { Text(if (isEnglish) p.labelEn else p.labelVi) }
                        )
                    }
                }

                Text(
                    text = if (isEnglish) "Steps (${steps.count { it.done }}/${steps.size})" else "Các bước thực hiện (${steps.count { it.done }}/${steps.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
                steps.forEachIndexed { idx, step ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DaySpaceTheme.colors.surfaceSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    steps = steps.mapIndexed { i, item ->
                                        if (i == idx) item.copy(done = !item.done) else item
                                    }
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = if (step.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (step.done) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = { steps = steps.filterIndexed { i, _ -> i != idx } },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newStepText,
                        onValueChange = { newStepText = it },
                        placeholder = { Text(if (isEnglish) "Add a step..." else "Thêm bước thực hiện...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = newStepText.isNotBlank(),
                        onClick = {
                            steps = steps + GoalStepItem(title = newStepText.trim(), done = false)
                            newStepText = ""
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add step")
                    }
                }

                if (steps.isEmpty()) {
                    Text(
                        text = if (isEnglish) "Progress: $progress%" else "Tiến độ: $progress%",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = progress.toFloat(),
                        onValueChange = { progress = it.roundToInt() },
                        valueRange = 0f..100f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEnglish) "Starred" else "Gắn sao quan trọng")
                    Switch(checked = isStarred, onCheckedChange = { isStarred = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val base = (initialGoal ?: GoalEntity(title = title.trim())).copy(
                        title = title.trim(),
                        description = desc.trim(),
                        scope = scope,
                        priority = priority,
                        endDate = endDateMillis,
                        isStarred = isStarred
                    )
                    val pendingClean = newStepText.trim()
                    val finalSteps = if (pendingClean.isNotEmpty()) {
                        steps + GoalStepItem(title = pendingClean, done = false)
                    } else {
                        steps
                    }
                    val result = if (finalSteps.isNotEmpty()) {
                        base.withSteps(finalSteps)
                    } else {
                        base.withProgressPercent(progress)
                    }
                    onSave(result)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarEventEditorDialog(
    initialEvent: CalendarEventEntity?,
    defaultDate: LocalDate = LocalDate.now(),
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit
) {
    val context = LocalContext.current
    val zoneId = ZoneId.systemDefault()
    val initStartZdt = remember(initialEvent?.id) {
        if (initialEvent != null) {
            Instant.ofEpochMilli(initialEvent.startMillis).atZone(zoneId)
        } else {
            val nextHour = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
            LocalDateTime.of(defaultDate, nextHour).atZone(zoneId)
        }
    }
    val initDurationMins = remember(initialEvent?.id) {
        if (initialEvent != null) {
            ((initialEvent.endMillis - initialEvent.startMillis) / 60_000L).toInt().coerceAtLeast(30)
        } else {
            60
        }
    }

    var title by remember(initialEvent?.id) { mutableStateOf(initialEvent?.title ?: "") }
    var description by remember(initialEvent?.id) { mutableStateOf(initialEvent?.description ?: "") }
    var category by remember(initialEvent?.id) { mutableStateOf(initialEvent?.category ?: "Cá nhân") }
    var location by remember(initialEvent?.id) { mutableStateOf(initialEvent?.location ?: "") }
    var selectedDate by remember(initialEvent?.id) { mutableStateOf(initStartZdt.toLocalDate()) }
    var startTime by remember(initialEvent?.id) { mutableStateOf(initStartZdt.toLocalTime()) }
    var durationMinutes by remember(initialEvent?.id) { mutableIntStateOf(initDurationMins) }
    var isAllDay by remember(initialEvent?.id) { mutableStateOf(initialEvent?.isAllDay ?: false) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initialEvent != null && isEnglish -> "Edit event"
                    initialEvent != null -> "Chỉnh sửa sự kiện"
                    isEnglish -> "New calendar event"
                    else -> "Sự kiện / Lịch mới"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Event title" else "Tiêu đề sự kiện") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Cá nhân", "Công việc", "Học tập", "Sức khỏe", "Hẹn gặp").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> selectedDate = LocalDate.of(y, m + 1, d) },
                                selectedDate.year,
                                selectedDate.monthValue - 1,
                                selectedDate.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(selectedDate.format(dateFormatter))
                    }
                    if (!isAllDay) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, min -> startTime = LocalTime.of(h, min) },
                                    startTime.hour,
                                    startTime.minute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(startTime.format(timeFormatter))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEnglish) "All day" else "Cả ngày")
                    Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
                }
                if (!isAllDay) {
                    Text(
                        text = if (isEnglish) "Duration" else "Thời lượng",
                        style = MaterialTheme.typography.labelMedium,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30 to "30p", 60 to "1 giờ", 120 to "2 giờ", 180 to "3 giờ").forEach { (mins, label) ->
                            FilterChip(
                                selected = durationMinutes == mins,
                                onClick = { durationMinutes = mins },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (isEnglish) "Location (optional)" else "Địa điểm (tùy chọn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isEnglish) "Notes (optional)" else "Ghi chú thêm") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val startMillis: Long
                    val endMillis: Long
                    if (isAllDay) {
                        startMillis = selectedDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                        endMillis = selectedDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
                    } else {
                        val startDt = LocalDateTime.of(selectedDate, startTime)
                        startMillis = startDt.atZone(zoneId).toInstant().toEpochMilli()
                        endMillis = startDt.plusMinutes(durationMinutes.toLong()).atZone(zoneId).toInstant().toEpochMilli()
                    }
                    val base = initialEvent ?: CalendarEventEntity(
                        title = title.trim(),
                        startMillis = startMillis,
                        endMillis = endMillis
                    )
                    onSave(
                        base.copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category.ifBlank { "Cá nhân" },
                            location = location.trim(),
                            startMillis = startMillis,
                            endMillis = endMillis,
                            isAllDay = isAllDay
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(
    initialHabit: HabitEntity?,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    var title by remember(initialHabit?.id) { mutableStateOf(initialHabit?.title ?: "") }
    var desc by remember(initialHabit?.id) { mutableStateOf(initialHabit?.description ?: "") }
    var selectedDays by remember(initialHabit?.id) {
        mutableStateOf(initialHabit?.scheduledDaysSet() ?: setOf(1, 2, 3, 4, 5, 6, 7))
    }

    val dayLabels = if (isEnglish) {
        listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    } else {
        listOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 7 to "CN")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initialHabit != null && isEnglish -> "Edit habit"
                    initialHabit != null -> "Chỉnh sửa thói quen"
                    isEnglish -> "New habit"
                    else -> "Thói quen mới"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Habit name" else "Tên thói quen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isEnglish) "Note / target (optional)" else "Ghi chú / Mục tiêu nhỏ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isEnglish) "Repeat days" else "Lịch lặp lại trong tuần",
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedDays.size == 7,
                        onClick = { selectedDays = setOf(1, 2, 3, 4, 5, 6, 7) },
                        label = { Text(if (isEnglish) "Daily" else "Hàng ngày") }
                    )
                    FilterChip(
                        selected = selectedDays == setOf(1, 2, 3, 4, 5),
                        onClick = { selectedDays = setOf(1, 2, 3, 4, 5) },
                        label = { Text(if (isEnglish) "Weekdays" else "T2 - T6") }
                    )
                    FilterChip(
                        selected = selectedDays == setOf(6, 7),
                        onClick = { selectedDays = setOf(6, 7) },
                        label = { Text(if (isEnglish) "Weekends" else "Cuối tuần") }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayLabels.forEach { (dayVal, label) ->
                        val active = dayVal in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) selectedDays - dayVal else selectedDays + dayVal
                                if (next.isNotEmpty()) selectedDays = next
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && selectedDays.isNotEmpty(),
                onClick = {
                    val freq = selectedDays.sorted().joinToString(",")
                    val base = initialHabit ?: HabitEntity(title = title.trim())
                    onSave(
                        base.copy(
                            title = title.trim(),
                            description = desc.trim(),
                            frequencyDays = freq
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
