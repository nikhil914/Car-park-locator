package com.realworldmagic.parkpin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class HistoryToolsTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(y: Int, mo: Int, d: Int, h: Int = 12) =
        LocalDateTime.of(y, mo, d, h, 0).atZone(zone).toInstant().toEpochMilli()

    private fun spot(ms: Long, note: String = "", floor: String? = null, address: String? = null) =
        ParkingSpot(id = ms, point = GeoPoint(12.9, 77.6), accuracyM = 5f, savedAtMs = ms, note = note, floorLabel = floor, address = address)

    @Test fun matches() {
        val s = spot(0, note = "Row C near lift", floor = "P2", address = "Mall Road")
        assertTrue(HistoryTools.matches(s, ""))
        assertTrue(HistoryTools.matches(s, "  "))
        assertTrue(HistoryTools.matches(s, "row c"))
        assertTrue(HistoryTools.matches(s, "LIFT p2"))
        assertTrue(HistoryTools.matches(s, "floor p2"))
        assertTrue(HistoryTools.matches(s, "mall"))
        assertTrue(HistoryTools.matches(s, "dec", extraText = "5 Dec 2026"))
        assertFalse(HistoryTools.matches(s, "row z"))
        assertFalse(HistoryTools.matches(spot(0), "p2"))
    }

    @Test fun groupsByCalendarDay() {
        val now = at(2026, 12, 5, 9)
        val spots = listOf(
            spot(at(2026, 12, 5, 1)),   // today (early morning)
            spot(at(2026, 12, 4, 23)),  // yesterday late
            spot(at(2026, 12, 1)),      // 4 days ago
            spot(at(2026, 11, 20)),     // 15 days ago
            spot(at(2026, 10, 1)),      // older
            spot(at(2026, 12, 5, 8)),   // today, newer
        )
        val sections = HistoryTools.group(spots, now, zone)
        assertEquals(
            listOf(HistoryTools.TODAY, HistoryTools.YESTERDAY, HistoryTools.THIS_WEEK, HistoryTools.THIS_MONTH, HistoryTools.OLDER),
            sections.map { it.title },
        )
        assertEquals(listOf(at(2026, 12, 5, 8), at(2026, 12, 5, 1)), sections[0].spots.map { it.savedAtMs })
    }

    @Test fun groupLeavesOutEmptyBucketsAndFutureIsToday() {
        val now = at(2026, 12, 5)
        val sections = HistoryTools.group(listOf(spot(at(2026, 12, 6)), spot(at(2026, 1, 1))), now, zone)
        assertEquals(listOf(HistoryTools.TODAY, HistoryTools.OLDER), sections.map { it.title })
        assertTrue(HistoryTools.group(emptyList(), now, zone).isEmpty())
    }

    @Test fun stats() {
        val now = at(2026, 12, 5)
        val spots = listOf(
            spot(at(2026, 12, 4), floor = "B1"),
            spot(at(2026, 12, 3), floor = "B1"),
            spot(at(2026, 12, 2), floor = " P2 "),
            spot(at(2026, 9, 1), floor = ""),
        )
        val st = HistoryTools.stats(spots, now)
        assertEquals(4, st.total)
        assertEquals(3, st.last30Days)
        assertEquals("B1", st.topFloor)
        assertNull(HistoryTools.stats(listOf(spot(now)), now).topFloor)
        assertEquals(0, HistoryTools.stats(emptyList(), now).total)
    }
}
