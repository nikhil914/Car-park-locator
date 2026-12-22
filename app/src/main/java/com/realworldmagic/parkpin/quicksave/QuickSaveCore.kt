package com.realworldmagic.parkpin.quicksave

import android.content.Context
import com.realworldmagic.parkpin.ParkPinApp
import com.realworldmagic.parkpin.domain.LateSave
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.location.captureBestFix
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/** Outcome of one quick-save attempt. */
sealed interface QuickSaveOutcome {
    data class Saved(
        val spotId: Long,
        val accuracyM: Float,
        val approximate: Boolean,
        /** The saved fix came from a mock location provider. */
        val isMock: Boolean = false,
        /** Set when the user tapped long after leaving the car: the pin may not be at the car. */
        val leftCarAtMs: Long? = null,
    ) : QuickSaveOutcome
    data object NoFix : QuickSaveOutcome
    data object NoPermission : QuickSaveOutcome
}

/** Shared capture-and-persist logic used by [QuickSaveService] and [QuickSaveWorker]. */
internal object QuickSaveCore {
    /** [disconnectedAtMs] is when the car's Bluetooth disconnected, for saves from that prompt. */
    suspend fun captureAndSave(
        context: Context,
        disconnectedAtMs: Long? = null,
    ): QuickSaveOutcome = coroutineScope {
        val leftCarAtMs = LateSave.leftCarAt(disconnectedAtMs, System.currentTimeMillis())
        val app = context.applicationContext
        if (!QuickSavePermissions.hasLocation(app)) return@coroutineScope QuickSaveOutcome.NoPermission
        val container = (app as ParkPinApp).container
        // Barometer reading in parallel with the GPS fix (null without a barometer), like the
        // in-app save, so quick-saved spots also get the "car is ~N floors below you" hint.
        val pressure = async {
            try {
                container.barometerSensor.currentPressureHpa()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
        val result = captureBestFix(container.locationProvider)
        val fix = result.fix
        if (fix == null) {
            pressure.cancel()
            return@coroutineScope QuickSaveOutcome.NoFix
        }
        val spot = ParkingSpot(
            point = fix.point,
            accuracyM = fix.accuracyM.coerceAtLeast(ParkingSpot.MIN_GPS_ACCURACY_M),
            altitudeM = fix.altitudeM,
            savedAtMs = leftCarAtMs ?: System.currentTimeMillis(),
            isActive = true,
            // Air pressure here says nothing about the car's floor once the user has walked off.
            pressureHpa = pressure.await().takeIf { leftCarAtMs == null },
        )
        val previous = container.parkingRepository.observeActiveSpot().first()
        val id = container.parkingRepository.saveNewSpot(spot)
        // The old spot's meter alarm would otherwise keep showing in the status bar.
        previous?.let { if (it.meterExpiresAtMs != null) container.meterReminderScheduler.cancel(it.id) }
        QuickSaveOutcome.Saved(id, fix.accuracyM, result.approximate, result.isMock, leftCarAtMs)
    }

    /** Posts the matching result notification and refreshes widgets + tile. */
    suspend fun publish(context: Context, outcome: QuickSaveOutcome, disconnectedAtMs: Long? = null) {
        when (outcome) {
            is QuickSaveOutcome.Saved ->
                QuickSaveNotifications.postSaved(
                    context, outcome.spotId, outcome.accuracyM, outcome.approximate, outcome.isMock,
                    outcome.leftCarAtMs,
                )
            QuickSaveOutcome.NoFix -> QuickSaveNotifications.postFailed(context, disconnectedAtMs)
            QuickSaveOutcome.NoPermission -> QuickSaveNotifications.postPermissionNeeded(context)
        }
        if (outcome is QuickSaveOutcome.Saved) {
            QuickSaveNotifications.cancel(context, QuickSaveNotifications.ID_PROMPT)
            WidgetUpdater.refreshAllNow(context)
        }
    }
}
