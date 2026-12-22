package com.realworldmagic.parkpin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.realworldmagic.parkpin.data.AppSettings
import com.realworldmagic.parkpin.data.ParkingRepository
import com.realworldmagic.parkpin.data.SettingsRepository
import com.realworldmagic.parkpin.domain.GeoPoint
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.domain.reparkCopy
import com.realworldmagic.parkpin.location.LocationProvider
import com.realworldmagic.parkpin.location.captureBestFix
import com.realworldmagic.parkpin.quicksave.WidgetUpdater
import com.realworldmagic.parkpin.reminders.MeterReminderScheduler
import com.realworldmagic.parkpin.sensors.BarometerSensor
import com.realworldmagic.parkpin.ui.util.parkPinContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CaptureUiState(
    val capturing: Boolean = false,
    val liveAccuracyM: Float? = null,
    val lastSaveApproximate: Boolean = false,
    /** The last saved fix came from a mock location provider. */
    val lastSaveMock: Boolean = false,
    val message: String? = null,
    /** No position was found: ask whether to save the floor, note and photo anyway. */
    val offerSaveWithoutGps: Boolean = false,
    /** Incremented on each successful save so the UI can fire a one-shot haptic. */
    val savedEvent: Int = 0,
)

class HomeViewModel(
    private val repository: ParkingRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
    private val reminderScheduler: MeterReminderScheduler,
    /** Refreshes home-screen widgets and the Quick Settings tile after the active spot changes. */
    private val onSpotsChanged: () -> Unit = {},
    private val barometer: BarometerSensor? = null,
) : ViewModel() {

    val activeSpot: StateFlow<ParkingSpot?> = repository.observeActiveSpot()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    /** Most recent spot of any state (the active one, or the last one found). */
    val lastSpot: StateFlow<ParkingSpot?> = repository.observeHistory()
        .map { list -> list.maxByOrNull { it.savedAtMs } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val savedCount: StateFlow<Int> = repository.observeHistory()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _capture = MutableStateFlow(CaptureUiState())
    val capture: StateFlow<CaptureUiState> = _capture.asStateFlow()

    private var captureJob: Job? = null

    fun saveSpotHere() {
        if (_capture.value.capturing) return
        captureJob = viewModelScope.launch {
            _capture.update { it.copy(capturing = true, liveAccuracyM = null, message = null, lastSaveMock = false) }
            // Live accuracy readout while the best-fix capture runs.
            val liveJob = launch {
                locationProvider.locationUpdates(1000L)
                    .catch { }
                    .collect { fix -> _capture.update { s -> s.copy(liveAccuracyM = fix.accuracyM) } }
            }
            val pressure = async { readPressure() }
            try {
                val result = captureBestFix(locationProvider)
                val fix = result.fix
                if (fix == null) {
                    pressure.cancel()
                    _capture.update { it.copy(offerSaveWithoutGps = true) }
                } else {
                    store(
                        ParkingSpot(
                            point = fix.point,
                            accuracyM = fix.accuracyM.coerceAtLeast(ParkingSpot.MIN_GPS_ACCURACY_M),
                            altitudeM = fix.altitudeM,
                            savedAtMs = System.currentTimeMillis(),
                            pressureHpa = pressure.await(),
                        )
                    )
                    _capture.update {
                        it.copy(
                            lastSaveApproximate = result.approximate,
                            lastSaveMock = result.isMock,
                            liveAccuracyM = fix.accuracyM,
                            savedEvent = it.savedEvent + 1,
                            message = if (result.approximate) "Saved approximate location (weak GPS)." else "Parking spot saved!",
                        )
                    }
                }
            } catch (e: SecurityException) {
                _capture.update { it.copy(message = "Location permission is required.") }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _capture.update { it.copy(message = "Saving failed: ${e.message ?: "unknown error"}") }
            } finally {
                liveJob.cancel()
                pressure.cancel()
                _capture.update { it.copy(capturing = false) }
            }
        }
    }

    /** Keeps the time, floor, note, photo and meter when there is no position to save. */
    fun saveWithoutGps() {
        if (_capture.value.capturing) return
        _capture.update { it.copy(capturing = true, offerSaveWithoutGps = false, message = null) }
        captureJob = viewModelScope.launch {
            try {
                store(
                    ParkingSpot(
                        point = GeoPoint.UNKNOWN,
                        accuracyM = ParkingSpot.PLACED_BY_HAND_ACCURACY_M,
                        savedAtMs = System.currentTimeMillis(),
                        pressureHpa = readPressure(),
                    )
                )
                _capture.update {
                    it.copy(
                        lastSaveApproximate = false,
                        lastSaveMock = false,
                        liveAccuracyM = null,
                        savedEvent = it.savedEvent + 1,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _capture.update { it.copy(message = "Saving failed: ${e.message ?: "unknown error"}") }
            } finally {
                _capture.update { it.copy(capturing = false) }
            }
        }
    }

    fun offerSaveWithoutGps() = _capture.update { it.copy(offerSaveWithoutGps = true) }

    fun dismissSaveWithoutGps() = _capture.update { it.copy(offerSaveWithoutGps = false) }

    /** Null without a barometer; used later for the "car is ~N floors below you" hint in garages. */
    private suspend fun readPressure(): Float? = try {
        barometer?.currentPressureHpa()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private suspend fun store(spot: ParkingSpot) {
        val previous = repository.observeActiveSpot().first()
        repository.saveNewSpot(spot)
        previous?.let { if (it.meterExpiresAtMs != null) reminderScheduler.cancel(it.id) }
        onSpotsChanged()
    }

    fun dismissUnusedAppTip() {
        viewModelScope.launch { settingsRepository.setUnusedAppTipDismissed(true) }
    }

    fun cancelCapture() {
        captureJob?.cancel()
    }

    fun foundMyCar() {
        val spot = activeSpot.value
        viewModelScope.launch {
            spot?.let { if (it.meterExpiresAtMs != null) reminderScheduler.cancel(it.id) }
            repository.clearActive()
            onSpotsChanged()
            _capture.update { it.copy(message = "Glad you found it!") }
        }
    }

    /**
     * Applies the "Add details" sheet to the active spot. [meterMinutes] null leaves the meter
     * unchanged, 0 clears it.
     */
    fun saveQuickDetails(floor: String, note: String, meterMinutes: Int?) {
        viewModelScope.launch {
            val spot = repository.observeActiveSpot().first() ?: return@launch
            val expires = when (meterMinutes) {
                null -> spot.meterExpiresAtMs
                0 -> null
                else -> System.currentTimeMillis() + meterMinutes * 60_000L
            }
            val updated = spot.copy(
                floorLabel = floor.trim().ifBlank { null },
                note = note.trim(),
                meterExpiresAtMs = expires,
            )
            repository.update(updated)
            if (expires != null && expires > System.currentTimeMillis()) {
                reminderScheduler.schedule(spot.id, expires, settings.value.meterReminderLeadMinutes)
            } else if (spot.meterExpiresAtMs != null) {
                reminderScheduler.cancel(spot.id)
            }
            onSpotsChanged()
            _capture.update { it.copy(message = "Details saved") }
        }
    }

    /** "Park here again": makes a fresh active spot at a past location (e.g. a regular garage). */
    fun reparkAt(spot: ParkingSpot) {
        viewModelScope.launch {
            activeSpot.value?.let { if (it.meterExpiresAtMs != null) reminderScheduler.cancel(it.id) }
            repository.saveNewSpot(spot.reparkCopy(System.currentTimeMillis()))
            onSpotsChanged()
            _capture.update { it.copy(message = "Saved at your previous spot", savedEvent = it.savedEvent + 1) }
        }
    }

    fun messageShown() = _capture.update { it.copy(message = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                val c = parkPinContainer()
                HomeViewModel(
                    c.parkingRepository, c.settingsRepository, c.locationProvider, c.meterReminderScheduler,
                    onSpotsChanged = { WidgetUpdater.refreshAll(app) },
                    barometer = c.barometerSensor,
                )
            }
        }
    }
}
