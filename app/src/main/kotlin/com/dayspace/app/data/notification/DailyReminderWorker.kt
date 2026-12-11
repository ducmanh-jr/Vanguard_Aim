package com.dayspace.app.data.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dayspace.app.MainActivity
import com.dayspace.app.R
import com.dayspace.app.data.repository.DaySpaceRepository
import com.dayspace.app.domain.model.MotivationalQuote
import com.dayspace.app.domain.model.MotivationalQuotes
import java.time.LocalDate

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_REMINDER_TYPE) ?: TYPE_EVENING
        deliverReminder(applicationContext, type)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "dayspace_daily_reminder"
        const val QUOTE_CHANNEL_ID = "dayspace_quote_inspiration"
        const val KEY_REMINDER_TYPE = "reminder_type"
        const val TYPE_EVENING = "evening"
        const val TYPE_MORNING = "morning"
        const val TYPE_QUOTE_1 = "quote_1"
        const val TYPE_QUOTE_2 = "quote_2"
        const val TYPE_QUOTE_3 = "quote_3"
        const val EXTRA_OPEN_JOURNAL_DATE = "extra_open_journal_date"
        const val EXTRA_OPEN_HOME_PAGE = "extra_open_home_page"
        const val NOTIF_ID_EVENING = 2030
        const val NOTIF_ID_MORNING = 730
        const val NOTIF_ID_QUOTE_1 = 30830
        const val NOTIF_ID_QUOTE_2 = 31400
        const val NOTIF_ID_QUOTE_3 = 32030
        const val NOTIF_ID_TEST = 9999

        suspend fun deliverReminder(context: Context, type: String) {
            val repo = DaySpaceRepository(context)
            runCatching { repo.completeExpiredDailyItems() }
            val settings = repo.getSettingsOnce()

            if (type == TYPE_QUOTE_1 || type == TYPE_QUOTE_2 || type == TYPE_QUOTE_3) {
                val slot = when (type) {
                    TYPE_QUOTE_1 -> 0
                    TYPE_QUOTE_2 -> 1
                    else -> 2
                }
                val quote = MotivationalQuotes.quoteForSlot(LocalDate.now().dayOfYear, slot)
                val notifId = when (slot) {
                    0 -> NOTIF_ID_QUOTE_1
                    1 -> NOTIF_ID_QUOTE_2
                    else -> NOTIF_ID_QUOTE_3
                }
                val slotBadge = when (slot) {
                    0 -> "Sáng · Khởi đầu"
                    1 -> "Chiều · Giữ nhịp"
                    else -> "Tối · Chiêm nghiệm"
                }
                showQuoteNotification(
                    context = context,
                    quote = quote,
                    slotBadge = slotBadge,
                    notifId = notifId
                )
                DailyNotificationManager.scheduleAll(context, settings)
                return
            }

            if (type == TYPE_EVENING && !settings.dailyReminderEnabled) return
            if (type == TYPE_MORNING && !settings.morningReminderEnabled) return

            val todayIso = LocalDate.now().dayOfWeek.value.toString()
            val allowedDays = settings.dailyReminderDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (allowedDays.isNotEmpty() && todayIso !in allowedDays) {
                DailyNotificationManager.scheduleAll(context, settings)
                return
            }

            val todayKey = LocalDate.now().toString()
            val title = if (type == TYPE_MORNING) {
                "Continental DM · %02d:%02d".format(settings.morningReminderHour, settings.morningReminderMinute)
            } else {
                "Continental DM · %02d:%02d".format(settings.dailyReminderHour, settings.dailyReminderMinute)
            }
            val body = if (type == TYPE_MORNING) {
                "Chào buổi sáng! Chạm để xem việc cần làm và kế hoạch hôm nay."
            } else {
                settings.dailyReminderText.ifBlank {
                    "Hôm nay bạn đã làm được gì? Chạm để ghi lại nhật ký hôm nay."
                }
            }

            showSystemNotification(
                context = context,
                title = title,
                body = body,
                dateKey = todayKey,
                notifId = if (type == TYPE_MORNING) NOTIF_ID_MORNING else NOTIF_ID_EVENING
            )
            DailyNotificationManager.scheduleAll(context, settings)
        }

        fun showSystemNotification(
            context: Context,
            title: String,
            body: String,
            dateKey: String,
            notifId: Int,
            openHomePage: Int = -1
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            ensureChannel(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (dateKey.isNotBlank()) putExtra(EXTRA_OPEN_JOURNAL_DATE, dateKey)
                if (openHomePage in 1..3) putExtra(EXTRA_OPEN_HOME_PAGE, openHomePage)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_brand)
                .setColor(0xFF0F6CBD.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notifId, notification)
            return true
        }

        fun showQuoteNotification(
            context: Context,
            quote: MotivationalQuote,
            slotBadge: String,
            notifId: Int
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            ensureChannel(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_HOME_PAGE, 2)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val largeIcon = runCatching {
                BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher_round)
            }.getOrNull()

            val title = "${quote.author} · Cảm hứng"
            val quoteBody = "“${quote.text}”"

            val builder = NotificationCompat.Builder(context, QUOTE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_quote)
                .setColor(0xFF0F6CBD.toInt())
                .setSubText(slotBadge)
                .setContentTitle(title)
                .setContentText(quoteBody)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(title)
                        .setSummaryText("Trang chủ 2 · Cảm hứng mỗi ngày")
                        .bigText(quoteBody)
                )
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .addAction(R.drawable.ic_notif_quote, "Mở Trang chủ 2", pendingIntent)

            if (largeIcon != null) {
                builder.setLargeIcon(largeIcon)
            }

            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            return true
        }

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nhắc nhở mỗi ngày",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo nhắc nhở tổng kết cuối ngày và kế hoạch buổi sáng"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val quoteChannel = NotificationChannel(
                QUOTE_CHANNEL_ID,
                "Cảm hứng & Tư duy mỗi ngày",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo câu nói truyền động lực từ Trang chủ 2"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
            manager.createNotificationChannel(quoteChannel)
        }
    }
}
