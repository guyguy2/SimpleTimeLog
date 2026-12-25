package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.dao.TimestampRecordDao
import com.happypuppy.simpletimelog.data.dao.TrackerDao
import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration as JavaDuration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackerRepository internal constructor(
    private val trackerDao: TrackerDao,
    private val timestampRecordDao: TimestampRecordDao,
    private val zoneProvider: () -> ZoneId,
    private val nowProvider: () -> Long,
    private val dayFlow: Flow<LocalDate>,
) {
    @Inject
    constructor(
        trackerDao: TrackerDao,
        timestampRecordDao: TimestampRecordDao,
    ) : this(
        trackerDao = trackerDao,
        timestampRecordDao = timestampRecordDao,
        zoneProvider = { ZoneId.systemDefault() },
        nowProvider = { System.currentTimeMillis() },
        dayFlow = midnightDayFlow { ZoneId.systemDefault() },
    )

    private val toggleMutex = Mutex()
    private val dayRefreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /**
     * Re-evaluates the current local date boundary (for example on Activity ON_RESUME)
     * so `todayRecords` never stays stale after the device sleeps across midnight.
     */
    fun refreshDayBoundary() {
        dayRefreshTrigger.tryEmit(Unit)
    }

    fun getAllTrackers(): Flow<List<Tracker>> = combine(
        trackerDao.getAllTrackers(),
        timestampRecordDao.observeRecordCount(),
        dayFlow,
        dayRefreshTrigger.onStart { emit(Unit) },
    ) { trackers, _, today, _ ->
        val zone = zoneProvider()
        val (todayStart, todayEnd) = todayBoundsMs(today, zone)
        val stats = timestampRecordDao.getTrackerStatsSnapshot(todayStart, todayEnd)
        mapTrackers(trackers, stats)
    }

    fun getArchivedTrackers(): Flow<List<Tracker>> = combine(
        trackerDao.getArchivedTrackers(),
        timestampRecordDao.observeRecordCount(),
    ) { trackers, _ ->
        val zone = zoneProvider()
        val (todayStart, todayEnd) = todayBoundsMs(LocalDate.now(zone), zone)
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

    suspend fun updateTracker(
        id: Long,
        name: String,
        emoji: String?,
        colorHex: String?,
        mode: TrackerMode? = null,
    ) {
        val existing = trackerDao.getTrackerById(id) ?: return
        trackerDao.updateTracker(
            existing.copy(
                name = name.trim(),
                emoji = emoji?.ifBlank { null },
                colorHex = colorHex,
                mode = mode?.name ?: existing.mode,
            ),
        )
    }

    suspend fun archiveTracker(id: Long) {
        trackerDao.archiveTracker(id)
    }

    suspend fun restoreTracker(id: Long) {
        trackerDao.restoreTracker(id)
    }

    suspend fun archiveTrackers(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        return trackerDao.archiveTrackers(ids)
    }

    suspend fun restoreTrackers(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        return trackerDao.restoreTrackers(ids)
    }

    suspend fun deleteTrackers(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        return trackerDao.deleteTrackers(ids)
    }

    suspend fun reorderTrackers(orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        val existing = trackerDao.getActiveTrackersSnapshot().associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { index, id ->
            existing[id]?.copy(sortOrder = index)
        }
        if (updated.isNotEmpty()) {
            trackerDao.updateTrackers(updated)
        }
    }

    suspend fun updateLastRecordNote(trackerId: Long, note: String?) {
        val records = timestampRecordDao.getCompletedRecords(trackerId, limit = 1)
        val lastRecord = records.firstOrNull() ?: return
        timestampRecordDao.updateRecord(lastRecord.copy(note = note?.ifBlank { null }))
    }

    suspend fun deleteTracker(id: Long) {
        val tracker = trackerDao.getTrackerById(id)
        if (tracker != null) {
            trackerDao.deleteTracker(tracker)
        }
    }

    suspend fun startTracker(trackerId: Long): Long = toggleMutex.withLock {
        val tracker = trackerDao.getTrackerById(trackerId)
        if (tracker != null && parseTrackerMode(tracker.mode) == TrackerMode.INSTANT) {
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

    suspend fun stopTracker(trackerId: Long) = toggleMutex.withLock {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId) ?: return@withLock
        val endTime = nowProvider()
        val delta = (endTime - runningRecord.startTimestamp).coerceAtLeast(0L)

        val updatedRecord = runningRecord.copy(
            endTimestamp = endTime,
            deltaDurationMs = delta,
        )
        timestampRecordDao.updateRecord(updatedRecord)
    }

    suspend fun logInstantStamp(trackerId: Long, note: String? = null): Long = toggleMutex.withLock {
        val now = nowProvider()
        timestampRecordDao.insertRecord(
            TimestampRecordEntity(
                trackerId = trackerId,
                startTimestamp = now,
                endTimestamp = now,
                deltaDurationMs = 0L,
                note = note?.ifBlank { null },
            ),
        )
    }

    /**
     * Toggles a span tracker (start <-> stop) or logs an instant timestamp for an INSTANT tracker.
     * Returns true when an instant stamp was recorded.
     */
    suspend fun toggleTracker(trackerId: Long): Boolean = toggleMutex.withLock {
        val tracker = trackerDao.getTrackerById(trackerId)
        if (tracker != null && parseTrackerMode(tracker.mode) == TrackerMode.INSTANT) {
            val now = nowProvider()
            timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = now,
                    endTimestamp = now,
                    deltaDurationMs = 0L,
                ),
            )
            return@withLock true
        }

        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            val endTime = nowProvider()
            val delta = (endTime - runningRecord.startTimestamp).coerceAtLeast(0L)
            timestampRecordDao.updateRecord(
                runningRecord.copy(endTimestamp = endTime, deltaDurationMs = delta),
            )
        } else {
            timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = nowProvider(),
                ),
            )
        }
        false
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
                note = note?.ifBlank { null },
            ),
        )
    }

    suspend fun updateRecord(
        recordId: Long,
        startTimestampMs: Long,
        endTimestampMs: Long?,
        note: String?,
    ) {
        if (endTimestampMs != null && endTimestampMs < startTimestampMs) {
            throw IllegalArgumentException("End timestamp must be >= start timestamp")
        }
        val existing = timestampRecordDao.getRecordById(recordId) ?: return
        val delta = endTimestampMs?.let { (it - startTimestampMs).coerceAtLeast(0L) }
        timestampRecordDao.updateRecord(
            existing.copy(
                startTimestamp = startTimestampMs,
                endTimestamp = endTimestampMs,
                deltaDurationMs = delta,
                note = note?.ifBlank { null },
            ),
        )
    }

    suspend fun stopAllRunning(): Int = toggleMutex.withLock {
        timestampRecordDao.stopAllRunning(endTime = nowProvider())
    }

    fun getTimelineEvents(): Flow<List<TimelineDayGroup>> = combine(
        trackerDao.getAllTrackers(),
        timestampRecordDao.getAllRecords(),
    ) { trackers, records ->
        val activeIds = trackers.map { it.id }.toSet()
        val activeRecords = records.filter { it.trackerId in activeIds }
        groupTimelineEvents(
            trackers = trackers,
            records = activeRecords,
            zone = zoneProvider(),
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
        val trackers = trackerDao.getAllTrackersSnapshot()
        val records = timestampRecordDao.getAllRecordsSnapshot()
        return BackupManager.exportToJson(trackers, records) to records.size
    }

    suspend fun exportCsv(): Pair<String, Int> {
        val trackers = trackerDao.getAllTrackersSnapshot()
        val records = timestampRecordDao.getAllRecordsSnapshot()
        return BackupManager.exportToCsv(trackers, records) to records.size
    }

    suspend fun importJson(raw: String): ImportSummary {
        val parsed = BackupManager.parseJson(raw)
        return importParsedTrackers(parsed)
    }

    suspend fun importCsv(raw: String): ImportSummary {
        val parsed = BackupManager.parseCsv(raw)
        return importParsedTrackers(parsed)
    }

    private suspend fun importParsedTrackers(parsed: List<BackupTrackerRecord>): ImportSummary {
        if (parsed.isEmpty()) return ImportSummary(0, 0)
        val existingByName = trackerDao.getAllTrackersSnapshot()
            .associateBy { it.name.trim().lowercase() }
            .toMutableMap()
        val existingRecords = timestampRecordDao.getAllRecordsSnapshot()
            .map { Triple(it.trackerId, it.startTimestamp, it.endTimestamp) }
            .toMutableSet()

        var trackersImported = 0
        var recordsImported = 0
        var nextOrder = trackerDao.getNextSortOrder()

        for (item in parsed) {
            val key = item.name.trim().lowercase()
            val trackerId = existingByName[key]?.id ?: run {
                val newEntity = TrackerEntity(
                    name = item.name.trim(),
                    emoji = item.emoji,
                    colorHex = item.colorHex,
                    createdAt = item.createdAt,
                    isArchived = item.isArchived,
                    mode = item.mode.name,
                    sortOrder = nextOrder++,
                )
                val insertedId = trackerDao.insertTracker(newEntity)
                existingByName[key] = newEntity.copy(id = insertedId)
                trackersImported++
                insertedId
            }

            val toInsert = item.records.mapNotNull { rec ->
                val sig = Triple(trackerId, rec.startTimestamp, rec.endTimestamp)
                if (existingRecords.add(sig)) {
                    TimestampRecordEntity(
                        trackerId = trackerId,
                        startTimestamp = rec.startTimestamp,
                        endTimestamp = rec.endTimestamp,
                        deltaDurationMs = rec.deltaDurationMs,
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
        return ImportSummary(trackersImported, recordsImported)
    }

    companion object {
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
