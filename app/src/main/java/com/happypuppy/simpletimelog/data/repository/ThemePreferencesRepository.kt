package com.happypuppy.simpletimelog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val trackerViewMode: TrackerViewMode = TrackerViewMode.CARDS,
    val sortOrder: TrackerSortOrder = TrackerSortOrder.MANUAL,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.SYSTEM,
)

@Singleton
class ThemePreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val hapticsEnabledKey = booleanPreferencesKey("haptics_enabled")
    private val trackerViewModeKey = stringPreferencesKey("tracker_view_mode")
    private val sortOrderKey = stringPreferencesKey("sort_order")
    private val timeFormatKey = stringPreferencesKey("time_format")

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
        UserPreferences(
            themeMode = parseEnum(prefs[themeModeKey], ThemeMode.SYSTEM),
            dynamicColor = prefs[dynamicColorKey] ?: true,
            hapticsEnabled = prefs[hapticsEnabledKey] ?: true,
            trackerViewMode = parseEnum(prefs[trackerViewModeKey], TrackerViewMode.CARDS),
            sortOrder = parseEnum(prefs[sortOrderKey], TrackerSortOrder.MANUAL),
            timeFormat = parseEnum(prefs[timeFormatKey], TimeFormatPreference.SYSTEM),
        )
    }

    val themeMode: Flow<ThemeMode> = userPreferences.map { it.themeMode }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[hapticsEnabledKey] = enabled }
    }

    suspend fun setTrackerViewMode(mode: TrackerViewMode) {
        dataStore.edit { it[trackerViewModeKey] = mode.name }
    }

    suspend fun setSortOrder(order: TrackerSortOrder) {
        dataStore.edit { it[sortOrderKey] = order.name }
    }

    suspend fun setTimeFormat(format: TimeFormatPreference) {
        dataStore.edit { it[timeFormatKey] = format.name }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }
}
