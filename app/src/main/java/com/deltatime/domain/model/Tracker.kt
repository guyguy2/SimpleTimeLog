package com.deltatime.domain.model

import androidx.compose.ui.graphics.Color
import java.time.Instant
import kotlin.time.Duration

data class Tracker(
    val id: Long,
    val name: String,
    val emoji: String?,
    val color: Color?,
    val state: TrackerState,
    val currentStartTime: Instant?,
    val lastDelta: Duration?,
    val averageDelta: Duration?,
    val totalRecords: Int,
    val todayRecords: Int
)
