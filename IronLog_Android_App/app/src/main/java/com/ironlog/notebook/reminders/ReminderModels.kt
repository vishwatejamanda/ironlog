package com.ironlog.notebook.reminders

import android.content.Context

enum class AlertMode(val label: String) {
    NOTIFICATION("Notification"),
    ALARM("Alarm"),
    BOTH("Alarm + Notif")
}

enum class ReminderType(
    val requestCode: Int,
    val title: String,
    val defaultMessage: String
) {
    GYM(
        requestCode = 1001,
        title = "Let's Start Gym!",
        defaultMessage = "Time for your workout. Open IronLog and crush your sets."
    ),
    WALKING(
        requestCode = 1002,
        title = "Walking Time!",
        defaultMessage = "Time for your daily walk. Lace up and get your steps in."
    )
}

data class ReminderConfig(
    val type: ReminderType,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val mode: AlertMode
) {
    fun formattedTime(): String = String.format("%02d:%02d", hour, minute)
}

object ReminderPrefs {
    private const val PREF_NAME = "ironlog_reminders_prefs"

    fun load(context: Context, type: ReminderType): ReminderConfig {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prefix = type.name.lowercase()
        val defaultHour = if (type == ReminderType.GYM) 18 else 7
        val defaultMinute = if (type == ReminderType.GYM) 0 else 30
        val defaultMode = if (type == ReminderType.GYM) AlertMode.BOTH else AlertMode.NOTIFICATION

        val modeName = prefs.getString("${prefix}_mode", defaultMode.name) ?: defaultMode.name
        val mode = runCatching { AlertMode.valueOf(modeName) }.getOrDefault(defaultMode)

        return ReminderConfig(
            type = type,
            enabled = prefs.getBoolean("${prefix}_enabled", false),
            hour = prefs.getInt("${prefix}_hour", defaultHour),
            minute = prefs.getInt("${prefix}_minute", defaultMinute),
            mode = mode
        )
    }

    fun save(context: Context, config: ReminderConfig) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prefix = config.type.name.lowercase()
        prefs.edit()
            .putBoolean("${prefix}_enabled", config.enabled)
            .putInt("${prefix}_hour", config.hour)
            .putInt("${prefix}_minute", config.minute)
            .putString("${prefix}_mode", config.mode.name)
            .apply()
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
