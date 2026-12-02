package com.ironlog.notebook.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ironlog.notebook.MainActivity
import java.util.Calendar

object ReminderScheduler {
    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    const val EXTRA_IS_TEST = "extra_is_test"
    const val ACTION_TRIGGER_REMINDER = "com.ironlog.notebook.ACTION_TRIGGER_REMINDER"
    const val ACTION_STOP_ALARM = "com.ironlog.notebook.ACTION_STOP_ALARM"

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun schedule(context: Context, config: ReminderConfig) {
        ReminderPrefs.save(context, config)
        if (!config.enabled) {
            cancel(context, config.type)
            return
        }

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildTriggerPendingIntent(context, config.type)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, config.hour)
            set(Calendar.MINUTE, config.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 1000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val triggerAt = cal.timeInMillis
        val exactAllowed = canScheduleExact(context)

        try {
            if (exactAllowed) {
                if (config.mode == AlertMode.ALARM || config.mode == AlertMode.BOTH) {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        config.type.requestCode + 50,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                }
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, type: ReminderType) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildTriggerPendingIntent(context, type))
    }

    fun cancelAll(context: Context) {
        cancel(context, ReminderType.GYM)
        cancel(context, ReminderType.WALKING)
        ReminderPrefs.clearAll(context)
        AlarmSoundPlayer.stop(context)
    }

    fun rescheduleAllEnabled(context: Context) {
        ReminderType.entries.forEach { type ->
            val cfg = ReminderPrefs.load(context, type)
            if (cfg.enabled) {
                schedule(context, cfg)
            }
        }
    }

    fun triggerTestNow(context: Context, type: ReminderType) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, type.name)
            putExtra(EXTRA_IS_TEST, true)
        }
        context.sendBroadcast(intent)
    }

    private fun buildTriggerPendingIntent(context: Context, type: ReminderType): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, type.name)
            putExtra(EXTRA_IS_TEST, false)
        }
        return PendingIntent.getBroadcast(
            context,
            type.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
