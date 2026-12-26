package com.happypuppy.simpletimelog.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class TimeFormatTest {

    @Test
    fun midnightUtcFormatsAsZeroZero() {
        assertEquals(
            "00:00",
            formatStartTime(Instant.parse("2026-04-29T00:00:00Z"), ZoneId.of("UTC"))
        )
    }

    @Test
    fun morningHourPadsBothFields() {
        assertEquals(
            "07:05",
            formatStartTime(Instant.parse("2026-04-29T07:05:00Z"), ZoneId.of("UTC"))
        )
    }

    @Test
    fun endOfDayFormatsAsTwentyThreeFiftyNine() {
        assertEquals(
            "23:59",
            formatStartTime(Instant.parse("2026-04-29T23:59:00Z"), ZoneId.of("UTC"))
        )
    }

    @Test
    fun differentZoneShiftsTheHour() {
        // 2026-04-29T00:00:00Z in America/New_York (EDT, UTC-4) is 2026-04-28 20:00 local.
        // formatStartTime emits HH:mm only, so the date difference is irrelevant.
        assertEquals(
            "20:00",
            formatStartTime(Instant.parse("2026-04-29T00:00:00Z"), ZoneId.of("America/New_York"))
        )
    }

    @Test
    fun formatSpanRangeSameDayTodayOmitsDate() {
        val utc = ZoneId.of("UTC")
        assertEquals(
            "09:25 - 09:39",
            formatSpanRange(
                start = Instant.parse("2026-12-26T09:25:00Z"),
                end = Instant.parse("2026-12-26T09:39:00Z"),
                zone = utc,
                use24Hour = true,
                locale = Locale.US,
                today = LocalDate.parse("2026-12-26"),
            ),
        )
    }

    @Test
    fun formatSpanRangeSameMinuteShowsSeconds() {
        val utc = ZoneId.of("UTC")
        assertEquals(
            "09:25:01 - 09:25:34",
            formatSpanRange(
                start = Instant.parse("2026-12-26T09:25:01Z"),
                end = Instant.parse("2026-12-26T09:25:34Z"),
                zone = utc,
                use24Hour = true,
                locale = Locale.US,
                today = LocalDate.parse("2026-12-26"),
            ),
        )
    }

    @Test
    fun formatSpanRangeEarlierDateIncludesDayPrefix() {
        val utc = ZoneId.of("UTC")
        assertEquals(
            "Dec 25 \u00B7 09:25 - 09:39",
            formatSpanRange(
                start = Instant.parse("2026-12-25T09:25:00Z"),
                end = Instant.parse("2026-12-25T09:39:00Z"),
                zone = utc,
                use24Hour = true,
                locale = Locale.US,
                today = LocalDate.parse("2026-12-26"),
            ),
        )
    }

    @Test
    fun formatSpanRangeMultiDayShowsBothDates() {
        val utc = ZoneId.of("UTC")
        assertEquals(
            "Dec 25, 23:50 - Dec 26, 00:15",
            formatSpanRange(
                start = Instant.parse("2026-12-25T23:50:00Z"),
                end = Instant.parse("2026-12-26T00:15:00Z"),
                zone = utc,
                use24Hour = true,
                locale = Locale.US,
                today = LocalDate.parse("2026-12-26"),
            ),
        )
    }
}
