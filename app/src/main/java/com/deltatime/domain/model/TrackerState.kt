package com.deltatime.domain.model

import java.time.Instant
import kotlin.time.Duration

sealed interface TrackerState {
    data object Idle : TrackerState
    data class Running(val since: Instant) : TrackerState
    data class Completed(val lastDelta: Duration) : TrackerState
}
