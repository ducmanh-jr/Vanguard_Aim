package com.dayspace.app.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dayspace.app.MainActivity
import com.dayspace.app.data.repository.DaySpaceRepository
import java.time.DayOfWeek
import java.time.LocalDate

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_REMINDER_TYPE) ?: TYPE_EVENING
        val repo = DaySpaceRepository(applicationContext)
        val settings = repo.getSettingsOnce()

        if (type == TYPE_EVENING && !settings.dailyReminderEnabled) return Result.success()
        if (type == TYPE_MORNING && !settings.morningReminderEnabled) return Result.success()

        // Check selected days of week (1=Mon..7=Sun)
        val todayIso = LocalDate.now().dayOfWeek.value.toString()
        val allowedDays = settings.dailyReminderDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (allowedDays.isNotEmpty() && todayIso !in allowedDays) {
            DailyNotificationManager.scheduleAll(applicationContext, settings)
            return Result.success()
        }

        val todayKey = LocalDate.now().toString()
        val existingJournal = repo.getJournalByDateOnce(todayKey)

        if (type == TYPE_EVENING && existingJournal != null &&
            (existingJournal.completedSummary.isNotBlank() || existingJournal.tomorrowGoal1.isNotBlank())
        ) {
            // Already logged today: reschedule next day without nagging
            DailyNotificationManager.scheduleAll(applicationContext, settings)
            return Result.success()
        }

        val title = if (type == TYPE_MORNING) {
            "DaySpace · Mục tiêu hôm nay"
        } else {
            "DaySpace · %02d:%02d".format(settings.dailyReminderHour, settings.dailyReminderMinute)
        }
        val body = if (type == TYPE_MORNING) {
            "Chúc bạn một ngày hiệu quả! Chạm để xem mục tiêu hôm nay."
        } else {
            settings.dailyReminderText.ifBlank {
                "Hôm nay bạn đã làm được gì? Mục tiêu cho ngày mai là gì?"
            }
        }

        showNotification(title, body, todayKey, if (type == TYPE_MORNING) NOTIF_ID_MORNING else NOTIF_ID_EVENING)
        DailyNotificationManager.scheduleAll(applicationContext, settings)
        return Result.success()
    }

    private fun showNotification(title: String, body: String, dateKey: String, notifId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_JOURNAL_DATE, dateKey)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notifId, notification)
    }

    companion object {
        const val CHANNEL_ID = "dayspace_daily_reminder"
        const val KEY_REMINDER_TYPE = "reminder_type"
        const val TYPE_EVENING = "evening"
        const val TYPE_MORNING = "morning"
        const val EXTRA_OPEN_JOURNAL_DATE = "extra_open_journal_date"
        const val NOTIF_ID_EVENING = 2030
        const val NOTIF_ID_MORNING = 730

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nhắc nhở mỗi ngày",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Nhắc nhở tổng kết nhật ký cuối ngày và mục tiêu buổi sáng"
            }
            manager.createNotificationChannel(channel)
        }
    }
}
