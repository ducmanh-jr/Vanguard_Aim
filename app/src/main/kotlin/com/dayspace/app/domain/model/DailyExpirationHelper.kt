package com.dayspace.app.domain.model

import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.TaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object DailyExpirationHelper {

    fun logicalDateFor(timestampMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        val zoned = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
        return if (zoned.hour < 6) zoned.toLocalDate().minusDays(1) else zoned.toLocalDate()
    }

    fun logicalDayStartMillis(nowMillis: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return logicalDateFor(nowMillis, zoneId).atTime(6, 0).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun isSingleDayTask(task: TaskEntity, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        val due = task.dueDate ?: return false
        val start = task.startDate ?: return true
        return logicalDateFor(start, zoneId) == logicalDateFor(due, zoneId)
    }

    fun isExpiredSingleDayTask(
        task: TaskEntity,
        currentLogicalDayStartMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (task.status == TaskStatus.DONE.name) return false
        val due = task.dueDate ?: return false
        return isSingleDayTask(task, zoneId) && due < currentLogicalDayStartMillis
    }

    fun isSingleDayGoal(goal: GoalEntity, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (goal.scope == GoalScope.DAILY.name) return true
        val end = goal.endDate ?: return false
        return logicalDateFor(goal.startDate, zoneId) == logicalDateFor(end, zoneId)
    }

    fun isExpiredSingleDayGoal(
        goal: GoalEntity,
        currentLogicalDayStartMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (goal.status == TaskStatus.DONE.name) return false
        if (!isSingleDayGoal(goal, zoneId)) return false
        val effectiveEnd = goal.endDate ?: goal.startDate
        return effectiveEnd < currentLogicalDayStartMillis
    }
}
