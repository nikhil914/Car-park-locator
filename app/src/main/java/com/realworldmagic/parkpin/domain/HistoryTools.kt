package com.realworldmagic.parkpin.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

/** One labelled group of history rows ("Today", "Yesterday", ...). */
data class HistorySection(val title: String, val spots: List<ParkingSpot>)

/** Summary numbers for the history header. */
data class HistoryStats(
    val total: Int,
    val last30Days: Int,
    /** Most frequently used floor label, if any spot has one. */
    val topFloor: String?,
)

object HistoryTools {
    const val TODAY = "Today"
    const val YESTERDAY = "Yesterday"
    const val THIS_WEEK = "Earlier this week"
    const val THIS_MONTH = "Earlier this month"
    const val OLDER = "Older"

    /**
     * Case-insensitive search over note, floor and address, plus any extra text the UI supplies
     * (for example the formatted date). A blank query matches everything.
     */
    fun matches(spot: ParkingSpot, query: String, extraText: String = ""): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        val haystack = listOfNotNull(
            spot.note,
            spot.floorLabel?.let { "floor $it" },
            spot.address,
            extraText,
        ).joinToString(" ").lowercase(Locale.ROOT)
        return q.lowercase(Locale.ROOT).split(Regex("\\s+")).all { it in haystack }
    }

    /**
     * Groups spots (newest first) into calendar buckets relative to [nowMs] in [zone]: Today,
     * Yesterday, Earlier this week (2-6 days ago), Earlier this month (7-30 days), Older.
     * Empty buckets are left out; order inside a bucket is newest first.
     */
    fun group(spots: List<ParkingSpot>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<HistorySection> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val buckets = linkedMapOf<String, MutableList<ParkingSpot>>(
            TODAY to mutableListOf(),
            YESTERDAY to mutableListOf(),
            THIS_WEEK to mutableListOf(),
            THIS_MONTH to mutableListOf(),
            OLDER to mutableListOf(),
        )
        spots.sortedByDescending { it.savedAtMs }.forEach { spot ->
            val day: LocalDate = Instant.ofEpochMilli(spot.savedAtMs).atZone(zone).toLocalDate()
            val daysAgo = ChronoUnit.DAYS.between(day, today)
            val key = when {
                daysAgo <= 0 -> TODAY
                daysAgo == 1L -> YESTERDAY
                daysAgo < 7 -> THIS_WEEK
                daysAgo <= 30 -> THIS_MONTH
                else -> OLDER
            }
            buckets.getValue(key).add(spot)
        }
        return buckets.filterValues { it.isNotEmpty() }.map { (k, v) -> HistorySection(k, v) }
    }

    fun stats(spots: List<ParkingSpot>, nowMs: Long): HistoryStats {
        val cutoff = nowMs - 30 * ParkingTimes.DAY_MS
        val topFloor = spots.mapNotNull { it.floorLabel?.trim()?.takeIf { f -> f.isNotEmpty() } }
            .groupingBy { it }.eachCount()
            .maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            ?.key
        return HistoryStats(
            total = spots.size,
            last30Days = spots.count { it.savedAtMs >= cutoff },
            topFloor = topFloor,
        )
    }
}
