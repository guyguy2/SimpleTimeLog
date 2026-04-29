package com.deltatime.ui.viewmodel

import android.util.Log
import app.cash.turbine.test
import com.deltatime.data.repository.ThemePreferencesRepository
import com.deltatime.data.repository.TrackerRepository
import com.deltatime.domain.model.ThemeMode
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: TrackerRepository
    private lateinit var themeRepository: ThemePreferencesRepository
    private val trackersFlow = MutableStateFlow<List<Tracker>>(emptyList())
    private val timelineFlow = MutableStateFlow<List<TimelineDayGroup>>(emptyList())
    private val themeFlow = MutableStateFlow(ThemeMode.SYSTEM)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any<String>()) } returns 0

        repository = mockk(relaxed = true)
        themeRepository = mockk(relaxed = true)
        every { repository.getAllTrackers() } returns trackersFlow
        every { repository.getTimelineEvents() } returns timelineFlow
        every { themeRepository.themeMode } returns themeFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    private fun newViewModel() = TrackerViewModel(repository, themeRepository)

    private fun tracker(id: Long, name: String) = Tracker(
        id = id,
        name = name,
        emoji = null,
        colorHex = null,
        state = TrackerState.Idle,
        currentStartTime = null,
        lastDelta = null,
        averageDelta = null,
        totalRecords = 0,
        todayRecords = 0
    )

    @Test
    fun trackersStateFlowSurfacesRepoEmissions() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.trackers.test {
            assertEquals(emptyList<Tracker>(), awaitItem())
            val sample = listOf(tracker(1, "A"))
            trackersFlow.value = sample
            assertEquals(sample, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun timelineEventsStateFlowSurfacesRepoEmissions() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.timelineEvents.test {
            assertEquals(emptyList<TimelineDayGroup>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun themeModeReflectsRepoFlow() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.themeMode.test {
            assertEquals(ThemeMode.SYSTEM, awaitItem())
            themeFlow.value = ThemeMode.DARK
            assertEquals(ThemeMode.DARK, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun setThemeModeDelegatesToRepository() = runTest(testDispatcher) {
        coEvery { themeRepository.setThemeMode(ThemeMode.DARK) } returns Unit
        val vm = newViewModel()
        vm.setThemeMode(ThemeMode.DARK)
        advanceUntilIdle()
        coVerify { themeRepository.setThemeMode(ThemeMode.DARK) }
    }

    @Test
    fun createTrackerEmitsCreatedSnackbar() = runTest(testDispatcher) {
        coEvery { repository.createTracker("Run", null, null) } returns 1L
        val vm = newViewModel()
        vm.userMessage.test {
            vm.createTracker("Run")
            advanceUntilIdle()
            assertEquals("Created \"Run\"", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun createAndStartEmitsCombinedSnackbar() = runTest(testDispatcher) {
        coEvery { repository.createTracker("Run", "🏃", "#FF0000") } returns 7L
        coEvery { repository.startTracker(7L) } returns 100L
        val vm = newViewModel()
        vm.userMessage.test {
            vm.createAndStart("Run", "🏃", "#FF0000")
            advanceUntilIdle()
            assertEquals("Created and started \"Run\"", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repository.startTracker(7L) }
    }

    @Test
    fun toggleTrackerForwardsToRepository() = runTest(testDispatcher) {
        coEvery { repository.toggleTracker(3L) } returns Unit
        val vm = newViewModel()
        vm.toggleTracker(3L)
        advanceUntilIdle()
        coVerify { repository.toggleTracker(3L) }
    }

    @Test
    fun stopAllReportsAffectedRowCount() = runTest(testDispatcher) {
        coEvery { repository.stopAllRunning() } returns 4
        val vm = newViewModel()
        vm.userMessage.test {
            vm.stopAll()
            advanceUntilIdle()
            assertEquals("Stopped 4 tracker(s)", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteRecordEmitsRecordDeleted() = runTest(testDispatcher) {
        coEvery { repository.deleteRecord(11L) } returns Unit
        val vm = newViewModel()
        vm.userMessage.test {
            vm.deleteRecord(11L)
            advanceUntilIdle()
            assertEquals("Record deleted", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun addNoteEmitsSnackbar() = runTest(testDispatcher) {
        coEvery { repository.updateLastRecordNote(2L, "x") } returns Unit
        val vm = newViewModel()
        vm.userMessage.test {
            vm.addNoteToLastRecord(2L, "x")
            advanceUntilIdle()
            assertEquals("Note added", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteTrackerEmitsNamedSnackbar() = runTest(testDispatcher) {
        trackersFlow.value = listOf(tracker(5, "Coffee"))
        coEvery { repository.deleteTracker(5L) } returns Unit
        val vm = newViewModel()
        // Prime trackers stateflow before invoking deleteTracker
        vm.trackers.test {
            awaitItem() // initial empty
            awaitItem() // populated
            cancelAndIgnoreRemainingEvents()
        }
        vm.userMessage.test {
            vm.deleteTracker(5L)
            advanceUntilIdle()
            assertEquals("Deleted \"Coffee\"", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun archiveTrackerEmitsNamedSnackbar() = runTest(testDispatcher) {
        trackersFlow.value = listOf(tracker(9, "Sleep"))
        coEvery { repository.archiveTracker(9L) } returns Unit
        val vm = newViewModel()
        vm.trackers.test {
            awaitItem(); awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.userMessage.test {
            vm.archiveTracker(9L)
            advanceUntilIdle()
            assertEquals("Archived \"Sleep\"", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateTrackerEmitsUpdatedSnackbar() = runTest(testDispatcher) {
        coEvery { repository.updateTracker(1L, "Renamed", null, null) } returns Unit
        val vm = newViewModel()
        vm.userMessage.test {
            vm.updateTracker(1L, "Renamed", null, null)
            advanceUntilIdle()
            assertEquals("Updated \"Renamed\"", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun safeLaunchSurfacesExceptionAsSnackbar() = runTest(testDispatcher) {
        coEvery { repository.toggleTracker(any()) } throws IllegalStateException("boom")
        val vm = newViewModel()
        vm.userMessage.test {
            vm.toggleTracker(99L)
            advanceUntilIdle()
            assertEquals("Failed to toggle tracker", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun startMostRecentNoOpsWhenNoTrackers() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.startMostRecent()
        advanceUntilIdle()
        coVerify(exactly = 0) { repository.startTracker(any()) }
    }

    @Test
    fun startMostRecentStartsFirstTracker() = runTest(testDispatcher) {
        trackersFlow.value = listOf(tracker(7, "First"), tracker(8, "Second"))
        coEvery { repository.startTracker(7L) } returns 100L
        val vm = newViewModel()
        vm.trackers.test {
            awaitItem(); awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.startMostRecent()
        advanceUntilIdle()
        coVerify { repository.startTracker(7L) }
    }

    @Test
    fun getRecordsForTrackerCachesByTrackerId() {
        every { repository.getRecordsForTracker(any()) } returns flowOf(emptyList())
        val vm = newViewModel()
        val first = vm.getRecordsForTracker(1L)
        val second = vm.getRecordsForTracker(1L)
        val third = vm.getRecordsForTracker(2L)
        assertSame(first, second)
        assert(first !== third)
    }
}
