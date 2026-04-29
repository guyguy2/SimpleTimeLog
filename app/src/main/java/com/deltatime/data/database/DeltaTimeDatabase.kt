package com.deltatime.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.deltatime.data.dao.TimestampRecordDao
import com.deltatime.data.dao.TrackerDao
import com.deltatime.data.entity.TimestampRecordEntity
import com.deltatime.data.entity.TrackerEntity

@Database(
    entities = [
        TrackerEntity::class,
        TimestampRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DeltaTimeDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao
    abstract fun timestampRecordDao(): TimestampRecordDao
}
