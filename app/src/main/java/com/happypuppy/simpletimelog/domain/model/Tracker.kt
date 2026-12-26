package com.happypuppy.simpletimelog.domain.model

import java.time.Instant
import kotlin.time.Duration

data class Tracker(
    val id: Long,
    val name: String,
    val emoji: String? = null,
    val colorHex: String? = null,
    val mode: TrackerMode = TrackerMode.SPAN,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val isQuickLog: Boolean = false,
    val state: TrackerState,
    val currentStartTime: Instant? = null,
    val lastTimestamp: Instant? = null,
    val lastEndTimestamp: Instant? = null,
    val lastDelta: Duration? = null,
    val averageDelta: Duration? = null,
    val minDelta: Duration? = null,
    val maxDelta: Duration? = null,
    val medianDelta: Duration? = null,
    val totalRecords: Int = 0,
    val todayRecords: Int = 0,
    val streakDays: Int = 0,
)
