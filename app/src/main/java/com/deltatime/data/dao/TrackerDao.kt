package com.deltatime.data.dao

import androidx.room.*
import com.deltatime.data.entity.TrackerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM trackers WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getAllTrackers(): Flow<List<TrackerEntity>>

    @Query("SELECT * FROM trackers WHERE id = :id")
    suspend fun getTrackerById(id: Long): TrackerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracker(tracker: TrackerEntity): Long

    @Update
    suspend fun updateTracker(tracker: TrackerEntity)

    @Delete
    suspend fun deleteTracker(tracker: TrackerEntity)

    @Query("UPDATE trackers SET isArchived = 1 WHERE id = :id")
    suspend fun archiveTracker(id: Long)

    @Query("UPDATE trackers SET isArchived = 1 WHERE id IN (:ids)")
    suspend fun archiveTrackers(ids: List<Long>): Int

    @Query("DELETE FROM trackers WHERE id IN (:ids)")
    suspend fun deleteTrackers(ids: List<Long>): Int
}
