package com.deltatime.ui.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val wallClockFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun formatStartTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
    instant.atZone(zone).toLocalTime().format(wallClockFormatter)
