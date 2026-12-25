package com.happypuppy.simpletimelog.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simpletimelog.data.repository.ImportSummary
import com.happypuppy.simpletimelog.data.repository.ThemePreferencesRepository
import com.happypuppy.simpletimelog.data.repository.TrackerRepository
import com.happypuppy.simpletimelog.data.repository.UserPreferences
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerViewMode
import com.happypuppy.simpletimelog.widget.GlanceWidgetUpdater
import com.happypuppy.simpletimelog.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SnackbarFeedback(
    val message: String,
    val undoLabel: String? = null,
    val onUndo: (() -> Unit)? = null,
)

@HiltViewModel
class TrackerViewModel internal constructor(
    private val repository: TrackerRepository,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val widgetUpdater: WidgetUpdater,
) : ViewModel() {

    @Inject
    constructor(
        repository: TrackerRepository,
        themePreferencesRepository: ThemePreferencesRepository,
        widgetUpdater: GlanceWidgetUpdater,
    ) : this(
        repository = repository,
        themePreferencesRepository = themePreferencesRepository,
        widgetUpdater = widgetUpdater as WidgetUpdater,
    )

    private val _snackbarFeedback = Channel<SnackbarFeedback>(Channel.BUFFERED)
    val snackbarFeedback: Flow<SnackbarFeedback> = _snackbarFeedback.receiveAsFlow()

    val userMessage: Flow<String> = snackbarFeedback.map { it.message }

    private fun safeLaunch(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, errorMessage, e)
                _snackbarFeedback.send(SnackbarFeedback(errorMessage))
            }
        }
    }

    val userPreferences: StateFlow<UserPreferences> = themePreferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences(),
        )

    val themeMode: StateFlow<ThemeMode> = themePreferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM,
        )

    fun setThemeMode(mode: ThemeMode) = safeLaunch("Failed to save theme preference") {
        themePreferencesRepository.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) = safeLaunch("Failed to save dynamic color preference") {
        themePreferencesRepository.setDynamicColor(enabled)
    }

    fun setHapticsEnabled(enabled: Boolean) = safeLaunch("Failed to save haptics preference") {
        themePreferencesRepository.setHapticsEnabled(enabled)
    }

    fun setTrackerViewMode(mode: TrackerViewMode) = safeLaunch("Failed to save view preference") {
        themePreferencesRepository.setTrackerViewMode(mode)
    }

    fun setSortOrder(order: TrackerSortOrder) = safeLaunch("Failed to save sort preference") {
        themePreferencesRepository.setSortOrder(order)
    }

    fun setTimeFormat(format: TimeFormatPreference) = safeLaunch("Failed to save time format preference") {
        themePreferencesRepository.setTimeFormat(format)
    }

    val trackers: StateFlow<List<Tracker>> = combine(
        repository.getAllTrackers(),
        userPreferences.map { it.sortOrder },
    ) { list, sortOrder ->
        sortTrackers(list, sortOrder)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val archivedTrackers: StateFlow<List<Tracker>> = repository.getArchivedTrackers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val timelineEvents: StateFlow<List<TimelineDayGroup>> = repository.getTimelineEvents()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun refreshDayBoundary() {
        repository.refreshDayBoundary()
        safeLaunch("Failed to refresh widget") {
            widgetUpdater.refresh()
        }
    }

    fun createTracker(
        name: String,
        emoji: String? = null,
        colorHex: String? = null,
        mode: TrackerMode = TrackerMode.SPAN,
    ) = safeLaunch("Failed to create \"$name\"") {
        repository.createTracker(name, emoji, colorHex, mode)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Created \"$name\""))
    }

    fun createAndStart(
        name: String,
        emoji: String? = null,
        colorHex: String? = null,
        mode: TrackerMode = TrackerMode.SPAN,
    ) = safeLaunch("Failed to create and start \"$name\"") {
        val trackerId = repository.createTracker(name, emoji, colorHex, mode)
        repository.startTracker(trackerId)
        widgetUpdater.refresh()
        val msg = if (mode == TrackerMode.INSTANT) {
            "Stamped \"$name\""
        } else {
            "Created and started \"$name\""
        }
        _snackbarFeedback.send(SnackbarFeedback(msg))
    }

    fun toggleTracker(trackerId: Long) = safeLaunch("Failed to toggle tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        val wasInstant = repository.toggleTracker(trackerId)
        widgetUpdater.refresh()
        if (wasInstant) {
            _snackbarFeedback.send(SnackbarFeedback("Stamped \"${tracker?.name ?: "tracker"}\""))
        }
    }

    fun startTracker(trackerId: Long) = safeLaunch("Failed to start tracker") {
        repository.startTracker(trackerId)
        widgetUpdater.refresh()
    }

    fun stopTracker(trackerId: Long) = safeLaunch("Failed to stop tracker") {
        repository.stopTracker(trackerId)
        widgetUpdater.refresh()
    }

    private val recordsCache = mutableMapOf<Long, Flow<List<TimestampRecord>>>()

    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecord>> =
        synchronized(recordsCache) {
            recordsCache.getOrPut(trackerId) {
                repository.getRecordsForTracker(trackerId)
                    .shareIn(
                        scope = viewModelScope,
                        started = SharingStarted.WhileSubscribed(5_000),
                        replay = 1,
                    )
            }
        }

    fun addManualRecord(
        trackerId: Long,
        startTimestampMs: Long,
        endTimestampMs: Long?,
        note: String?,
    ) = safeLaunch("Failed to add record") {
        repository.addManualRecord(trackerId, startTimestampMs, endTimestampMs, note)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Entry logged"))
    }

    fun updateRecord(
        recordId: Long,
        startTimestampMs: Long,
        endTimestampMs: Long?,
        note: String?,
    ) = safeLaunch("Failed to update record") {
        repository.updateRecord(recordId, startTimestampMs, endTimestampMs, note)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Record updated"))
    }

    fun deleteRecord(recordId: Long) = safeLaunch("Failed to delete record") {
        repository.deleteRecord(recordId)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Record deleted"))
    }

    fun addNoteToLastRecord(trackerId: Long, note: String) = safeLaunch("Failed to add note") {
        repository.updateLastRecordNote(trackerId, note)
        _snackbarFeedback.send(SnackbarFeedback("Note added"))
    }

    fun deleteTracker(trackerId: Long) = safeLaunch("Failed to delete tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
            ?: archivedTrackers.value.find { it.id == trackerId }
        repository.deleteTracker(trackerId)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Deleted \"${tracker?.name ?: "tracker"}\""))
    }

    fun updateTracker(
        trackerId: Long,
        name: String,
        emoji: String?,
        colorHex: String?,
        mode: TrackerMode? = null,
    ) = safeLaunch("Failed to update \"$name\"") {
        repository.updateTracker(trackerId, name, emoji, colorHex, mode)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Updated \"$name\""))
    }

    fun archiveTracker(trackerId: Long) = safeLaunch("Failed to archive tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        repository.archiveTracker(trackerId)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                message = "Archived \"${tracker?.name ?: "tracker"}\"",
                undoLabel = "Undo",
                onUndo = { restoreTracker(trackerId) },
            ),
        )
    }

    fun restoreTracker(trackerId: Long) = safeLaunch("Failed to restore tracker") {
        val tracker = archivedTrackers.value.find { it.id == trackerId }
        repository.restoreTracker(trackerId)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Restored \"${tracker?.name ?: "tracker"}\""))
    }

    fun restoreTrackers(ids: List<Long>) = safeLaunch("Failed to restore trackers") {
        val count = repository.restoreTrackers(ids)
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Restored $count tracker(s)"))
    }

    fun moveTracker(trackerId: Long, delta: Int) = safeLaunch("Failed to reorder trackers") {
        val current = trackers.value
        val index = current.indexOfFirst { it.id == trackerId }
        if (index < 0) return@safeLaunch
        val targetIndex = (index + delta).coerceIn(0, current.lastIndex)
        if (targetIndex == index) return@safeLaunch
        val reordered = current.toMutableList().apply {
            val item = removeAt(index)
            add(targetIndex, item)
        }
        repository.reorderTrackers(reordered.map { it.id })
        widgetUpdater.refresh()
    }

    fun startMostRecent() {
        val mostRecent = trackers.value.firstOrNull() ?: return
        startTracker(mostRecent.id)
    }

    fun stopAll() = safeLaunch("Failed to stop trackers") {
        val stopped = repository.stopAllRunning()
        widgetUpdater.refresh()
        _snackbarFeedback.send(SnackbarFeedback("Stopped $stopped tracker(s)"))
    }

    suspend fun buildJsonBackup(): Pair<String, Int> = repository.exportJson()

    suspend fun buildCsvExport(): Pair<String, Int> = repository.exportCsv()

    fun importJson(raw: String) = safeLaunch("Could not import file") {
        val summary: ImportSummary = repository.importJson(raw)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback("Imported ${summary.trackersImported} tracker(s) and ${summary.recordsImported} record(s)"),
        )
    }

    fun importCsv(raw: String) = safeLaunch("Could not import file") {
        val summary: ImportSummary = repository.importCsv(raw)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback("Imported ${summary.trackersImported} tracker(s) and ${summary.recordsImported} record(s)"),
        )
    }

    fun notifyMessage(message: String) = safeLaunch(message) {
        _snackbarFeedback.send(SnackbarFeedback(message))
    }

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun toggleSelection(trackerId: Long) {
        _selectedIds.value = _selectedIds.value.toMutableSet().also { current ->
            if (!current.add(trackerId)) current.remove(trackerId)
        }
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun archiveSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        safeLaunch("Failed to archive selection") {
            val archived = repository.archiveTrackers(ids)
            widgetUpdater.refresh()
            _snackbarFeedback.send(
                SnackbarFeedback(
                    message = "Archived $archived tracker(s)",
                    undoLabel = "Undo",
                    onUndo = { restoreTrackers(ids) },
                ),
            )
        }
        _selectedIds.value = emptySet()
    }

    fun deleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        safeLaunch("Failed to delete selection") {
            val deleted = repository.deleteTrackers(ids)
            widgetUpdater.refresh()
            _snackbarFeedback.send(SnackbarFeedback("Deleted $deleted tracker(s)"))
        }
        _selectedIds.value = emptySet()
    }

    companion object {
        private const val TAG = "TrackerViewModel"

        internal fun sortTrackers(
            trackers: List<Tracker>,
            sortOrder: TrackerSortOrder,
        ): List<Tracker> = when (sortOrder) {
            TrackerSortOrder.MANUAL -> trackers.sortedBy { it.sortOrder }
            TrackerSortOrder.RECENT -> trackers.sortedByDescending {
                it.currentStartTime?.toEpochMilli()
                    ?: it.lastTimestamp?.toEpochMilli()
                    ?: 0L
            }
            TrackerSortOrder.NAME -> trackers.sortedBy { it.name.lowercase() }
            TrackerSortOrder.MOST_USED -> trackers.sortedByDescending { it.totalRecords }
        }
    }
}
