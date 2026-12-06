package com.realworldmagic.parkpin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class AccelStepDetectorTest {
    private val g = 9.81

    /** Counts steps over [seconds] of samples at [hz], with vertical acceleration [verticalAt]. */
    private fun count(seconds: Double, hz: Int = 50, seed: Int = 1, noise: Double = 0.05, verticalAt: (Double) -> Double): Int {
        val d = AccelStepDetector()
        val r = Random(seed)
        var steps = 0
        val n = (seconds * hz).toInt()
        for (i in 0 until n) {
            val t = i.toDouble() / hz
            val z = g + verticalAt(t) + r.nextDouble(-noise, noise)
            val x = r.nextDouble(-noise, noise)
            val y = r.nextDouble(-noise, noise)
            if (d.onSample((t * 1000).toLong(), x.toFloat(), y.toFloat(), z.toFloat())) steps++
        }
        return steps
    }

    @Test
    fun walkingAt2StepsPerSecondCountsAboutOneStepPerCycle() {
        val steps = count(20.0) { t -> 2.5 * sin(2 * PI * 2.0 * t) }
        // 20 s at 2 Hz = 40 steps; the gravity filter needs a moment to settle.
        assertTrue("steps=$steps", steps in 36..41)
    }

    @Test
    fun slowWalkIsCounted() {
        val steps = count(20.0) { t -> 1.8 * sin(2 * PI * 1.4 * t) }
        assertTrue("steps=$steps", steps in 24..29)
    }

    @Test
    fun phoneHeldStillCountsNothing() {
        assertEquals(0, count(30.0, noise = 0.2) { 0.0 })
    }

    @Test
    fun smallHandTremorCountsNothing() {
        assertEquals(0, count(30.0) { t -> 0.4 * sin(2 * PI * 6.0 * t) })
    }

    @Test
    fun stepsAreNeverFasterThanTheMinimumInterval() {
        val steps = count(10.0) { t -> 3.0 * sin(2 * PI * 8.0 * t) } // 8 Hz shaking
        assertTrue("steps=$steps", steps <= 10_000 / 280 + 1)
    }

    @Test
    fun ignoresNonFiniteSamples() {
        val d = AccelStepDetector()
        assertEquals(false, d.onSample(0, Float.NaN, 0f, 9.81f))
    }
}
