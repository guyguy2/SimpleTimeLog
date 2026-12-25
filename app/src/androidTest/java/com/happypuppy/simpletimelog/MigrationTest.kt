package com.happypuppy.simpletimelog

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.happypuppy.simpletimelog.data.database.SimpleTimeLogDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @Test
    fun migrate1To2_preservesExistingTrackersAndPassesRoomSchemaValidation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "migration_test_1_2.db"
        context.deleteDatabase(dbName)

        // Create a genuine Room v1 schema database matching schemas/.../1.json.
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `trackers` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`name` TEXT NOT NULL, " +
                                    "`emoji` TEXT, " +
                                    "`colorHex` TEXT, " +
                                    "`createdAt` INTEGER NOT NULL, " +
                                    "`isArchived` INTEGER NOT NULL)",
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `timestamp_records` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`trackerId` INTEGER NOT NULL, " +
                                    "`startTimestamp` INTEGER NOT NULL, " +
                                    "`endTimestamp` INTEGER, " +
                                    "`deltaDurationMs` INTEGER, " +
                                    "`note` TEXT, " +
                                    "FOREIGN KEY(`trackerId`) REFERENCES `trackers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
                            )
                            db.execSQL(
                                "CREATE INDEX IF NOT EXISTS `index_timestamp_records_trackerId` " +
                                    "ON `timestamp_records` (`trackerId`)",
                            )
                            db.execSQL(
                                "INSERT INTO `trackers` (`id`, `name`, `emoji`, `colorHex`, `createdAt`, `isArchived`) " +
                                    "VALUES (1, 'Commute', NULL, '#2196F3', 1700000000000, 0)",
                            )
                            db.execSQL(
                                "INSERT INTO `timestamp_records` (`id`, `trackerId`, `startTimestamp`, `endTimestamp`, `deltaDurationMs`, `note`) " +
                                    "VALUES (10, 1, 1700000000000, 1700000600000, 600000, 'train')",
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    },
                )
                .build(),
        )
        v1Helper.writableDatabase.close()
        v1Helper.close()

        // Open with Room v2 + MIGRATION_1_2: Room runs MIGRATION_1_2 and validates every column/index.
        val migratedDb = Room.databaseBuilder(context, SimpleTimeLogDatabase::class.java, dbName)
            .addMigrations(SimpleTimeLogDatabase.MIGRATION_1_2)
            .build()
        try {
            val tracker = migratedDb.trackerDao().getTrackerById(1L)
            assertEquals("Commute", tracker?.name)
            assertEquals("SPAN", tracker?.mode)
            assertEquals(0, tracker?.sortOrder)

            val record = migratedDb.timestampRecordDao().getRecordById(10L)
            assertEquals(600000L, record?.deltaDurationMs)
            assertEquals("train", record?.note)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
