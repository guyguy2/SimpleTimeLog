package com.happypuppy.simpletimelog.domain.model

import java.time.Instant
import kotlin.time.Duration

sealed interface TrackerState {
    data object Idle : TrackerState
    data class Running(val since: Instant) : TrackerState
    data class Completed(val lastDelta: Duration) : TrackerState
    data class Stamped(val at: Instant) : TrackerState
}
