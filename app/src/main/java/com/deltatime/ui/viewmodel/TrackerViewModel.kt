package com.deltatime.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deltatime.data.repository.ThemePreferencesRepository
import com.deltatime.domain.model.ThemeMode
import com.deltatime.data.repository.TrackerRepository
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.TimestampRecord
import com.deltatime.domain.model.Tracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrackerViewModel @Inject constructor(
    private val repository: TrackerRepository,
    private val themePreferencesRepository: ThemePreferencesRepository
) : ViewModel() {

    private val _userMessage = Channel<String>(Channel.BUFFERED)
    val userMessage = _userMessage.receiveAsFlow()

    // Wrap a repository/persistence call so any thrown exception surfaces as
    // a snackbar instead of silently cancelling the launch coroutine.
    // CancellationException is rethrown so structured concurrency stays intact.
    private fun safeLaunch(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, errorMessage, e)
                _userMessage.send(errorMessage)
            }
        }
    }

    val themeMode: StateFlow<ThemeMode> = themePreferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM
        )

    fun setThemeMode(mode: ThemeMode) = safeLaunch("Failed to save theme preference") {
        themePreferencesRepository.setThemeMode(mode)
    }

    val trackers: StateFlow<List<Tracker>> = repository.getAllTrackers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val timelineEvents: StateFlow<List<TimelineDayGroup>> = repository.getTimelineEvents()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun createTracker(name: String, emoji: String? = null, colorHex: String? = null) =
        safeLaunch("Failed to create \"$name\"") {
            repository.createTracker(name, emoji, colorHex)
            _userMessage.send("Created \"$name\"")
        }

    fun createAndStart(name: String, emoji: String? = null, colorHex: String? = null) =
        safeLaunch("Failed to create and start \"$name\"") {
            val trackerId = repository.createTracker(name, emoji, colorHex)
            repository.startTracker(trackerId)
            _userMessage.send("Created and started \"$name\"")
        }

    fun toggleTracker(trackerId: Long) = safeLaunch("Failed to toggle tracker") {
        repository.toggleTracker(trackerId)
    }

    fun startTracker(trackerId: Long) = safeLaunch("Failed to start tracker") {
        repository.startTracker(trackerId)
    }

    fun stopTracker(trackerId: Long) = safeLaunch("Failed to stop tracker") {
        repository.stopTracker(trackerId)
    }

    private val recordsCache = mutableMapOf<Long, Flow<List<TimestampRecord>>>()

    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecord>> =
        synchronized(recordsCache) {
            recordsCache.getOrPut(trackerId) {
                repository.getRecordsForTracker(trackerId)
                    .shareIn(
                        scope = viewModelScope,
                        started = SharingStarted.WhileSubscribed(5_000),
                        replay = 1
                    )
            }
        }

    fun deleteRecord(recordId: Long) = safeLaunch("Failed to delete record") {
        repository.deleteRecord(recordId)
        _userMessage.send("Record deleted")
    }

    fun addNoteToLastRecord(trackerId: Long, note: String) = safeLaunch("Failed to add note") {
        repository.updateLastRecordNote(trackerId, note)
        _userMessage.send("Note added")
    }

    fun deleteTracker(trackerId: Long) = safeLaunch("Failed to delete tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        repository.deleteTracker(trackerId)
        _userMessage.send("Deleted \"${tracker?.name ?: "tracker"}\"")
    }

    fun updateTracker(trackerId: Long, name: String, emoji: String?, colorHex: String?) =
        safeLaunch("Failed to update \"$name\"") {
            repository.updateTracker(trackerId, name, emoji, colorHex)
            _userMessage.send("Updated \"$name\"")
        }

    fun archiveTracker(trackerId: Long) = safeLaunch("Failed to archive tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        repository.archiveTracker(trackerId)
        _userMessage.send("Archived \"${tracker?.name ?: "tracker"}\"")
    }

    fun startMostRecent() {
        val mostRecent = trackers.value.firstOrNull() ?: return
        startTracker(mostRecent.id)
    }

    fun stopAll() = safeLaunch("Failed to stop trackers") {
        val stopped = repository.stopAllRunning()
        _userMessage.send("Stopped $stopped tracker(s)")
    }

    // CD-8: multi-select state for batch archive/delete on the Cards tab.
    // The set is the source of truth; non-empty means selection mode is active
    // and the contextual TopAppBar should render in MainActivity.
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
            _userMessage.send("Archived $archived tracker(s)")
        }
        _selectedIds.value = emptySet()
    }

    fun deleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        safeLaunch("Failed to delete selection") {
            val deleted = repository.deleteTrackers(ids)
            _userMessage.send("Deleted $deleted tracker(s)")
        }
        _selectedIds.value = emptySet()
    }

    private companion object {
        const val TAG = "TrackerViewModel"
    }
}
