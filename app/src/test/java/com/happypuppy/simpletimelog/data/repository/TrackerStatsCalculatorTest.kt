package com.happypuppy.simpletimelog.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

class TrackerStatsCalculatorTest {

    @Test
    fun medianDurationHandlesEmptyOddAndEvenLists() {
        assertNull(TrackerStatsCalculator.computeMedianDuration(emptyList()))
        assertEquals(
            20.seconds,
            TrackerStatsCalculator.computeMedianDuration(listOf(40.seconds, 10.seconds, 20.seconds)),
        )
        assertEquals(
            25.seconds,
            TrackerStatsCalculator.computeMedianDuration(listOf(10.seconds, 20.seconds, 30.seconds, 100.seconds)),
        )
    }

    @Test
    fun streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        val today = LocalDate.parse("2026-12-25")
        assertEquals(0, TrackerStatsCalculator.computeCurrentStreakDays(emptySet(), today))
        assertEquals(
            3,
            TrackerStatsCalculator.computeCurrentStreakDays(
                setOf(
                    LocalDate.parse("2026-12-25"),
                    LocalDate.parse("2026-12-24"),
                    LocalDate.parse("2026-12-23"),
                    LocalDate.parse("2026-12-20"),
                ),
                today,
            ),
        )
        assertEquals(
            2,
            TrackerStatsCalculator.computeCurrentStreakDays(
                setOf(
                    LocalDate.parse("2026-12-24"),
                    LocalDate.parse("2026-12-23"),
                ),
                today,
            ),
        )
        assertEquals(
            0,
            TrackerStatsCalculator.computeCurrentStreakDays(
                setOf(LocalDate.parse("2026-12-22")),
                today,
            ),
        )
    }
}
