package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {

    @Test
    fun jsonExportAndImportRoundTripsTrackersAndRecords() {
        val trackers = listOf(
            TrackerEntity(
                id = 1L,
                name = "Commute",
                emoji = "\uD83D\uDE97",
                colorHex = "#2196F3",
                createdAt = 1000L,
                isArchived = false,
                mode = TrackerMode.SPAN.name,
                sortOrder = 0,
            ),
            TrackerEntity(
                id = 2L,
                name = "Water",
                emoji = "\uD83D\uDCA7",
                colorHex = null,
                createdAt = 2000L,
                isArchived = true,
                mode = TrackerMode.INSTANT.name,
                sortOrder = 1,
            ),
        )
        val records = listOf(
            TimestampRecordEntity(
                id = 10L,
                trackerId = 1L,
                startTimestamp = 10_000L,
                endTimestamp = 70_000L,
                deltaDurationMs = 60_000L,
                note = "Rainy, slow",
            ),
            TimestampRecordEntity(
                id = 11L,
                trackerId = 2L,
                startTimestamp = 20_000L,
                endTimestamp = 20_000L,
                deltaDurationMs = 0L,
                note = null,
            ),
        )

        val json = BackupManager.exportToJson(trackers, records)
        val parsed = BackupManager.parseJson(json)

        assertEquals(2, parsed.size)
        assertEquals("Commute", parsed[0].name)
        assertEquals(TrackerMode.SPAN, parsed[0].mode)
        assertEquals(1, parsed[0].records.size)
        assertEquals(60_000L, parsed[0].records[0].deltaDurationMs)
        assertEquals("Rainy, slow", parsed[0].records[0].note)

        assertEquals("Water", parsed[1].name)
        assertEquals(TrackerMode.INSTANT, parsed[1].mode)
        assertEquals(true, parsed[1].isArchived)
        assertNull(parsed[1].records[0].note)
    }

    @Test
    fun csvExportAndImportHandlesCommasQuotesAndNewlines() {
        val trackers = listOf(
            TrackerEntity(id = 1L, name = "Run, Morning", mode = TrackerMode.SPAN.name),
        )
        val records = listOf(
            TimestampRecordEntity(
                id = 1L,
                trackerId = 1L,
                startTimestamp = 1_700_000_000_000L,
                endTimestamp = 1_700_000_900_000L,
                deltaDurationMs = 900_000L,
                note = "Felt \"great\",\nfast pace",
            ),
        )

        val csv = BackupManager.exportToCsv(trackers, records)
        val parsed = BackupManager.parseCsv(csv)

        assertEquals(1, parsed.size)
        assertEquals("Run, Morning", parsed[0].name)
        assertEquals(1, parsed[0].records.size)
        assertEquals(900_000L, parsed[0].records[0].deltaDurationMs)
        assertEquals("Felt \"great\",\nfast pace", parsed[0].records[0].note)
    }

    @Test
    fun jsonImportDropsInvertedRangesAndClampsNegativeDelta() {
        val raw = """
            {
              "app": "SimpleTimeLog",
              "schemaVersion": 1,
              "trackers": [
                {
                  "name": "Run",
                  "mode": "SPAN",
                  "records": [
                    { "startTimestamp": 50000, "endTimestamp": 40000, "deltaDurationMs": -10000 },
                    { "startTimestamp": 10000, "endTimestamp": 70000, "deltaDurationMs": -500 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = BackupManager.parseJson(raw)
        assertEquals(1, parsed.size)
        assertEquals(1, parsed[0].records.size)
        assertEquals(60_000L, parsed[0].records[0].deltaDurationMs)
    }

    @Test
    fun csvImportDropsInvertedRangesAndClampsNegativeDelta() {
        val raw = """
            tracker_name,tracker_mode,start_iso,end_iso,duration_ms,note
            Run,SPAN,50000,40000,-10000,bad
            Run,SPAN,10000,70000,-500,fixed
        """.trimIndent()

        val parsed = BackupManager.parseCsv(raw)
        assertEquals(1, parsed.size)
        assertEquals(1, parsed[0].records.size)
        assertEquals(60_000L, parsed[0].records[0].deltaDurationMs)
        assertEquals("fixed", parsed[0].records[0].note)
    }
}
