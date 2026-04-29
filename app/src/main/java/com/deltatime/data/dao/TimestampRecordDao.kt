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
