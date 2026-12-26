package com.happypuppy.simpletimelog.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimestampRecordDao {
    @Query("SELECT * FROM timestamp_records WHERE trackerId = :trackerId ORDER BY startTimestamp DESC")
    fun getRecordsForTracker(trackerId: Long): Flow<List<TimestampRecordEntity>>

    @Query("SELECT * FROM timestamp_records WHERE id = :recordId")
    suspend fun getRecordById(recordId: Long): TimestampRecordEntity?

    @Query("SELECT * FROM timestamp_records WHERE trackerId = :trackerId AND endTimestamp IS NULL LIMIT 1")
    suspend fun getRunningRecord(trackerId: Long): TimestampRecordEntity?

    @Query("SELECT * FROM timestamp_records ORDER BY startTimestamp DESC")
    fun getAllRecords(): Flow<List<TimestampRecordEntity>>

    @Query("SELECT * FROM timestamp_records ORDER BY startTimestamp DESC")
    suspend fun getAllRecordsSnapshot(): List<TimestampRecordEntity>

    /**
     * Lightweight change-trigger Flow: emits on every insert/update/delete of timestamp_records.
     */
    @Query("SELECT COUNT(*) FROM timestamp_records")
    fun observeRecordCount(): Flow<Int>

    /**
     * Per-tracker stats projection computed in SQL.
     * todayStart/todayEnd are wall-clock-day boundaries in epoch millis: `[startOfDay, endOfDay)`.
     */
    @Query(
        "SELECT " +
            "t.id AS trackerId, " +
            "COUNT(CASE WHEN r.endTimestamp IS NOT NULL THEN 1 END) AS totalRecords, " +
            "AVG(CASE WHEN r.endTimestamp IS NOT NULL AND (t.mode = 'SPAN' OR r.deltaDurationMs > 0) THEN r.deltaDurationMs END) AS averageDeltaMs, " +
            "MIN(CASE WHEN r.endTimestamp IS NOT NULL AND (t.mode = 'SPAN' OR r.deltaDurationMs > 0) THEN r.deltaDurationMs END) AS minDeltaMs, " +
            "MAX(CASE WHEN r.endTimestamp IS NOT NULL AND (t.mode = 'SPAN' OR r.deltaDurationMs > 0) THEN r.deltaDurationMs END) AS maxDeltaMs, " +
            "(SELECT r2.deltaDurationMs FROM timestamp_records r2 " +
            "    WHERE r2.trackerId = t.id AND r2.endTimestamp IS NOT NULL " +
            "    ORDER BY r2.startTimestamp DESC, r2.id DESC LIMIT 1) AS lastDeltaMs, " +
            "(SELECT r3.startTimestamp FROM timestamp_records r3 " +
            "    WHERE r3.trackerId = t.id AND r3.endTimestamp IS NOT NULL " +
            "    ORDER BY r3.startTimestamp DESC, r3.id DESC LIMIT 1) AS lastTimestampMs, " +
            "(SELECT r4.endTimestamp FROM timestamp_records r4 " +
            "    WHERE r4.trackerId = t.id AND r4.endTimestamp IS NOT NULL " +
            "    ORDER BY r4.startTimestamp DESC, r4.id DESC LIMIT 1) AS lastEndTimestampMs, " +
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
        todayEnd: Long,
    ): List<TrackerStatsRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: TimestampRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<TimestampRecordEntity>): List<Long>

    @Update
    suspend fun updateRecord(record: TimestampRecordEntity)

    @Query("UPDATE timestamp_records SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    @Delete
    suspend fun deleteRecord(record: TimestampRecordEntity)

    @Query("DELETE FROM timestamp_records WHERE id = :recordId")
    suspend fun deleteRecordById(recordId: Long)

    @Query("UPDATE timestamp_records SET trackerId = :toTrackerId WHERE trackerId = :fromTrackerId")
    suspend fun reassignRecords(fromTrackerId: Long, toTrackerId: Long): Int

    @Query("SELECT * FROM timestamp_records WHERE trackerId = :trackerId AND endTimestamp IS NOT NULL ORDER BY startTimestamp DESC LIMIT :limit")
    suspend fun getCompletedRecords(trackerId: Long, limit: Int): List<TimestampRecordEntity>

    @Query(
        "UPDATE timestamp_records " +
            "SET endTimestamp = MAX(startTimestamp, :endTime), " +
            "    deltaDurationMs = MAX(0, :endTime - startTimestamp) " +
            "WHERE endTimestamp IS NULL " +
            "  AND trackerId IN (SELECT id FROM trackers WHERE isArchived = 0)"
    )
    suspend fun stopAllRunning(endTime: Long): Int

    @Query(
        "UPDATE timestamp_records " +
            "SET endTimestamp = MAX(startTimestamp, :endTime), " +
            "    deltaDurationMs = MAX(0, :endTime - startTimestamp) " +
            "WHERE trackerId = :trackerId AND endTimestamp IS NULL"
    )
    suspend fun stopRunningForTracker(trackerId: Long, endTime: Long): Int

    @Query(
        "UPDATE timestamp_records " +
            "SET endTimestamp = MAX(startTimestamp, :endTime), " +
            "    deltaDurationMs = MAX(0, :endTime - startTimestamp) " +
            "WHERE trackerId IN (:trackerIds) AND endTimestamp IS NULL"
    )
    suspend fun stopRunningForTrackers(trackerIds: List<Long>, endTime: Long): Int
}
