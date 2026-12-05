package com.realworldmagic.parkpin.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.realworldmagic.parkpin.data.AppSettings
import com.realworldmagic.parkpin.data.ParkingRepository
import com.realworldmagic.parkpin.data.SettingsRepository
import com.realworldmagic.parkpin.data.ThemeMode
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.quicksave.WidgetUpdater
import com.realworldmagic.parkpin.reminders.MeterReminderScheduler
import com.realworldmagic.parkpin.ui.util.parkPinContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: ParkingRepository,
    private val reminderScheduler: MeterReminderScheduler,
    /** Refreshes home-screen widgets and the Quick Settings tile after spots change. */
    private val onSpotsChanged: () -> Unit = {},
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setUseMetric(v: Boolean) {
        viewModelScope.launch { settingsRepository.setUseMetric(v) }
    }
    fun setLeadMinutes(v: Int) {
        viewModelScope.launch {
            settingsRepository.setMeterReminderLeadMinutes(v)
            // A pending reminder for the active spot follows the new lead time.
            val spot = repository.observeActiveSpot().first()
            val expires = spot?.meterExpiresAtMs
            if (spot != null && expires != null && expires > System.currentTimeMillis()) {
                reminderScheduler.schedule(spot.id, expires, v)
            }
        }
    }
    fun setArEnabled(v: Boolean) {
        viewModelScope.launch { settingsRepository.setArEnabled(v) }
    }
    fun setThemeMode(v: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(v) }
    }
    fun setDynamicColor(v: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(v) }
    }
    /** Shows the first-run intro again (MainActivity switches to it when the flag clears). */
    fun replayIntro() {
        viewModelScope.launch { settingsRepository.setOnboardingDone(false) }
    }
    /** Hands the full history to [onReady] for export; empty list when there is nothing saved. */
    fun loadHistoryForExport(onReady: (List<ParkingSpot>) -> Unit) {
        viewModelScope.launch { onReady(repository.observeHistory().first()) }
    }
    fun setKeepScreenOn(v: Boolean) {
        viewModelScope.launch { settingsRepository.setKeepScreenOn(v) }
    }

    /** Deletes every saved spot (active included) and cancels their reminders. */
    fun deleteAllHistory(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.observeHistory().first().size
            reminderScheduler.cancelAll()
            repository.deleteAll()
            onSpotsChanged()
            onDone(count)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                val c = parkPinContainer()
                SettingsViewModel(c.settingsRepository, c.parkingRepository, c.meterReminderScheduler) {
                    WidgetUpdater.refreshAll(app)
                }
            }
        }
    }
}
