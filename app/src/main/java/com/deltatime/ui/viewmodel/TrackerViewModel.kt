package com.deltatime.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deltatime.data.repository.ThemeMode
import com.deltatime.data.repository.ThemePreferencesRepository
import com.deltatime.data.repository.TrackerRepository
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.TimestampRecord
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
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

    val themeMode: StateFlow<ThemeMode> = themePreferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferencesRepository.setThemeMode(mode)
        }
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

    fun createTracker(name: String, emoji: String? = null, colorHex: String? = null) {
        viewModelScope.launch {
            repository.createTracker(name, emoji, colorHex)
            _userMessage.send("Created \"$name\"")
        }
    }

    fun createAndStart(name: String, emoji: String? = null, colorHex: String? = null) {
        viewModelScope.launch {
            val trackerId = repository.createTracker(name, emoji, colorHex)
            repository.startTracker(trackerId)
            _userMessage.send("Created and started \"$name\"")
        }
    }

    fun toggleTracker(trackerId: Long) {
        viewModelScope.launch {
            repository.toggleTracker(trackerId)
        }
    }

    fun startTracker(trackerId: Long) {
        viewModelScope.launch {
            repository.startTracker(trackerId)
        }
    }

    fun stopTracker(trackerId: Long) {
        viewModelScope.launch {
            repository.stopTracker(trackerId)
        }
    }

    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecord>> {
        return repository.getRecordsForTracker(trackerId)
    }

    fun deleteRecord(recordId: Long) {
        viewModelScope.launch {
            repository.deleteRecord(recordId)
            _userMessage.send("Record deleted")
        }
    }

    fun addNoteToLastRecord(trackerId: Long, note: String) {
        viewModelScope.launch {
            repository.updateLastRecordNote(trackerId, note)
            _userMessage.send("Note added")
        }
    }

    fun deleteTracker(trackerId: Long) {
        viewModelScope.launch {
            val tracker = trackers.value.find { it.id == trackerId }
            repository.deleteTracker(trackerId)
            _userMessage.send("Deleted \"${tracker?.name ?: "tracker"}\"")
        }
    }

    fun updateTracker(trackerId: Long, name: String, emoji: String?, colorHex: String?) {
        viewModelScope.launch {
            repository.updateTracker(trackerId, name, emoji, colorHex)
            _userMessage.send("Updated \"$name\"")
        }
    }

    fun archiveTracker(trackerId: Long) {
        viewModelScope.launch {
            val tracker = trackers.value.find { it.id == trackerId }
            repository.archiveTracker(trackerId)
            _userMessage.send("Archived \"${tracker?.name ?: "tracker"}\"")
        }
    }

    fun startMostRecent() {
        viewModelScope.launch {
            val mostRecent = trackers.value.firstOrNull()
            mostRecent?.let {
                startTracker(it.id)
            }
        }
    }

    fun stopAll() {
        viewModelScope.launch {
            val count = trackers.value.count { it.state is TrackerState.Running }
            trackers.value.forEach { tracker ->
                if (tracker.state is TrackerState.Running) {
                    repository.stopTracker(tracker.id)
                }
            }
            _userMessage.send("Stopped $count tracker(s)")
        }
    }
}
