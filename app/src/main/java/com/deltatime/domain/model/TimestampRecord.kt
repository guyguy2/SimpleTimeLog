package com.deltatime.domain.model

import java.time.Instant
import kotlin.time.Duration

data class TimestampRecord(
    val id: Long,
    val trackerId: Long,
    val startTimestamp: Instant,
    val endTimestamp: Instant?,
    val deltaDuration: Duration?,
    val note: String?
)
