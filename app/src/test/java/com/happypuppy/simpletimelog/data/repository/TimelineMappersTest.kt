package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val UTC: ZoneId = ZoneId.of("UTC")
private fun epoch(iso: String): Long = Instant.parse(iso).toEpochMilli()

class TimelineMappersTest {

    @Test
    fun emptyInputProducesEmptyOutput() {
        val result = groupTimelineEvents(emptyList(), emptyList(), UTC)
        assertTrue(result.isEmpty())
    }

    @Test
    fun recordsAreGroupedByLocalDate() {
        val tracker = TrackerEntity(id = 1, name = "Wait", emoji = "⏱", colorHex = "#F44336")
        val records = listOf(
            TimestampRecordEntity(
                id = 1, trackerId = 1,
                startTimestamp = epoch("2026-04-29T08:00:00Z"),
                endTimestamp = epoch("2026-04-29T08:01:00Z"),
                deltaDurationMs = 60_000
            ),
            TimestampRecordEntity(
                id = 2, trackerId = 1,
                startTimestamp = epoch("2026-04-28T22:00:00Z"),
                endTimestamp = epoch("2026-04-28T22:00:30Z"),
                deltaDurationMs = 30_000
            )
        )
        val result = groupTimelineEvents(listOf(tracker), records, UTC)
        assertEquals(2, result.size)
        assertEquals(LocalDate.parse("2026-04-29"), result[0].date)
        assertEquals(LocalDate.parse("2026-04-28"), result[1].date)
    }

    @Test
    fun groupsAreSortedNewestFirst() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val records = listOf(
            TimestampRecordEntity(
                id = 1, trackerId = 1,
                startTimestamp = epoch("2026-04-27T10:00:00Z"),
                endTimestamp = epoch("2026-04-27T10:00:30Z"),
                deltaDurationMs = 30_000
            ),
            TimestampRecordEntity(
                id = 2, trackerId = 1,
                startTimestamp = epoch("2026-04-29T10:00:00Z"),
                endTimestamp = epoch("2026-04-29T10:00:30Z"),
                deltaDurationMs = 30_000
            ),
            TimestampRecordEntity(
                id = 3, trackerId = 1,
                startTimestamp = epoch("2026-04-28T10:00:00Z"),
                endTimestamp = epoch("2026-04-28T10:00:30Z"),
                deltaDurationMs = 30_000
            )
        )
        val result = groupTimelineEvents(listOf(tracker), records, UTC)
        assertEquals(
            listOf(
                LocalDate.parse("2026-04-29"),
                LocalDate.parse("2026-04-28"),
                LocalDate.parse("2026-04-27")
            ),
            result.map { it.date }
        )
    }

    @Test
    fun eventsWithinADayAreSortedNewestFirst() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val records = listOf(
            TimestampRecordEntity(
                id = 1, trackerId = 1,
                startTimestamp = epoch("2026-04-29T08:00:00Z"),
                endTimestamp = epoch("2026-04-29T08:00:30Z"),
                deltaDurationMs = 30_000
            ),
            TimestampRecordEntity(
                id = 2, trackerId = 1,
                startTimestamp = epoch("2026-04-29T20:00:00Z"),
                endTimestamp = epoch("2026-04-29T20:00:30Z"),
                deltaDurationMs = 30_000
            ),
            TimestampRecordEntity(
                id = 3, trackerId = 1,
                startTimestamp = epoch("2026-04-29T13:00:00Z"),
                endTimestamp = epoch("2026-04-29T13:00:30Z"),
                deltaDurationMs = 30_000
            )
        )
        val result = groupTimelineEvents(listOf(tracker), records, UTC).single()
        assertEquals(
            listOf(20, 13, 8),
            result.events.map { it.record.startTimestamp.atZone(UTC).hour }
        )
    }

    @Test
    fun eventForUnknownTrackerFallsBackToUnknownLabel() {
        val recordForGhost = TimestampRecordEntity(
            id = 1, trackerId = 999,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:00:30Z"),
            deltaDurationMs = 30_000
        )
        val result = groupTimelineEvents(emptyList(), listOf(recordForGhost), UTC).single()
        val event = result.events.single()
        assertEquals("Unknown", event.trackerName)
        assertNull(event.trackerEmoji)
        assertNull(event.trackerColorHex)
    }

    @Test
    fun trackerMetadataIsAttachedToEvents() {
        val tracker = TrackerEntity(id = 1, name = "Wait", emoji = "⏱", colorHex = "#F44336")
        val record = TimestampRecordEntity(
            id = 1, trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:00:30Z"),
            deltaDurationMs = 30_000
        )
        val event = groupTimelineEvents(listOf(tracker), listOf(record), UTC).single().events.single()
        assertEquals("Wait", event.trackerName)
        assertEquals("⏱", event.trackerEmoji)
        assertEquals("#F44336", event.trackerColorHex)
    }

    @Test
    fun zoneShiftsCanReassignARecordToAnEarlierLocalDate() {
        // 2026-04-29T03:00:00Z falls on 2026-04-28 in America/New_York (EDT, UTC-4 → 23:00 prev day).
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val record = TimestampRecordEntity(
            id = 1, trackerId = 1,
            startTimestamp = epoch("2026-04-29T03:00:00Z"),
            endTimestamp = epoch("2026-04-29T03:00:30Z"),
            deltaDurationMs = 30_000
        )
        val nyResult = groupTimelineEvents(listOf(tracker), listOf(record), ZoneId.of("America/New_York"))
        assertEquals(LocalDate.parse("2026-04-28"), nyResult.single().date)
    }
}
