package com.realworldmagic.parkpin.domain

data class ParkingSpot(
    val id: Long = 0,
    val point: GeoPoint,
    val accuracyM: Float,
    val altitudeM: Double? = null,
    val savedAtMs: Long,
    val note: String = "",          // e.g. "Level P2, row C"
    val floorLabel: String? = null,
    val photoUri: String? = null,   // content:// or file path in app storage
    val meterExpiresAtMs: Long? = null,
    val isActive: Boolean = true,   // only one active at a time
    val address: String? = null,    // optional reverse-geocode when online
    /** Barometric pressure (hPa) at save time, if a barometer exists. Used for floor estimate. */
    val pressureHpa: Float? = null,
) {
    /** False for a spot saved without GPS: it has a floor, note or photo but nothing to guide to. */
    val hasLocation: Boolean get() = point.isValid

    /** The pin was set on the map, so there is no GPS accuracy to show. */
    val placedByHand: Boolean get() = hasLocation && accuracyM == PLACED_BY_HAND_ACCURACY_M

    /** Same spot with the pin moved to [newPoint] by the user. */
    fun movedTo(newPoint: GeoPoint): ParkingSpot =
        copy(point = newPoint, accuracyM = PLACED_BY_HAND_ACCURACY_M, address = null)

    companion object {
        const val PLACED_BY_HAND_ACCURACY_M = 0f

        /** Lowest accuracy stored for a GPS fix, so that 0 always means "placed by hand". */
        const val MIN_GPS_ACCURACY_M = 1f
    }
}
