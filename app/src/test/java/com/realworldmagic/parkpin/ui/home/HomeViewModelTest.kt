package com.realworldmagic.parkpin.ui.home

import android.app.AlarmManager
import android.content.Context
import android.os.Looper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.realworldmagic.parkpin.ParkPinApp
import com.realworldmagic.parkpin.domain.GeoPoint
import com.realworldmagic.parkpin.domain.LocationFix
import com.realworldmagic.parkpin.location.LocationProvider
import com.realworldmagic.parkpin.testutil.TestSpots.spot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {
    private object GoodFixProvider : LocationProvider {
        override fun locationUpdates(intervalMs: Long): Flow<LocationFix> =
            flowOf(LocationFix(GeoPoint(51.5, -0.12), 5f, timeMs = System.currentTimeMillis()))
        override suspend fun currentFix(timeoutMs: Long): LocationFix? = null
    }

    private object NoFixProvider : LocationProvider {
        override fun locationUpdates(intervalMs: Long): Flow<LocationFix> = emptyFlow()
        override suspend fun currentFix(timeoutMs: Long): LocationFix? = null
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    @Test
    fun noFix_offersToSaveWithoutGps_andKeepsOldSpotUntilConfirmed() {
        val app = ApplicationProvider.getApplicationContext<ParkPinApp>()
        val config = Configuration.Builder().setMinimumLoggingLevel(Log.DEBUG).setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, config)
        val repository = app.container.parkingRepository
        val oldId = runBlocking { repository.saveNewSpot(spot(savedAtMs = 1_000)) }
        val vm = HomeViewModel(repository, app.container.settingsRepository, NoFixProvider, app.container.meterReminderScheduler)

        vm.saveSpotHere()
        waitUntil { vm.capture.value.offerSaveWithoutGps && !vm.capture.value.capturing }
        assertTrue(vm.capture.value.offerSaveWithoutGps)
        assertEquals(0, vm.capture.value.savedEvent)
        assertTrue(runBlocking { repository.getSpot(oldId)!!.isActive })

        vm.saveWithoutGps()
        waitUntil { vm.capture.value.savedEvent > 0 }
        val saved = runBlocking { repository.observeActiveSpot().first()!! }
        assertFalse(vm.capture.value.offerSaveWithoutGps)
        assertFalse(saved.hasLocation)
        assertFalse(runBlocking { repository.getSpot(oldId)!!.isActive })
    }

    @Test
    fun savingNewSpot_cancelsPreviousSpotsMeterAlarm() {
        val app = ApplicationProvider.getApplicationContext<ParkPinApp>()
        val config = Configuration.Builder().setMinimumLoggingLevel(Log.DEBUG).setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, config)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val alarms = shadowOf(app.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
        val repository = app.container.parkingRepository
        val scheduler = app.container.meterReminderScheduler
        val expires = System.currentTimeMillis() + 60 * 60_000L
        val oldId = runBlocking { repository.saveNewSpot(spot(savedAtMs = 1_000, meterExpiresAtMs = expires)) }
        scheduler.schedule(oldId, expires, 10)
        assertEquals(1, alarms.scheduledAlarms.size)

        val vm = HomeViewModel(repository, app.container.settingsRepository, GoodFixProvider, scheduler)
        vm.saveSpotHere()
        waitUntil { vm.capture.value.savedEvent > 0 }

        assertEquals(1, vm.capture.value.savedEvent)
        assertFalse(runBlocking { repository.getSpot(oldId)!!.isActive })
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }
}
