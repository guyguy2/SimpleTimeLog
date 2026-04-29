package com.deltatime.data.repository

import com.deltatime.data.entity.TimestampRecordEntity
import com.deltatime.data.entity.TrackerEntity
import com.deltatime.domain.model.TrackerState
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

class TrackerMappersTest {

    @Test
    fun emptyTrackerListProducesEmptyOutput() {
        val result = mapTrackers(emptyList(), emptyList(), TODAY, UTC)
        assertTrue(result.isEmpty())
    }

    @Test
    fun trackerWithNoRecordsIsIdle() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val result = mapTrackers(listOf(tracker), emptyList(), TODAY, UTC).single()
        assertEquals(TrackerState.Idle, result.state)
        assertNull(result.lastDelta)
        assertNull(result.averageDelta)
        assertEquals(0, result.totalRecords)
        assertEquals(0, result.todayRecords)
    }

    @Test
    fun trackerWithRunningRecordReportsRunningState() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val running = TimestampRecordEntity(
            id = 10,
            trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = null
        )
        val result = mapTrackers(listOf(tracker), listOf(running), TODAY, UTC).single()
        assertTrue(result.state is TrackerState.Running)
        assertEquals(
            Instant.parse("2026-04-29T08:00:00Z"),
            (result.state as TrackerState.Running).since
        )
        assertEquals(Instant.parse("2026-04-29T08:00:00Z"), result.currentStartTime)
    }

    @Test
    fun trackerWithCompletedRecordReportsLastDelta() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val completed = TimestampRecordEntity(
            id = 10,
            trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:01:30Z"),
            deltaDurationMs = 90_000
        )
        val result = mapTrackers(listOf(tracker), listOf(completed), TODAY, UTC).single()
        assertEquals(TrackerState.Completed(lastDelta = 90_000.milliseconds), result.state)
        assertEquals(90_000.milliseconds, result.lastDelta)
        assertEquals(90_000.milliseconds, result.averageDelta)
        assertEquals(1, result.totalRecords)
    }

    /**
     * Regression for A1: averageDelta must compute over ALL completed records, not the last 10.
     * The legacy `getTrackerById` path silently capped this. With 12 deltas of 1000ms each,
     * the correct answer is 1000ms — anything else (e.g. partial sums divided by 10) would
     * still be 1000ms here, so add a heterogeneous case below to actually catch a cap.
     */
    @Test
    fun averageDeltaIsComputedOverAllCompletedRecords() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val records = (0 until 12).map { i ->
            TimestampRecordEntity(
                id = i.toLong(),
                trackerId = 1,
                startTimestamp = epoch("2026-04-29T08:00:00Z") + i * 1000L,
                endTimestamp = epoch("2026-04-29T08:00:01Z") + i * 1000L,
                deltaDurationMs = 1_000
            )
        }
        val result = mapTrackers(listOf(tracker), records, TODAY, UTC).single()
        assertEquals(12, result.totalRecords)
        assertEquals(1_000.milliseconds, result.averageDelta)
    }

    /**
     * Heterogeneous deltas: average must include the older 11th+ record. If the cap returned,
     * the average over the first 10 (most recent) records would be 1000ms, but the true
     * average over all 11 records — the eleventh has delta 12_000ms — is 2_000ms.
     */
    @Test
    fun averageDeltaCoversOlderRecords() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val recent = (0 until 10).map { i ->
            TimestampRecordEntity(
                id = i.toLong(),
                trackerId = 1,
                startTimestamp = epoch("2026-04-29T09:00:00Z") + i * 1000L,
                endTimestamp = epoch("2026-04-29T09:00:01Z") + i * 1000L,
                deltaDurationMs = 1_000
            )
        }
        val older = TimestampRecordEntity(
            id = 100,
            trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:00:12Z"),
            deltaDurationMs = 12_000
        )
        val result = mapTrackers(listOf(tracker), recent + older, TODAY, UTC).single()
        // (1000 * 10 + 12000) / 11 = 2000ms
        assertEquals(2_000.milliseconds, result.averageDelta)
    }

    @Test
    fun todayCountIgnoresRecordsFromOtherDays() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val today = TimestampRecordEntity(
            id = 1, trackerId = 1,
            startTimestamp = epoch("2026-04-29T10:00:00Z"),
            endTimestamp = epoch("2026-04-29T10:00:30Z"),
            deltaDurationMs = 30_000
        )
        val yesterday = TimestampRecordEntity(
            id = 2, trackerId = 1,
            startTimestamp = epoch("2026-04-28T22:00:00Z"),
            endTimestamp = epoch("2026-04-28T22:00:30Z"),
            deltaDurationMs = 30_000
        )
        val tomorrow = TimestampRecordEntity(
            id = 3, trackerId = 1,
            startTimestamp = epoch("2026-04-30T01:00:00Z"),
            endTimestamp = epoch("2026-04-30T01:00:30Z"),
            deltaDurationMs = 30_000
        )
        val result = mapTrackers(
            listOf(tracker),
            listOf(today, yesterday, tomorrow),
            TODAY,
            UTC
        ).single()
        assertEquals(3, result.totalRecords)
        assertEquals(1, result.todayRecords)
    }

    @Test
    fun runningRecordOverridesCompletedForState() {
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val completed = TimestampRecordEntity(
            id = 1, trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:00:30Z"),
            deltaDurationMs = 30_000
        )
        val running = TimestampRecordEntity(
            id = 2, trackerId = 1,
            startTimestamp = epoch("2026-04-29T09:00:00Z"),
            endTimestamp = null
        )
        val result = mapTrackers(listOf(tracker), listOf(completed, running), TODAY, UTC).single()
        assertTrue(result.state is TrackerState.Running)
        // lastDelta still surfaces the completed record so the UI can show "Last: 30s"
        assertEquals(30_000.milliseconds, result.lastDelta)
    }

    @Test
    fun recordsForOtherTrackersAreIgnored() {
        val a = TrackerEntity(id = 1, name = "A")
        val b = TrackerEntity(id = 2, name = "B")
        val recordForA = TimestampRecordEntity(
            id = 1, trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:00:30Z"),
            deltaDurationMs = 30_000
        )
        val result = mapTrackers(listOf(a, b), listOf(recordForA), TODAY, UTC)
        assertEquals(1, result.first { it.id == 1L }.totalRecords)
        assertEquals(0, result.first { it.id == 2L }.totalRecords)
        assertEquals(TrackerState.Idle, result.first { it.id == 2L }.state)
    }

    @Test
    fun nullDeltaInOnlyCompletedRecordYieldsNullAverage() {
        // Defensive A1 guard: if every completed record has null deltaDurationMs (corrupt / WIP),
        // averageDelta must remain null instead of NaN-ing or throwing.
        val tracker = TrackerEntity(id = 1, name = "Wait")
        val record = TimestampRecordEntity(
            id = 1, trackerId = 1,
            startTimestamp = epoch("2026-04-29T08:00:00Z"),
            endTimestamp = epoch("2026-04-29T08:00:30Z"),
            deltaDurationMs = null
        )
        val result = mapTrackers(listOf(tracker), listOf(record), TODAY, UTC).single()
        assertEquals(1, result.totalRecords)
        assertNull(result.averageDelta)
    }
}
