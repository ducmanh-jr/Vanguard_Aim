package com.dayspace.app.data.notification

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.dayspace.app.data.database.AppSettingsEntity
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object DailyNotificationManager {
    private const val WORK_EVENING = "dayspace_evening_reminder_work"
    private const val WORK_MORNING = "dayspace_morning_reminder_work"

    fun scheduleAll(context: Context, settings: AppSettingsEntity) {
        DailyReminderWorker.ensureChannel(context)
        val workManager = WorkManager.getInstance(context)

        if (settings.dailyReminderEnabled) {
            val delayMillis = computeDelayMillis(settings.dailyReminderHour, settings.dailyReminderMinute)
            val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(
                    Data.Builder()
                        .putString(DailyReminderWorker.KEY_REMINDER_TYPE, DailyReminderWorker.TYPE_EVENING)
                        .build()
                )
                .build()
            workManager.enqueueUniqueWork(WORK_EVENING, ExistingWorkPolicy.REPLACE, request)
        } else {
            workManager.cancelUniqueWork(WORK_EVENING)
        }

        if (settings.morningReminderEnabled) {
            val delayMillis = computeDelayMillis(settings.morningReminderHour, settings.morningReminderMinute)
            val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(
                    Data.Builder()
                        .putString(DailyReminderWorker.KEY_REMINDER_TYPE, DailyReminderWorker.TYPE_MORNING)
                        .build()
                )
                .build()
            workManager.enqueueUniqueWork(WORK_MORNING, ExistingWorkPolicy.REPLACE, request)
        } else {
            workManager.cancelUniqueWork(WORK_MORNING)
        }
    }

    internal fun computeDelayMillis(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
    }
}
