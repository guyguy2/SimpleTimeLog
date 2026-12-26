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
import org.junit.Assert.assertFalse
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

        val outcome = repo.toggleTracker(5L)
        assertEquals(ToggleOutcome.STAMPED, outcome)
        assertEquals(now, insertedSlot.captured.startTimestamp)
        assertEquals(now, insertedSlot.captured.endTimestamp)
        assertEquals(0L, insertedSlot.captured.deltaDurationMs)
    }

    @Test
    fun toggleAndStartIgnoreMissingOrArchivedTrackers() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        coEvery { trackerDao.getTrackerById(100L) } returns null
        coEvery { trackerDao.getTrackerById(101L) } returns TrackerEntity(
            id = 101L,
            name = "Archived",
            isArchived = true,
        )

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 10_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        assertEquals(ToggleOutcome.NO_OP, repo.toggleTracker(100L))
        assertEquals(ToggleOutcome.NO_OP, repo.toggleTracker(101L))
        assertEquals(-1L, repo.startTracker(100L))
        assertEquals(-1L, repo.startTracker(101L))
        assertEquals(-1L, repo.logInstantStamp(101L))
        coVerify(exactly = 0) { recordDao.insertRecord(any()) }
    }

    @Test
    fun updateRecordDoesNotReopenAlreadyStoppedRecord() = runTest {
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val existing = TimestampRecordEntity(
            id = 9L,
            trackerId = 1L,
            startTimestamp = 1_000L,
            endTimestamp = 5_000L,
            deltaDurationMs = 4_000L,
            note = null,
        )
        coEvery { recordDao.getRecordById(9L) } returns existing
        val updatedSlot = slot<TimestampRecordEntity>()
        coEvery { recordDao.updateRecord(capture(updatedSlot)) } returns Unit

        val repo = TrackerRepository(
            trackerDao = mockk(relaxed = true),
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 0L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        repo.updateRecord(9L, startTimestampMs = 2_000L, endTimestampMs = null, note = "edited")
        assertEquals(5_000L, updatedSlot.captured.endTimestamp)
        assertEquals(3_000L, updatedSlot.captured.deltaDurationMs)
        assertEquals("edited", updatedSlot.captured.note)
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

    @Test
    fun quickStartTrackerCreatesTopSortedQuickLogAndStartsRunningRecord() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val now = 5_000_000L
        coEvery { trackerDao.getActiveTrackersSnapshot() } returns listOf(
            TrackerEntity(id = 1L, name = "Quick log", sortOrder = 0, isQuickLog = true),
        )
        coEvery { trackerDao.getTopSortOrder() } returns -1
        val trackerSlot = slot<TrackerEntity>()
        coEvery { trackerDao.insertTracker(capture(trackerSlot)) } returns 2L
        val recordSlot = slot<TimestampRecordEntity>()
        coEvery { recordDao.insertRecord(capture(recordSlot)) } returns 20L

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { now },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        val (id, name) = repo.quickStartTracker("Quick log")
        assertEquals(2L, id)
        assertEquals("Quick log 2", name)
        assertTrue(trackerSlot.captured.isQuickLog)
        assertEquals(-1, trackerSlot.captured.sortOrder)
        assertEquals(TrackerMode.SPAN.name, trackerSlot.captured.mode)
        assertEquals(2L, recordSlot.captured.trackerId)
        assertEquals(now, recordSlot.captured.startTimestamp)
        assertEquals(null, recordSlot.captured.endTimestamp)
    }

    @Test
    fun updateTrackerClearsIsQuickLogFlag() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        coEvery { trackerDao.getTrackerById(8L) } returns TrackerEntity(
            id = 8L,
            name = "Quick log",
            isQuickLog = true,
        )
        val updatedSlot = slot<TrackerEntity>()
        coEvery { trackerDao.updateTracker(capture(updatedSlot)) } returns Unit

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 1_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        repo.updateTracker(8L, "Errand", null, null)
        assertEquals("Errand", updatedSlot.captured.name)
        assertEquals(false, updatedSlot.captured.isQuickLog)
    }

    @Test
    fun assignQuickLogToTrackerReassignsRecordsAndDeletesSource() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val source = TrackerEntity(id = 10L, name = "Quick log", isQuickLog = true)
        val target = TrackerEntity(id = 1L, name = "Commute", mode = TrackerMode.SPAN.name)
        coEvery { trackerDao.getTrackerById(10L) } returns source
        coEvery { trackerDao.getTrackerById(1L) } returns target
        coEvery { recordDao.getRunningRecord(10L) } returns null

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 9_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        val targetName = repo.assignQuickLogToTracker(sourceTrackerId = 10L, targetTrackerId = 1L)
        assertEquals("Commute", targetName)
        coVerify { recordDao.reassignRecords(fromTrackerId = 10L, toTrackerId = 1L) }
        coVerify { trackerDao.deleteTracker(source) }
    }

    @Test
    fun assignRunningQuickLogToRunningTargetStopsTargetFirst() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val now = 9_500L
        val source = TrackerEntity(id = 10L, name = "Quick log", isQuickLog = true)
        val target = TrackerEntity(id = 1L, name = "Commute", mode = TrackerMode.SPAN.name)
        coEvery { trackerDao.getTrackerById(10L) } returns source
        coEvery { trackerDao.getTrackerById(1L) } returns target
        coEvery { recordDao.getRunningRecord(10L) } returns TimestampRecordEntity(
            id = 50L,
            trackerId = 10L,
            startTimestamp = 8_000L,
        )
        coEvery { recordDao.getRunningRecord(1L) } returns TimestampRecordEntity(
            id = 51L,
            trackerId = 1L,
            startTimestamp = 7_000L,
        )

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { now },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        val targetName = repo.assignQuickLogToTracker(sourceTrackerId = 10L, targetTrackerId = 1L)
        assertEquals("Commute", targetName)
        coVerify { recordDao.stopRunningForTracker(1L, now) }
        coVerify { recordDao.reassignRecords(10L, 1L) }
        coVerify { trackerDao.deleteTracker(source) }
    }

    @Test
    fun assignRunningQuickLogToInstantTargetStopsSourceFirst() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val now = 9_800L
        val source = TrackerEntity(id = 10L, name = "Quick log", isQuickLog = true)
        val target = TrackerEntity(id = 2L, name = "Water", mode = TrackerMode.INSTANT.name)
        coEvery { trackerDao.getTrackerById(10L) } returns source
        coEvery { trackerDao.getTrackerById(2L) } returns target
        coEvery { recordDao.getRunningRecord(10L) } returns TimestampRecordEntity(
            id = 50L,
            trackerId = 10L,
            startTimestamp = 8_000L,
        )

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { now },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        val targetName = repo.assignQuickLogToTracker(sourceTrackerId = 10L, targetTrackerId = 2L)
        assertEquals("Water", targetName)
        coVerify { recordDao.stopRunningForTracker(10L, now) }
        coVerify { recordDao.reassignRecords(10L, 2L) }
        coVerify { trackerDao.deleteTracker(source) }
    }

    @Test
    fun assignQuickLogRejectsArchivedTargetTracker() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        coEvery { trackerDao.getTrackerById(10L) } returns TrackerEntity(id = 10L, name = "Quick log", isQuickLog = true)
        coEvery { trackerDao.getTrackerById(3L) } returns TrackerEntity(id = 3L, name = "Old", isArchived = true)

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 10_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        val result = repo.assignQuickLogToTracker(10L, 3L)
        assertEquals(null, result)
        coVerify(exactly = 0) { recordDao.reassignRecords(any(), any()) }
    }

    @Test
    fun importParsedTrackersClosesOpenRunningRecordOnArchivedTracker() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        coEvery { trackerDao.getAllTrackersSnapshot() } returns emptyList()
        coEvery { recordDao.getAllRecordsSnapshot() } returns emptyList()
        coEvery { trackerDao.insertTracker(any()) } returns 50L
        val insertedSlot = slot<List<TimestampRecordEntity>>()
        coEvery { recordDao.insertRecords(capture(insertedSlot)) } returns listOf(1L)

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 500_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        val parsed = listOf(
            BackupTrackerRecord(
                name = "Old Habit",
                emoji = null,
                colorHex = null,
                mode = TrackerMode.SPAN,
                isArchived = true,
                createdAt = 100_000L,
                sortOrder = 0,
                records = listOf(
                    BackupTimestampEntry(
                        startTimestamp = 200_000L,
                        endTimestamp = null,
                        deltaDurationMs = null,
                        note = null,
                    ),
                ),
            ),
        )

        repo.importParsedTrackers(parsed)
        assertEquals(200_000L, insertedSlot.captured.single().endTimestamp)
        assertEquals(0L, insertedSlot.captured.single().deltaDurationMs)
    }

    @Test
    fun reorderTrackersUsesTargetedSortOrderUpdatesInTransaction() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        var transactionCalls = 0

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 1_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
            transactionRunner = { block ->
                transactionCalls++
                block()
            },
        )

        repo.reorderTrackers(listOf(30L, 10L, 20L))
        assertEquals(1, transactionCalls)
        coVerify { trackerDao.updateSortOrder(30L, 0) }
        coVerify { trackerDao.updateSortOrder(10L, 1) }
        coVerify { trackerDao.updateSortOrder(20L, 2) }
        coVerify(exactly = 0) { trackerDao.updateTrackers(any()) }
    }

    @Test
    fun updateLastRecordNoteUsesTargetedNoteUpdateInTransaction() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        var transactionCalls = 0
        coEvery { recordDao.getCompletedRecords(1L, limit = 1) } returns listOf(
            TimestampRecordEntity(
                id = 77L,
                trackerId = 1L,
                startTimestamp = 1_000L,
                endTimestamp = 5_000L,
                deltaDurationMs = 4_000L,
            ),
        )

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 6_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
            transactionRunner = { block ->
                transactionCalls++
                block()
            },
        )

        repo.updateLastRecordNote(1L, "  morning coffee  ")
        assertEquals(1, transactionCalls)
        coVerify { recordDao.updateNote(77L, "morning coffee") }
        coVerify(exactly = 0) { recordDao.updateRecord(any()) }
    }

    @Test
    fun stopTrackerAndToggleTrackerClampEndTimestampWhenClockMovesBackward() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val running = TimestampRecordEntity(
            id = 40L,
            trackerId = 5L,
            startTimestamp = 10_000L,
            endTimestamp = null,
            deltaDurationMs = null,
        )
        coEvery { trackerDao.getTrackerById(5L) } returns TrackerEntity(
            id = 5L,
            name = "Commute",
            mode = TrackerMode.SPAN.name,
        )
        coEvery { recordDao.getRunningRecord(5L) } returns running
        val updatedRecords = mutableListOf<TimestampRecordEntity>()
        coEvery { recordDao.updateRecord(capture(updatedRecords)) } returns Unit

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 8_000L }, // Earlier than startTimestamp (10_000L)
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

        assertTrue(repo.stopTracker(5L))
        assertEquals(ToggleOutcome.STOPPED, repo.toggleTracker(5L))
        assertEquals(2, updatedRecords.size)
        updatedRecords.forEach { rec ->
            assertEquals(10_000L, rec.endTimestamp)
            assertEquals(0L, rec.deltaDurationMs)
        }
    }

    @Test
    fun importParsedTrackersKeepsActiveAndArchivedTrackersWithSameNameSeparate() = runTest {
        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        val existingActive = TrackerEntity(
            id = 1L,
            name = "Commute",
            isArchived = false,
            mode = TrackerMode.SPAN.name,
        )
        coEvery { trackerDao.getAllTrackersSnapshot() } returns listOf(existingActive)
        coEvery { recordDao.getAllRecordsSnapshot() } returns emptyList()
        val insertedTrackers = mutableListOf<TrackerEntity>()
        coEvery { trackerDao.insertTracker(capture(insertedTrackers)) } returns 2L
        val insertedBatches = mutableListOf<List<TimestampRecordEntity>>()
        coEvery { recordDao.insertRecords(capture(insertedBatches)) } returns listOf(100L)

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { 500_000L },
            dayFlow = MutableStateFlow(LocalDate.parse("2026-12-26")),
        )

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
                    BackupTimestampEntry(10_000L, 20_000L, 10_000L, "active"),
                ),
            ),
            BackupTrackerRecord(
                name = "Commute",
                emoji = null,
                colorHex = null,
                mode = TrackerMode.SPAN,
                isArchived = true,
                createdAt = 100_000L,
                sortOrder = 1,
                records = listOf(
                    BackupTimestampEntry(30_000L, 40_000L, 10_000L, "archived"),
                ),
            ),
        )

        val summary = repo.importParsedTrackers(parsed)
        assertEquals(1, summary.trackersImported)
        assertEquals(2, summary.recordsImported)
        assertEquals(1, insertedTrackers.size)
        assertTrue(insertedTrackers.single().isArchived)
        assertEquals(1L, insertedBatches[0].single().trackerId)
        assertEquals(2L, insertedBatches[1].single().trackerId)
    }

    @Test
    fun refreshDayBoundaryReturnsTrueAcrossMidnightEvenAfterFlowResubscribes() = runTest {
        val day1 = LocalDate.parse("2026-12-24")
        val day2 = LocalDate.parse("2026-12-25")
        val dayFlow = MutableStateFlow(day1)
        var currentNow = Instant.parse("2026-12-24T10:00:00Z").toEpochMilli()

        val trackerDao = mockk<TrackerDao>(relaxed = true)
        val recordDao = mockk<TimestampRecordDao>(relaxed = true)
        every { trackerDao.getAllTrackers() } returns MutableStateFlow(emptyList())
        every { recordDao.observeRecordCount() } returns MutableStateFlow(0)
        coEvery { recordDao.getTrackerStatsSnapshot(any(), any()) } returns emptyList()

        val repo = TrackerRepository(
            trackerDao = trackerDao,
            timestampRecordDao = recordDao,
            zoneProvider = { utc },
            nowProvider = { currentNow },
            dayFlow = dayFlow,
        )

        // Day 1: ON_START subscribes, ON_RESUME refreshes (same day -> false).
        repo.getAllTrackers().test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        assertFalse(repo.refreshDayBoundary())

        // Overnight across midnight: Day 2 ON_START re-subscribes BEFORE ON_RESUME calls refreshDayBoundary.
        dayFlow.value = day2
        currentNow = Instant.parse("2026-12-25T08:00:00Z").toEpochMilli()
        repo.getAllTrackers().test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        // ON_RESUME must still observe the transition so the widget gets refreshed.
        assertTrue(repo.refreshDayBoundary())
        assertFalse(repo.refreshDayBoundary())
    }
}
