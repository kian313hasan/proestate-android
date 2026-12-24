package com.proestate.app.core.util

import com.proestate.app.core.localization.LocaleManager
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Formats numbers and monetary amounts according to the active app language,
 * using Latin digits for consistency across en/ar/fa and displaying only the
 * organization's currency code without hardcoded currency words.
 */
object CurrencyFormatter {

    private val latinLocaleCache = ConcurrentHashMap<String, Locale>()
    private val numberFormatCache = ThreadLocal.withInitial { HashMap<String, NumberFormat>() }

    private fun numberFormat(maxFraction: Int, locale: Locale): NumberFormat {
        val tag = locale.toLanguageTag()
        val key = "$maxFraction:$tag"
        val cache = numberFormatCache.get() ?: HashMap<String, NumberFormat>().also {
            numberFormatCache.set(it)
        }
        return cache.getOrPut(key) {
            val formattingLocale = latinLocaleCache.getOrPut(tag) {
                Locale.Builder()
                    .setLocale(locale)
                    .setUnicodeLocaleKeyword("nu", "latn")
                    .build()
            }
            NumberFormat.getNumberInstance(formattingLocale).apply {
                minimumFractionDigits = 0
                maximumFractionDigits = maxFraction
            }
        }
    }

    private fun join(number: String, currencyCode: String): String {
        val cleanCode = currencyCode.trim().uppercase(Locale.ROOT)
        return if (cleanCode.isBlank()) number else "$number $cleanCode"
    }

    fun formatInt(value: Int, locale: Locale = LocaleManager.getCurrentLocale()): String =
        numberFormat(0, locale).format(value)

    fun formatNumber(amount: BigDecimal, locale: Locale = LocaleManager.getCurrentLocale()): String =
        numberFormat(2, locale).format(amount)

    fun formatNumber(amount: Double, locale: Locale = LocaleManager.getCurrentLocale()): String =
        numberFormat(2, locale).format(amount)

    fun formatPercent(value: Double, locale: Locale = LocaleManager.getCurrentLocale()): String =
        numberFormat(1, locale).format(value)

    fun format(
        amount: BigDecimal,
        currencyCode: String = "",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = join(formatNumber(amount, locale), currencyCode)

    fun format(
        amount: Double,
        currencyCode: String = "",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = format(BigDecimal.valueOf(amount), currencyCode, locale)

    fun format(
        amount: Long,
        currencyCode: String = "",
        locale: Locale = LocaleManager.getCurrentLocale()
    ): String = format(BigDecimal.valueOf(amount), currencyCode, locale)
}
