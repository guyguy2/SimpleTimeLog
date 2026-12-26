package com.happypuppy.simpletimelog.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.audio.SoundCue
import com.happypuppy.simpletimelog.data.repository.DocumentStorageHelper
import com.happypuppy.simpletimelog.data.repository.ImportSummary
import com.happypuppy.simpletimelog.data.repository.ThemePreferencesRepository
import com.happypuppy.simpletimelog.data.repository.ToggleOutcome
import com.happypuppy.simpletimelog.data.repository.TrackerRepository
import com.happypuppy.simpletimelog.data.repository.UserPreferences
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.util.UiText
import com.happypuppy.simpletimelog.widget.WidgetUpdater
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: TrackerRepository
    private lateinit var themeRepository: ThemePreferencesRepository
    private lateinit var documentStorageHelper: DocumentStorageHelper
    private val widgetUpdater = object : WidgetUpdater {
        var refreshCount = 0
        override suspend fun refresh() {
            refreshCount++
        }
    }
    private val trackersFlow = MutableStateFlow<List<Tracker>>(emptyList())
    private val archivedFlow = MutableStateFlow<List<Tracker>>(emptyList())
    private val timelineFlow = MutableStateFlow<List<TimelineDayGroup>>(emptyList())
    private val currentDateFlow = MutableStateFlow(LocalDate.parse("2026-12-26"))
    private val themeFlow = MutableStateFlow(ThemeMode.SYSTEM)
    private val prefsFlow = MutableStateFlow(UserPreferences())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any<String>()) } returns 0

        repository = mockk(relaxed = true)
        themeRepository = mockk(relaxed = true)
        documentStorageHelper = mockk(relaxed = true)
        every { repository.getAllTrackers() } returns trackersFlow
        every { repository.getArchivedTrackers() } returns archivedFlow
        every { repository.getTimelineEvents() } returns timelineFlow
        every { repository.observeCurrentDate() } returns currentDateFlow
        every { themeRepository.themeMode } returns themeFlow
        every { themeRepository.userPreferences } returns prefsFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    private fun newViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        TrackerViewModel(
            repository = repository,
            themePreferencesRepository = themeRepository,
            widgetUpdater = widgetUpdater,
            documentStorageHelper = documentStorageHelper,
            savedStateHandle = savedStateHandle,
            ioDispatcher = testDispatcher,
        )

    private fun tracker(
        id: Long,
        name: String,
        sortOrder: Int = 0,
        totalRecords: Int = 0,
        mode: TrackerMode = TrackerMode.SPAN,
        isQuickLog: Boolean = false,
        state: TrackerState = TrackerState.Idle,
    ) = Tracker(
        id = id,
        name = name,
        emoji = null,
        colorHex = null,
        mode = mode,
        sortOrder = sortOrder,
        isQuickLog = isQuickLog,
        state = state,
        currentStartTime = (state as? TrackerState.Running)?.since,
        lastDelta = null,
        averageDelta = null,
        totalRecords = totalRecords,
        todayRecords = 0,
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
    fun trackersSortByNameWhenSortOrderChanges() = runTest(testDispatcher) {
        val vm = newViewModel()
        trackersFlow.value = listOf(
            tracker(1, "Zebra", sortOrder = 0),
            tracker(2, "Alpha", sortOrder = 1),
        )
        vm.trackers.test {
            assertEquals(emptyList<Tracker>(), awaitItem())
            assertEquals(listOf("Zebra", "Alpha"), awaitItem().map { it.name })
            prefsFlow.value = prefsFlow.value.copy(sortOrder = TrackerSortOrder.NAME)
            assertEquals(listOf("Alpha", "Zebra"), awaitItem().map { it.name })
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
    fun currentDateStateFlowTracksRepositoryUpdates() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.currentDate.test {
            awaitItem()
            val nextDay = LocalDate.parse("2026-12-27")
            currentDateFlow.value = nextDay
            assertEquals(nextDay, awaitItem())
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
        coEvery { repository.createTracker("Run", null, null, TrackerMode.SPAN) } returns 1L
        val vm = newViewModel()
        vm.userMessage.test {
            vm.createTracker("Run")
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_created, listOf("Run")), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun createAndStartEmitsCombinedSnackbar() = runTest(testDispatcher) {
        coEvery { repository.createTracker("Run", "\uD83C\uDFC3", "#FF0000", TrackerMode.SPAN) } returns 7L
        coEvery { repository.startTracker(7L) } returns 100L
        val vm = newViewModel()
        vm.userMessage.test {
            vm.createAndStart("Run", "\uD83C\uDFC3", "#FF0000")
            advanceUntilIdle()
            assertEquals(
                UiText.StringResource(R.string.msg_created_started, listOf("Run")),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repository.startTracker(7L) }
    }

    @Test
    fun toggleTrackerForwardsToRepositoryAndEmitsStartCue() = runTest(testDispatcher) {
        coEvery { repository.toggleTracker(3L) } returns ToggleOutcome.STARTED
        val vm = newViewModel()
        vm.soundCues.test {
            vm.toggleTracker(3L)
            advanceUntilIdle()
            assertEquals(SoundCue.START, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repository.toggleTracker(3L) }
    }

    @Test
    fun toggleInstantTrackerEmitsStampedSnackbarAndStampCue() = runTest(testDispatcher) {
        trackersFlow.value = listOf(tracker(3L, "Water", mode = TrackerMode.INSTANT))
        coEvery { repository.toggleTracker(3L) } returns ToggleOutcome.STAMPED
        val vm = newViewModel()
        vm.trackers.test {
            awaitItem()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.soundCues.test {
            vm.userMessage.test {
                vm.toggleTracker(3L)
                advanceUntilIdle()
                assertEquals(UiText.StringResource(R.string.msg_stamped, listOf("Water")), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(SoundCue.STAMP, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun stopAllReportsAffectedRowCount() = runTest(testDispatcher) {
        coEvery { repository.stopAllRunning() } returns 4
        val vm = newViewModel()
        vm.userMessage.test {
            vm.stopAll()
            advanceUntilIdle()
            assertEquals(UiText.PluralResource(R.plurals.msg_stopped_many, 4), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun addManualRecordEmitsEntryLogged() = runTest(testDispatcher) {
        coEvery { repository.addManualRecord(1L, 1000L, 5000L, "morning") } returns 42L
        val vm = newViewModel()
        vm.userMessage.test {
            vm.addManualRecord(1L, 1000L, 5000L, "morning")
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_record_added), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateRecordEmitsRecordUpdated() = runTest(testDispatcher) {
        coEvery { repository.updateRecord(42L, 1000L, 6000L, "edited") } returns Unit
        val vm = newViewModel()
        vm.userMessage.test {
            vm.updateRecord(42L, 1000L, 6000L, "edited")
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_record_updated), awaitItem())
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
            assertEquals(UiText.StringResource(R.string.msg_record_deleted), awaitItem())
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
            assertEquals(UiText.StringResource(R.string.msg_note_added), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteTrackerEmitsNamedSnackbarAndEvictsRecordsCache() = runTest(testDispatcher) {
        trackersFlow.value = listOf(tracker(5, "Coffee"))
        every { repository.getRecordsForTracker(5L) } returns flowOf(emptyList())
        coEvery { repository.deleteTracker(5L) } returns Unit
        val vm = newViewModel()
        val cachedBefore = vm.getRecordsForTracker(5L)
        vm.trackers.test {
            awaitItem()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.userMessage.test {
            vm.deleteTracker(5L)
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_deleted, listOf("Coffee")), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        val cachedAfter = vm.getRecordsForTracker(5L)
        assertNotSame(cachedBefore, cachedAfter)
    }

    @Test
    fun archiveTrackerEmitsNamedSnackbarWithUndoAction() = runTest(testDispatcher) {
        trackersFlow.value = listOf(tracker(9, "Sleep"))
        coEvery { repository.archiveTracker(9L) } returns Unit
        coEvery { repository.restoreTracker(9L) } returns Unit
        val vm = newViewModel()
        vm.trackers.test {
            awaitItem()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.snackbarFeedback.test {
            vm.archiveTracker(9L)
            advanceUntilIdle()
            val feedback = awaitItem()
            assertEquals(UiText.StringResource(R.string.msg_archived, listOf("Sleep")), feedback.message)
            assertEquals(UiText.StringResource(R.string.action_undo), feedback.undoLabel)
            assertNotNull(feedback.onUndo)
            feedback.onUndo?.invoke()
            advanceUntilIdle()
            coVerify { repository.restoreTracker(9L) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateTrackerEmitsUpdatedSnackbar() = runTest(testDispatcher) {
        coEvery { repository.updateTracker(1L, "Renamed", null, null, null) } returns Unit
        val vm = newViewModel()
        vm.userMessage.test {
            vm.updateTracker(1L, "Renamed", null, null)
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_updated, listOf("Renamed")), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun importJsonEmitsSummarySnackbar() = runTest(testDispatcher) {
        coEvery { repository.importJson("{}") } returns ImportSummary(2, 5)
        val vm = newViewModel()
        vm.userMessage.test {
            vm.importJson("{}")
            advanceUntilIdle()
            assertEquals(
                UiText.StringResource(R.string.msg_import_success, listOf(2, 5)),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun importJsonFailureEmitsImportErrorSnackbar() = runTest(testDispatcher) {
        coEvery { repository.importJson("bad") } throws IllegalArgumentException("bad json")
        val vm = newViewModel()
        vm.userMessage.test {
            vm.importJson("bad")
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_import_error), awaitItem())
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
            assertEquals(UiText.StringResource(R.string.msg_generic_error), awaitItem())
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
            awaitItem()
            awaitItem()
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
        assertNotSame(first, third)
    }

    @Test
    fun toggleSelectionAddsThenRemovesId() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.selectedIds.test {
            assertEquals(emptySet<Long>(), awaitItem())
            vm.toggleSelection(1L)
            assertEquals(setOf(1L), awaitItem())
            vm.toggleSelection(2L)
            assertEquals(setOf(1L, 2L), awaitItem())
            vm.toggleSelection(1L)
            assertEquals(setOf(2L), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectedIdsSurviveViewModelRecreationViaSavedStateHandle() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val firstVm = newViewModel(handle)
        firstVm.toggleSelection(10L)
        firstVm.toggleSelection(20L)
        advanceUntilIdle()

        val restoredVm = newViewModel(handle)
        assertEquals(setOf(10L, 20L), restoredVm.selectedIds.value)
    }

    @Test
    fun clearSelectionEmptiesSet() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.toggleSelection(1L)
        vm.toggleSelection(2L)
        vm.clearSelection()
        advanceUntilIdle()
        assertEquals(emptySet<Long>(), vm.selectedIds.value)
    }

    @Test
    fun archiveSelectedForwardsIdsAndClearsSelection() = runTest(testDispatcher) {
        coEvery { repository.archiveTrackers(match { it.toSet() == setOf(1L, 2L) }) } returns 2
        val vm = newViewModel()
        vm.toggleSelection(1L)
        vm.toggleSelection(2L)
        advanceUntilIdle()
        vm.userMessage.test {
            vm.archiveSelected()
            advanceUntilIdle()
            assertEquals(emptySet<Long>(), vm.selectedIds.value)
            assertEquals(UiText.PluralResource(R.plurals.msg_archived_many, 2), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 1) { repository.archiveTrackers(match { it.toSet() == setOf(1L, 2L) }) }
    }

    @Test
    fun deleteSelectedForwardsIdsAndClearsSelection() = runTest(testDispatcher) {
        coEvery { repository.deleteTrackers(match { it.toSet() == setOf(3L, 4L) }) } returns 2
        val vm = newViewModel()
        vm.toggleSelection(3L)
        vm.toggleSelection(4L)
        advanceUntilIdle()
        vm.userMessage.test {
            vm.deleteSelected()
            advanceUntilIdle()
            assertEquals(emptySet<Long>(), vm.selectedIds.value)
            assertEquals(UiText.PluralResource(R.plurals.msg_deleted_many, 2), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 1) { repository.deleteTrackers(match { it.toSet() == setOf(3L, 4L) }) }
    }

    @Test
    fun archiveSelectedNoOpsWhenSelectionEmpty() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.archiveSelected()
        advanceUntilIdle()
        coVerify(exactly = 0) { repository.archiveTrackers(any()) }
    }

    @Test
    fun deleteSelectedNoOpsWhenSelectionEmpty() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.deleteSelected()
        advanceUntilIdle()
        coVerify(exactly = 0) { repository.deleteTrackers(any()) }
    }

    @Test
    fun archiveSelectedFailureSurfacesSnackbar() = runTest(testDispatcher) {
        coEvery { repository.archiveTrackers(any()) } throws IllegalStateException("boom")
        val vm = newViewModel()
        vm.toggleSelection(1L)
        advanceUntilIdle()
        vm.userMessage.test {
            vm.archiveSelected()
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_generic_error), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun quickStartCreatesQuickLogAndEmitsStartedSnackbar() = runTest(testDispatcher) {
        coEvery { repository.quickStartTracker("Quick log") } returns (12L to "Quick log")
        val vm = newViewModel()
        vm.userMessage.test {
            vm.quickStart("Quick log")
            advanceUntilIdle()
            assertEquals(
                UiText.StringResource(R.string.msg_quick_log_started, listOf("Quick log")),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun stoppingRunningQuickLogEmitsAssignSnackbarThatOpensAssignSheet() = runTest(testDispatcher) {
        val runningQuickLog = tracker(
            id = 15L,
            name = "Quick log",
            isQuickLog = true,
            state = TrackerState.Running(Instant.ofEpochMilli(1000L)),
        )
        trackersFlow.value = listOf(runningQuickLog)
        coEvery { repository.toggleTracker(15L) } returns ToggleOutcome.STOPPED
        val vm = newViewModel()
        vm.trackers.test {
            awaitItem()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.soundCues.test {
            vm.snackbarFeedback.test {
                vm.toggleTracker(15L)
                advanceUntilIdle()
                val feedback = awaitItem()
                assertEquals(
                    UiText.StringResource(R.string.msg_quick_log_stopped, listOf("Quick log")),
                    feedback.message,
                )
                assertEquals(UiText.StringResource(R.string.action_assign), feedback.resolvedActionLabel)
                assertNotNull(feedback.resolvedOnAction)
                feedback.resolvedOnAction?.invoke()
                assertEquals(15L, vm.assigningQuickLogTrackerId.value)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(SoundCue.STOP, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun togglingQuickLogThatActuallyStartedDoesNotEmitStoppedAssignSnackbar() = runTest(testDispatcher) {
        val staleRunningQuickLog = tracker(
            id = 15L,
            name = "Quick log",
            isQuickLog = true,
            state = TrackerState.Running(Instant.ofEpochMilli(1000L)),
        )
        trackersFlow.value = listOf(staleRunningQuickLog)
        coEvery { repository.toggleTracker(15L) } returns ToggleOutcome.STARTED
        val vm = newViewModel()
        vm.trackers.test {
            awaitItem()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        vm.snackbarFeedback.test {
            vm.toggleTracker(15L)
            advanceUntilIdle()
            expectNoEvents()
        }
    }

    @Test
    fun promoteQuickLogUpdatesTrackerDismissesAssignSheetAndEmitsSnackbar() = runTest(testDispatcher) {
        coEvery { repository.updateTracker(15L, "Dentist wait", null, null, null) } returns Unit
        val vm = newViewModel()
        vm.openQuickLogAssign(15L)
        assertEquals(15L, vm.assigningQuickLogTrackerId.value)
        vm.userMessage.test {
            vm.promoteQuickLog(15L, "  Dentist wait  ")
            advanceUntilIdle()
            assertNull(vm.assigningQuickLogTrackerId.value)
            assertEquals(
                UiText.StringResource(R.string.msg_quick_log_named, listOf("Dentist wait")),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun assignQuickLogToTrackerMovesRecordsEvictsCacheAndEmitsSnackbar() = runTest(testDispatcher) {
        every { repository.getRecordsForTracker(15L) } returns flowOf(emptyList())
        coEvery { repository.assignQuickLogToTracker(15L, 2L) } returns "Commute"
        val vm = newViewModel()
        val cachedBefore = vm.getRecordsForTracker(15L)
        vm.openQuickLogAssign(15L)
        vm.userMessage.test {
            vm.assignQuickLogToTracker(15L, 2L)
            advanceUntilIdle()
            assertNull(vm.assigningQuickLogTrackerId.value)
            assertEquals(
                UiText.StringResource(R.string.msg_quick_log_moved, listOf("Commute")),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
        val cachedAfter = vm.getRecordsForTracker(15L)
        assertNotSame(cachedBefore, cachedAfter)
    }

    @Test
    fun assigningQuickLogTrackerIdSurvivesViewModelRecreation() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val firstVm = newViewModel(handle)
        firstVm.openQuickLogAssign(42L)

        val restoredVm = newViewModel(handle)
        assertEquals(42L, restoredVm.assigningQuickLogTrackerId.value)
    }

    @Test
    fun exportJsonToUriWritesBackupAndEmitsSuccessSnackbar() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        coEvery { repository.exportJson() } returns ("{\"trackers\":[]}" to 3)
        every { documentStorageHelper.writeUtf8(uri, "{\"trackers\":[]}") } returns Unit

        val vm = newViewModel()
        vm.userMessage.test {
            vm.exportJsonToUri(uri)
            advanceUntilIdle()
            assertEquals(
                UiText.StringResource(R.string.msg_export_success, listOf(3)),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 1) { documentStorageHelper.writeUtf8(uri, "{\"trackers\":[]}") }
    }

    @Test
    fun exportJsonToUriFailureEmitsExportErrorSnackbar() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        coEvery { repository.exportJson() } returns ("{}" to 1)
        every { documentStorageHelper.writeUtf8(uri, "{}") } throws IOException("disk full")

        val vm = newViewModel()
        vm.userMessage.test {
            vm.exportJsonToUri(uri)
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_export_error), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun exportCsvToUriWritesCsvAndEmitsSuccessSnackbar() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        coEvery { repository.exportCsv() } returns ("header\nrow\n" to 4)
        every { documentStorageHelper.writeUtf8(uri, "header\nrow\n") } returns Unit

        val vm = newViewModel()
        vm.userMessage.test {
            vm.exportCsvToUri(uri)
            advanceUntilIdle()
            assertEquals(
                UiText.StringResource(R.string.msg_export_success, listOf(4)),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 1) { documentStorageHelper.writeUtf8(uri, "header\nrow\n") }
    }

    @Test
    fun exportCsvToUriFailureEmitsExportErrorSnackbar() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        coEvery { repository.exportCsv() } throws IOException("export failed")

        val vm = newViewModel()
        vm.userMessage.test {
            vm.exportCsvToUri(uri)
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_export_error), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun importJsonFromUriReadsImportsRefreshesWidgetAndEmitsSuccessSnackbar() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        every { documentStorageHelper.readBoundedUtf8(uri) } returns "{\"trackers\":[]}"
        coEvery { repository.importJson("{\"trackers\":[]}") } returns ImportSummary(2, 7)

        val vm = newViewModel()
        vm.userMessage.test {
            vm.importJsonFromUri(uri)
            advanceUntilIdle()
            assertEquals(
                UiText.StringResource(R.string.msg_import_success, listOf(2, 7)),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, widgetUpdater.refreshCount)
    }

    @Test
    fun importJsonFromUriFailureOrNullContentEmitsImportErrorSnackbar() = runTest(testDispatcher) {
        val nullUri = mockk<Uri>()
        val ioErrorUri = mockk<Uri>()
        every { documentStorageHelper.readBoundedUtf8(nullUri) } returns null
        every { documentStorageHelper.readBoundedUtf8(ioErrorUri) } throws IOException("too big")

        val vm = newViewModel()
        vm.userMessage.test {
            vm.importJsonFromUri(nullUri)
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_import_error), awaitItem())

            vm.importJsonFromUri(ioErrorUri)
            advanceUntilIdle()
            assertEquals(UiText.StringResource(R.string.msg_import_error), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, widgetUpdater.refreshCount)
    }

    @Test
    fun currentDateTransitionTriggersWidgetRefresh() = runTest(testDispatcher) {
        val vm = newViewModel()
        vm.currentDate.test {
            awaitItem()
            advanceUntilIdle()
            assertEquals(0, widgetUpdater.refreshCount)
            currentDateFlow.value = LocalDate.parse("2026-12-27")
            assertEquals(LocalDate.parse("2026-12-27"), awaitItem())
            advanceUntilIdle()
            assertEquals(1, widgetUpdater.refreshCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshDayBoundaryTriggersWidgetRefreshOnlyWhenChanged() = runTest(testDispatcher) {
        every { repository.refreshDayBoundary() } returnsMany listOf(false, true)
        val vm = newViewModel()

        vm.refreshDayBoundary()
        advanceUntilIdle()
        assertEquals(0, widgetUpdater.refreshCount)

        vm.refreshDayBoundary()
        advanceUntilIdle()
        assertEquals(1, widgetUpdater.refreshCount)
    }
}
