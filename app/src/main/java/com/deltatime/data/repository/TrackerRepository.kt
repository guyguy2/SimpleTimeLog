package com.deltatime.data.repository

import com.deltatime.data.dao.TimestampRecordDao
import com.deltatime.data.dao.TrackerDao
import com.deltatime.data.entity.TimestampRecordEntity
import com.deltatime.data.entity.TrackerEntity
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.TimestampRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackerRepository @Inject constructor(
    private val trackerDao: TrackerDao,
    private val timestampRecordDao: TimestampRecordDao
) {
    private val toggleMutex = Mutex()

    fun getAllTrackers(): Flow<List<Tracker>> = combine(
        trackerDao.getAllTrackers(),
        timestampRecordDao.observeRecordCount()
    ) { trackers, _ ->
        val zone = ZoneId.systemDefault()
        val (todayStart, todayEnd) = todayBoundsMs(LocalDate.now(zone), zone)
        val stats = timestampRecordDao.getTrackerStatsSnapshot(todayStart, todayEnd)
        mapTrackers(trackers, stats)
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

    suspend fun archiveTrackers(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        return trackerDao.archiveTrackers(ids)
    }

    suspend fun deleteTrackers(ids: List<Long>): Int {
        if (ids.isEmpty()) return 0
        return trackerDao.deleteTrackers(ids)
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

    fun getTimelineEvents(): Flow<List<TimelineDayGroup>> = combine(
        trackerDao.getAllTrackers(),
        timestampRecordDao.getAllRecords()
    ) { trackers, records ->
        groupTimelineEvents(
            trackers = trackers,
            records = records,
            zone = ZoneId.systemDefault()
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
}
