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

class SleepCheckReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SLEEP_CHECKPOINT = "com.ironlog.notebook.ACTION_SLEEP_CHECKPOINT"
        const val EXTRA_SLOT = "extra_sleep_slot"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appCtx = context.applicationContext
                SleepMonitor.sampleHardwareAndEvaluate(appCtx, tag = "alarm_slot_${intent.getIntExtra(EXTRA_SLOT, -1)}")
                val profile = AppDatabase.getInstance(appCtx).workoutDao().getProfileOnce() ?: UserProfileEntity()
                if (SleepMonitor.isEnabled(appCtx)) {
                    SleepMonitor.scheduleNightCheckpoints(
                        context = appCtx,
                        bedHour = profile.targetBedtimeHour,
                        bedMinute = profile.targetBedtimeMinute,
                        wakeHour = profile.targetWakeHour,
                        wakeMinute = profile.targetWakeMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
