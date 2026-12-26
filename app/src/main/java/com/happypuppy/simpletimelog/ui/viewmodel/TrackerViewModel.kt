package com.happypuppy.simpletimelog.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simpletimelog.BuildConfig
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.audio.SoundCue
import com.happypuppy.simpletimelog.data.repository.DocumentStorageHelper
import com.happypuppy.simpletimelog.data.repository.ImportSummary
import com.happypuppy.simpletimelog.data.repository.ThemePreferencesRepository
import com.happypuppy.simpletimelog.data.repository.ToggleOutcome
import com.happypuppy.simpletimelog.data.repository.TrackerRepository
import com.happypuppy.simpletimelog.data.repository.UserPreferences
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.ui.util.UiText
import com.happypuppy.simpletimelog.widget.GlanceWidgetUpdater
import com.happypuppy.simpletimelog.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

data class SnackbarFeedback(
    val message: UiText,
    val undoLabel: UiText? = null,
    val onUndo: (() -> Unit)? = null,
    val actionLabel: UiText? = null,
    val onAction: (() -> Unit)? = null,
) {
    val resolvedActionLabel: UiText? get() = actionLabel ?: undoLabel
    val resolvedOnAction: (() -> Unit)? get() = onAction ?: onUndo
}

@HiltViewModel
class TrackerViewModel internal constructor(
    private val repository: TrackerRepository,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val widgetUpdater: WidgetUpdater,
    private val documentStorageHelper: DocumentStorageHelper,
    private val savedStateHandle: SavedStateHandle,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    @Inject
    constructor(
        repository: TrackerRepository,
        themePreferencesRepository: ThemePreferencesRepository,
        widgetUpdater: GlanceWidgetUpdater,
        documentStorageHelper: DocumentStorageHelper,
        savedStateHandle: SavedStateHandle,
    ) : this(
        repository = repository,
        themePreferencesRepository = themePreferencesRepository,
        widgetUpdater = widgetUpdater as WidgetUpdater,
        documentStorageHelper = documentStorageHelper,
        savedStateHandle = savedStateHandle,
        ioDispatcher = Dispatchers.IO,
    )

    private val _snackbarFeedback = Channel<SnackbarFeedback>(Channel.BUFFERED)
    val snackbarFeedback: Flow<SnackbarFeedback> = _snackbarFeedback.receiveAsFlow()

    private val _soundCues = Channel<SoundCue>(Channel.BUFFERED)
    val soundCues: Flow<SoundCue> = _soundCues.receiveAsFlow()

    val userMessage: Flow<UiText> = snackbarFeedback.map { it.message }

    private val _hasLoadedTrackers = MutableStateFlow(false)
    val hasLoadedTrackers: StateFlow<Boolean> = _hasLoadedTrackers.asStateFlow()

    private val _hasLoadedTimeline = MutableStateFlow(false)
    val hasLoadedTimeline: StateFlow<Boolean> = _hasLoadedTimeline.asStateFlow()

    private val _highlightedTrackerId = MutableStateFlow<Long?>(null)
    val highlightedTrackerId: StateFlow<Long?> = _highlightedTrackerId.asStateFlow()

    fun clearHighlightedTracker() {
        _highlightedTrackerId.value = null
    }

    private fun safeLaunch(
        logTagMessage: String,
        errorText: UiText = UiText.StringResource(R.string.msg_generic_error),
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, logTagMessage, e)
                }
                _snackbarFeedback.send(SnackbarFeedback(errorText))
            }
        }
    }

    private val lastWidgetNotifiedDate = AtomicReference<LocalDate?>(null)

    val currentDate: StateFlow<LocalDate> = repository.observeCurrentDate()
        .onEach { date ->
            val previous = lastWidgetNotifiedDate.getAndSet(date)
            if (previous != null && previous != date) {
                safeLaunch("Failed to refresh widget") {
                    widgetUpdater.refresh()
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LocalDate.now(),
        )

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

    fun setSoundEffectsEnabled(enabled: Boolean) = safeLaunch("Failed to save sound preference") {
        themePreferencesRepository.setSoundEffectsEnabled(enabled)
    }

    fun setSortOrder(order: TrackerSortOrder) = safeLaunch("Failed to save sort preference") {
        themePreferencesRepository.setSortOrder(order)
    }

    fun setTimeFormat(format: TimeFormatPreference) = safeLaunch("Failed to save time format preference") {
        themePreferencesRepository.setTimeFormat(format)
    }

    val trackers: StateFlow<List<Tracker>> = combine(
        repository.getAllTrackers().onEach { _hasLoadedTrackers.value = true },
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
        .onEach { _hasLoadedTimeline.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun refreshDayBoundary() {
        val changed = repository.refreshDayBoundary()
        if (changed) {
            safeLaunch("Failed to refresh widget") {
                widgetUpdater.refresh()
            }
        }
    }

    fun createTracker(
        name: String,
        emoji: String? = null,
        colorHex: String? = null,
        mode: TrackerMode = TrackerMode.SPAN,
    ) = safeLaunch("Failed to create tracker") {
        repository.createTracker(name, emoji, colorHex, mode)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_created, listOf(name))),
        )
    }

    fun createAndStart(
        name: String,
        emoji: String? = null,
        colorHex: String? = null,
        mode: TrackerMode = TrackerMode.SPAN,
    ) = safeLaunch("Failed to create and start tracker") {
        val trackerId = repository.createTracker(name, emoji, colorHex, mode)
        repository.startTracker(trackerId)
        _highlightedTrackerId.value = trackerId
        _soundCues.trySend(if (mode == TrackerMode.INSTANT) SoundCue.STAMP else SoundCue.START)
        widgetUpdater.refresh()
        val resId = if (mode == TrackerMode.INSTANT) {
            R.string.msg_stamped
        } else {
            R.string.msg_created_started
        }
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(resId, listOf(name))),
        )
    }

    private val _assigningQuickLogTrackerId = MutableStateFlow(
        savedStateHandle.get<Long?>(KEY_ASSIGNING_QUICK_LOG_ID),
    )
    val assigningQuickLogTrackerId: StateFlow<Long?> = _assigningQuickLogTrackerId.asStateFlow()

    fun openQuickLogAssign(trackerId: Long) {
        _assigningQuickLogTrackerId.value = trackerId
        savedStateHandle[KEY_ASSIGNING_QUICK_LOG_ID] = trackerId
    }

    fun dismissQuickLogAssign() {
        _assigningQuickLogTrackerId.value = null
        savedStateHandle[KEY_ASSIGNING_QUICK_LOG_ID] = null
    }

    fun quickStart(baseName: String) = safeLaunch("Failed to quick start tracker") {
        val (trackerId, resolvedName) = repository.quickStartTracker(baseName)
        _highlightedTrackerId.value = trackerId
        _soundCues.trySend(SoundCue.START)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                UiText.StringResource(R.string.msg_quick_log_started, listOf(resolvedName)),
            ),
        )
    }

    fun promoteQuickLog(
        trackerId: Long,
        name: String,
        emoji: String? = null,
        colorHex: String? = null,
    ) = safeLaunch("Failed to name quick log") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@safeLaunch
        repository.updateTracker(trackerId, trimmed, emoji, colorHex, mode = null)
        dismissQuickLogAssign()
        _highlightedTrackerId.value = trackerId
        _soundCues.trySend(SoundCue.ASSIGN)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_quick_log_named, listOf(trimmed))),
        )
    }

    fun assignQuickLogToTracker(
        sourceTrackerId: Long,
        targetTrackerId: Long,
    ) = safeLaunch("Failed to assign quick log") {
        val targetName = repository.assignQuickLogToTracker(sourceTrackerId, targetTrackerId)
        synchronized(recordsCache) { recordsCache.remove(sourceTrackerId) }
        dismissQuickLogAssign()
        widgetUpdater.refresh()
        if (targetName != null) {
            _highlightedTrackerId.value = targetTrackerId
            _soundCues.trySend(SoundCue.ASSIGN)
            _snackbarFeedback.send(
                SnackbarFeedback(
                    UiText.StringResource(R.string.msg_quick_log_moved, listOf(targetName)),
                ),
            )
        }
    }

    fun toggleTracker(trackerId: Long) = safeLaunch("Failed to toggle tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        val outcome = repository.toggleTracker(trackerId)
        if (outcome == ToggleOutcome.NO_OP) return@safeLaunch
        widgetUpdater.refresh()
        when (outcome) {
            ToggleOutcome.STARTED -> _soundCues.trySend(SoundCue.START)
            ToggleOutcome.STOPPED -> {
                _soundCues.trySend(SoundCue.STOP)
                if (tracker != null && tracker.isQuickLog) {
                    _snackbarFeedback.send(
                        SnackbarFeedback(
                            message = UiText.StringResource(
                                R.string.msg_quick_log_stopped,
                                listOf(tracker.name),
                            ),
                            actionLabel = UiText.StringResource(R.string.action_assign),
                            onAction = { openQuickLogAssign(trackerId) },
                        ),
                    )
                }
            }
            ToggleOutcome.STAMPED -> {
                _soundCues.trySend(SoundCue.STAMP)
                _snackbarFeedback.send(
                    SnackbarFeedback(
                        UiText.StringResource(
                            R.string.msg_stamped,
                            listOf(tracker?.name ?: FALLBACK_TRACKER_LABEL),
                        ),
                    ),
                )
            }
            ToggleOutcome.NO_OP -> Unit
        }
    }

    fun startTracker(trackerId: Long) = safeLaunch("Failed to start tracker") {
        val recordId = repository.startTracker(trackerId)
        if (recordId >= 0L) {
            _soundCues.trySend(SoundCue.START)
            widgetUpdater.refresh()
        }
    }

    fun stopTracker(trackerId: Long) = safeLaunch("Failed to stop tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        val stopped = repository.stopTracker(trackerId)
        if (!stopped) return@safeLaunch
        _soundCues.trySend(SoundCue.STOP)
        widgetUpdater.refresh()
        if (tracker != null && tracker.isQuickLog) {
            _snackbarFeedback.send(
                SnackbarFeedback(
                    message = UiText.StringResource(
                        R.string.msg_quick_log_stopped,
                        listOf(tracker.name),
                    ),
                    actionLabel = UiText.StringResource(R.string.action_assign),
                    onAction = { openQuickLogAssign(trackerId) },
                ),
            )
        }
    }

    private val recordsCache = mutableMapOf<Long, Flow<List<TimestampRecord>>>()

    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecord>> =
        synchronized(recordsCache) {
            recordsCache.getOrPut(trackerId) {
                repository.getRecordsForTracker(trackerId)
                    .shareIn(
                        scope = viewModelScope,
                        started = SharingStarted.WhileSubscribed(
                            stopTimeoutMillis = 5_000,
                            replayExpirationMillis = 0L,
                        ),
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
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_record_added)),
        )
    }

    fun updateRecord(
        recordId: Long,
        startTimestampMs: Long,
        endTimestampMs: Long?,
        note: String?,
    ) = safeLaunch("Failed to update record") {
        repository.updateRecord(recordId, startTimestampMs, endTimestampMs, note)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_record_updated)),
        )
    }

    fun deleteRecord(recordId: Long) = safeLaunch("Failed to delete record") {
        repository.deleteRecord(recordId)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_record_deleted)),
        )
    }

    fun addNoteToLastRecord(trackerId: Long, note: String) = safeLaunch("Failed to add note") {
        repository.updateLastRecordNote(trackerId, note)
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_note_added)),
        )
    }

    fun deleteTracker(trackerId: Long) = safeLaunch("Failed to delete tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
            ?: archivedTrackers.value.find { it.id == trackerId }
        repository.deleteTracker(trackerId)
        synchronized(recordsCache) { recordsCache.remove(trackerId) }
        if (_assigningQuickLogTrackerId.value == trackerId) dismissQuickLogAssign()
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                UiText.StringResource(
                    R.string.msg_deleted,
                    listOf(tracker?.name ?: FALLBACK_TRACKER_LABEL),
                ),
            ),
        )
    }

    fun updateTracker(
        trackerId: Long,
        name: String,
        emoji: String?,
        colorHex: String?,
        mode: TrackerMode? = null,
    ) = safeLaunch("Failed to update tracker") {
        repository.updateTracker(trackerId, name, emoji, colorHex, mode)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_updated, listOf(name))),
        )
    }

    fun archiveTracker(trackerId: Long) = safeLaunch("Failed to archive tracker") {
        val tracker = trackers.value.find { it.id == trackerId }
        repository.archiveTracker(trackerId)
        if (_assigningQuickLogTrackerId.value == trackerId) dismissQuickLogAssign()
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                message = UiText.StringResource(
                    R.string.msg_archived,
                    listOf(tracker?.name ?: FALLBACK_TRACKER_LABEL),
                ),
                undoLabel = UiText.StringResource(R.string.action_undo),
                onUndo = { restoreTracker(trackerId) },
            ),
        )
    }

    fun restoreTracker(trackerId: Long) = safeLaunch("Failed to restore tracker") {
        val tracker = archivedTrackers.value.find { it.id == trackerId }
        repository.restoreTracker(trackerId)
        _soundCues.trySend(SoundCue.UNDO)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                UiText.StringResource(
                    R.string.msg_restored,
                    listOf(tracker?.name ?: FALLBACK_TRACKER_LABEL),
                ),
            ),
        )
    }

    fun restoreTrackers(ids: List<Long>) = safeLaunch("Failed to restore trackers") {
        val count = repository.restoreTrackers(ids)
        _soundCues.trySend(SoundCue.UNDO)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.PluralResource(R.plurals.msg_restored_many, count)),
        )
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
        if (stopped > 0) {
            _soundCues.trySend(SoundCue.STOP)
        }
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.PluralResource(R.plurals.msg_stopped_many, stopped)),
        )
    }

    suspend fun buildJsonBackup(): Pair<String, Int> = repository.exportJson()

    suspend fun buildCsvExport(): Pair<String, Int> = repository.exportCsv()

    fun exportJsonToUri(uri: Uri) = safeLaunch(
        logTagMessage = "Could not export JSON file",
        errorText = UiText.StringResource(R.string.msg_export_error),
    ) {
        val count = withContext(ioDispatcher) {
            val (json, recordCount) = repository.exportJson()
            documentStorageHelper.writeUtf8(uri, json)
            recordCount
        }
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_export_success, listOf(count))),
        )
    }

    fun exportCsvToUri(uri: Uri) = safeLaunch(
        logTagMessage = "Could not export CSV file",
        errorText = UiText.StringResource(R.string.msg_export_error),
    ) {
        val count = withContext(ioDispatcher) {
            val (csv, recordCount) = repository.exportCsv()
            documentStorageHelper.writeUtf8(uri, csv)
            recordCount
        }
        _snackbarFeedback.send(
            SnackbarFeedback(UiText.StringResource(R.string.msg_export_success, listOf(count))),
        )
    }

    fun importJsonFromUri(uri: Uri) = safeLaunch(
        logTagMessage = "Could not import JSON file",
        errorText = UiText.StringResource(R.string.msg_import_error),
    ) {
        val content = withContext(ioDispatcher) {
            documentStorageHelper.readBoundedUtf8(uri)
        } ?: throw IOException("Unable to read import document")
        val summary: ImportSummary = repository.importJson(content)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                UiText.StringResource(
                    R.string.msg_import_success,
                    listOf(summary.trackersImported, summary.recordsImported),
                ),
            ),
        )
    }

    fun importJson(raw: String) = safeLaunch(
        logTagMessage = "Could not import JSON file",
        errorText = UiText.StringResource(R.string.msg_import_error),
    ) {
        val summary: ImportSummary = repository.importJson(raw)
        widgetUpdater.refresh()
        _snackbarFeedback.send(
            SnackbarFeedback(
                UiText.StringResource(
                    R.string.msg_import_success,
                    listOf(summary.trackersImported, summary.recordsImported),
                ),
            ),
        )
    }

    private val _selectedIds = MutableStateFlow(
        savedStateHandle.get<LongArray>(KEY_SELECTED_IDS)?.toSet().orEmpty(),
    )
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun toggleSelection(trackerId: Long) {
        val next = _selectedIds.value.toMutableSet().also { current ->
            if (!current.add(trackerId)) current.remove(trackerId)
        }
        _selectedIds.value = next
        savedStateHandle[KEY_SELECTED_IDS] = next.toLongArray()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
        savedStateHandle[KEY_SELECTED_IDS] = LongArray(0)
    }

    fun archiveSelected() {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty()) return
        safeLaunch("Failed to archive selection") {
            val archived = repository.archiveTrackers(ids)
            widgetUpdater.refresh()
            _snackbarFeedback.send(
                SnackbarFeedback(
                    message = UiText.PluralResource(R.plurals.msg_archived_many, archived),
                    undoLabel = UiText.StringResource(R.string.action_undo),
                    onUndo = { restoreTrackers(ids) },
                ),
            )
        }
        clearSelection()
    }

    fun deleteSelected() {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty()) return
        safeLaunch("Failed to delete selection") {
            val deleted = repository.deleteTrackers(ids)
            synchronized(recordsCache) { ids.forEach { recordsCache.remove(it) } }
            widgetUpdater.refresh()
            _snackbarFeedback.send(
                SnackbarFeedback(UiText.PluralResource(R.plurals.msg_deleted_many, deleted)),
            )
        }
        clearSelection()
    }

    companion object {
        private const val TAG = "TrackerViewModel"
        private const val FALLBACK_TRACKER_LABEL = "tracker"
        internal const val KEY_SELECTED_IDS = "selected_tracker_ids"
        internal const val KEY_ASSIGNING_QUICK_LOG_ID = "assigning_quick_log_tracker_id"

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
