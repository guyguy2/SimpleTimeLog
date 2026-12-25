package com.happypuppy.simpletimelog.ui.util

import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatter24h: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val formatter12h: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val dateTime24h: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US)
private val dateTime12h: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)

fun resolveUse24Hour(
    preference: TimeFormatPreference,
    systemIs24Hour: Boolean = true,
): Boolean = when (preference) {
    TimeFormatPreference.SYSTEM -> systemIs24Hour
    TimeFormatPreference.H12 -> false
    TimeFormatPreference.H24 -> true
}

fun formatStartTime(
    instant: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
    use24Hour: Boolean = true,
): String {
    val formatter = if (use24Hour) formatter24h else formatter12h
    return instant.atZone(zone).toLocalTime().format(formatter)
}

fun formatDateTime(
    instant: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
    use24Hour: Boolean = true,
): String {
    val formatter = if (use24Hour) dateTime24h else dateTime12h
    return instant.atZone(zone).format(formatter)
}
