package com.realworldmagic.parkpin.di

import android.content.Context
import com.realworldmagic.parkpin.data.ParkingRepository
import com.realworldmagic.parkpin.data.ParkingRepositoryImpl
import com.realworldmagic.parkpin.data.SettingsRepository
import com.realworldmagic.parkpin.data.SpotPhotoStore
import com.realworldmagic.parkpin.data.db.ParkPinDatabase
import com.realworldmagic.parkpin.location.LocationProvider
import com.realworldmagic.parkpin.location.LocationProviderFactory
import com.realworldmagic.parkpin.reminders.MeterReminderScheduler
import com.realworldmagic.parkpin.sensors.BarometerSensor
import com.realworldmagic.parkpin.sensors.HeadingProvider
import com.realworldmagic.parkpin.sensors.HeadingProviderFactory
import com.realworldmagic.parkpin.sensors.StepSensor
import java.io.File

/** Manual DI. Everything is lazy so app start stays cheap. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: ParkPinDatabase by lazy { ParkPinDatabase.build(appContext) }
    val parkingRepository: ParkingRepository by lazy {
        ParkingRepositoryImpl(database.parkingDao(), SpotPhotoStore(File(appContext.filesDir, SpotPhotoStore.DIR_NAME)))
    }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val locationProvider: LocationProvider by lazy { LocationProviderFactory.create(appContext) }
    /** Fused orientation (Play Services) when available, else the rotation-vector compass. */
    val headingProvider: HeadingProvider by lazy { HeadingProviderFactory.create(appContext) }

    /** Alias kept for existing call sites. */
    val compassSensor: HeadingProvider get() = headingProvider
    val barometerSensor: BarometerSensor by lazy { BarometerSensor(appContext) }
    val stepSensor: StepSensor by lazy { StepSensor(appContext) }
    val meterReminderScheduler: MeterReminderScheduler by lazy { MeterReminderScheduler(appContext) }
}
