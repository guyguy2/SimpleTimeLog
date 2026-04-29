package com.deltatime.domain.model

import androidx.compose.ui.graphics.Color
import java.time.LocalDate

data class TimelineEvent(
    val record: TimestampRecord,
    val trackerName: String,
    val trackerEmoji: String?,
    val trackerColor: Color?
)

data class TimelineDayGroup(
    val date: LocalDate,
    val events: List<TimelineEvent>
)
