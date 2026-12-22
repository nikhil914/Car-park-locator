package com.realworldmagic.parkpin.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.realworldmagic.parkpin.data.AppSettings
import com.realworldmagic.parkpin.data.ParkingRepository
import com.realworldmagic.parkpin.data.SettingsRepository
import com.realworldmagic.parkpin.domain.GeoMath
import com.realworldmagic.parkpin.domain.GeoPoint
import com.realworldmagic.parkpin.domain.LocationFix
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.location.LocationProvider
import com.realworldmagic.parkpin.quicksave.WidgetUpdater
import com.realworldmagic.parkpin.ui.navigation.Routes
import com.realworldmagic.parkpin.ui.util.parkPinContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MapUiState(
    val spot: ParkingSpot? = null,
    val fix: LocationFix? = null,
    val settings: AppSettings = AppSettings(),
    val loaded: Boolean = false,
) {
    val distanceM: Double? get() = if (spot != null && spot.hasLocation && fix != null) GeoMath.distanceMeters(fix.point, spot.point) else null
}

class MapViewModel(
    private val repository: ParkingRepository,
    settingsRepository: SettingsRepository,
    locationProvider: LocationProvider,
    spotId: Long,
    locationAllowed: Boolean,
    /** Refreshes home-screen widgets and the Quick Settings tile after the pin moves. */
    private val onSpotsChanged: () -> Unit = {},
) : ViewModel() {
    private val spotFlow = if (spotId == Routes.ACTIVE_SPOT || spotId <= 0) repository.observeActiveSpot()
    else repository.observeSpot(spotId)

    private val fixFlow = (if (locationAllowed) locationProvider.locationUpdates(2000L) else kotlinx.coroutines.flow.emptyFlow<LocationFix>())
        .map<LocationFix, LocationFix?> { it }
        .onStart { emit(null) }
        .catch { emit(null) }

    val state: StateFlow<MapUiState> = combine(spotFlow, fixFlow, settingsRepository.settings) { spot, fix, settings ->
        MapUiState(spot, fix, settings, loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), MapUiState())

    /** Puts the car's pin at [point], chosen by the user on the map. */
    fun moveCar(point: GeoPoint, onDone: () -> Unit) {
        val id = state.value.spot?.id ?: return
        if (!point.isValid) return
        viewModelScope.launch {
            repository.getSpot(id)?.let { repository.update(it.movedTo(point)) }
            onSpotsChanged()
            onDone()
        }
    }

    companion object {
        fun factory(spotId: Long, locationAllowed: Boolean): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = parkPinContainer()
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                MapViewModel(
                    c.parkingRepository, c.settingsRepository, c.locationProvider, spotId, locationAllowed,
                    onSpotsChanged = { WidgetUpdater.refreshAll(app) },
                )
            }
        }
    }
}
