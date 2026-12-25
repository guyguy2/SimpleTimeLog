package com.happypuppy.simpletimelog.domain.model

import java.time.Instant
import kotlin.time.Duration

data class TimestampRecord(
    val id: Long,
    val trackerId: Long,
    val startTimestamp: Instant,
    val endTimestamp: Instant? = null,
    val deltaDuration: Duration? = null,
    val note: String? = null,
) {
    val isRunning: Boolean
        get() = endTimestamp == null

    val isInstant: Boolean
        get() = endTimestamp != null && endTimestamp == startTimestamp && (deltaDuration == null || deltaDuration == Duration.ZERO)
}
