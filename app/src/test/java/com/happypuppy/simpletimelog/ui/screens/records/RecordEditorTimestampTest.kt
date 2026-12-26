package com.happypuppy.simpletimelog.ui.screens.records

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class RecordEditorTimestampTest {

    @Test
    fun buildEditedInstantPreservesSubMinuteSecondsForNoteEdits() {
        val zone = ZoneId.of("UTC")
        val originalStart = Instant.parse("2026-12-26T10:00:05Z").atZone(zone)
        val originalEnd = Instant.parse("2026-12-26T10:00:50Z").atZone(zone)

        val rebuiltStart = buildEditedInstant(
            epochDay = originalStart.toLocalDate().toEpochDay(),
            hour = originalStart.hour,
            minute = originalStart.minute,
            second = originalStart.second,
            nano = originalStart.nano,
            zone = zone,
        )
        val rebuiltEnd = buildEditedInstant(
            epochDay = originalEnd.toLocalDate().toEpochDay(),
            hour = originalEnd.hour,
            minute = originalEnd.minute,
            second = originalEnd.second,
            nano = originalEnd.nano,
            zone = zone,
        )

        assertEquals(originalStart.toInstant(), rebuiltStart)
        assertEquals(originalEnd.toInstant(), rebuiltEnd)
        assertEquals(45_000L, rebuiltEnd.toEpochMilli() - rebuiltStart.toEpochMilli())
    }
}
