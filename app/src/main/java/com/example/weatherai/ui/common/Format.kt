package com.example.weatherai.ui.common

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** "21°", or "—" when the value is missing. */
fun formatTemp(celsius: Double?): String = celsius?.let { "${it.roundToInt()}°" } ?: "—"

/** Local hour such as "3 PM" (or "15" in 24-hour locales) from an Open-Meteo ISO time. */
fun formatHour(iso: String): String =
    parseDateTime(iso)?.let { DateTimeFormatter.ofPattern(hourPattern(), Locale.getDefault()).format(it) } ?: iso.substringAfter('T').take(5)

/** Local clock time such as "7:42 AM" from an Open-Meteo ISO time. */
fun formatClock(iso: String?): String? {
    if (iso == null) return null
    return parseDateTime(iso)?.let { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(it) } ?: iso.substringAfter('T')
}

/** "Today", "Tomorrow", or a short weekday such as "Mon". */
fun formatDayLabel(dateIso: String, today: LocalDate = LocalDate.now()): String {
    val date = parseDate(dateIso) ?: return dateIso
    return when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }
}

/** Short date such as "Dec 19". */
fun formatShortDate(dateIso: String): String =
    parseDate(dateIso)?.let { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(it) } ?: dateIso

fun parseDateTime(iso: String): LocalDateTime? = runCatching { LocalDateTime.parse(iso) }.getOrNull()

fun parseDate(iso: String): LocalDate? = runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

/** True when [timeIso] falls outside sunrise–sunset; false when either bound is unknown. */
fun isNight(timeIso: String, sunriseIso: String?, sunsetIso: String?): Boolean {
    val time = parseDateTime(timeIso) ?: return false
    val sunrise = sunriseIso?.let(::parseDateTime) ?: return false
    val sunset = sunsetIso?.let(::parseDateTime) ?: return false
    return time.toLocalTime() < sunrise.toLocalTime() || time.toLocalTime() >= sunset.toLocalTime()
}

private fun hourPattern(): String {
    val shortTime = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault())
    val sample = shortTime.format(java.time.LocalTime.of(15, 0))
    return if (sample.contains("15")) "HH" else "h a"
}
