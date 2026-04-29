package com.deltatime.data.repository

import androidx.compose.ui.graphics.Color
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

                val averageDelta = if (completedRecords.isNotEmpty()) {
                    val avgMs = completedRecords.mapNotNull { it.deltaDurationMs }.average()
                    avgMs.toLong().milliseconds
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
                    color = trackerEntity.colorHex?.let { parseColor(it) },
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

    suspend fun getTrackerById(id: Long): Tracker? {
        val trackerEntity = trackerDao.getTrackerById(id) ?: return null
        val runningRecord = timestampRecordDao.getRunningRecord(id)
        val completedRecords = timestampRecordDao.getCompletedRecords(id)

        val state = when {
            runningRecord != null -> TrackerState.Running(
                since = Instant.ofEpochMilli(runningRecord.startTimestamp)
            )
            completedRecords.isNotEmpty() -> TrackerState.Completed(
                lastDelta = (completedRecords.first().deltaDurationMs ?: 0).milliseconds
            )
            else -> TrackerState.Idle
        }

        val averageDelta = if (completedRecords.isNotEmpty()) {
            val avgMs = completedRecords.mapNotNull { it.deltaDurationMs }.average()
            avgMs.toLong().milliseconds
        } else null

        val today = LocalDate.now()
        val todayRecords = completedRecords.count { record ->
            val recordDate = Instant.ofEpochMilli(record.startTimestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            recordDate == today
        }

        return Tracker(
            id = trackerEntity.id,
            name = trackerEntity.name,
            emoji = trackerEntity.emoji,
            color = trackerEntity.colorHex?.let { parseColor(it) },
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

    suspend fun startTracker(trackerId: Long): Long {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            return runningRecord.id
        }

        val record = TimestampRecordEntity(
            trackerId = trackerId,
            startTimestamp = System.currentTimeMillis()
        )
        return timestampRecordDao.insertRecord(record)
    }

    suspend fun stopTracker(trackerId: Long) {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId) ?: return
        val endTime = System.currentTimeMillis()
        val delta = endTime - runningRecord.startTimestamp

        val updatedRecord = runningRecord.copy(
            endTimestamp = endTime,
            deltaDurationMs = delta
        )
        timestampRecordDao.updateRecord(updatedRecord)
    }

    suspend fun toggleTracker(trackerId: Long) {
        val runningRecord = timestampRecordDao.getRunningRecord(trackerId)
        if (runningRecord != null) {
            stopTracker(trackerId)
        } else {
            startTracker(trackerId)
        }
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
                        trackerColor = tracker?.colorHex?.let { parseColor(it) }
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

    private fun parseColor(hex: String): Color? {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
