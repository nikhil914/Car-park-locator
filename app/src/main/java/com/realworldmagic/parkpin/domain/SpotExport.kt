package com.realworldmagic.parkpin.domain

import java.time.Instant
import java.util.Locale

/** Offline export of parking history as CSV (spreadsheets) or GPX (map / GPS apps). */
object SpotExport {
    const val CSV_HEADER = "saved_at_utc,latitude,longitude,accuracy_m,floor,note,meter_expires_utc,active"

    fun toCsv(spots: List<ParkingSpot>): String = buildString {
        append(CSV_HEADER).append('\n')
        spots.sortedByDescending { it.savedAtMs }.forEach { s ->
            append(iso(s.savedAtMs)).append(',')
            if (s.hasLocation) {
                append(coord(s.point.lat)).append(',').append(coord(s.point.lng)).append(',')
            } else {
                append(",,")
            }
            if (s.hasLocation && !s.placedByHand) append(String.format(Locale.US, "%.1f", s.accuracyM))
            append(',')
            append(csvField(s.floorLabel.orEmpty())).append(',')
            append(csvField(s.note)).append(',')
            append(s.meterExpiresAtMs?.let { iso(it) }.orEmpty()).append(',')
            append(if (s.isActive) "yes" else "no").append('\n')
        }
    }

    fun toGpx(spots: List<ParkingSpot>, creator: String = "ParkPin"): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<gpx version=\"1.1\" creator=\"").append(xml(creator))
            .append("\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        spots.filter { it.hasLocation }.sortedByDescending { it.savedAtMs }.forEach { s ->
            append("  <wpt lat=\"").append(coord(s.point.lat)).append("\" lon=\"").append(coord(s.point.lng)).append("\">\n")
            s.altitudeM?.takeIf { it.isFinite() }?.let {
                append("    <ele>").append(String.format(Locale.US, "%.1f", it)).append("</ele>\n")
            }
            append("    <time>").append(iso(s.savedAtMs)).append("</time>\n")
            append("    <name>").append(xml(waypointName(s))).append("</name>\n")
            if (s.note.isNotBlank()) append("    <desc>").append(xml(s.note)).append("</desc>\n")
            append("    <sym>Parking Area</sym>\n")
            append("  </wpt>\n")
        }
        append("</gpx>\n")
    }

    internal fun waypointName(s: ParkingSpot): String {
        val floor = s.floorLabel?.trim()?.takeIf { it.isNotEmpty() }
        return if (floor != null) "Parked (floor $floor)" else "Parked"
    }

    /** RFC 4180: quote when the value has a comma, quote, CR or LF; double inner quotes. */
    internal fun csvField(v: String): String {
        // Neutralise spreadsheet formula injection (=, +, -, @ at the start).
        val safe = if (v.isNotEmpty() && v[0] in "=+-@") "'$v" else v
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + safe.replace("\"", "\"\"") + "\""
        } else safe
    }

    internal fun xml(v: String): String = buildString {
        v.forEach { c ->
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (c >= ' ' || c == '\n' || c == '\t' || c == '\r') append(c)
            }
        }
    }

    private fun coord(v: Double) = String.format(Locale.US, "%.6f", v)
    private fun iso(ms: Long) = Instant.ofEpochMilli(ms).toString()
}
