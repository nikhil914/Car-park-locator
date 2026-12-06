package com.realworldmagic.parkpin.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.realworldmagic.parkpin.domain.AccelStepDetector
import com.realworldmagic.parkpin.domain.StepEvent
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow

/**
 * Step events for pedestrian dead reckoning (see domain/DeadReckoning.kt and docs/DEAD_RECKONING.md),
 * counted from the accelerometer by [AccelStepDetector].
 *
 * ParkPin deliberately does not use Android's step-detector sensor: on Android 10+ it needs the
 * ACTIVITY_RECOGNITION permission, which Google Play treats as a health permission. The
 * accelerometer needs no permission, so step tracking works on every device that has one.
 *
 * Steps are not conflated: every step matters for distance, so events are buffered.
 */
class StepSensor(context: Context) {
    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    /** True when the device has an accelerometer. */
    val isAvailable: Boolean get() = accelerometer != null

    /** No runtime permission is needed for the accelerometer. Kept for callers. */
    fun hasPermission(): Boolean = true

    /** Usable right now. */
    val canDetectSteps: Boolean get() = isAvailable

    /**
     * Step events with wall-clock timestamps (sensor elapsed-realtime converted to epoch millis,
     * so they compare with [com.realworldmagic.parkpin.domain.LocationFix.timeMs]).
     * Completes immediately when there is no accelerometer.
     */
    fun stepEvents(): Flow<StepEvent> = callbackFlow {
        val sensor = accelerometer
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val detector = AccelStepDetector()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val v = event.values
                if (v.size < 3) return
                val timeMs = toWallClockMs(event.timestamp)
                if (detector.onSample(timeMs, v[0], v[1], v[2])) trySend(StepEvent(timeMs = timeMs, count = 1))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        // ~50 Hz is plenty for walking cadence and keeps battery use low.
        val ok = sensorManager.registerListener(listener, sensor, SAMPLING_PERIOD_US)
        if (!ok) {
            close()
            return@callbackFlow
        }
        awaitClose { sensorManager.unregisterListener(listener) }
    }.buffer(capacity = 64)

    companion object {
        private const val SAMPLING_PERIOD_US = 20_000

        /** No permission is needed any more (accelerometer). Always null. */
        val requiredPermission: String? get() = null

        private fun toWallClockMs(sensorTimestampNs: Long): Long {
            val ageMs = (SystemClock.elapsedRealtimeNanos() - sensorTimestampNs) / 1_000_000L
            return System.currentTimeMillis() - ageMs.coerceAtLeast(0L)
        }
    }
}
