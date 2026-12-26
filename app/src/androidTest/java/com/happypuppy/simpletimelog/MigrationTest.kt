package com.happypuppy.simpletimelog

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.happypuppy.simpletimelog.data.database.SimpleTimeLogDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SimpleTimeLogDatabase::class.java,
    )

    @Test
    fun migrate1To2_validatesExportedSchemasAndAddsDefaults() {
        val dbName = "migration_test_1_2.db"
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO `trackers` (`id`, `name`, `emoji`, `colorHex`, `createdAt`, `isArchived`) " +
                    "VALUES (1, 'Commute', NULL, '#2196F3', 1700000000000, 0)",
            )
            execSQL(
                "INSERT INTO `timestamp_records` (`id`, `trackerId`, `startTimestamp`, `endTimestamp`, `deltaDurationMs`, `note`) " +
                    "VALUES (10, 1, 1700000000000, 1700000600000, 600000, 'train')",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            dbName,
            2,
            true,
            SimpleTimeLogDatabase.MIGRATION_1_2,
        )
        db.query("SELECT name, mode, sortOrder FROM trackers WHERE id = 1").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals("Commute", cursor.getString(0))
            assertEquals("SPAN", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
        }
        db.query("SELECT deltaDurationMs, note FROM timestamp_records WHERE id = 10").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals(600000L, cursor.getLong(0))
            assertEquals("train", cursor.getString(1))
        }
        db.close()
    }

    @Test
    fun migrate2To3_validatesExportedSchemasAndAddsIsQuickLogDefaultFalse() {
        val dbName = "migration_test_2_3.db"
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                "INSERT INTO `trackers` (`id`, `name`, `emoji`, `colorHex`, `createdAt`, `isArchived`, `mode`, `sortOrder`) " +
                    "VALUES (2, 'Reading', NULL, '#4CAF50', 1700000000000, 0, 'SPAN', 3)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            SimpleTimeLogDatabase.MIGRATION_2_3,
        )
        db.query("SELECT name, mode, sortOrder, isQuickLog FROM trackers WHERE id = 2").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals("Reading", cursor.getString(0))
            assertEquals("SPAN", cursor.getString(1))
            assertEquals(3, cursor.getInt(2))
            assertEquals(0, cursor.getInt(3))
        }
        db.close()
    }

    @Test
    fun migrateAll_1To3_preservesExistingTrackersAndOpensWithRoom() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "migration_test_1_3.db"
        context.deleteDatabase(dbName)

        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO `trackers` (`id`, `name`, `emoji`, `colorHex`, `createdAt`, `isArchived`) " +
                    "VALUES (1, 'Commute', NULL, '#2196F3', 1700000000000, 0)",
            )
            execSQL(
                "INSERT INTO `timestamp_records` (`id`, `trackerId`, `startTimestamp`, `endTimestamp`, `deltaDurationMs`, `note`) " +
                    "VALUES (10, 1, 1700000000000, 1700000600000, 600000, 'train')",
            )
            close()
        }

        val migratedDb = Room.databaseBuilder(context, SimpleTimeLogDatabase::class.java, dbName)
            .addMigrations(
                SimpleTimeLogDatabase.MIGRATION_1_2,
                SimpleTimeLogDatabase.MIGRATION_2_3,
            )
            .build()
        helper.closeWhenFinished(migratedDb)

        try {
            val tracker = migratedDb.trackerDao().getTrackerById(1L)
            assertEquals("Commute", tracker?.name)
            assertEquals("SPAN", tracker?.mode)
            assertEquals(0, tracker?.sortOrder)
            assertEquals(false, tracker?.isQuickLog)

            val record = migratedDb.timestampRecordDao().getRecordById(10L)
            assertEquals(600000L, record?.deltaDurationMs)
            assertEquals("train", record?.note)
        } finally {
            context.deleteDatabase(dbName)
        }
    }
}
