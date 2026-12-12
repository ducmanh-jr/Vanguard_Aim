package com.dayspace.app.presentation.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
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
                            initialGoal != null && initialGoal.id > 0L && isEnglish -> "Update plan"
                            initialGoal != null && initialGoal.id > 0L -> "Cập nhật kế hoạch"
                            isEnglish -> "New plan"
                            else -> "Tạo kế hoạch mới"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    val scopeOptions = GoalScope.entries.mapIndexed { idx, s ->
                        Triple(
                            ('A' + idx).toString(),
                            s.name,
                            if (isEnglish) s.labelEn else s.labelVi
                        )
                    }
                    AnswerChoiceGrid(
                        options = scopeOptions,
                        selectedKey = scope,
                        columns = 2,
                        onSelect = { scope = it }
                    )

                    Text(
                        text = if (isEnglish) {
                            "Deadline: ${endDateStr ?: "None"}"
                        } else {
                            "Hạn hoàn thành: ${endDateStr ?: "Không giới hạn"}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    val today = LocalDate.now()
                    val toEndMillis: (LocalDate) -> Long = { d ->
                        d.atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
                    }
                    val todayStr = today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    val plus7Str = today.plusDays(7).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    val selectedDeadlineKey = when {
                        endDateMillis == null -> "NONE"
                        endDateStr == todayStr -> "TODAY"
                        endDateStr == plus7Str -> "PLUS7"
                        else -> "CUSTOM"
                    }
                    val deadlineOptions = listOf(
                        Triple("A", "NONE", if (isEnglish) "No limit" else "Không hạn"),
                        Triple("B", "TODAY", if (isEnglish) "Today" else "Hôm nay"),
                        Triple("C", "PLUS7", if (isEnglish) "+7 days" else "+7 ngày"),
                        Triple("D", "CUSTOM", if (isEnglish) "Pick date..." else "Chọn ngày...")
                    )
                    AnswerChoiceGrid(
                        options = deadlineOptions,
                        selectedKey = selectedDeadlineKey,
                        columns = 2,
                        onSelect = { key ->
                            when (key) {
                                "NONE" -> endDateMillis = null
                                "TODAY" -> endDateMillis = toEndMillis(today)
                                "PLUS7" -> endDateMillis = toEndMillis(today.plusDays(7))
                                "CUSTOM" -> {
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
                                }
                            }
                        }
                    )

                    Text(
                        text = if (isEnglish) "Priority" else "Mức ưu tiên",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    val priorityOptions = TaskPriority.entries.mapIndexed { idx, p ->
                        Triple(
                            ('A' + idx).toString(),
                            p.name,
                            if (isEnglish) p.labelEn else p.labelVi
                        )
                    }
                    AnswerChoiceGrid(
                        options = priorityOptions,
                        selectedKey = priority,
                        columns = 3,
                        onSelect = { priority = it }
                    )

                    Text(
                        text = if (isEnglish) "Steps (${steps.count { it.done }}/${steps.size})" else "Các bước thực hiện (${steps.count { it.done }}/${steps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    steps.forEachIndexed { idx, step ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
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

                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isEnglish) "Cancel" else "Hủy")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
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
                }
            }
        }
    }
}

@Composable
private fun AnswerChoiceGrid(
    options: List<Triple<String, String, String>>,
    selectedKey: String,
    columns: Int,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (letter, key, label) ->
                    val selected = key == selectedKey
                    val borderColor = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider
                    val bgColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        DaySpaceTheme.colors.surfaceSubtle
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(key) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else DaySpaceTheme.colors.textSecondary
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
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

    Dialog(
        onDismissRequest = onDismiss,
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
                .heightIn(max = 680.dp)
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
                            initialEvent != null && isEnglish -> "Edit event"
                            initialEvent != null -> "Chỉnh sửa sự kiện"
                            isEnglish -> "New calendar event"
                            else -> "Sự kiện / Lịch mới"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isEnglish) "Event title" else "Tiêu đề sự kiện") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = if (isEnglish) "Category" else "Phân loại",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Cá nhân", "Công việc", "Học tập", "Sức khỏe", "Hẹn gặp").forEach { cat ->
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
                                    .clickable { category = cat }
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
                            shape = RoundedCornerShape(12.dp),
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
                                shape = RoundedCornerShape(12.dp),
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
                        Text(
                            text = if (isEnglish) "All day" else "Cả ngày",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
                    }

                    if (!isAllDay) {
                        Text(
                            text = if (isEnglish) "Duration" else "Thời lượng",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        AnswerChoiceGrid(
                            options = listOf(
                                Triple("A", "30", "30p"),
                                Triple("B", "60", if (isEnglish) "1 hour" else "1 giờ"),
                                Triple("C", "120", if (isEnglish) "2 hours" else "2 giờ"),
                                Triple("D", "180", if (isEnglish) "3 hours" else "3 giờ")
                            ),
                            selectedKey = durationMinutes.toString(),
                            columns = 2,
                            onSelect = { key -> durationMinutes = key.toIntOrNull() ?: 60 }
                        )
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

                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isEnglish) "Cancel" else "Hủy")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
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
                }
            }
        }
    }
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

    Dialog(
        onDismissRequest = onDismiss,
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
                            initialHabit != null && isEnglish -> "Edit habit"
                            initialHabit != null -> "Chỉnh sửa thói quen"
                            isEnglish -> "New habit"
                            else -> "Thói quen mới"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                        text = if (isEnglish) "Schedule preset" else "Chọn nhanh lịch lặp",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    val presetKey = when (selectedDays) {
                        setOf(1, 2, 3, 4, 5, 6, 7) -> "DAILY"
                        setOf(1, 2, 3, 4, 5) -> "WEEKDAYS"
                        setOf(6, 7) -> "WEEKENDS"
                        else -> "CUSTOM"
                    }
                    AnswerChoiceGrid(
                        options = listOf(
                            Triple("A", "DAILY", if (isEnglish) "Daily" else "Hàng ngày"),
                            Triple("B", "WEEKDAYS", if (isEnglish) "Mon - Fri" else "T2 - T6"),
                            Triple("C", "WEEKENDS", if (isEnglish) "Weekends" else "Cuối tuần")
                        ),
                        selectedKey = presetKey,
                        columns = 3,
                        onSelect = { key ->
                            selectedDays = when (key) {
                                "DAILY" -> setOf(1, 2, 3, 4, 5, 6, 7)
                                "WEEKDAYS" -> setOf(1, 2, 3, 4, 5)
                                "WEEKENDS" -> setOf(6, 7)
                                else -> selectedDays
                            }
                        }
                    )
                    Text(
                        text = if (isEnglish) "Custom days" else "Tùy chỉnh các ngày trong tuần",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dayLabels.forEach { (dayVal, label) ->
                            val active = dayVal in selectedDays
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.surfaceSubtle,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (active) 0.dp else 0.75.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        val next = if (active) selectedDays - dayVal else selectedDays + dayVal
                                        if (next.isNotEmpty()) selectedDays = next
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else DaySpaceTheme.colors.textSecondary
                                    )
                                }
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
                    TextButton(onClick = onDismiss) {
                        Text(if (isEnglish) "Cancel" else "Hủy")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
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
                }
            }
        }
    }
}
