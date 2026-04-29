package com.deltatime.data.repository

import com.deltatime.data.dao.TimestampRecordDao
import com.deltatime.data.dao.TrackerDao
import com.deltatime.data.entity.TimestampRecordEntity
import com.deltatime.data.entity.TrackerEntity
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.TimelineEvent
import com.deltatime.domain.model.TimestampRecord
import com.deltatime.domain.model.TrackerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

@Singleton
class TrackerRepository @Inject constructor(
    private val trackerDao: TrackerDao,
    private val timestampRecordDao: TimestampRecordDao
) {
    private val toggleMutex = Mutex()

    fun getAllTrackers(): Flow<List<Tracker>> {
        return combine(
            trackerDao.getAllTrackers(),
            timestampRecordDao.getAllRecords()
        ) { trackers, allRecords ->
            trackers.map { trackerEntity ->
                val trackerRecords = allRecords.filter { it.trackerId == trackerEntity.id }
                val runningRecord = trackerRecords.firstOrNull { it.endTimestamp == null }
                val completedRecords = trackerRecords.filter { it.endTimestamp != null }

                val state = when {
                    runningRecord != null -> TrackerState.Running(
                        since = Instant.ofEpochMilli(runningRecord.startTimestamp)
                    )
                    completedRecords.isNotEmpty() -> {
                        val lastCompleted = completedRecords.first()
                        TrackerState.Completed(
                            lastDelta = (lastCompleted.deltaDurationMs ?: 0).milliseconds
                        )
                    }
                    else -> TrackerState.Idle
                }

                val deltaList = completedRecords.mapNotNull { it.deltaDurationMs }
                val averageDelta = if (deltaList.isNotEmpty()) {
                    (deltaList.sum() / deltaList.size).milliseconds
                } else null

                val today = LocalDate.now()
                val todayRecords = completedRecords.count { record ->
                    val recordDate = Instant.ofEpochMilli(record.startTimestamp)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    recordDate == today
                }

                Tracker(
                    id = trackerEntity.id,
                    name = trackerEntity.name,
                    emoji = trackerEntity.emoji,
                    colorHex = trackerEntity.colorHex,
                    state = state,
                    currentStartTime = runningRecord?.let {
                        Instant.ofEpochMilli(it.startTimestamp)
                    },
                    lastDelta = completedRecords.firstOrNull()?.deltaDurationMs?.milliseconds,
                    averageDelta = averageDelta,
                    totalRecords = completedRecords.size,
                    todayRecords = todayRecords
                )
            }
        }
    }

    suspend fun createTracker(name: String, emoji: String? = null, colorHex: String? = null): Long {
        val tracker = TrackerEntity(
            name = name,
            emoji = emoji,
            colorHex = colorHex
        )
        return trackerDao.insertTracker(tracker)
    }

    suspend fun updateTracker(id: Long, name: String, emoji: String?, colorHex: String?) {
        val existing = trackerDao.getTrackerById(id) ?: return
        trackerDao.updateTracker(existing.copy(name = name, emoji = emoji, colorHex = colorHex))
    }

    suspend fun archiveTracker(id: Long) {
        trackerDao.archiveTracker(id)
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
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            return@withLock runningRecord.id
        }

        val record = TimestampRecordEntity(
            trackerId = trackerId,
            startTimestamp = System.currentTimeMillis()
        )
        timestampRecordDao.insertRecord(record)
    }

    suspend fun stopTracker(trackerId: Long) = toggleMutex.withLock {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId) ?: return@withLock
        val endTime = System.currentTimeMillis()
        val delta = endTime - runningRecord.startTimestamp

        val updatedRecord = runningRecord.copy(
            endTimestamp = endTime,
            deltaDurationMs = delta
        )
        timestampRecordDao.updateRecord(updatedRecord)
    }

    suspend fun toggleTracker(trackerId: Long) = toggleMutex.withLock {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            val endTime = System.currentTimeMillis()
            val delta = endTime - runningRecord.startTimestamp
            timestampRecordDao.updateRecord(
                runningRecord.copy(endTimestamp = endTime, deltaDurationMs = delta)
            )
        } else {
            timestampRecordDao.insertRecord(
                TimestampRecordEntity(
                    trackerId = trackerId,
                    startTimestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun stopAllRunning(): Int = toggleMutex.withLock {
        timestampRecordDao.stopAllRunning(endTime = System.currentTimeMillis())
    }

    fun getTimelineEvents(): Flow<List<TimelineDayGroup>> {
        return combine(
            trackerDao.getAllTrackers(),
            timestampRecordDao.getAllRecords()
        ) { trackers, records ->
            val trackerMap = trackers.associateBy { it.id }
            records
                .map { record ->
                    val tracker = trackerMap[record.trackerId]
                    TimelineEvent(
                        record = record.toDomainModel(),
                        trackerName = tracker?.name ?: "Unknown",
                        trackerEmoji = tracker?.emoji,
                        trackerColorHex = tracker?.colorHex
                    )
                }
                .groupBy { event ->
                    event.record.startTimestamp
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                }
                .map { (date, events) ->
                    TimelineDayGroup(
                        date = date,
                        events = events.sortedByDescending { it.record.startTimestamp }
                    )
                }
                .sortedByDescending { it.date }
        }
    }

    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecord>> {
        return timestampRecordDao.getRecordsForTracker(trackerId).map { records ->
            records.map { it.toDomainModel() }
        }
    }

    suspend fun deleteRecord(recordId: Long) {
        timestampRecordDao.deleteRecordById(recordId)
    }

    private fun TimestampRecordEntity.toDomainModel() = TimestampRecord(
        id = id,
        trackerId = trackerId,
        startTimestamp = Instant.ofEpochMilli(startTimestamp),
        endTimestamp = endTimestamp?.let { Instant.ofEpochMilli(it) },
        deltaDuration = deltaDurationMs?.milliseconds,
        note = note
    )
}
