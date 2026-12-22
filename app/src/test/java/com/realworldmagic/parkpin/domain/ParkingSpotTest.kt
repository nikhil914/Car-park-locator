package com.realworldmagic.parkpin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkingSpotTest {
    private val gps = ParkingSpot(
        id = 7, point = GeoPoint(51.5, -0.12), accuracyM = 12f, savedAtMs = 5, note = "Row C", floorLabel = "P2", address = "Old street",
    )

    @Test fun gpsSpot() {
        assertTrue(gps.hasLocation)
        assertFalse(gps.placedByHand)
    }

    @Test fun spotWithoutGps() {
        val s = gps.copy(point = GeoPoint.UNKNOWN, accuracyM = 0f)
        assertFalse(s.hasLocation)
        assertFalse(s.placedByHand)
    }

    @Test fun movedPinKeepsDetailsButDropsOldAddress() {
        val moved = gps.movedTo(GeoPoint(51.6, -0.13))
        assertTrue(moved.placedByHand)
        assertEquals(gps.copy(point = GeoPoint(51.6, -0.13), accuracyM = 0f, address = null), moved)
        assertNull(moved.address)
    }
}
