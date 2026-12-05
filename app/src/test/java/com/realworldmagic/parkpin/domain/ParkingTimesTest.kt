package com.realworldmagic.parkpin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkingTimesTest {
    private val t0 = 1_700_000_000_000L
    private val min = ParkingTimes.MINUTE_MS

    @Test fun elapsedText() {
        assertEquals("less than a minute", ParkingTimes.elapsedText(t0, t0 + 30_000))
        assertEquals("less than a minute", ParkingTimes.elapsedText(t0, t0 - 5 * min)) // clock skew
        assertEquals("12 min", ParkingTimes.elapsedText(t0, t0 + 12 * min))
        assertEquals("1 h 05 min", ParkingTimes.elapsedText(t0, t0 + 65 * min))
        assertEquals("23 h 59 min", ParkingTimes.elapsedText(t0, t0 + (24 * 60 - 1) * min))
        assertEquals("2 d 3 h", ParkingTimes.elapsedText(t0, t0 + 2 * ParkingTimes.DAY_MS + 3 * ParkingTimes.HOUR_MS + 10 * min))
    }

    @Test fun stale() {
        assertFalse(ParkingTimes.isStale(t0, t0 + ParkingTimes.STALE_AFTER_MS))
        assertTrue(ParkingTimes.isStale(t0, t0 + ParkingTimes.STALE_AFTER_MS + 1))
    }

    @Test fun meterLevel() {
        assertEquals(MeterLevel.OK, ParkingTimes.meterLevel(t0 + 30 * min, t0))
        assertEquals(MeterLevel.OK, ParkingTimes.meterLevel(t0 + 15 * min, t0))
        assertEquals(MeterLevel.SOON, ParkingTimes.meterLevel(t0 + 14 * min, t0))
        assertEquals(MeterLevel.URGENT, ParkingTimes.meterLevel(t0 + 4 * min, t0))
        assertEquals(MeterLevel.EXPIRED, ParkingTimes.meterLevel(t0, t0))
        assertEquals(MeterLevel.EXPIRED, ParkingTimes.meterLevel(t0 - min, t0))
    }

    @Test fun meterFraction() {
        assertEquals(1f, ParkingTimes.meterFractionLeft(t0, t0 + 60 * min, t0), 1e-6f)
        assertEquals(0.5f, ParkingTimes.meterFractionLeft(t0, t0 + 60 * min, t0 + 30 * min), 1e-6f)
        assertEquals(0f, ParkingTimes.meterFractionLeft(t0, t0 + 60 * min, t0 + 61 * min), 1e-6f)
        // Meter set "in the past" relative to start: full ring rather than NaN.
        assertEquals(1f, ParkingTimes.meterFractionLeft(t0 + 10 * min, t0 + 5 * min, t0), 1e-6f)
        // Now before start: clamped to 1.
        assertEquals(1f, ParkingTimes.meterFractionLeft(t0, t0 + 10 * min, t0 - 10 * min), 1e-6f)
    }

    @Test fun reparkCopy() {
        val old = ParkingSpot(
            id = 7, point = GeoPoint(52.5, 13.4), accuracyM = 6f, altitudeM = 40.0, savedAtMs = t0,
            note = "Row C", floorLabel = "P2", photoUri = "content://x", meterExpiresAtMs = t0 + 60 * min,
            isActive = false, pressureHpa = 1000f,
        )
        val now = t0 + ParkingTimes.DAY_MS
        val copy = old.reparkCopy(now)
        assertEquals(0L, copy.id)
        assertEquals(now, copy.savedAtMs)
        assertTrue(copy.isActive)
        assertEquals(old.point, copy.point)
        assertEquals("Row C", copy.note)
        assertEquals("P2", copy.floorLabel)
        assertNull(copy.photoUri)
        assertNull(copy.meterExpiresAtMs)
        assertNull(copy.pressureHpa)
    }
}
