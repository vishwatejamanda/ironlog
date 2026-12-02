package com.ironlog.notebook.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.ironlog.notebook.MainActivity
import com.ironlog.notebook.R
import com.ironlog.notebook.data.AppDatabase
import kotlinx.coroutines.runBlocking

class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val CHANNEL_REMINDERS = "ironlog_reminders"
        const val CHANNEL_ALARMS = "ironlog_alarms"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ReminderScheduler.ACTION_STOP_ALARM) {
            AlarmSoundPlayer.stop(context)
            return
        }

        val typeName = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE) ?: ReminderType.GYM.name
        val type = runCatching { ReminderType.valueOf(typeName) }.getOrDefault(ReminderType.GYM)
        val isTest = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_TEST, false)
        val config = ReminderPrefs.load(context, type)

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IronLog:ReminderWake")
        wakeLock.acquire(10_000L)

        try {
            if (!isTest && config.enabled) {
                ReminderScheduler.schedule(context, config)
            }

            ensureChannels(context)
            val userName = runCatching {
                runBlocking { AppDatabase.getInstance(context).workoutDao().getProfileOnce()?.name.orEmpty() }
            }.getOrDefault("")

            val title = if (userName.isNotBlank()) {
                when (type) {
                    ReminderType.GYM -> "Let's Start Gym, $userName!"
                    ReminderType.WALKING -> "Walking Time, $userName!"
                }
            } else {
                type.title
            }

            val body = type.defaultMessage
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val openAppIntent = PendingIntent.getActivity(
                context,
                type.requestCode + 10,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (config.mode == AlertMode.NOTIFICATION || config.mode == AlertMode.BOTH) {
                val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                    .setSmallIcon(R.drawable.ic_notification_ironlog)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(openAppIntent)
                    .build()
                nm.notify(type.requestCode, notif)
            }

            if (config.mode == AlertMode.ALARM || config.mode == AlertMode.BOTH) {
                AlarmSoundPlayer.start(context)

                val stopIntent = PendingIntent.getBroadcast(
                    context,
                    type.requestCode + 200,
                    Intent(context, ReminderReceiver::class.java).apply {
                        action = ReminderScheduler.ACTION_STOP_ALARM
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val alarmUiIntent = PendingIntent.getActivity(
                    context,
                    type.requestCode + 300,
                    Intent(context, AlarmAlertActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(ReminderScheduler.EXTRA_REMINDER_TYPE, type.name)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val alarmNotif = NotificationCompat.Builder(context, CHANNEL_ALARMS)
                    .setSmallIcon(R.drawable.ic_notification_ironlog)
                    .setContentTitle(title)
                    .setContentText("$body — Tap Stop Alarm to dismiss")
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setFullScreenIntent(alarmUiIntent, true)
                    .setContentIntent(alarmUiIntent)
                    .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Alarm", stopIntent)
                    .build()
                nm.notify(type.requestCode + 100, alarmNotif)

                // Launch alert screen directly when triggered while screen is on/unlocked
                runCatching {
                    context.startActivity(
                        Intent(context, AlarmAlertActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(ReminderScheduler.EXTRA_REMINDER_TYPE, type.name)
                        }
                    )
                }
            }
        } finally {
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    private fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Gym & Walking Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled workout and walking notifications"
            enableVibration(true)
        }
        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            "Gym & Walking Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen alarm alerts for Gym and Walking time"
            enableVibration(true)
            setSound(null, null) // AlarmSoundPlayer handles looping alarm stream
        }
        nm.createNotificationChannel(reminderChannel)
        nm.createNotificationChannel(alarmChannel)
    }
}
