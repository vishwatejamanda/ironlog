package com.ironlog.notebook.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.time.LocalDate

class StepTracker(
    context: Context,
    private val onStepsDelta: (dateIso: String, delta: Int) -> Unit
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepCounterSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = if (stepCounterSensor == null) {
        sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    } else null

    val isSensorAvailable: Boolean
        get() = stepCounterSensor != null || stepDetectorSensor != null

    val sensorModeLabel: String
        get() = when {
            stepCounterSensor != null -> "Hardware Step Counter"
            stepDetectorSensor != null -> "Step Detector"
            else -> "No Hardware Step Sensor"
        }

    private var isRegistered = false

    fun start(): Boolean {
        if (isRegistered) return true
        val sensor = stepCounterSensor ?: stepDetectorSensor ?: return false
        isRegistered = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        return isRegistered
    }

    fun stop() {
        if (isRegistered) {
            sensorManager.unregisterListener(this)
            isRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val todayIso = LocalDate.now().toString()
        val prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            val totalSinceBoot = event.values.firstOrNull() ?: return
            val lastDate = prefs.getString(KEY_LAST_DATE, null)
            val lastTotal = prefs.getFloat(KEY_LAST_TOTAL, -1f)

            if (lastDate != todayIso || lastTotal < 0f) {
                prefs.edit()
                    .putString(KEY_LAST_DATE, todayIso)
                    .putFloat(KEY_LAST_TOTAL, totalSinceBoot)
                    .apply()
                return
            }

            val delta = if (totalSinceBoot < lastTotal) {
                totalSinceBoot.toInt() // Device rebooted
            } else {
                (totalSinceBoot - lastTotal).toInt()
            }

            if (delta > 0) {
                prefs.edit()
                    .putString(KEY_LAST_DATE, todayIso)
                    .putFloat(KEY_LAST_TOTAL, totalSinceBoot)
                    .apply()
                SleepMonitor.recordStepFromTracker(appContext, delta, totalSinceBoot)
                onStepsDelta(todayIso, delta)
            }
        } else if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
            SleepMonitor.recordStepFromTracker(appContext, 1, -1f)
            onStepsDelta(todayIso, 1)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val PREF_NAME = "ironlog_step_prefs"
        private const val KEY_LAST_TOTAL = "last_sensor_total"
        private const val KEY_LAST_DATE = "last_sensor_date"

        fun resetPrefs(context: Context) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
