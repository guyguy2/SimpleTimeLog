package com.happypuppy.simpletimelog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import app.cash.turbine.test
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerViewMode
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ThemePreferencesRepositoryTest {

    @Test
    fun userPreferencesFallsBackToDefaultsOnIOException() = runTest {
        val dataStore = mockk<DataStore<Preferences>>()
        every { dataStore.data } returns flow {
            throw IOException("Simulated disk error")
        }

        val repo = ThemePreferencesRepository(dataStore)
        repo.userPreferences.test {
            val prefs = awaitItem()
            assertEquals(ThemeMode.SYSTEM, prefs.themeMode)
            assertEquals(true, prefs.dynamicColor)
            assertEquals(true, prefs.hapticsEnabled)
            assertEquals(TrackerViewMode.CARDS, prefs.trackerViewMode)
            assertEquals(TrackerSortOrder.MANUAL, prefs.sortOrder)
            assertEquals(TimeFormatPreference.SYSTEM, prefs.timeFormat)
            awaitComplete()
        }
    }

    @Test
    fun userPreferencesRethrowsNonIoExceptions() = runTest {
        val dataStore = mockk<DataStore<Preferences>>()
        every { dataStore.data } returns flow {
            throw IllegalStateException("Unexpected failure")
        }

        val repo = ThemePreferencesRepository(dataStore)
        repo.userPreferences.test {
            val error = awaitError()
            assertTrue(error is IllegalStateException)
        }
    }

    @Test
    fun userPreferencesEmitsDefaultsForEmptyPreferences() = runTest {
        val dataStore = mockk<DataStore<Preferences>>()
        every { dataStore.data } returns flowOf(emptyPreferences())

        val repo = ThemePreferencesRepository(dataStore)
        repo.userPreferences.test {
            assertEquals(UserPreferences(), awaitItem())
            awaitComplete()
        }
    }
}
