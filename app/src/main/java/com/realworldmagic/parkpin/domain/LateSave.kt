package com.realworldmagic.parkpin.domain

/**
 * The "Car disconnected" prompt saves the phone's position when it is tapped, not when the car was
 * left. After a few minutes on foot that is no longer where the car is.
 */
object LateSave {
    /** About 250 m of walking; below this the pin is still close to the car. */
    const val WARN_AFTER_MS = 3 * 60_000L

    /** The prompt expires after 30 minutes; anything older comes from a clock change. */
    const val MAX_AGE_MS = 60 * 60_000L

    /** Time the car was left when a tap at [tappedAtMs] is late, or null when it is not. */
    fun leftCarAt(disconnectedAtMs: Long?, tappedAtMs: Long): Long? =
        disconnectedAtMs?.takeIf { it > 0 && tappedAtMs - it in WARN_AFTER_MS..MAX_AGE_MS }
}
