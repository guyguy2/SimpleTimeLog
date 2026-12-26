package com.happypuppy.simpletimelog.data.dao

/**
 * Per-tracker stats projection used by [TrackerRepository.getAllTrackers].
 * Computed in SQL to avoid loading every TimestampRecord into memory.
 */
data class TrackerStatsRow(
    val trackerId: Long,
    val totalRecords: Int,
    val averageDeltaMs: Double?,
    val minDeltaMs: Long? = null,
    val maxDeltaMs: Long? = null,
    val lastDeltaMs: Long?,
    val lastTimestampMs: Long? = null,
    val lastEndTimestampMs: Long? = null,
    val todayRecords: Int,
    val runningSince: Long?,
)
