package com.deltatime.data.repository

import com.deltatime.data.dao.TrackerStatsRow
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
    stats: List<TrackerStatsRow>
): List<Tracker> {
    val statsById = stats.associateBy { it.trackerId }
    return trackers.map { trackerEntity ->
        val s = statsById[trackerEntity.id]
        val state = when {
            s?.runningSince != null -> TrackerState.Running(
                since = Instant.ofEpochMilli(s.runningSince)
            )
            s?.lastDeltaMs != null -> TrackerState.Completed(
                lastDelta = s.lastDeltaMs.milliseconds
            )
            else -> TrackerState.Idle
        }

        Tracker(
            id = trackerEntity.id,
            name = trackerEntity.name,
            emoji = trackerEntity.emoji,
            colorHex = trackerEntity.colorHex,
            state = state,
            currentStartTime = s?.runningSince?.let { Instant.ofEpochMilli(it) },
            lastDelta = s?.lastDeltaMs?.milliseconds,
            averageDelta = s?.averageDeltaMs?.toLong()?.milliseconds,
            totalRecords = s?.totalRecords ?: 0,
            todayRecords = s?.todayRecords ?: 0
        )
    }
}

internal fun todayBoundsMs(today: LocalDate, zone: ZoneId): Pair<Long, Long> {
    val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return start to end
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
