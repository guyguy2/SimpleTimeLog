package com.happypuppy.simpletimelog.ui.util

import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val formatterCache = ConcurrentHashMap<Pair<String, Locale>, DateTimeFormatter>()

internal fun cachedFormatter(pattern: String, locale: Locale = Locale.getDefault()): DateTimeFormatter =
    formatterCache.computeIfAbsent(pattern to locale) { (p, l) ->
        DateTimeFormatter.ofPattern(p, l)
    }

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
    return instant.atZone(zone).toLocalTime().format(cachedFormatter(pattern, locale))
}

fun formatDateTime(
    instant: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
    use24Hour: Boolean = true,
    locale: Locale = Locale.getDefault(),
): String {
    val pattern = if (use24Hour) "MMM d, HH:mm" else "MMM d, h:mm a"
    return instant.atZone(zone).format(cachedFormatter(pattern, locale))
}

/**
 * Formats a start-to-end timestamp range for span metadata.
 * - Same day as [today]: "9:25 AM - 9:39 AM" (or includes seconds if within the same minute)
 * - Same day, earlier date: "Dec 25 · 9:25 AM - 9:39 AM"
 * - Multi-day span: "Dec 25, 11:50 PM - Dec 26, 12:15 AM"
 */
fun formatSpanRange(
    start: Instant,
    end: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
    use24Hour: Boolean = true,
    locale: Locale = Locale.getDefault(),
    today: LocalDate = LocalDate.now(zone),
): String {
    val startZoned = start.atZone(zone)
    val endZoned = end.atZone(zone)
    if (startZoned.toLocalDate() != endZoned.toLocalDate()) {
        val startText = formatDateTime(start, zone, use24Hour, locale)
        val endText = formatDateTime(end, zone, use24Hour, locale)
        return "$startText - $endText"
    }

    val minuteStart = formatStartTime(start, zone, use24Hour, locale)
    val minuteEnd = formatStartTime(end, zone, use24Hour, locale)
    val timeRange = if (minuteStart == minuteEnd && start != end) {
        val secPattern = if (use24Hour) "HH:mm:ss" else "h:mm:ss a"
        val secFormatter = cachedFormatter(secPattern, locale)
        "${startZoned.toLocalTime().format(secFormatter)} - ${endZoned.toLocalTime().format(secFormatter)}"
    } else if (minuteStart == minuteEnd) {
        minuteStart
    } else {
        "$minuteStart - $minuteEnd"
    }

    return if (startZoned.toLocalDate() == today) {
        timeRange
    } else {
        val datePrefix = startZoned.format(cachedFormatter("MMM d", locale))
        "$datePrefix \u00B7 $timeRange"
    }
}
