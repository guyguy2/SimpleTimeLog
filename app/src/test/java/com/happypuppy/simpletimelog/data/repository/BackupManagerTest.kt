package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {

    @Test
    fun jsonExportAndImportRoundTripsTrackersQuickLogAndRecords() {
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
                isQuickLog = true,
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
        assertEquals(true, parsed[0].isQuickLog)
        assertEquals(1, parsed[0].records.size)
        assertEquals(60_000L, parsed[0].records[0].deltaDurationMs)
        assertEquals("Rainy, slow", parsed[0].records[0].note)

        assertEquals("Water", parsed[1].name)
        assertEquals(TrackerMode.INSTANT, parsed[1].mode)
        assertEquals(true, parsed[1].isArchived)
        assertEquals(false, parsed[1].isQuickLog)
        assertNull(parsed[1].records[0].note)
    }

    @Test
    fun csvExportEscapesCommasQuotesNewlinesAndNeutralizesFormulas() {
        val trackers = listOf(
            TrackerEntity(id = 1L, name = "=Run, Morning", mode = TrackerMode.SPAN.name),
        )
        val records = listOf(
            TimestampRecordEntity(
                id = 1L,
                trackerId = 1L,
                startTimestamp = 1_700_000_000_000L,
                endTimestamp = 1_700_000_900_000L,
                deltaDurationMs = 900_000L,
                note = "+SUM(A1:A2), \"fast\"\npace",
            ),
        )

        val csv = BackupManager.exportToCsv(trackers, records)
        assertTrue(csv.contains("\"'=Run, Morning\""))
        assertTrue(csv.contains("\"'+SUM(A1:A2), \"\"fast\"\"\npace\""))
    }

    @Test
    fun jsonImportDropsInvertedAndOutOfRangeTimestampsAndDerivesDelta() {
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
                    { "startTimestamp": -100, "endTimestamp": 50000 },
                    { "startTimestamp": 10000, "endTimestamp": 70000, "deltaDurationMs": 9999999999 }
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

    @Test(expected = IllegalArgumentException::class)
    fun jsonImportRejectsUnsupportedFutureSchemaVersion() {
        val raw = """
            {
              "app": "SimpleTimeLog",
              "schemaVersion": 99,
              "trackers": []
            }
        """.trimIndent()
        BackupManager.parseJson(raw)
    }

    @Test
    fun readBoundedUtf8AcceptsWithinLimitAndRejectsOversizedStreams() {
        val ok = ByteArrayInputStream("hello".toByteArray(Charsets.UTF_8))
        assertEquals("hello", BackupManager.readBoundedUtf8(ok, maxBytes = 10))

        val tooBig = ByteArrayInputStream("0123456789ABCDEF".toByteArray(Charsets.UTF_8))
        var threw = false
        try {
            BackupManager.readBoundedUtf8(tooBig, maxBytes = 10)
        } catch (_: IOException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun jsonImportSkipsNullTrackerName() {
        val raw = """
            {
              "app": "SimpleTimeLog",
              "schemaVersion": 1,
              "trackers": [
                { "name": null, "mode": "SPAN", "records": [] },
                { "mode": "SPAN", "records": [] },
                { "name": "Valid", "mode": "SPAN", "records": [] }
              ]
            }
        """.trimIndent()

        val parsed = BackupManager.parseJson(raw)
        assertEquals(1, parsed.size)
        assertEquals("Valid", parsed.single().name)
    }

    @Test(expected = IllegalArgumentException::class)
    fun jsonImportRejectsExcessiveNestingDepth() {
        val deeplyNested = "[".repeat(BackupManager.MAX_JSON_DEPTH + 10) +
            "]".repeat(BackupManager.MAX_JSON_DEPTH + 10)
        BackupManager.parseJson(deeplyNested)
    }

    @Test
    fun jsonImportIgnoresBracketsInsideQuotedStringsAndEscapesWhenCheckingDepth() {
        val noisyNote = "{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{ \"[[[[\\\\\" }}}}"
        val raw = """
            {
              "app": "SimpleTimeLog",
              "schemaVersion": 1,
              "trackers": [
                {
                  "name": "Commute",
                  "mode": "SPAN",
                  "records": [
                    {
                      "startTimestamp": 10000,
                      "endTimestamp": 20000,
                      "note": "${noisyNote.replace("\\", "\\\\").replace("\"", "\\\"")}"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = BackupManager.parseJson(raw)
        assertEquals(1, parsed.size)
        assertEquals(noisyNote, parsed.single().records.single().note)
    }

    @Test
    fun jsonImportValidatesOpaqueColorHexAndNormalizesInvalidValuesToNull() {
        val raw = """
            {
              "app": "SimpleTimeLog",
              "schemaVersion": 1,
              "trackers": [
                { "name": "RgbValid", "colorHex": "#2196F3", "records": [] },
                { "name": "ArgbOpaqueValid", "colorHex": "#ff00aa11", "records": [] },
                { "name": "TransparentWord", "colorHex": "transparent", "records": [] },
                { "name": "TransparentHex", "colorHex": "#00000000", "records": [] },
                { "name": "SemiTransparentHex", "colorHex": "#802196F3", "records": [] },
                { "name": "InvalidWord", "colorHex": "notacolor", "records": [] },
                { "name": "ShortHex", "colorHex": "#FFF", "records": [] }
              ]
            }
        """.trimIndent()

        val parsed = BackupManager.parseJson(raw).associate { it.name to it.colorHex }
        assertEquals("#2196F3", parsed["RgbValid"])
        assertEquals("#ff00aa11", parsed["ArgbOpaqueValid"])
        assertNull(parsed["TransparentWord"])
        assertNull(parsed["TransparentHex"])
        assertNull(parsed["SemiTransparentHex"])
        assertNull(parsed["InvalidWord"])
        assertNull(parsed["ShortHex"])
    }
}
