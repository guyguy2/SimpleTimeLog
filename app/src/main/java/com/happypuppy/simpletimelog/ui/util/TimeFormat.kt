package com.happypuppy.simpletimelog.ui.util

import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    locale: Locale = Locale.getDefault(),
): String {
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    val formatter = DateTimeFormatter.ofPattern(pattern, locale)
    return instant.atZone(zone).toLocalTime().format(formatter)
}

fun formatDateTime(
    instant: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
    use24Hour: Boolean = true,
    locale: Locale = Locale.getDefault(),
): String {
    val pattern = if (use24Hour) "MMM d, HH:mm" else "MMM d, h:mm a"
    val formatter = DateTimeFormatter.ofPattern(pattern, locale)
    return instant.atZone(zone).format(formatter)
}
