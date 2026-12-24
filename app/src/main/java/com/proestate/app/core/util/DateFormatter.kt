package com.proestate.app.core.util

import com.proestate.app.core.localization.LocaleManager
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Formats Gregorian dates and instants according to the active app language
 * with Latin digits across en/ar/fa, plus safe parsing for Supabase timestamps.
 */
object DateFormatter {

    private val formatterCache = ConcurrentHashMap<String, DateTimeFormatter>()

    private fun formatter(pattern: String, locale: Locale): DateTimeFormatter {
        val key = "$pattern|${locale.toLanguageTag()}"
        return formatterCache.getOrPut(key) {
            DateTimeFormatter.ofPattern(pattern, locale)
                .withDecimalStyle(DecimalStyle.STANDARD)
        }
    }

    fun formatDate(
        date: LocalDate,
        pattern: String = "yyyy/MM/dd",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = date.format(formatter(pattern, locale))

    fun formatDateTime(
        dateTime: LocalDateTime,
        pattern: String = "yyyy/MM/dd HH:mm",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = dateTime.format(formatter(pattern, locale))

    fun formatInstant(
        instant: Instant,
        pattern: String = "yyyy/MM/dd HH:mm",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = instant.atZone(ZoneId.systemDefault()).format(formatter(pattern, locale))

    fun formatInstantDate(
        instant: Instant,
        pattern: String = "yyyy/MM/dd",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = instant.atZone(ZoneId.systemDefault()).format(formatter(pattern, locale))

    fun parseInstant(value: String?): Instant {
        if (value.isNullOrBlank()) return Instant.now()
        return runCatching { OffsetDateTime.parse(value).toInstant() }
            .recoverCatching { Instant.parse(value) }
            .getOrDefault(Instant.now())
    }
}
