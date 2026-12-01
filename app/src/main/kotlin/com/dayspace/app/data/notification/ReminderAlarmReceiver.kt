package com.dayspace.app.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(DailyReminderWorker.KEY_REMINDER_TYPE)
            ?: DailyReminderWorker.TYPE_EVENING
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DailyReminderWorker.deliverReminder(context.applicationContext, type)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
