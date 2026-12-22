package com.realworldmagic.parkpin.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Locale

data class AppSettings(
    val useMetric: Boolean = true,
    val meterReminderLeadMinutes: Int = 10,
    val arEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Material You wallpaper colors (API 31+). Off by default so the ParkPin palette shows. */
    val dynamicColor: Boolean = false,
    /** First-run intro finished or skipped. */
    val onboardingDone: Boolean = false,
    /** The Home card about Android pausing unused apps was dismissed. */
    val unusedAppTipDismissed: Boolean = false,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore
    private val defaultMetric = defaultUseMetric()

    val settings: Flow<AppSettings> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            AppSettings(
                useMetric = p[KEY_USE_METRIC] ?: defaultMetric,
                meterReminderLeadMinutes = p[KEY_LEAD_MINUTES] ?: DEFAULT_LEAD_MINUTES,
                arEnabled = p[KEY_AR_ENABLED] ?: true,
                keepScreenOn = p[KEY_KEEP_SCREEN_ON] ?: true,
                themeMode = p[KEY_THEME_MODE]?.let { v -> ThemeMode.entries.firstOrNull { it.name == v } } ?: ThemeMode.SYSTEM,
                dynamicColor = p[KEY_DYNAMIC_COLOR] ?: false,
                onboardingDone = p[KEY_ONBOARDING_DONE] ?: false,
                unusedAppTipDismissed = p[KEY_UNUSED_APP_TIP_DISMISSED] ?: false,
            )
        }
        .distinctUntilChanged()

    suspend fun setUseMetric(value: Boolean) {
        dataStore.edit { it[KEY_USE_METRIC] = value }
    }

    suspend fun setMeterReminderLeadMinutes(value: Int) {
        dataStore.edit { it[KEY_LEAD_MINUTES] = value.coerceIn(0, 120) }
    }

    suspend fun setArEnabled(value: Boolean) {
        dataStore.edit { it[KEY_AR_ENABLED] = value }
    }

    suspend fun setKeepScreenOn(value: Boolean) {
        dataStore.edit { it[KEY_KEEP_SCREEN_ON] = value }
    }

    suspend fun setThemeMode(value: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = value.name }
    }

    suspend fun setDynamicColor(value: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_COLOR] = value }
    }

    suspend fun setOnboardingDone(value: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_DONE] = value }
    }

    suspend fun setUnusedAppTipDismissed(value: Boolean) {
        dataStore.edit { it[KEY_UNUSED_APP_TIP_DISMISSED] = value }
    }

    companion object {
        const val DEFAULT_LEAD_MINUTES = 10
        private val KEY_USE_METRIC = booleanPreferencesKey("use_metric")
        private val KEY_LEAD_MINUTES = intPreferencesKey("meter_reminder_lead_minutes")
        private val KEY_AR_ENABLED = booleanPreferencesKey("ar_enabled")
        private val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_UNUSED_APP_TIP_DISMISSED = booleanPreferencesKey("unused_app_tip_dismissed")

        /** Imperial default only for the US, Liberia and Myanmar. */
        private fun defaultUseMetric(): Boolean =
            Locale.getDefault().country.uppercase(Locale.ROOT) !in setOf("US", "LR", "MM")
    }
}
