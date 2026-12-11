package com.dayspace.app.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dayspace.app.data.database.AppSettingsEntity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object DailyNotificationManager {
    private const val REQ_EVENING = 20301
    private const val REQ_MORNING = 7301
    private const val REQ_QUOTE_1 = 30830
    private const val REQ_QUOTE_2 = 31400
    private const val REQ_QUOTE_3 = 32030

    fun scheduleAll(context: Context, settings: AppSettingsEntity) {
        runCatching {
            DailyReminderWorker.ensureChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            if (settings.dailyReminderEnabled) {
                val triggerAt = computeTriggerAtMillis(settings.dailyReminderHour, settings.dailyReminderMinute)
                scheduleExactOrIdle(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQ_EVENING,
                    type = DailyReminderWorker.TYPE_EVENING,
                    triggerAtMillis = triggerAt
                )
            } else {
                cancelAlarm(context, alarmManager, REQ_EVENING, DailyReminderWorker.TYPE_EVENING)
            }

            if (settings.morningReminderEnabled) {
                val triggerAt = computeTriggerAtMillis(settings.morningReminderHour, settings.morningReminderMinute)
                scheduleExactOrIdle(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQ_MORNING,
                    type = DailyReminderWorker.TYPE_MORNING,
                    triggerAtMillis = triggerAt
                )
            } else {
                cancelAlarm(context, alarmManager, REQ_MORNING, DailyReminderWorker.TYPE_MORNING)
            }

            // 3 daily motivational quote notifications (08:30, 14:00, 20:30) from Home 2
            listOf(
                Triple(REQ_QUOTE_1, DailyReminderWorker.TYPE_QUOTE_1, 8 to 30),
                Triple(REQ_QUOTE_2, DailyReminderWorker.TYPE_QUOTE_2, 14 to 0),
                Triple(REQ_QUOTE_3, DailyReminderWorker.TYPE_QUOTE_3, 20 to 30)
            ).forEach { (reqCode, type, hm) ->
                scheduleExactOrIdle(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = reqCode,
                    type = type,
                    triggerAtMillis = computeTriggerAtMillis(hm.first, hm.second)
                )
            }
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        return DailyReminderWorker.showSystemNotification(
            context = context,
            title = "Continental DM · Thông báo thử",
            body = "Thông báo hệ thống đang hoạt động bình thường! Chạm để mở Nhật ký hôm nay.",
            dateKey = LocalDate.now().toString(),
            notifId = DailyReminderWorker.NOTIF_ID_TEST
        )
    }

    fun sendTestQuoteNotification(context: Context): Boolean {
        val quote = com.dayspace.app.domain.model.MotivationalQuotes.quoteForSlot(
            dayOfYear = LocalDate.now().dayOfYear,
            slotIndex = (System.currentTimeMillis() / 1000L).toInt().mod(3)
        )
        return DailyReminderWorker.showQuoteNotification(
            context = context,
            quote = quote,
            slotBadge = "Xem trước · Cảm hứng",
            notifId = DailyReminderWorker.NOTIF_ID_QUOTE_1
        )
    }

    fun showFocusCompleteNotification(context: Context, taskTitle: String, minutes: Int): Boolean {
        val label = taskTitle.ifBlank { "Deep Work" }
        return DailyReminderWorker.showSystemNotification(
            context = context,
            title = "Hoàn thành phiên Deep Work ($minutes phút)",
            body = "Đã ghi nhận thời gian tập trung cho: $label",
            dateKey = LocalDate.now().toString(),
            notifId = 20401
        )
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    private fun scheduleExactOrIdle(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        type: String,
        triggerAtMillis: Long
    ) {
        val pendingIntent = buildAlarmPendingIntent(context, requestCode, type)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun cancelAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        type: String
    ) {
        val pendingIntent = buildAlarmPendingIntent(context, requestCode, type)
        alarmManager.cancel(pendingIntent)
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        requestCode: Int,
        type: String
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(DailyReminderWorker.KEY_REMINDER_TYPE, type)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun computeTriggerAtMillis(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))).withSecond(0).withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
