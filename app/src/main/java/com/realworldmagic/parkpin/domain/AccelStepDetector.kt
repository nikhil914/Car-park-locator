package com.realworldmagic.parkpin.domain

import kotlin.math.sqrt

/**
 * Detects walking steps from raw accelerometer samples (m/s², any phone orientation).
 *
 * Used instead of Android's step-detector sensor, which needs the ACTIVITY_RECOGNITION
 * permission (and with it a Google Play health declaration). The accelerometer needs no permission.
 *
 * Method: take the magnitude of acceleration (orientation-free), remove gravity with a slow
 * moving average, smooth with a fast low-pass, then count one step each time the signal rises
 * above [riseThreshold] after having dropped below [resetThreshold] (hysteresis), at most one step
 * per [minStepIntervalMs]. Walking cadence is ~1.5–2.5 steps/s with peaks of ~1.5–4 m/s², so a
 * phone held still, or lying on a table, produces no steps.
 *
 * Pure Kotlin: no android.* imports, so it is unit-tested on the JVM.
 */
class AccelStepDetector(
    private val riseThreshold: Double = 1.2,
    private val resetThreshold: Double = 0.3,
    private val minStepIntervalMs: Long = 280,
    private val smoothingAlpha: Double = 0.25,
    private val gravityAlpha: Double = 0.02,
) {
    private var gravity = Double.NaN
    private var smoothed = 0.0
    private var armed = true
    private var lastStepMs = Long.MIN_VALUE / 2

    /** Feeds one sample taken at [timeMs]. Returns true when this sample completes a step. */
    fun onSample(timeMs: Long, x: Float, y: Float, z: Float): Boolean {
        val m = sqrt((x * x + y * y + z * z).toDouble())
        if (!m.isFinite()) return false
        if (gravity.isNaN()) {
            gravity = m
            return false
        }
        gravity += gravityAlpha * (m - gravity)
        smoothed += smoothingAlpha * ((m - gravity) - smoothed)

        if (!armed) {
            if (smoothed < resetThreshold) armed = true
            return false
        }
        if (smoothed > riseThreshold && timeMs - lastStepMs >= minStepIntervalMs) {
            armed = false
            lastStepMs = timeMs
            return true
        }
        return false
    }

    fun reset() {
        gravity = Double.NaN
        smoothed = 0.0
        armed = true
        lastStepMs = Long.MIN_VALUE / 2
    }
}
