package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import com.example.domain.model.VolumeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aquaDataStore: DataStore<Preferences> by preferencesDataStore(name = "aquatrack_prefs")

class PreferencesDataStore(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val DAILY_GOAL_ML = intPreferencesKey("daily_goal_ml")
        val PREFERRED_UNIT = stringPreferencesKey("preferred_unit")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_PAUSED = booleanPreferencesKey("reminder_paused")
        val REMINDER_START_TIME = stringPreferencesKey("reminder_start_time")
        val REMINDER_END_TIME = stringPreferencesKey("reminder_end_time")
        val REMINDER_INTERVAL_MIN = intPreferencesKey("reminder_interval_min")
        val WAKE_UP_TIME = stringPreferencesKey("wake_up_time")
        val SLEEP_TIME = stringPreferencesKey("sleep_time")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val GUEST_MODE_ACTIVE = booleanPreferencesKey("guest_mode_active")
    }

    val userSettingsFlow: Flow<UserSettings> = context.aquaDataStore.data.map { prefs ->
        val unitName = prefs[Keys.PREFERRED_UNIT] ?: VolumeUnit.ML.name
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Hydration Friend",
            dailyGoalMl = (prefs[Keys.DAILY_GOAL_ML] ?: 2200).coerceIn(500, 10000),
            preferredUnit = VolumeUnit.entries.firstOrNull { it.name == unitName } ?: VolumeUnit.ML,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            reminderPaused = prefs[Keys.REMINDER_PAUSED] ?: false,
            reminderStartTime = prefs[Keys.REMINDER_START_TIME] ?: "08:00",
            reminderEndTime = prefs[Keys.REMINDER_END_TIME] ?: "21:00",
            reminderIntervalMinutes = (prefs[Keys.REMINDER_INTERVAL_MIN] ?: 90).coerceIn(15, 360),
            wakeUpTime = prefs[Keys.WAKE_UP_TIME] ?: "07:00",
            sleepTime = prefs[Keys.SLEEP_TIME] ?: "22:30",
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM,
            weatherCity = prefs[Keys.WEATHER_CITY] ?: ""
        )
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.aquaDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val guestModeActiveFlow: Flow<Boolean> = context.aquaDataStore.data.map { prefs ->
        prefs[Keys.GUEST_MODE_ACTIVE] ?: false
    }

    suspend fun saveUserSettings(settings: UserSettings) {
        context.aquaDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName.trim().ifBlank { "Hydration Friend" }.take(60)
            prefs[Keys.DAILY_GOAL_ML] = settings.dailyGoalMl.coerceIn(500, 10000)
            prefs[Keys.PREFERRED_UNIT] = settings.preferredUnit.name
            prefs[Keys.REMINDER_ENABLED] = settings.reminderEnabled
            prefs[Keys.REMINDER_PAUSED] = settings.reminderPaused
            prefs[Keys.REMINDER_START_TIME] = settings.reminderStartTime
            prefs[Keys.REMINDER_END_TIME] = settings.reminderEndTime
            prefs[Keys.REMINDER_INTERVAL_MIN] = settings.reminderIntervalMinutes.coerceIn(15, 360)
            prefs[Keys.WAKE_UP_TIME] = settings.wakeUpTime
            prefs[Keys.SLEEP_TIME] = settings.sleepTime
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.WEATHER_CITY] = settings.weatherCity.trim().take(80)
        }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.aquaDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = done
        }
    }

    suspend fun setGuestModeActive(active: Boolean) {
        context.aquaDataStore.edit { prefs ->
            prefs[Keys.GUEST_MODE_ACTIVE] = active
        }
    }

    suspend fun resetPreferences() {
        context.aquaDataStore.edit { prefs ->
            val keepOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false
            val keepGuest = prefs[Keys.GUEST_MODE_ACTIVE] ?: false
            prefs.clear()
            prefs[Keys.ONBOARDING_DONE] = keepOnboarding
            prefs[Keys.GUEST_MODE_ACTIVE] = keepGuest
        }
    }
}
