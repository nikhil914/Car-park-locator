package com.realworldmagic.parkpin

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.realworldmagic.parkpin.data.ThemeMode
import com.realworldmagic.parkpin.domain.GeoPoint
import com.realworldmagic.parkpin.domain.ParkingSpot
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Captures Google Play store screenshots on a real emulator. Not part of the normal test run:
 * it only runs when the instrumentation argument `storeScreenshots=true` is passed
 * (see .github/workflows/store-screenshots.yml). Images go to the app's external files dir,
 * `/sdcard/Android/data/com.realworldmagic.parkpin/files/store-screenshots/`, for `adb pull`.
 *
 * The emulator's GPS is set by the workflow to a point ~70 m from the seeded car (a car park
 * near Trafalgar Square, London), so Home, Guide and Map show real distance and direction.
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class StoreScreenshotsTest {

    @get:Rule
    val permissions: GrantPermissionRule = if (Build.VERSION.SDK_INT >= 33) {
        GrantPermissionRule.grant(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    } else {
        GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val app get() = instrumentation.targetContext.applicationContext as ParkPinApp
    private lateinit var outDir: File

    @Before
    fun setUp() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("storeScreenshots") == "true")
        outDir = File(app.getExternalFilesDir(null), "store-screenshots").apply {
            deleteRecursively()
            mkdirs()
        }
        seed()
    }

    @Test
    fun captureStoreScreenshots() {
        ActivityScenario.launch(MainActivity::class.java).use {
            settle(5_000)
            shot("01-home")

            clickText("Guide me back")
            // Wait for the emulator's fake GPS fix to reach the guide (slower on some images).
            device.wait(Until.gone(By.textContains("Waiting for GPS")), 45_000)
            settle(4_000)
            shot("02-guide")
            device.pressBack()
            settle(1_500)

            clickText("Map")
            settle(12_000) // tiles from OpenFreeMap
            shot("03-map")

            clickText("History")
            settle(2_500)
            shot("04-history")

            clickText("Settings")
            settle(2_000)
            shot("05-settings")
        }
    }

    private fun seed() = runBlocking {
        val c = app.container
        c.settingsRepository.setOnboardingDone(true)
        c.settingsRepository.setThemeMode(ThemeMode.LIGHT)
        c.parkingRepository.deleteAll()
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 24 * hour
        // Older spots first (saveNewSpot makes the latest one active).
        listOf(
            ParkingSpot(point = GeoPoint(51.5033, -0.1196), accuracyM = 6f, savedAtMs = now - 3 * day, note = "Near the river, bay 14", isActive = false),
            ParkingSpot(point = GeoPoint(51.5145, -0.1426), accuracyM = 9f, savedAtMs = now - 2 * day - 5 * hour, note = "Level 3, blue zone", floorLabel = "3", isActive = false),
            ParkingSpot(point = GeoPoint(51.5007, -0.1246), accuracyM = 5f, savedAtMs = now - day - 2 * hour, note = "Street parking, outside the café", isActive = false),
        ).forEach { c.parkingRepository.saveNewSpot(it) }
        c.parkingRepository.saveNewSpot(
            ParkingSpot(
                point = GeoPoint(51.50780, -0.12750),
                accuracyM = 4f,
                savedAtMs = now - 25 * 60_000L,
                note = "Level P2, row C, next to the lifts",
                floorLabel = "P2",
                meterExpiresAtMs = now + 95 * 60_000L,
            ),
        )
    }

    private fun clickText(text: String) {
        val obj = device.wait(Until.findObject(By.text(text)), 5_000)
            ?: error("No view with text \"$text\" on screen")
        obj.click()
    }

    private fun settle(ms: Long) {
        device.waitForIdle()
        SystemClock.sleep(ms)
    }

    private fun shot(name: String) {
        val bitmap: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot failed: $name")
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
