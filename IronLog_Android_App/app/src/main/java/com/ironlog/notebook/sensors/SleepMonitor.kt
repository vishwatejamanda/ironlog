package com.ironlog.notebook.sensors

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import com.ironlog.notebook.data.*
import com.ironlog.notebook.reminders.SleepCheckReceiver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar

object SleepMonitor {
    private const val PREF_NAME = "ironlog_sleep_monitor_prefs"
    private const val KEY_ENABLED = "sleep_monitor_enabled"
    private const val KEY_LAST_COUNTER = "sleep_last_step_counter"
    private const val KEY_LAST_CHECK_MS = "sleep_last_check_ms"
    private const val KEY_LAST_STEP_MS = "sleep_last_step_ms"
    private const val KEY_LAST_SCREEN_OFF_MS = "sleep_last_screen_off_ms"
    private const val KEY_LAST_SCREEN_ON_MS = "sleep_last_screen_on_ms"
    private const val KEY_LAST_UNLOCK_MS = "sleep_last_unlock_ms"

    private const val REQ_CODE_BASE = 2200

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun clearPrefs(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        cancelScheduledChecks(context)
    }

    fun isScreenInteractive(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isInteractive
    }

    fun recordStepFromTracker(context: Context, delta: Int, counterTotal: Float) {
        if (delta <= 0 || !isEnabled(context)) return
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val edit = prefs.edit().putLong(KEY_LAST_STEP_MS, now).putLong(KEY_LAST_CHECK_MS, now)
        if (counterTotal >= 0f) {
            edit.putFloat(KEY_LAST_COUNTER, counterTotal)
        }
        edit.apply()

        if (delta >= 3) {
            CoroutineScope(Dispatchers.IO).launch {
                recordEventIfInNightWindow(
                    context = context,
                    timestampMillis = now,
                    stepDelta = delta,
                    isScreenEvent = false,
                    unlocked = false
                )
            }
        }
    }

    fun recordScreenState(context: Context, action: String) {
        if (!isEnabled(context)) return
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        when (action) {
            Intent.ACTION_SCREEN_OFF -> {
                prefs.edit().putLong(KEY_LAST_SCREEN_OFF_MS, now).apply()
            }
            Intent.ACTION_SCREEN_ON -> {
                prefs.edit().putLong(KEY_LAST_SCREEN_ON_MS, now).apply()
                CoroutineScope(Dispatchers.IO).launch {
                    recordEventIfInNightWindow(context, now, 0, isScreenEvent = true, unlocked = false)
                }
            }
            Intent.ACTION_USER_PRESENT -> {
                prefs.edit().putLong(KEY_LAST_UNLOCK_MS, now).apply()
                CoroutineScope(Dispatchers.IO).launch {
                    recordEventIfInNightWindow(context, now, 0, isScreenEvent = true, unlocked = true)
                }
            }
        }
    }

    suspend fun sampleHardwareAndEvaluate(context: Context, tag: String = "check"): SleepSessionEntity? {
        if (!isEnabled(context)) return null
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        val dao = AppDatabase.getInstance(appCtx).workoutDao()
        val profile = dao.getProfileOnce() ?: UserProfileEntity()

        val wakeDateIso = SleepEngine.currentNightWakeDateIso(
            nowMillis = now,
            bedHour = profile.targetBedtimeHour,
            bedMinute = profile.targetBedtimeMinute
        )
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(
            wakeDateIso = wakeDateIso,
            bedHour = profile.targetBedtimeHour,
            bedMinute = profile.targetBedtimeMinute,
            wakeHour = profile.targetWakeHour,
            wakeMinute = profile.targetWakeMinute
        )

        val prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val totalStepsNow = readStepCounterOnce(appCtx)
        val prevTotal = prefs.getFloat(KEY_LAST_COUNTER, -1f)
        var stepDelta = 0
        if (totalStepsNow != null) {
            if (prevTotal >= 0f) {
                stepDelta = if (totalStepsNow < prevTotal) totalStepsNow.toInt() else (totalStepsNow - prevTotal).toInt()
            }
            prefs.edit()
                .putFloat(KEY_LAST_COUNTER, totalStepsNow)
                .putLong(KEY_LAST_CHECK_MS, now)
                .apply()
        }

        val interactive = isScreenInteractive(appCtx)
        val windowStart = schedBed - 90 * 60_000L
        val windowEnd = schedWake + 240 * 60_000L

        if (now in windowStart..windowEnd && (stepDelta >= 5 || (interactive && now >= schedBed))) {
            recordEventIfInNightWindow(
                context = appCtx,
                timestampMillis = now,
                stepDelta = stepDelta,
                isScreenEvent = interactive,
                unlocked = interactive
            )
        }

        // Only synthesize / update an auto-detected sleep session when we're at/past morning wake or >= 2h into morning
        if (now >= schedWake - 60 * 60_000L) {
            val existing = dao.getSleepForDateOnce(wakeDateIso)
            // Never overwrite a sleep session the user already confirmed or manually logged
            if (existing != null && (existing.detectionStatus == "Confirmed" || existing.source == "Manual")) {
                return existing
            }
            val events = dao.getSleepEventsForNightOnce(wakeDateIso)
            val signals = events.map { ev ->
                NightActivitySignal(
                    timestampMillis = ev.timestampMillis,
                    stepDelta = ev.stepDelta,
                    screenActive = ev.eventType.contains("SCREEN"),
                    unlocked = ev.eventType.contains("PICKUP") || ev.eventType.contains("SCREEN"),
                    note = ev.description
                )
            }
            val recent = dao.getAllSleepOnce()
            val analyzed = SleepEngine.analyzeOvernightSignals(
                wakeDateIso = wakeDateIso,
                scheduledBedtimeMillis = schedBed,
                scheduledWakeMillis = minOf(now, schedWake + 90 * 60_000L).coerceAtLeast(schedBed + 60 * 60_000L),
                sleepGoalMinutes = profile.sleepGoalMinutes,
                signals = signals,
                recentSessions = recent
            )
            val finalEntity = if (existing != null) analyzed.copy(id = existing.id) else analyzed
            dao.insertSleepSession(finalEntity)
            return finalEntity
        }
        return null
    }

    private suspend fun recordEventIfInNightWindow(
        context: Context,
        timestampMillis: Long,
        stepDelta: Int,
        isScreenEvent: Boolean,
        unlocked: Boolean
    ) {
        val dao = AppDatabase.getInstance(context).workoutDao()
        val profile = dao.getProfileOnce() ?: UserProfileEntity()
        val wakeDateIso = SleepEngine.currentNightWakeDateIso(
            nowMillis = timestampMillis,
            bedHour = profile.targetBedtimeHour,
            bedMinute = profile.targetBedtimeMinute
        )
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(
            wakeDateIso = wakeDateIso,
            bedHour = profile.targetBedtimeHour,
            bedMinute = profile.targetBedtimeMinute,
            wakeHour = profile.targetWakeHour,
            wakeMinute = profile.targetWakeMinute
        )

        val windowStart = schedBed - 90 * 60_000L
        val windowEnd = schedWake + 240 * 60_000L
        if (timestampMillis !in windowStart..windowEnd) return

        // Avoid spamming duplicate screen-only events within 4 minutes
        val recent = dao.getSleepEventsForNightOnce(wakeDateIso).lastOrNull()
        if (recent != null && stepDelta == 0 && isScreenEvent &&
            (timestampMillis - recent.timestampMillis) < 4 * 60_000L
        ) {
            return
        }

        val timeLabel = Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("hh:mm a"))

        val (eventType, desc) = when {
            timestampMillis < schedBed -> {
                "PRE_BED_ACTIVITY" to "Pre-bedtime activity at $timeLabel (${if (stepDelta > 0) "$stepDelta steps" else "screen active"})"
            }
            timestampMillis in schedBed..(schedBed + 180 * 60_000L) && stepDelta >= 5 -> {
                "POST_BEDTIME_STEPS" to "Not asleep yet: $stepDelta steps detected at $timeLabel after bedtime"
            }
            timestampMillis in schedBed..(schedBed + 180 * 60_000L) && isScreenEvent -> {
                "POST_BEDTIME_SCREEN" to "Not asleep yet: phone ${if (unlocked) "unlocked" else "screen on"} at $timeLabel"
            }
            timestampMillis >= (schedWake - 75 * 60_000L) && stepDelta >= 10 -> {
                "MORNING_WAKE_STEPS" to "Morning wakeup movement: $stepDelta steps at $timeLabel"
            }
            stepDelta >= 5 -> {
                "MIDNIGHT_WAKE_STEPS" to "Mid-night movement: $stepDelta steps at $timeLabel"
            }
            else -> {
                "MIDNIGHT_SCREEN_PICKUP" to "Mid-night phone pickup at $timeLabel"
            }
        }

        dao.insertSleepEvent(
            SleepMovementEventEntity(
                nightDateIso = wakeDateIso,
                timestampMillis = timestampMillis,
                eventType = eventType,
                stepDelta = stepDelta,
                description = desc
            )
        )
    }

    private suspend fun readStepCounterOnce(context: Context): Float? {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return null
        val deferred = CompletableDeferred<Float?>()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val v = event?.values?.firstOrNull()
                if (!deferred.isCompleted) deferred.complete(v)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        if (!registered) return null
        return try {
            withTimeoutOrNull(1200L) { deferred.await() }
        } finally {
            sm.unregisterListener(listener)
        }
    }

    fun scheduleNightCheckpoints(
        context: Context,
        bedHour: Int,
        bedMinute: Int,
        wakeHour: Int,
        wakeMinute: Int
    ) {
        if (!isEnabled(context)) {
            cancelScheduledChecks(context)
            return
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val checkpoints = listOf(
            0 to Pair(bedHour, bedMinute),                                     // Bedtime baseline
            1 to shiftTime(bedHour, bedMinute, 30),                            // +30m still-awake step check
            2 to shiftTime(bedHour, bedMinute, 60),                            // +60m still-awake step check
            3 to shiftTime(bedHour, bedMinute, 90),                            // +90m still-awake step check
            4 to Pair(wakeHour, wakeMinute)                                    // Morning wake evaluation
        )

        checkpoints.forEach { (slot, hm) ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hm.first)
                set(Calendar.MINUTE, hm.second)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis() + 5000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val pi = buildCheckpointPendingIntent(context, slot)
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } catch (_: SecurityException) {
            }
        }
    }

    fun cancelScheduledChecks(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        (0..4).forEach { slot ->
            am.cancel(buildCheckpointPendingIntent(context, slot))
        }
    }

    private fun shiftTime(hour: Int, minute: Int, addMin: Int): Pair<Int, Int> {
        val total = (hour * 60 + minute + addMin) % (24 * 60)
        return (total / 60) to (total % 60)
    }

    private fun buildCheckpointPendingIntent(context: Context, slot: Int): PendingIntent {
        val intent = Intent(context, SleepCheckReceiver::class.java).apply {
            action = SleepCheckReceiver.ACTION_SLEEP_CHECKPOINT
            putExtra(SleepCheckReceiver.EXTRA_SLOT, slot)
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE_BASE + slot,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
