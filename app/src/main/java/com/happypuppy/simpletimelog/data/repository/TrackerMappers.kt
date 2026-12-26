package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.dao.TrackerStatsRow
import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.TimelineEvent
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal fun parseTrackerMode(raw: String?): TrackerMode {
    if (raw.isNullOrBlank()) return TrackerMode.SPAN
    return try {
        TrackerMode.valueOf(raw)
    } catch (_: IllegalArgumentException) {
        TrackerMode.SPAN
    }
}

internal fun TimestampRecordEntity.toDomain(): TimestampRecord = TimestampRecord(
    id = id,
    trackerId = trackerId,
    startTimestamp = Instant.ofEpochMilli(startTimestamp),
    endTimestamp = endTimestamp?.let { Instant.ofEpochMilli(it) },
    deltaDuration = deltaDurationMs?.milliseconds,
    note = note,
)

internal fun mapTrackers(
    trackers: List<TrackerEntity>,
    stats: List<TrackerStatsRow>,
): List<Tracker> {
    val statsById = stats.associateBy { it.trackerId }
    return trackers.map { trackerEntity ->
        val mode = parseTrackerMode(trackerEntity.mode)
        val s = statsById[trackerEntity.id]
        val state = when {
            s?.runningSince != null -> TrackerState.Running(
                since = Instant.ofEpochMilli(s.runningSince),
            )
            mode == TrackerMode.INSTANT && s?.lastTimestampMs != null -> TrackerState.Stamped(
                at = Instant.ofEpochMilli(s.lastTimestampMs),
            )
            s?.lastDeltaMs != null -> TrackerState.Completed(
                lastDelta = s.lastDeltaMs.milliseconds,
            )
            else -> TrackerState.Idle
        }

        Tracker(
            id = trackerEntity.id,
            name = trackerEntity.name,
            emoji = trackerEntity.emoji,
            colorHex = trackerEntity.colorHex,
            mode = mode,
            sortOrder = trackerEntity.sortOrder,
            isArchived = trackerEntity.isArchived,
            isQuickLog = trackerEntity.isQuickLog,
            state = state,
            currentStartTime = s?.runningSince?.let { Instant.ofEpochMilli(it) },
            lastTimestamp = s?.lastTimestampMs?.let { Instant.ofEpochMilli(it) },
            lastEndTimestamp = s?.lastEndTimestampMs?.let { Instant.ofEpochMilli(it) },
            lastDelta = if (mode == TrackerMode.SPAN) s?.lastDeltaMs?.milliseconds else null,
            averageDelta = if (mode == TrackerMode.SPAN) s?.averageDeltaMs?.toLong()?.milliseconds else null,
            minDelta = if (mode == TrackerMode.SPAN) s?.minDeltaMs?.milliseconds else null,
            maxDelta = if (mode == TrackerMode.SPAN) s?.maxDeltaMs?.milliseconds else null,
            totalRecords = s?.totalRecords ?: 0,
            todayRecords = s?.todayRecords ?: 0,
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
    zone: ZoneId,
): List<TimelineDayGroup> {
    val trackerMap = trackers.associateBy { it.id }
    return records
        .map { record ->
            val tracker = trackerMap[record.trackerId]
            TimelineEvent(
                record = record.toDomain(),
                trackerName = tracker?.name ?: "Unknown",
                trackerEmoji = tracker?.emoji,
                trackerColorHex = tracker?.colorHex,
                trackerMode = parseTrackerMode(tracker?.mode),
            )
        }
        .groupBy { event ->
            event.record.startTimestamp.atZone(zone).toLocalDate()
        }
        .map { (date, events) ->
            TimelineDayGroup(
                date = date,
                events = events.sortedByDescending { it.record.startTimestamp },
            )
        }
        .sortedByDescending { it.date }
}

/**
 * Pure statistical helpers for Insights (median duration and active day streaks).
 */
object TrackerStatsCalculator {

    fun computeMedianDuration(durations: List<Duration>): Duration? {
        if (durations.isEmpty()) return null
        val sorted = durations.map { it.inWholeMilliseconds }.sorted()
        val mid = sorted.size / 2
        val medianMs = if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            sorted[mid - 1] + (sorted[mid] - sorted[mid - 1]) / 2L
        }
        return medianMs.milliseconds
    }

    /**
     * Computes consecutive active day streak ending today or yesterday.
     */
    fun computeCurrentStreakDays(
        activeDates: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        if (activeDates.isEmpty()) return 0
        var cursor = when {
            today in activeDates -> today
            today.minusDays(1) in activeDates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
