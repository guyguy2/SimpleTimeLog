package com.happypuppy.simpletimelog.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM trackers WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAt DESC")
    fun getAllTrackers(): Flow<List<TrackerEntity>>

    @Query("SELECT * FROM trackers WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun getArchivedTrackers(): Flow<List<TrackerEntity>>

    @Query("SELECT * FROM trackers ORDER BY sortOrder ASC, createdAt DESC")
    suspend fun getAllTrackersSnapshot(): List<TrackerEntity>

    @Query("SELECT * FROM trackers WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAt DESC")
    suspend fun getActiveTrackersSnapshot(): List<TrackerEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM trackers WHERE isArchived = 0")
    suspend fun getNextSortOrder(): Int

    @Query("SELECT COALESCE(MIN(sortOrder), 1) - 1 FROM trackers WHERE isArchived = 0")
    suspend fun getTopSortOrder(): Int

    @Query("SELECT * FROM trackers WHERE id = :id")
    suspend fun getTrackerById(id: Long): TrackerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracker(tracker: TrackerEntity): Long

    @Update
    suspend fun updateTracker(tracker: TrackerEntity)

    @Update
    suspend fun updateTrackers(trackers: List<TrackerEntity>)

    @Query("UPDATE trackers SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Delete
    suspend fun deleteTracker(tracker: TrackerEntity)

    @Query("UPDATE trackers SET isArchived = 1 WHERE id = :id")
    suspend fun archiveTracker(id: Long)

    @Query("UPDATE trackers SET isArchived = 1 WHERE id IN (:ids)")
    suspend fun archiveTrackers(ids: List<Long>): Int

    @Query("UPDATE trackers SET isArchived = 0 WHERE id = :id")
    suspend fun restoreTracker(id: Long)

    @Query("UPDATE trackers SET isArchived = 0 WHERE id IN (:ids)")
    suspend fun restoreTrackers(ids: List<Long>): Int

    @Query("DELETE FROM trackers WHERE id IN (:ids)")
    suspend fun deleteTrackers(ids: List<Long>): Int
}
