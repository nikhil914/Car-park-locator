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
        val deadline = System.currentTimeMillis() + 5_000
        while (vm.capture.value.savedEvent == 0 && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }

        assertEquals(1, vm.capture.value.savedEvent)
        assertFalse(runBlocking { repository.getSpot(oldId)!!.isActive })
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }
}
