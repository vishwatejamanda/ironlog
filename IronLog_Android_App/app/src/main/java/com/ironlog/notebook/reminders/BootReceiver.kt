package com.ironlog.notebook.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ironlog.notebook.data.AppDatabase
import com.ironlog.notebook.data.UserProfileEntity
import com.ironlog.notebook.sensors.SleepMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.rescheduleAllEnabled(context)
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    if (SleepMonitor.isEnabled(context)) {
                        val p = AppDatabase.getInstance(context).workoutDao().getProfileOnce() ?: UserProfileEntity()
                        SleepMonitor.scheduleNightCheckpoints(
                            context = context,
                            bedHour = p.targetBedtimeHour,
                            bedMinute = p.targetBedtimeMinute,
                            wakeHour = p.targetWakeHour,
                            wakeMinute = p.targetWakeMinute
                        )
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
