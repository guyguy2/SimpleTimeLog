package com.happypuppy.simpletimelog.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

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
}
