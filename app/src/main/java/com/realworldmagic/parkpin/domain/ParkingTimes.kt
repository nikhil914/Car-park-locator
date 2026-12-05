package com.realworldmagic.parkpin.domain

/** How urgent a parking meter is. Drives the meter ring color and wording. */
enum class MeterLevel { OK, SOON, URGENT, EXPIRED }

/** Pure time helpers for the parked-state UI (live "parked for" timer, meter ring, stale spot). */
object ParkingTimes {
    const val MINUTE_MS = 60_000L
    const val HOUR_MS = 60 * MINUTE_MS
    const val DAY_MS = 24 * HOUR_MS

    /** Google Maps keeps a parking spot for 48 h; after that we ask "still parked here?". */
    const val STALE_AFTER_MS = 48 * HOUR_MS

    /** Meter turns amber below this. */
    const val SOON_MS = 15 * MINUTE_MS

    /** Meter turns red below this. */
    const val URGENT_MS = 5 * MINUTE_MS

    /** Quick meter presets offered after saving, in minutes. */
    val METER_PRESETS_MIN = listOf(30, 60, 120, 180)

    /** Floor chips offered after saving (basements, ground, upper levels). */
    val FLOOR_PRESETS = listOf("B3", "B2", "B1", "G", "1", "2", "3", "4")

    /** "Parked for" text: "less than a minute", "12 min", "1 h 05 min", "2 d 3 h". */
    fun elapsedText(savedAtMs: Long, nowMs: Long): String {
        val diff = (nowMs - savedAtMs).coerceAtLeast(0)
        val totalMin = diff / MINUTE_MS
        return when {
            totalMin < 1 -> "less than a minute"
            totalMin < 60 -> "$totalMin min"
            diff < DAY_MS -> "${totalMin / 60} h ${(totalMin % 60).toString().padStart(2, '0')} min"
            else -> "${diff / DAY_MS} d ${(diff % DAY_MS) / HOUR_MS} h"
        }
    }

    /** True when the spot is older than [staleAfterMs] (default 48 h). */
    fun isStale(savedAtMs: Long, nowMs: Long, staleAfterMs: Long = STALE_AFTER_MS): Boolean =
        nowMs - savedAtMs > staleAfterMs

    fun meterLevel(expiresAtMs: Long, nowMs: Long): MeterLevel {
        val left = expiresAtMs - nowMs
        return when {
            left <= 0 -> MeterLevel.EXPIRED
            left < URGENT_MS -> MeterLevel.URGENT
            left < SOON_MS -> MeterLevel.SOON
            else -> MeterLevel.OK
        }
    }

    /**
     * Fraction of meter time remaining in 0..1, measured from [startMs] (usually when the spot was
     * saved). Returns 0 when expired, and 1 when the start is not before the expiry.
     */
    fun meterFractionLeft(startMs: Long, expiresAtMs: Long, nowMs: Long): Float {
        if (nowMs >= expiresAtMs) return 0f
        val total = expiresAtMs - startMs
        if (total <= 0) return 1f
        return ((expiresAtMs - nowMs).toDouble() / total).toFloat().coerceIn(0f, 1f)
    }
}

/**
 * A fresh active copy of a past spot ("park here again"), e.g. for a regular garage. Keeps the
 * location, note and floor; drops the photo (it may be deleted with the old spot), the meter and
 * the barometer reading (pressure is only meaningful for the moment of saving).
 */
fun ParkingSpot.reparkCopy(nowMs: Long): ParkingSpot = copy(
    id = 0,
    savedAtMs = nowMs,
    isActive = true,
    photoUri = null,
    meterExpiresAtMs = null,
    pressureHpa = null,
)
