package com.dayspace.app.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayspace.app.data.repository.DaySpaceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = DaySpaceRepository(context).getSettingsOnce()
                    DailyNotificationManager.scheduleAll(context, settings)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
