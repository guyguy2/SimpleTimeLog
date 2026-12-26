package com.happypuppy.simpletimelog.data.repository

import app.cash.turbine.test
import com.happypuppy.simpletimelog.data.dao.TimestampRecordDao
import com.happypuppy.simpletimelog.data.dao.TrackerDao
import com.happypuppy.simpletimelog.data.dao.TrackerStatsRow
import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class TrackerRepositoryTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    @Test
    fun getAllTrackersRecomputesTodayRecordsWhenMidnightPassesWithoutDbWrites() = runTest {
        val day1 = LocalDate.parse("2026-12-24")
        val day2 = LocalDate.parse("2026-12-25")
        val dayFlow = MutableStateFlow(day1)

        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val trackerEntity = TrackerEntity(id = 1L, name = "Commute")
        val recordTimestamp = Instant.parse("2026-12-24T10:00:00Z").toEpochMilli()

        every { trackerDao.getAllTrackers() } returns MutableStateFlow(listOf(trackerEntity))
        every { recordDao.observeRecordCount() } returns MutableStateFlow(1)
        coEvery { recordDao.getTrackerStatsSnapshot(any(), any()) } answers {
            val todayStart = firstArg<Long>()
            val todayEnd = secondArg<Long>()
            val todayCount = if (recordTimestamp in todayStart until todayEnd) 1 else 0
            listOf(
                TrackerStatsRow(
                    trackerId = 1L,
                    totalRecords = 1,
                    averageDeltaMs = 60_000.0,
                    lastDeltaMs = 60_000L,
                    todayRecords = todayCount,
                    runningSince = null,
                ),
            )
        }

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { recordTimestamp },
            dayFlow = dayFlow,
        )

        repo.getAllTrackers().test {
            assertEquals(1, awaitItem().single().todayRecords)
            // Advance day past midnight without touching the database.
            dayFlow.value = day2
            assertEquals(0, awaitItem().single().todayRecords)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleInstantTrackerLogsCompletedZeroDeltaStamp() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val now = 1_700_000_000_000L
        coEvery { trackerDao.getTrackerById(5L) } returns TrackerEntity(
            id = 5L,
            name = "Water",
            mode = TrackerMode.INSTANT.name,
        )
        val insertedSlot = slot<TimestampRecordEntity>()
        coEvery { recordDao.insertRecord(capture(insertedSlot)) } returns 99L

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { now },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-25")),
        )

        val wasInstant = repo.toggleTracker(5L)
        assertTrue(wasInstant)
        assertEquals(now, insertedSlot.captured.startTimestamp)
        assertEquals(now, insertedSlot.captured.endTimestamp)
        assertEquals(0L, insertedSlot.captured.deltaDurationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun addManualRecordRejectsEndBeforeStart() = runTest {
        val repo = TrackerRepository(
            trackerDao = mockk(relaxed = true),
            timestampRecordDao = mockk(relaxed = true),
            zoneProvider = { utc },
            nowProvider = { 0L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-25")),
        )
        repo.addManualRecord(1L, startTimestampMs = 5_000L, endTimestampMs = 4_000L, note = null)
    }

    @Test
    fun updateRecordRecalculatesDeltaAndUpdatesNote() = runTest {
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val existing = TimestampRecordEntity(
            id = 7L,
            trackerId = 1L,
            startTimestamp = 1_000L,
            endTimestamp = 2_000L,
            deltaDurationMs = 1_000L,
            note = null,
        )
        coEvery { recordDao.getRecordById(7L) } returns existing
        val updatedSlot = slot<TimestampRecordEntity>()
        coEvery { recordDao.updateRecord(capture(updatedSlot)) } returns Unit

        val repo = TrackerRepository(
            trackerDao = mockk(relaxed = true),
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 0L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-25")),
        )

        repo.updateRecord(7L, startTimestampMs = 1_000L, endTimestampMs = 6_000L, note = "traffic")
        coVerify { recordDao.updateRecord(any()) }
        assertEquals(5_000L, updatedSlot.captured.deltaDurationMs)
        assertEquals("traffic", updatedSlot.captured.note)
    }

    @Test
    fun refreshDayBoundaryAdvancesTodayWhenDayFlowIsStaleAfterSleep() = runTest {
        val day1 = LocalDate.parse("2026-12-24")
        val dayFlow = MutableStateFlow(day1)
        var currentNow = Instant.parse("2026-12-24T10:00:00Z").toEpochMilli()
        val recordTimestamp = currentNow

        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val trackerEntity = TrackerEntity(id = 1L, name = "Commute")

        every { trackerDao.getAllTrackers() } returns MutableStateFlow(listOf(trackerEntity))
        every { recordDao.observeRecordCount() } returns MutableStateFlow(1)
        coEvery { recordDao.getTrackerStatsSnapshot(any(), any()) } answers {
            val todayStart = firstArg<Long>()
            val todayEnd = secondArg<Long>()
            val todayCount = if (recordTimestamp in todayStart until todayEnd) 1 else 0
            listOf(
                TrackerStatsRow(
                    trackerId = 1L,
                    totalRecords = 1,
                    averageDeltaMs = 60_000.0,
                    lastDeltaMs = 60_000L,
                    todayRecords = todayCount,
                    runningSince = null,
                ),
            )
        }

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { currentNow },
            dayFlow = dayFlow,
        )

        repo.getAllTrackers().test {
            assertEquals(1, awaitItem().single().todayRecords)
            // Simulate device sleeping across midnight: wall clock advances, dayFlow stays at day1.
            currentNow = Instant.parse("2026-12-25T08:00:00Z").toEpochMilli()
            repo.refreshDayBoundary()
            assertEquals(0, awaitItem().single().todayRecords)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun archiveTrackerStopsRunningRecordBeforeArchiving() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val now = 2_000_000L

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { now },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-25")),
        )

        repo.archiveTracker(3L)
        coVerify { recordDao.stopRunningForTracker(3L, now) }
        coVerify { trackerDao.archiveTracker(3L) }
    }

    @Test
    fun updateTrackerToInstantStopsAnyRunningRecord() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val now = 3_000_000L
        coEvery { trackerDao.getTrackerById(4L) } returns TrackerEntity(
            id = 4L,
            name = "Commute",
            mode = TrackerMode.SPAN.name,
        )

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { now },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-25")),
        )

        repo.updateTracker(4L, "Commute", null, null, TrackerMode.INSTANT)
        coVerify { recordDao.stopRunningForTracker(4L, now) }
        coVerify { trackerDao.updateTracker(match { it.mode == TrackerMode.INSTANT.name }) }
    }

    @Test
    fun importParsedTrackersPreventsDuplicateOpenRunningRecordsForSameTracker() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val existingTracker = TrackerEntity(id = 1L, name = "Commute", mode = TrackerMode.SPAN.name)
        val existingOpenRecord = TimestampRecordEntity(
            id = 10L,
            trackerId = 1L,
            startTimestamp = 100_000L,
            endTimestamp = null,
            deltaDurationMs = null,
        )
        coEvery { trackerDao.getAllTrackersSnapshot() } returns listOf(existingTracker)
        coEvery { recordDao.getAllRecordsSnapshot() } returns listOf(existingOpenRecord)
        val insertedSlot = slot<List<TimestampRecordEntity>>()
        coEvery { recordDao.insertRecords(capture(insertedSlot)) } returns listOf(11L)

        val parsed = listOf(
            BackupTrackerRecord(
                name = "Commute",
                emoji = null,
                colorHex = null,
                mode = TrackerMode.SPAN,
                isArchived = false,
                createdAt = 100_000L,
                sortOrder = 0,
                records = listOf(
                    BackupTimestampEntry(
                        startTimestamp = 200_000L,
                        endTimestamp = null,
                        deltaDurationMs = null,
                        note = null,
                    ),
                    BackupTimestampEntry(
                        startTimestamp = 300_000L,
                        endTimestamp = 360_000L,
                        deltaDurationMs = 60_000L,
                        note = null,
                    ),
                ),
            ),
        )

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 400_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-25")),
        )

        val summary = repo.importParsedTrackers(parsed)
        assertEquals(0, summary.trackersImported)
        assertEquals(1, summary.recordsImported)
        assertEquals(1, insertedSlot.captured.size)
        assertEquals(360_000L, insertedSlot.captured.single().endTimestamp)
    }
}
