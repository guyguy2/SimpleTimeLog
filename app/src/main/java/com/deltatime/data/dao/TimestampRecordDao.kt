package com.deltatime.data.dao

import androidx.room.*
import com.deltatime.data.entity.TimestampRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimestampRecordDao {
    @Query("SELECT * FROM timestamp_records WHERE trackerId = :trackerId ORDER BY startTimestamp DESC")
    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecordEntity>>

    @Query("SELECT * FROM timestamp_records WHERE trackerId = :trackerId AND endTimestamp IS NULL LIMIT 1")
    suspend fun getRunningRecord(trackerId: Long): TimestampRecordEntity?

    @Query("SELECT * FROM timestamp_records ORDER BY startTimestamp DESC")
    fun getAllRecords(): Flow<List<TimestampRecordEntity>>

    /**
     * Lightweight change-trigger Flow: emits on every insert/update/delete of timestamp_records.
     * Cheaper than getAllRecords() when downstream just needs to know "something changed".
     */
    @Query("SELECT COUNT(*) FROM timestamp_records")
    fun observeRecordCount(): Flow<Int>

    /**
     * Per-tracker stats projection. Computed in SQL so getAllTrackers() does not load
     * every record into memory. todayStart/todayEnd are wall-clock-day boundaries in epoch
     * millis; pass `[startOfDay, endOfDay)`.
     */
    @Query(
        "SELECT " +
            "t.id AS trackerId, " +
            "COUNT(CASE WHEN r.endTimestamp IS NOT NULL THEN 1 END) AS totalRecords, " +
            "AVG(CASE WHEN r.endTimestamp IS NOT NULL THEN r.deltaDurationMs END) AS averageDeltaMs, " +
            "(SELECT r2.deltaDurationMs FROM timestamp_records r2 " +
            "    WHERE r2.trackerId = t.id AND r2.endTimestamp IS NOT NULL " +
            "    ORDER BY r2.startTimestamp DESC LIMIT 1) AS lastDeltaMs, " +
            "SUM(CASE WHEN r.endTimestamp IS NOT NULL " +
            "         AND r.startTimestamp >= :todayStart " +
            "         AND r.startTimestamp < :todayEnd THEN 1 ELSE 0 END) AS todayRecords, " +
            "MAX(CASE WHEN r.endTimestamp IS NULL THEN r.startTimestamp END) AS runningSince " +
            "FROM trackers t " +
            "LEFT JOIN timestamp_records r ON r.trackerId = t.id " +
            "GROUP BY t.id"
    )
    suspend fun getTrackerStatsSnapshot(
        todayStart: Long,
        todayEnd: Long
    ): List<com.deltatime.data.dao.TrackerStatsRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: TimestampRecordEntity): Long

    @Update
    suspend fun updateRecord(record: TimestampRecordEntity)

    @Delete
    suspend fun deleteRecord(record: TimestampRecordEntity)

    @Query("DELETE FROM timestamp_records WHERE id = :recordId")
    suspend fun deleteRecordById(recordId: Long)

    @Query("SELECT * FROM timestamp_records WHERE trackerId = :trackerId AND endTimestamp IS NOT NULL ORDER BY startTimestamp DESC LIMIT :limit")
    suspend fun getCompletedRecords(trackerId: Long, limit: Int): List<TimestampRecordEntity>

    @Query(
        "UPDATE timestamp_records " +
            "SET endTimestamp = :endTime, deltaDurationMs = :endTime - startTimestamp " +
            "WHERE endTimestamp IS NULL"
    )
    suspend fun stopAllRunning(endTime: Long): Int
}
