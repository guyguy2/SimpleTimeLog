package com.happypuppy.simpletimelog.data.repository

import androidx.room.withTransaction
import com.happypuppy.simpletimelog.data.dao.TimestampRecordDao
import com.happypuppy.simpletimelog.data.dao.TrackerDao
import com.happypuppy.simpletimelog.data.database.SimpleTimeLogDatabase
import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration as JavaDuration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

enum class ToggleOutcome {
    STARTED,
    STOPPED,
    STAMPED,
    NO_OP,
}

@Singleton
class TrackerRepository internal constructor(
    private val trackerDao: TrackerDao,
    private val timestampRecordDao: TimestampRecordDao,
    private val zoneProvider: () -> ZoneId,
    private val nowProvider: () -> Long,
    private val dayFlow: Flow<LocalDate>,
    private val transactionRunner: suspend (suspend () -> Any?) -> Any? = { it() },
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    @Inject
    constructor(
        database: SimpleTimeLogDatabase,
        trackerDao: TrackerDao,
        timestampRecordDao: TimestampRecordDao,
    ) : this(
        trackerDao = trackerDao,
        timestampRecordDao = timestampRecordDao,
        zoneProvider = { ZoneId.systemDefault() },
        nowProvider = { System.currentTimeMillis() },
        dayFlow = midnightDayFlow { ZoneId.systemDefault() },
        transactionRunner = { block -> database.withTransaction { block() } },
        computeDispatcher = Dispatchers.Default,
    )

    private val toggleMutex = Mutex()
    private val dayRefreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val lastWidgetNotifiedDateAndZone = AtomicReference<Pair<LocalDate, ZoneId>?>(null)

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> inTransaction(block: suspend () -> T): T =
        transactionRunner { block() } as T

    /**
     * Re-evaluates the current local date and timezone boundary (for example on Activity ON_RESUME)
     * so `todayRecords` and Timeline grouping never stay stale after device sleep or timezone changes.
     * Returns true when the local date or timezone actually changed since the last check.
     */
    fun refreshDayBoundary(): Boolean {
        val zone = zoneProvider()
        val current = Instant.ofEpochMilli(nowProvider()).atZone(zone).toLocalDate() to zone
        val previous = lastWidgetNotifiedDateAndZone.getAndSet(current)
        dayRefreshTrigger.tryEmit(Unit)
        return previous != null && previous != current
    }

    private fun observeDateAndZone(): Flow<Pair<LocalDate, ZoneId>> = merge(
        dayFlow.map { it to zoneProvider() },
        dayRefreshTrigger.map {
            val zone = zoneProvider()
            Instant.ofEpochMilli(nowProvider()).atZone(zone).toLocalDate() to zone
        },
    ).map { pair ->
        // Seed initial baseline if unset, without overwriting across ON_START re-subscription
        // so ON_RESUME's refreshDayBoundary() still detects midnight/timezone transitions.
        lastWidgetNotifiedDateAndZone.compareAndSet(null, pair)
        pair
    }.distinctUntilChanged()

    fun observeCurrentDate(): Flow<LocalDate> = observeDateAndZone()
        .map { it.first }
        .distinctUntilChanged()

    fun getAllTrackers(): Flow<List<Tracker>> = combine(
        trackerDao.getAllTrackers(),
        timestampRecordDao.observeRecordCount(),
        observeDateAndZone(),
    ) { trackers, _, (today, zone) ->
        val (todayStart, todayEnd) = todayBoundsMs(today, zone)
        val stats = timestampRecordDao.getTrackerStatsSnapshot(todayStart, todayEnd)
        mapTrackers(trackers, stats)
    }

    fun getArchivedTrackers(): Flow<List<Tracker>> = combine(
        trackerDao.getArchivedTrackers(),
        timestampRecordDao.observeRecordCount(),
        observeDateAndZone(),
    ) { trackers, _, (today, zone) ->
        val (todayStart, todayEnd) = todayBoundsMs(today, zone)
        val stats = timestampRecordDao.getTrackerStatsSnapshot(todayStart, todayEnd)
        mapTrackers(trackers, stats)
    }

    suspend fun getActiveTrackersSnapshot(): List<Tracker> {
        val trackers = trackerDao.getActiveTrackersSnapshot()
        val zone = zoneProvider()
        val (todayStart, todayEnd) = todayBoundsMs(LocalDate.now(zone), zone)
        val stats = timestampRecordDao.getTrackerStatsSnapshot(todayStart, todayEnd)
        return mapTrackers(trackers, stats)
    }

    suspend fun createTracker(
        name: String,
        emoji: String? = null,
        colorHex: String? = null,
        mode: TrackerMode = TrackerMode.SPAN,
    ): Long {
        val nextSortOrder = trackerDao.getNextSortOrder()
        val tracker = TrackerEntity(
            name = name.trim(),
            emoji = emoji?.ifBlank { null },
            colorHex = colorHex,
            createdAt = nowProvider(),
            mode = mode.name,
            sortOrder = nextSortOrder,
        )
        return trackerDao.insertTracker(tracker)
    }

    /**
     * Creates a temporary quick-log span tracker at the top of the list and immediately starts it.
     * Returns the new tracker ID and resolved unique name.
     */
    suspend fun quickStartTracker(baseName: String): Pair<Long, String> = toggleMutex.withLock {
        inTransaction {
            val existingNames = trackerDao.getActiveTrackersSnapshot()
                .map { it.name.trim().lowercase() }
                .toSet()
            val resolvedName = resolveUniqueQuickLogName(baseName, existingNames)
            val topSortOrder = trackerDao.getTopSortOrder()
            val now = nowProvider()
            val trackerId = trackerDao.insertTracker(
                TrackerEntity(
                    name = resolvedName,
                    emoji = null,
                    colorHex = null,
                    createdAt = now,
                    mode = TrackerMode.SPAN.name,
                    sortOrder = topSortOrder,
                    isQuickLog = true,
                ),
            )
            timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = now,
                ),
            )
            trackerId to resolvedName
        }
    }

    /**
     * Moves all records from a temporary quick-log tracker into an existing active tracker and removes
     * the temporary tracker. Returns the target tracker's name, or null if missing/archived.
     */
    suspend fun assignQuickLogToTracker(
        sourceTrackerId: Long,
        targetTrackerId: Long,
    ): String? = toggleMutex.withLock {
        if (sourceTrackerId == targetTrackerId) return@withLock null
        inTransaction {
            val source = trackerDao.getTrackerById(sourceTrackerId) ?: return@inTransaction null
            val target = trackerDao.getTrackerById(targetTrackerId) ?: return@inTransaction null
            if (target.isArchived) return@inTransaction null
            val sourceRunning = timestampRecordDao.getRunningRecord(sourceTrackerId)
            if (sourceRunning != null) {
                if (parseTrackerMode(target.mode) == TrackerMode.INSTANT) {
                    timestampRecordDao.stopRunningForTracker(sourceTrackerId, endTime = nowProvider())
                } else if (timestampRecordDao.getRunningRecord(targetTrackerId) != null) {
                    timestampRecordDao.stopRunningForTracker(targetTrackerId, endTime = nowProvider())
                }
            }
            timestampRecordDao.reassignRecords(
                fromTrackerId = sourceTrackerId,
                toTrackerId = targetTrackerId,
            )
            trackerDao.deleteTracker(source)
            target.name
        }
    }

    suspend fun updateTracker(
        id: Long,
        name: String,
        emoji: String?,
        colorHex: String?,
        mode: TrackerMode? = null,
    ) = toggleMutex.withLock {
        inTransaction {
            val existing = trackerDao.getTrackerById(id) ?: return@inTransaction
            if (mode == TrackerMode.INSTANT) {
                timestampRecordDao.stopRunningForTracker(id, endTime = nowProvider())
            }
            trackerDao.updateTracker(
                existing.copy(
                    name = name.trim(),
                    emoji = emoji?.ifBlank { null },
                    colorHex = colorHex,
                    mode = mode?.name ?: existing.mode,
                    isQuickLog = false,
                ),
            )
        }
    }

    suspend fun archiveTracker(id: Long) = toggleMutex.withLock {
        inTransaction {
            timestampRecordDao.stopRunningForTracker(id, endTime = nowProvider())
            trackerDao.archiveTracker(id)
        }
    }

    suspend fun restoreTracker(id: Long) {
        trackerDao.restoreTracker(id)
    }

    suspend fun archiveTrackers(ids: List<Long>): Int = toggleMutex.withLock {
        if (ids.isEmpty()) return@withLock 0
        inTransaction {
            timestampRecordDao.stopRunningForTrackers(ids, endTime = nowProvider())
            trackerDao.archiveTrackers(ids)
        }
    }

    suspend fun restoreTrackers(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        return trackerDao.restoreTrackers(ids)
    }

    suspend fun deleteTrackers(ids: List<Long>): Int = toggleMutex.withLock {
        if (ids.isEmpty()) return@withLock 0
        trackerDao.deleteTrackers(ids)
    }

    suspend fun reorderTrackers(orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        toggleMutex.withLock {
            inTransaction {
                orderedIds.forEachIndexed { index, id ->
                    trackerDao.updateSortOrder(id = id, sortOrder = index)
                }
            }
        }
    }

    suspend fun updateLastRecordNote(trackerId: Long, note: String?) {
        toggleMutex.withLock {
            inTransaction {
                val records = timestampRecordDao.getCompletedRecords(trackerId, limit = 1)
                val lastRecord = records.firstOrNull() ?: return@inTransaction
                timestampRecordDao.updateNote(
                    id = lastRecord.id,
                    note = note?.trim()?.ifBlank { null },
                )
            }
        }
    }

    suspend fun deleteTracker(id: Long) = toggleMutex.withLock {
        val tracker = trackerDao.getTrackerById(id)
        if (tracker != null) {
            trackerDao.deleteTracker(tracker)
        }
    }

    suspend fun startTracker(trackerId: Long): Long = toggleMutex.withLock {
        val tracker = trackerDao.getTrackerById(trackerId)
        if (tracker == null || tracker.isArchived) return@withLock -1L
        if (parseTrackerMode(tracker.mode) == TrackerMode.INSTANT) {
            val now = nowProvider()
            return@withLock timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = now,
                    endTimestamp = now,
                    deltaDurationMs = 0L,
                ),
            )
        }

        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            return@withLock runningRecord.id
        }

        val record = TimestampRecordEntity(
            trackerId = trackerId,
            startTimestamp = nowProvider(),
        )
        timestampRecordDao.insertRecord(record)
    }

    suspend fun stopTracker(trackerId: Long): Boolean = toggleMutex.withLock {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId) ?: return@withLock false
        val endTime = nowProvider()
        val effectiveEnd = endTime.coerceAtLeast(runningRecord.startTimestamp)
        val delta = effectiveEnd - runningRecord.startTimestamp

        val updatedRecord = runningRecord.copy(
            endTimestamp = effectiveEnd,
            deltaDurationMs = delta,
        )
        timestampRecordDao.updateRecord(updatedRecord)
        true
    }

    suspend fun logInstantStamp(trackerId: Long, note: String? = null): Long = toggleMutex.withLock {
        val tracker = trackerDao.getTrackerById(trackerId)
        if (tracker == null || tracker.isArchived) return@withLock -1L
        val now = nowProvider()
        timestampRecordDao.insertRecord(
            TimestampRecordEntity(
                trackerId = trackerId,
                startTimestamp = now,
                endTimestamp = now,
                deltaDurationMs = 0L,
                note = note?.trim()?.ifBlank { null },
            ),
        )
    }

    /**
     * Toggles a span tracker (start <-> stop) or logs an instant timestamp for an INSTANT tracker.
     * Returns [ToggleOutcome] computed inside the repository mutex so callers avoid TOCTOU races.
     */
    suspend fun toggleTracker(trackerId: Long): ToggleOutcome = toggleMutex.withLock {
        val tracker = trackerDao.getTrackerById(trackerId)
        if (tracker == null || tracker.isArchived) return@withLock ToggleOutcome.NO_OP
        if (parseTrackerMode(tracker.mode) == TrackerMode.INSTANT) {
            val now = nowProvider()
            timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = now,
                    endTimestamp = now,
                    deltaDurationMs = 0L,
                ),
            )
            return@withLock ToggleOutcome.STAMPED
        }

        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            val endTime = nowProvider()
            val effectiveEnd = endTime.coerceAtLeast(runningRecord.startTimestamp)
            val delta = effectiveEnd - runningRecord.startTimestamp
            timestampRecordDao.updateRecord(
                runningRecord.copy(endTimestamp = effectiveEnd, deltaDurationMs = delta),
            )
            ToggleOutcome.STOPPED
        } else {
            timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = nowProvider(),
                ),
            )
            ToggleOutcome.STARTED
        }
    }

    suspend fun addManualRecord(
        trackerId: Long,
        startTimestampMs: Long,
        endTimestampMs: Long?,
        note: String?,
    ): Long {
        if (endTimestampMs != null && endTimestampMs < startTimestampMs) {
            throw IllegalArgumentException("End timestamp must be >= start timestamp")
        }
        val effectiveEnd = endTimestampMs ?: startTimestampMs
        val delta = (effectiveEnd - startTimestampMs).coerceAtLeast(0L)
        return timestampRecordDao.insertRecord(
            TimestampRecordEntity(
                trackerId = trackerId,
                startTimestamp = startTimestampMs,
                endTimestamp = effectiveEnd,
                deltaDurationMs = delta,
                note = note?.trim()?.ifBlank { null },
            ),
        )
    }

    suspend fun updateRecord(
        recordId: Long,
        startTimestampMs: Long,
        endTimestampMs: Long?,
        note: String?,
    ) = toggleMutex.withLock {
        val existing = timestampRecordDao.getRecordById(recordId) ?: return@withLock
        // Never re-open a record that was already stopped while the editor dialog was open.
        val effectiveEnd = endTimestampMs ?: existing.endTimestamp
        if (effectiveEnd != null && effectiveEnd < startTimestampMs) {
            throw IllegalArgumentException("End timestamp must be >= start timestamp")
        }
        val delta = effectiveEnd?.let { (it - startTimestampMs).coerceAtLeast(0L) }
        timestampRecordDao.updateRecord(
            existing.copy(
                startTimestamp = startTimestampMs,
                endTimestamp = effectiveEnd,
                deltaDurationMs = delta,
                note = note?.trim()?.ifBlank { null },
            ),
        )
    }

    suspend fun stopAllRunning(): Int = toggleMutex.withLock {
        timestampRecordDao.stopAllRunning(endTime = nowProvider())
    }

    fun getTimelineEvents(): Flow<List<TimelineDayGroup>> = combine(
        trackerDao.getAllTrackers(),
        timestampRecordDao.getAllRecords(),
        observeDateAndZone(),
    ) { trackers, records, (_, zone) ->
        val activeIds = trackers.map { it.id }.toSet()
        val activeRecords = records.filter { it.trackerId in activeIds }
        groupTimelineEvents(
            trackers = trackers,
            records = activeRecords,
            zone = zone,
        )
    }

    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecord>> {
        return timestampRecordDao.getRecordsForTracker(trackerId).map { records ->
            records.map { it.toDomain() }
        }
    }

    suspend fun deleteRecord(recordId: Long) {
        timestampRecordDao.deleteRecordById(recordId)
    }

    suspend fun exportJson(): Pair<String, Int> {
        val (trackers, records) = inTransaction {
            trackerDao.getAllTrackersSnapshot() to timestampRecordDao.getAllRecordsSnapshot()
        }
        val json = withContext(computeDispatcher) {
            BackupManager.exportToJson(trackers, records)
        }
        return json to records.size
    }

    suspend fun exportCsv(): Pair<String, Int> {
        val (trackers, records) = inTransaction {
            trackerDao.getAllTrackersSnapshot() to timestampRecordDao.getAllRecordsSnapshot()
        }
        val csv = withContext(computeDispatcher) {
            BackupManager.exportToCsv(trackers, records)
        }
        return csv to records.size
    }

    suspend fun importJson(raw: String): ImportSummary {
        val parsed = withContext(computeDispatcher) {
            BackupManager.parseJson(raw)
        }
        return importParsedTrackers(parsed)
    }

    internal suspend fun importParsedTrackers(parsed: List<BackupTrackerRecord>): ImportSummary {
        if (parsed.isEmpty()) return ImportSummary(0, 0)
        return toggleMutex.withLock {
            inTransaction {
                val existingByName = trackerDao.getAllTrackersSnapshot()
                    .associateBy { it.name.trim().lowercase() to it.isArchived }
                    .toMutableMap()
                val allExistingRecords = timestampRecordDao.getAllRecordsSnapshot()
                val existingRecords = allExistingRecords
                    .map { Triple(it.trackerId, it.startTimestamp, it.endTimestamp) }
                    .toMutableSet()
                val runningTrackerIds = allExistingRecords
                    .filter { it.endTimestamp == null }
                    .map { it.trackerId }
                    .toMutableSet()

                var trackersImported = 0
                var recordsImported = 0
                var nextOrder = trackerDao.getNextSortOrder()

                for (item in parsed) {
                    val key = item.name.trim().lowercase() to item.isArchived
                    val existingEntity = existingByName[key]
                    val trackerId: Long
                    val effectiveMode: TrackerMode
                    val effectiveIsArchived: Boolean
                    if (existingEntity != null) {
                        trackerId = existingEntity.id
                        effectiveMode = parseTrackerMode(existingEntity.mode)
                        effectiveIsArchived = existingEntity.isArchived
                    } else {
                        val newEntity = TrackerEntity(
                            name = item.name.trim(),
                            emoji = item.emoji,
                            colorHex = item.colorHex,
                            createdAt = item.createdAt,
                            isArchived = item.isArchived,
                            mode = item.mode.name,
                            sortOrder = nextOrder++,
                            isQuickLog = item.isQuickLog,
                        )
                        val insertedId = trackerDao.insertTracker(newEntity)
                        existingByName[key] = newEntity.copy(id = insertedId)
                        trackersImported++
                        trackerId = insertedId
                        effectiveMode = item.mode
                        effectiveIsArchived = item.isArchived
                    }

                    val toInsert = item.records.mapNotNull { rec ->
                        val normalizedEnd: Long?
                        val normalizedDelta: Long?
                        if (rec.endTimestamp == null) {
                            if (effectiveMode == TrackerMode.INSTANT || effectiveIsArchived) {
                                normalizedEnd = rec.startTimestamp
                                normalizedDelta = 0L
                            } else if (runningTrackerIds.add(trackerId)) {
                                normalizedEnd = null
                                normalizedDelta = null
                            } else {
                                return@mapNotNull null
                            }
                        } else {
                            if (rec.endTimestamp < rec.startTimestamp) return@mapNotNull null
                            normalizedEnd = rec.endTimestamp
                            normalizedDelta = (rec.endTimestamp - rec.startTimestamp).coerceAtLeast(0L)
                        }

                        val sig = Triple(trackerId, rec.startTimestamp, normalizedEnd)
                        if (existingRecords.add(sig)) {
                            TimestampRecordEntity(
                                trackerId = trackerId,
                                startTimestamp = rec.startTimestamp,
                                endTimestamp = normalizedEnd,
                                deltaDurationMs = normalizedDelta,
                                note = rec.note,
                            )
                        } else {
                            null
                        }
                    }
                    if (toInsert.isNotEmpty()) {
                        timestampRecordDao.insertRecords(toInsert)
                        recordsImported += toInsert.size
                    }
                }
                ImportSummary(trackersImported, recordsImported)
            }
        }
    }

    companion object {
        internal fun resolveUniqueQuickLogName(
            baseName: String,
            existingNamesLower: Set<String>,
        ): String {
            val base = baseName.trim().ifEmpty { "Quick log" }
            if (base.lowercase() !in existingNamesLower) return base
            var suffix = 2
            while ("$base $suffix".lowercase() in existingNamesLower) {
                suffix++
            }
            return "$base $suffix"
        }

        /**
         * Emits today's [LocalDate] immediately and again just after each local midnight.
         */
        fun midnightDayFlow(zoneProvider: () -> ZoneId): Flow<LocalDate> = flow {
            while (true) {
                val zone = zoneProvider()
                val now = ZonedDateTime.now(zone)
                emit(now.toLocalDate())
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
                val delayMs = JavaDuration.between(Instant.now(), nextMidnight.toInstant())
                    .toMillis()
                    .coerceAtLeast(1_000L) + 250L
                delay(delayMs)
            }
        }
    }
}
