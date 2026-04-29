package com.deltatime.data.dao

/**
 * Per-tracker stats projection used by [TrackerRepository.getAllTrackers].
 * Computed in SQL to avoid loading every TimestampRecord into memory.
 */
data class TrackerStatsRow(
    val trackerId: Long,
    val totalRecords: Int,
    val averageDeltaMs: Double?,
    val lastDeltaMs: Long?,
    val todayRecords: Int,
    val runningSince: Long?
)
