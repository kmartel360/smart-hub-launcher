package com.smarthub.launcher.data

import android.app.AlarmManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.smarthub.launcher.data.model.ActiveTimerItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Monitors ambient room brightness via [Sensor.TYPE_LIGHT] so Ambient Mode can
 * automatically dim into Night Auto-Dim when room lights go out.
 */
class AmbientLightMonitor(context: Context) {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _lux = MutableStateFlow<Float?>(null)
    val lux: StateFlow<Float?> = _lux.asStateFlow()

    val hasLightSensor: Boolean get() = lightSensor != null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.isNotEmpty()) {
                _lux.value = event.values[0]
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start() {
        lightSensor?.let {
            sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(listener)
    }
}

/**
 * Tracks the next system alarm (e.g., from Google Clock via [AlarmManager.getNextAlarmClock])
 * and in-app quick countdown timers.
 */
class TimerAlarmRepository(
    context: Context,
    appScope: CoroutineScope,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    private val _nextAlarmText = MutableStateFlow<String?>(null)
    val nextAlarmText: StateFlow<String?> = _nextAlarmText.asStateFlow()

    private val _activeTimers = MutableStateFlow<List<ActiveTimerItem>>(emptyList())
    val activeTimers: StateFlow<List<ActiveTimerItem>> = _activeTimers.asStateFlow()

    private val _nowElapsedMillis = MutableStateFlow(SystemClock.elapsedRealtime())
    val nowElapsedMillis: StateFlow<Long> = _nowElapsedMillis.asStateFlow()

    private val alarmTimeFormatter = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.getDefault())

    init {
        refreshNextAlarm()
        appScope.launch {
            while (isActive) {
                val elapsed = SystemClock.elapsedRealtime()
                _nowElapsedMillis.value = elapsed
                // Prune finished timers after 5 seconds so user briefly sees 00:00
                _activeTimers.update { list ->
                    list.filter { it.endElapsedMillis + 5_000L > elapsed }
                }
                delay(1_000L)
            }
        }
    }

    fun refreshNextAlarm() {
        val next = runCatching { alarmManager?.nextAlarmClock }.getOrNull()
        _nextAlarmText.value = next?.triggerTime?.let { triggerMillis ->
            Instant.ofEpochMilli(triggerMillis)
                .atZone(ZoneId.systemDefault())
                .format(alarmTimeFormatter)
        }
    }

    fun startQuickTimer(label: String, durationMinutes: Int) {
        val durationMs = durationMinutes.coerceAtLeast(1) * 60_000L
        val now = SystemClock.elapsedRealtime()
        val item = ActiveTimerItem(
            id = UUID.randomUUID().toString(),
            label = label.ifBlank { "${durationMinutes}m Timer" },
            endElapsedMillis = now + durationMs,
            durationMillis = durationMs,
        )
        _activeTimers.update { it + item }
    }

    fun cancelTimer(id: String) {
        _activeTimers.update { it.filterNot { t -> t.id == id } }
    }
}
