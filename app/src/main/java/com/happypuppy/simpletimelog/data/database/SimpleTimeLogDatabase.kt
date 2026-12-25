package com.happypuppy.simpletimelog.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.happypuppy.simpletimelog.data.dao.TimestampRecordDao
import com.happypuppy.simpletimelog.data.dao.TrackerDao
import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity

@Database(
    entities = [
        TrackerEntity::class,
        TimestampRecordEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class SimpleTimeLogDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao
    abstract fun timestampRecordDao(): TimestampRecordDao

    companion object {
        const val DATABASE_NAME = "simpletimelog_database"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE trackers ADD COLUMN mode TEXT NOT NULL DEFAULT 'SPAN'"
                )
                db.execSQL(
                    "ALTER TABLE trackers ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }
}
