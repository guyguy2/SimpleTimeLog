package com.happypuppy.simpletimelog.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class FormatDurationTest {

    @Test
    fun zeroDurationFormatsAsSeconds() {
        assertEquals("0s", formatDuration(Duration.ZERO))
    }

    @Test
    fun subMinuteFormatsAsSeconds() {
        assertEquals("42s", formatDuration(42.seconds))
    }

    @Test
    fun fiftyNineSecondsStillFormatsAsSeconds() {
        assertEquals("59s", formatDuration(59.seconds))
    }

    @Test
    fun sixtySecondsFormatsAsMinutes() {
        assertEquals("1:00m", formatDuration(60.seconds))
    }

    @Test
    fun oneMinuteThirtySecondsFormatsAsMinutes() {
        assertEquals("1:30m", formatDuration(1.minutes + 30.seconds))
    }

    @Test
    fun fiveMinutesFiveSecondsPadsSeconds() {
        assertEquals("5:05m", formatDuration(5.minutes + 5.seconds))
    }

    @Test
    fun oneHourFormatsAsHours() {
        assertEquals("1:00:00h", formatDuration(1.hours))
    }

    @Test
    fun oneHourFiveMinutesNineSecondsFormatsAsHours() {
        assertEquals("1:05:09h", formatDuration(1.hours + 5.minutes + 9.seconds))
    }

    @Test
    fun oneHourFiveMinutesFiveSecondsPadsBothFields() {
        assertEquals("1:05:05h", formatDuration(1.hours + 5.minutes + 5.seconds))
    }

    @Test
    fun twentyFourHoursFormatsAsDays() {
        assertEquals("1d 0h", formatDuration(24.hours))
    }

    @Test
    fun twentyFiveHoursFormatsAsDaysAndHours() {
        assertEquals("1d 1h", formatDuration(25.hours))
    }

    @Test
    fun largeDurationFormatsAsDaysAndHours() {
        assertEquals("152d 9h", formatDuration((152 * 24 + 9).hours))
    }
}
