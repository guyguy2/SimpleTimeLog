package com.deltatime.data.repository

import com.deltatime.data.entity.TimestampRecordEntity
import com.deltatime.data.entity.TrackerEntity
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.TimelineEvent
import com.deltatime.domain.model.TimestampRecord
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds

internal fun TimestampRecordEntity.toDomain(): TimestampRecord = TimestampRecord(
    id = id,
    trackerId = trackerId,
    startTimestamp = Instant.ofEpochMilli(startTimestamp),
    endTimestamp = endTimestamp?.let { Instant.ofEpochMilli(it) },
    deltaDuration = deltaDurationMs?.milliseconds,
    note = note
)

internal fun mapTrackers(
    trackers: List<TrackerEntity>,
    allRecords: List<TimestampRecordEntity>,
    today: LocalDate,
    zone: ZoneId
): List<Tracker> = trackers.map { trackerEntity ->
    val trackerRecords = allRecords.filter { it.trackerId == trackerEntity.id }
    val runningRecord = trackerRecords.firstOrNull { it.endTimestamp == null }
    val completedRecords = trackerRecords.filter { it.endTimestamp != null }

    val state = when {
        runningRecord != null -> TrackerState.Running(
            since = Instant.ofEpochMilli(runningRecord.startTimestamp)
        )
        completedRecords.isNotEmpty() -> TrackerState.Completed(
            lastDelta = (completedRecords.first().deltaDurationMs ?: 0).milliseconds
        )
        else -> TrackerState.Idle
    }

    val deltas = completedRecords.mapNotNull { it.deltaDurationMs }
    val averageDelta = if (deltas.isNotEmpty()) {
        (deltas.sum() / deltas.size).milliseconds
    } else null

    val todayRecords = completedRecords.count { record ->
        Instant.ofEpochMilli(record.startTimestamp).atZone(zone).toLocalDate() == today
    }

    Tracker(
        id = trackerEntity.id,
        name = trackerEntity.name,
        emoji = trackerEntity.emoji,
        colorHex = trackerEntity.colorHex,
        state = state,
        currentStartTime = runningRecord?.let { Instant.ofEpochMilli(it.startTimestamp) },
        lastDelta = completedRecords.firstOrNull()?.deltaDurationMs?.milliseconds,
        averageDelta = averageDelta,
        totalRecords = completedRecords.size,
        todayRecords = todayRecords
    )
}

internal fun groupTimelineEvents(
    trackers: List<TrackerEntity>,
    records: List<TimestampRecordEntity>,
    zone: ZoneId
): List<TimelineDayGroup> {
    val trackerMap = trackers.associateBy { it.id }
    return records
        .map { record ->
            val tracker = trackerMap[record.trackerId]
            TimelineEvent(
                record = record.toDomain(),
                trackerName = tracker?.name ?: "Unknown",
                trackerEmoji = tracker?.emoji,
                trackerColorHex = tracker?.colorHex
            )
        }
        .groupBy { event ->
            event.record.startTimestamp.atZone(zone).toLocalDate()
        }
        .map { (date, events) ->
            TimelineDayGroup(
                date = date,
                events = events.sortedByDescending { it.record.startTimestamp }
            )
        }
        .sortedByDescending { it.date }
}
