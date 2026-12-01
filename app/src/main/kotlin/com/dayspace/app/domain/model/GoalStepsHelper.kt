package com.dayspace.app.domain.model

import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.TaskEntity
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

data class GoalStepItem(
    val title: String,
    val done: Boolean = false
)

fun GoalEntity.parsedSteps(): List<GoalStepItem> {
    val raw = stepsJson.trim()
    if (raw.isEmpty() || raw == "[]") return emptyList()
    val objectRegex = Regex("""\{([^{}]*)\}""")
    val titleRegex = Regex(""""title"\s*:\s*"((?:[^"\\]|\\.)*)"""")
    val doneRegex = Regex(""""done"\s*:\s*(true|false)""")
    return buildList {
        objectRegex.findAll(raw).forEach { match ->
            val body = match.groupValues[1]
            val titleMatch = titleRegex.find(body) ?: return@forEach
            val title = unescapeJsonString(titleMatch.groupValues[1]).trim()
            if (title.isNotEmpty()) {
                val done = doneRegex.find(body)?.groupValues?.get(1)?.toBooleanStrictOrNull() ?: false
                add(GoalStepItem(title = title, done = done))
            }
        }
    }
}

fun List<GoalStepItem>.toStepsJson(): String {
    val items = mapNotNull { step ->
        val trimmed = step.title.trim()
        if (trimmed.isEmpty()) null
        else """{"title":"${escapeJsonString(trimmed)}","done":${step.done}}"""
    }
    return "[${items.joinToString(",")}]"
}

private fun escapeJsonString(value: String): String = buildString(value.length) {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
}

private fun unescapeJsonString(value: String): String = buildString(value.length) {
    var i = 0
    while (i < value.length) {
        val ch = value[i]
        if (ch == '\\' && i + 1 < value.length) {
            when (value[i + 1]) {
                '\\' -> { append('\\'); i += 2 }
                '"' -> { append('"'); i += 2 }
                'n' -> { append('\n'); i += 2 }
                'r' -> { append('\r'); i += 2 }
                't' -> { append('\t'); i += 2 }
                else -> { append(value[i + 1]); i += 2 }
            }
        } else {
            append(ch)
            i++
        }
    }
}

fun GoalEntity.withSteps(steps: List<GoalStepItem>): GoalEntity {
    val clean = steps.filter { it.title.trim().isNotEmpty() }.map { it.copy(title = it.title.trim()) }
    if (clean.isEmpty()) {
        return copy(stepsJson = "[]")
    }
    val doneCount = clean.count { it.done }
    val percent = ((doneCount * 100f) / clean.size).toInt().coerceIn(0, 100)
    val nextStatus = when {
        percent >= 100 -> TaskStatus.DONE.name
        percent > 0 -> TaskStatus.IN_PROGRESS.name
        else -> TaskStatus.TODO.name
    }
    return copy(
        stepsJson = clean.toStepsJson(),
        progressPercent = percent,
        status = nextStatus
    )
}

fun GoalEntity.withToggledStep(index: Int): GoalEntity {
    val steps = parsedSteps()
    if (index !in steps.indices) return this
    val updated = steps.mapIndexed { i, step ->
        if (i == index) step.copy(done = !step.done) else step
    }
    return withSteps(updated)
}

fun GoalEntity.withProgressPercent(percent: Int): GoalEntity {
    val clamped = percent.coerceIn(0, 100)
    val nextStatus = when {
        clamped >= 100 -> TaskStatus.DONE.name
        clamped > 0 -> TaskStatus.IN_PROGRESS.name
        else -> TaskStatus.TODO.name
    }
    return copy(progressPercent = clamped, status = nextStatus)
}

fun GoalEntity.nextSuggestedTaskTitle(): String {
    val nextStep = parsedSteps().firstOrNull { !it.done }
    return nextStep?.title ?: title
}

fun GoalEntity.deadlineLabel(
    isEnglish: Boolean,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault()
): String? {
    val end = endDate ?: return null
    val endLocal = Instant.ofEpochMilli(end).atZone(zoneId).toLocalDate()
    val days = ChronoUnit.DAYS.between(today, endLocal)
    if (progressPercent >= 100 || status == TaskStatus.DONE.name) {
        return if (isEnglish) "Completed" else "Đã xong"
    }
    return when {
        days < 0 -> if (isEnglish) "Overdue ${-days}d" else "Quá hạn ${-days} ngày"
        days == 0L -> if (isEnglish) "Due today" else "Hạn hôm nay"
        days == 1L -> if (isEnglish) "Due tomorrow" else "Hạn ngày mai"
        else -> if (isEnglish) "${days}d left" else "Còn $days ngày"
    }
}

fun HabitEntity.scheduledDaysSet(): Set<Int> {
    val parsed = frequencyDays
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
    return parsed.ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
}

fun HabitEntity.frequencySummary(isEnglish: Boolean): String {
    val days = scheduledDaysSet()
    if (days.size == 7) return if (isEnglish) "Every day" else "Hàng ngày"
    if (days == setOf(1, 2, 3, 4, 5)) return if (isEnglish) "Weekdays" else "T2 - T6"
    if (days == setOf(6, 7)) return if (isEnglish) "Weekends" else "Cuối tuần"
    val labels = if (isEnglish) {
        mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    } else {
        mapOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 7 to "CN")
    }
    return days.sorted().mapNotNull { labels[it] }.joinToString(", ")
}

fun computeHabitStreak(
    habit: HabitEntity,
    doneDates: Set<String>,
    today: LocalDate = LocalDate.now()
): Int {
    val scheduled = habit.scheduledDaysSet()
    var cursor = today
    if (cursor.toString() !in doneDates) {
        // Don't break streak mid-day if today isn't completed yet
        cursor = cursor.minusDays(1)
    }
    var streak = 0
    for (step in 0 until 365) {
        val key = cursor.toString()
        val isScheduled = cursor.dayOfWeek.value in scheduled
        if (key in doneDates) {
            streak++
        } else if (isScheduled) {
            break
        }
        cursor = cursor.minusDays(1)
    }
    return streak
}

fun buildDailyActivitySummary(
    dateKey: String,
    tasks: List<TaskEntity>,
    habits: List<HabitEntity>,
    habitRecords: List<HabitRecordEntity>,
    events: List<CalendarEventEntity>,
    expenses: List<ExpenseEntity>,
    isEnglish: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val targetDate = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: LocalDate.now()
    val dayStart = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    val dayEnd = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1

    val doneTasks = tasks.filter { it.status == TaskStatus.DONE.name }
    val doneHabitIds = habitRecords.filter { it.dateKey == dateKey && it.completed }.map { it.habitId }.toSet()
    val doneHabits = habits.filter { it.id in doneHabitIds }
    val dayEvents = events.filter { it.startMillis <= dayEnd && it.endMillis >= dayStart }
    val dayExpenses = expenses.filter { !it.isIncome && it.dateMillis in dayStart..dayEnd }
    val totalSpent = dayExpenses.sumOf { it.amount }

    val lines = buildList {
        if (tasks.isNotEmpty()) {
            add(
                if (isEnglish) "• Tasks completed: ${doneTasks.size}/${tasks.size}"
                else "• Việc cần làm: hoàn thành ${doneTasks.size}/${tasks.size}"
            )
        }
        if (doneHabits.isNotEmpty()) {
            val names = doneHabits.joinToString(", ") { it.title }
            add(
                if (isEnglish) "• Habits done: $names"
                else "• Thói quen đã làm: $names"
            )
        }
        if (dayEvents.isNotEmpty()) {
            val evNames = dayEvents.take(3).joinToString(", ") { it.title }
            add(
                if (isEnglish) "• Schedule: $evNames"
                else "• Lịch trình: $evNames"
            )
        }
        if (totalSpent > 0.0) {
            val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
            add(
                if (isEnglish) "• Spent: ${nf.format(totalSpent)} đ"
                else "• Chi tiêu: ${nf.format(totalSpent)} đ"
            )
        }
    }
    return lines.joinToString("\n")
}
