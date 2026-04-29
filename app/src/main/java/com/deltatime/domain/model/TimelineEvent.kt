package com.deltatime.domain.model

import java.time.LocalDate

data class TimelineEvent(
    val record: TimestampRecord,
    val trackerName: String,
    val trackerEmoji: String?,
    val trackerColorHex: String?
)

data class TimelineDayGroup(
    val date: LocalDate,
    val events: List<TimelineEvent>
)
