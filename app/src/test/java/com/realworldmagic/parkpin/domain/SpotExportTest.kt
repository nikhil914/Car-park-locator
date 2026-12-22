package com.realworldmagic.parkpin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotExportTest {
    private val t0 = 1_700_000_000_000L // 2023-11-14T22:13:20Z

    private val a = ParkingSpot(
        id = 1, point = GeoPoint(52.52, 13.405), accuracyM = 6.25f, altitudeM = 34.0, savedAtMs = t0,
        note = "Row C, \"blue\" pillar", floorLabel = "P2", meterExpiresAtMs = t0 + 3_600_000, isActive = true,
    )
    private val b = a.copy(id = 2, savedAtMs = t0 - 86_400_000, note = "=SUM(A1)", floorLabel = null, meterExpiresAtMs = null, isActive = false, altitudeM = null)

    @Test fun csv() {
        val lines = SpotExport.toCsv(listOf(b, a)).trimEnd('\n').split('\n')
        assertEquals(SpotExport.CSV_HEADER, lines[0])
        assertEquals("2023-11-14T22:13:20Z,52.520000,13.405000,6.3,P2,\"Row C, \"\"blue\"\" pillar\",2023-11-14T23:13:20Z,yes", lines[1])
        assertEquals("2023-11-13T22:13:20Z,52.520000,13.405000,6.3,,'=SUM(A1),,no", lines[2])
        assertEquals(3, lines.size)
    }

    @Test fun csvField() {
        assertEquals("plain", SpotExport.csvField("plain"))
        assertEquals("\"a\nb\"", SpotExport.csvField("a\nb"))
        assertEquals("'-1", SpotExport.csvField("-1"))
        assertEquals("", SpotExport.csvField(""))
    }

    @Test fun gpx() {
        val gpx = SpotExport.toGpx(listOf(a, b.copy(note = "<tag> & 'q'")))
        assertTrue(gpx.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<gpx version=\"1.1\""))
        assertTrue(gpx.contains("<wpt lat=\"52.520000\" lon=\"13.405000\">"))
        assertTrue(gpx.contains("<ele>34.0</ele>"))
        assertTrue(gpx.contains("<time>2023-11-14T22:13:20Z</time>"))
        assertTrue(gpx.contains("<name>Parked (floor P2)</name>"))
        assertTrue(gpx.contains("<desc>Row C, &quot;blue&quot; pillar</desc>"))
        assertTrue(gpx.contains("<desc>&lt;tag&gt; &amp; &apos;q&apos;</desc>"))
        assertFalse(gpx.contains("<tag>"))
        assertEquals(2, Regex("<wpt ").findAll(gpx).count())
        assertTrue(gpx.trimEnd().endsWith("</gpx>"))
    }

    @Test fun spotWithoutLocation() {
        val none = a.copy(point = GeoPoint.UNKNOWN, accuracyM = 0f, note = "")
        assertEquals("2023-11-14T22:13:20Z,,,,P2,,2023-11-14T23:13:20Z,yes", SpotExport.toCsv(listOf(none)).trimEnd('\n').split('\n')[1])
        assertEquals(1, Regex("<wpt ").findAll(SpotExport.toGpx(listOf(none, b))).count())
    }

    @Test fun handPlacedSpotHasNoAccuracy() {
        val moved = b.movedTo(b.point)
        assertEquals("2023-11-13T22:13:20Z,52.520000,13.405000,,,'=SUM(A1),,no", SpotExport.toCsv(listOf(moved)).trimEnd('\n').split('\n')[1])
    }

    @Test fun xmlDropsControlChars() {
        assertEquals("ab\tc", SpotExport.xml("a\u0001b\tc"))
    }
}
