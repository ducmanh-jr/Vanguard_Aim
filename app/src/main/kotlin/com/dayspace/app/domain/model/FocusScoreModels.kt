package com.dayspace.app.domain.model

import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.TaskEntity
import kotlin.math.roundToInt

enum class FocusGrade(
    val labelVi: String,
    val labelEn: String
) {
    EXCELLENT("Xuất sắc", "Excellent"),
    GOOD("Cân bằng tốt", "Balanced"),
    FAIR("Trung bình", "Fair"),
    NEEDS_REST("Cần nghỉ ngơi", "Needs Rest")
}

data class FocusScoreResult(
    val score: Int, // 0..100
    val screenPoints: Int, // 0..40
    val taskPoints: Int, // 0..35
    val habitFocusPoints: Int, // 0..25
    val grade: FocusGrade
)

object FocusScoreCalculator {

    fun calculate(
        screenTimeMillis: Long?,
        tasks: List<TaskEntity>,
        habitRecordsToday: List<HabitRecordEntity>,
        totalHabitsCount: Int
    ): FocusScoreResult {
        // 1. Screen balance (40 pts max)
        val screenPoints = when {
            screenTimeMillis == null -> 28 // neutral baseline if permission not granted yet
            screenTimeMillis < 2 * 3_600_000L -> 40
            screenTimeMillis < 4 * 3_600_000L -> 30
            screenTimeMillis < 6 * 3_600_000L -> 18
            else -> 8
        }

        // 2. Task execution (35 pts max)
        val taskPoints = if (tasks.isEmpty()) {
            22
        } else {
            val done = tasks.count { it.status == TaskStatus.DONE.name }
            ((done.toFloat() / tasks.size.toFloat()) * 35f).roundToInt().coerceIn(0, 35)
        }

        // 3. Habit & Deep Work focus minutes (25 pts max)
        val focusMinutes = tasks.sumOf { it.focusMinutes }
        val focusPts = (focusMinutes / 3).coerceAtMost(15) // up to 45m deep work = 15 pts
        val habitCompleted = habitRecordsToday.count { it.completed }
        val habitPts = if (totalHabitsCount <= 0) {
            10
        } else {
            ((habitCompleted.toFloat() / totalHabitsCount.toFloat()) * 10f).roundToInt().coerceIn(0, 10)
        }
        val habitFocusPoints = (focusPts + habitPts).coerceIn(0, 25)

        val total = (screenPoints + taskPoints + habitFocusPoints).coerceIn(0, 100)
        val grade = when {
            total >= 80 -> FocusGrade.EXCELLENT
            total >= 60 -> FocusGrade.GOOD
            total >= 40 -> FocusGrade.FAIR
            else -> FocusGrade.NEEDS_REST
        }

        return FocusScoreResult(
            score = total,
            screenPoints = screenPoints,
            taskPoints = taskPoints,
            habitFocusPoints = habitFocusPoints,
            grade = grade
        )
    }
}
