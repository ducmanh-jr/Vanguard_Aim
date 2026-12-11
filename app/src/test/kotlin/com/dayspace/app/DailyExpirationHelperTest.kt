package com.dayspace.app

import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.DailyExpirationHelper
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.TaskStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DailyExpirationHelperTest {

    private val zoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val dec11 = LocalDate.of(2026, 12, 11)
    private val dec12 = LocalDate.of(2026, 12, 12)

    private fun ms(date: LocalDate, hour: Int, minute: Int = 0): Long {
        return date.atTime(hour, minute).atZone(zoneId).toInstant().toEpochMilli()
    }

    @Test
    fun singleDayTaskRespects6amBoundaryAndExpiresAfter6amNextDay() {
        val task = TaskEntity(
            id = 1L,
            title = "Đọc sách hôm nay",
            dueDate = ms(dec11, 22, 0),
            status = TaskStatus.TODO.name
        )

        // At 02:00 AM on Dec 12, we are still in Dec 11's logical day (06:00 Dec 11 -> 05:59 Dec 12)
        val dayStartAt2am = DailyExpirationHelper.logicalDayStartMillis(ms(dec12, 2, 0), zoneId)
        assertFalse(DailyExpirationHelper.isExpiredSingleDayTask(task, dayStartAt2am, zoneId))

        // At 06:00 AM on Dec 12, Dec 11's logical day has expired -> treat as DONE
        val dayStartAt6am = DailyExpirationHelper.logicalDayStartMillis(ms(dec12, 6, 0), zoneId)
        assertTrue(DailyExpirationHelper.isExpiredSingleDayTask(task, dayStartAt6am, zoneId))
    }

    @Test
    fun multiDayTaskIsNotAutoCompletedByDailyRule() {
        val multiDayTask = TaskEntity(
            id = 2L,
            title = "Dự án nhiều ngày",
            startDate = ms(dec11.minusDays(2), 9, 0),
            dueDate = ms(dec11, 18, 0),
            status = TaskStatus.IN_PROGRESS.name
        )
        val dayStartAt6am = DailyExpirationHelper.logicalDayStartMillis(ms(dec12, 6, 0), zoneId)
        assertFalse(DailyExpirationHelper.isExpiredSingleDayTask(multiDayTask, dayStartAt6am, zoneId))
    }

    @Test
    fun dailyGoalExpiresAfter6amWhileMonthlyGoalStaysActive() {
        val dailyGoal = GoalEntity(
            id = 10L,
            title = "Uống đủ 2L nước",
            scope = GoalScope.DAILY.name,
            startDate = ms(dec11, 8, 0),
            endDate = ms(dec11, 23, 0),
            status = TaskStatus.IN_PROGRESS.name
        )
        val monthlyGoal = GoalEntity(
            id = 11L,
            title = "Chạy 50km tháng này",
            scope = GoalScope.MONTHLY.name,
            startDate = ms(dec11, 8, 0),
            endDate = ms(dec11.plusDays(15), 23, 0),
            status = TaskStatus.IN_PROGRESS.name
        )

        val dayStartAt6am = DailyExpirationHelper.logicalDayStartMillis(ms(dec12, 6, 0), zoneId)
        assertTrue(DailyExpirationHelper.isExpiredSingleDayGoal(dailyGoal, dayStartAt6am, zoneId))
        assertFalse(DailyExpirationHelper.isExpiredSingleDayGoal(monthlyGoal, dayStartAt6am, zoneId))
    }
}
