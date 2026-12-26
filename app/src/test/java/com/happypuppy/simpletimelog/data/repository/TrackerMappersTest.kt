package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.dao.TrackerStatsRow
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TrackerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds

private val UTC: ZoneId = ZoneId.of("UTC")
private val TODAY: LocalDate = LocalDate.parse("2026-04-29")

private fun epoch(iso: String): Long = Instant.parse(iso).toEpochMilli()

private fun stats(
    id: Long,
    total: Int = 0,
    avg: Double? = null,
    last: Long? = null,
    today: Int = 0,
    runningSince: Long? = null
) = TrackerStatsRow(
    trackerId = id,
    totalRecords = total,
    averageDeltaMs = avg,
    lastDeltaMs = last,
    todayRecords = today,
    runningSince = runningSince
)

class TrackerMappersTest {

    @Test
    fun emptyTrackerListProducesEmptyOutput() {
        val result = mapTrackers(emptyList(), emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun trackerWithNoStatsRowIsIdle() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val result = mapTrackers(listOf(tracker), emptyList()).single()
        assertEquals(TrackerState.Idle, result.state)
        assertNull(result.lastDelta)
        assertNull(result.averageDelta)
        assertNull(result.currentStartTime)
        assertEquals(0, result.totalRecords)
        assertEquals(0, result.todayRecords)
    }

    @Test
    fun trackerWithEmptyStatsRowIsIdle() {
        // SQL LEFT JOIN still returns a row for trackers without records — verify the mapper
        // treats COUNT=0 / NULL fields as Idle.
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val row = stats(id = 1, total = 0)
        val result = mapTrackers(listOf(tracker), listOf(row)).single()
        assertEquals(TrackerState.Idle, result.state)
        assertNull(result.lastDelta)
        assertNull(result.averageDelta)
    }

    @Test
    fun runningSinceProducesRunningState() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val row = stats(id = 1, runningSince = epoch("2026-04-29T08:00:00Z"))
        val result = mapTrackers(listOf(tracker), listOf(row)).single()
        assertTrue(result.state is TrackerState.Running)
        assertEquals(
            Instant.parse("2026-04-29T08:00:00Z"),
            (result.state as TrackerState.Running).since
        )
        assertEquals(Instant.parse("2026-04-29T08:00:00Z"), result.currentStartTime)
    }

    @Test
    fun lastDeltaWithoutRunningSinceProducesCompletedState() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val row = TrackerStatsRow(
            trackerId = 1,
            totalRecords = 1,
            averageDeltaMs = 90_000.0,
            lastDeltaMs = 90_000L,
            lastTimestampMs = epoch("2026-04-29T08:00:00Z"),
            lastEndTimestampMs = epoch("2026-04-29T08:01:30Z"),
            todayRecords = 1,
            runningSince = null,
        )
        val result = mapTrackers(listOf(tracker), listOf(row)).single()
        assertEquals(TrackerState.Completed(lastDelta = 90_000.milliseconds), result.state)
        assertEquals(90_000.milliseconds, result.lastDelta)
        assertEquals(Instant.parse("2026-04-29T08:00:00Z"), result.lastTimestamp)
        assertEquals(Instant.parse("2026-04-29T08:01:30Z"), result.lastEndTimestamp)
        assertEquals(90_000.milliseconds, result.averageDelta)
        assertEquals(1, result.totalRecords)
        assertEquals(1, result.todayRecords)
    }

    @Test
    fun runningSinceOverridesCompletedForState() {
        // SQL stats can populate both runningSince (active record) and lastDeltaMs (prior
        // completed record). State must report Running, but lastDelta still surfaces for the UI.
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val row = stats(
            id = 1,
            total = 1,
            avg = 30_000.0,
            last = 30_000L,
            today = 1,
            runningSince = epoch("2026-04-29T09:00:00Z")
        )
        val result = mapTrackers(listOf(tracker), listOf(row)).single()
        assertTrue(result.state is TrackerState.Running)
        assertEquals(30_000.milliseconds, result.lastDelta)
    }

    @Test
    fun averageDeltaConvertsDoubleToLongMillis() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        // SQL AVG returns REAL; mapper truncates to Long ms (matches kotlin.time.Duration.milliseconds).
        val row = stats(id = 1, total = 3, avg = 1666.666, last = 2000L, today = 0)
        val result = mapTrackers(listOf(tracker), listOf(row)).single()
        assertEquals(1666.milliseconds, result.averageDelta)
    }

    @Test
    fun nullAverageRemainsNull() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val row = stats(id = 1, total = 0, avg = null)
        val result = mapTrackers(listOf(tracker), listOf(row)).single()
        assertNull(result.averageDelta)
    }

    @Test
    fun statsForUnknownTrackerAreDropped() {
        val tracker = TrackerEntity(id = 1, name = "A")
        val rows = listOf(
            stats(id = 1, total = 1, last = 1000L),
            stats(id = 99, total = 5, last = 1000L) // orphan stats — no matching tracker
        )
        val result = mapTrackers(listOf(tracker), rows)
        assertEquals(1, result.size)
        assertEquals(1L, result.single().id)
    }

    @Test
    fun trackerColorAndEmojiPropagateThroughMapper() {
        val tracker = TrackerEntity(
            id = 1,
            name = "Run",
            emoji = "🏃",
            colorHex = "#FF5722"
        )
        val result = mapTrackers(listOf(tracker), emptyList()).single()
        assertEquals("🏃", result.emoji)
        assertEquals("#FF5722", result.colorHex)
        assertEquals("Run", result.name)
    }

    @Test
    fun multipleTrackersJoinByIdIndependently() {
        val a = TrackerEntity(id = 1, name = "A")
        val b = TrackerEntity(id = 2, name = "B")
        val rows = listOf(
            stats(id = 1, total = 3, last = 1000L, today = 1),
            stats(id = 2, total = 0, runningSince = epoch("2026-04-29T08:00:00Z"))
        )
        val result = mapTrackers(listOf(a, b), rows).associateBy { it.id }
        assertEquals(3, result.getValue(1L).totalRecords)
        assertEquals(TrackerState.Completed(1000.milliseconds), result.getValue(1L).state)
        assertEquals(0, result.getValue(2L).totalRecords)
        assertTrue(result.getValue(2L).state is TrackerState.Running)
    }

    @Test
    fun todayBoundsCoverFullLocalDay() {
        // todayBoundsMs returns [start, end) for the local-zone day. Verify span = 86_400_000ms
        // (the SQL today-count comparison relies on this half-open interval).
        val (start, end) = todayBoundsMs(TODAY, UTC)
        assertEquals(epoch("2026-04-29T00:00:00Z"), start)
        assertEquals(epoch("2026-04-30T00:00:00Z"), end)
        assertEquals(86_400_000L, end - start)
    }

    @Test
    fun todayBoundsRespectNonUtcZone() {
        // For a NY-zone day, the UTC range is shifted +5h (or +4h DST). Sanity-check the start
        // boundary lands in the previous UTC day.
        val ny = ZoneId.of("America/New_York")
        val (start, end) = todayBoundsMs(LocalDate.parse("2026-04-29"), ny)
        // 2026-04-29 NY DST → start is 2026-04-29T04:00:00Z (DST UTC-4)
        assertEquals(epoch("2026-04-29T04:00:00Z"), start)
        assertEquals(epoch("2026-04-30T04:00:00Z"), end)
    }
}
