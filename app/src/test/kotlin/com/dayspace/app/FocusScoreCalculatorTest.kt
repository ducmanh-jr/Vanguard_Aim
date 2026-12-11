package com.dayspace.app

import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.FocusGrade
import com.dayspace.app.domain.model.FocusScoreCalculator
import com.dayspace.app.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusScoreCalculatorTest {

    @Test
    fun calculatesExcellentScoreForBalancedDay() {
        val tasks = listOf(
            TaskEntity(id = 1, title = "A", status = TaskStatus.DONE.name, focusMinutes = 30),
            TaskEntity(id = 2, title = "B", status = TaskStatus.DONE.name, focusMinutes = 20)
        )
        val habitRecords = listOf(
            HabitRecordEntity(id = 1, habitId = 1, dateKey = "2026-12-11", completed = true)
        )
        val result = FocusScoreCalculator.calculate(
            screenTimeMillis = 90 * 60_000L, // 1.5h -> 40 pts
            tasks = tasks,                    // 100% -> 35 pts
            habitRecordsToday = habitRecords, // 1/1 -> 10 pts + 50m focus -> 15 pts = 25 pts
            totalHabitsCount = 1
        )
        assertEquals(100, result.score)
        assertEquals(FocusGrade.EXCELLENT, result.grade)
    }

    @Test
    fun calculatesNeedsRestForHeavyScreenTimeAndZeroDone() {
        val tasks = listOf(
            TaskEntity(id = 1, title = "A", status = TaskStatus.TODO.name, focusMinutes = 0)
        )
        val result = FocusScoreCalculator.calculate(
            screenTimeMillis = 7 * 3_600_000L, // >6h -> 8 pts
            tasks = tasks,                      // 0% -> 0 pts
            habitRecordsToday = emptyList(),    // 0/2 -> 0 pts
            totalHabitsCount = 2
        )
        assertEquals(8, result.score)
        assertEquals(FocusGrade.NEEDS_REST, result.grade)
    }
}
