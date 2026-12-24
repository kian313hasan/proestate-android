package com.proestate.app.core.util

import androidx.compose.ui.unit.LayoutDirection
import com.proestate.app.core.localization.AppLanguage
import com.proestate.app.ui.components.bidiMixedText
import com.proestate.app.ui.components.formatBidiCurrency
import com.proestate.app.ui.components.formatBidiPercent
import com.proestate.app.ui.components.formatEditableDecimal
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.navigation.ProEstateDestinations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

class LocalizationAndThemeConsistencyTest {

    private val resDir = File("src/main/res")
    private val srcDir = File("src/main/java/com/proestate/app")
    private val localeDirs = listOf("values", "values-ar", "values-fa")
    private val stringFiles = listOf(
        "strings.xml",
        "strings_extra.xml",
        "strings_screens.xml",
        "strings_validation.xml"
    )

    @Test
    fun stringResources_haveNoDuplicates_fullParity_andMatchingFormatSpecifiers() {
        val keysByLocale = mutableMapOf<String, Map<String, String>>()
        val stringEntryRegex = Regex("""<string\s+name="([^"]+)"[^>]*>([\s\S]*?)</string>""")
        val formatSpecRegex = Regex("""%(\d+\$)?[sdfx]""")

        for (locale in localeDirs) {
            val map = linkedMapOf<String, String>()
            for (fileName in stringFiles) {
                val file = File(resDir, "$locale/$fileName")
                assertTrue("Missing resource file: ${file.path}", file.exists())
                stringEntryRegex.findAll(file.readText()).forEach { match ->
                    val key = match.groupValues[1]
                    val value = match.groupValues[2]
                    assertFalse("Duplicate key '$key' in $locale/$fileName", map.containsKey(key))
                    map[key] = value
                }
            }
            keysByLocale[locale] = map
        }

        val base = keysByLocale.getValue("values")
        for (locale in listOf("values-ar", "values-fa")) {
            val current = keysByLocale.getValue(locale)
            assertEquals("Missing keys in $locale", emptySet<String>(), base.keys - current.keys)
            assertEquals("Extra keys in $locale", emptySet<String>(), current.keys - base.keys)
            for ((key, baseValue) in base) {
                val baseSpecs = formatSpecRegex.findAll(baseValue).map { it.value }.sorted().toList()
                val curSpecs = formatSpecRegex.findAll(current.getValue(key)).map { it.value }.sorted().toList()
                assertEquals("Format specifier mismatch for '$key' in $locale", baseSpecs, curSpecs)
            }
        }
    }

    @Test
    fun stringResources_haveNoCjkPunctuationOrCrossScriptLeaks() {
        val stringEntryRegex = Regex("""<string\s+name="([^"]+)"[^>]*>([\s\S]*?)</string>""")
        val persianOnlyInArabic = Regex("""[\u067E\u0686\u0698\u06AF\u06A9\u06CC\u06F0-\u06F9]""")
        val arabicOnlyInPersian = Regex("""[\u064A\u0643\u0629]""")

        for (locale in localeDirs) {
            for (fileName in stringFiles) {
                val file = File(resDir, "$locale/$fileName")
                stringEntryRegex.findAll(file.readText()).forEach { match ->
                    val key = match.groupValues[1]
                    val value = match.groupValues[2]
                    assertFalse("CJK punctuation found in $locale/$fileName:$key", value.contains('\u3002'))
                    if (locale == "values-ar" && key != "language_persian_native") {
                        assertFalse(
                            "Persian-only char/digit found in values-ar/$fileName:$key -> $value",
                            persianOnlyInArabic.containsMatchIn(value)
                        )
                    }
                    if (locale == "values-fa" && key != "language_arabic_native") {
                        assertFalse(
                            "Arabic-only char found in values-fa/$fileName:$key -> $value",
                            arabicOnlyInPersian.containsMatchIn(value)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun uiSourceFiles_haveNoHardcodedColorsOutsideColorKt() {
        val colorRegex = Regex("""\bColor\s*\(|\bColor\.(White|Black|Red|Green|Blue|Gray|LightGray|DarkGray|Yellow|Cyan|Magenta)\b""")
        val violations = mutableListOf<String>()

        srcDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "Color.kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { idx, line ->
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("//") && !trimmed.startsWith("*") && colorRegex.containsMatchIn(trimmed)) {
                        violations += "${file.path}:${idx + 1}: $trimmed"
                    }
                }
            }

        assertEquals(
            "Hardcoded Color found outside Color.kt:\n${violations.joinToString("\n")}",
            0,
            violations.size
        )
    }

    @Test
    fun currencyFormatter_followsLocaleWithoutHardcodedCurrencyWords() {
        val forbiddenWords = listOf("ريال", "تومان", "دولار", "درهم")
        for (tag in listOf("en", "ar", "fa")) {
            val locale = Locale.forLanguageTag(tag)
            val bd = CurrencyFormatter.format(BigDecimal("12345.50"), "usd", locale)
            val dbl = CurrencyFormatter.format(1234.5, "SAR", locale)
            val lng = CurrencyFormatter.format(1000L, "EUR", locale)
            val intVal = CurrencyFormatter.formatInt(42, locale)
            val pct = CurrencyFormatter.formatPercent(75.5, locale)

            assertTrue("Expected USD code for $tag: $bd", bd.endsWith("USD"))
            assertTrue("Expected SAR code for $tag: $dbl", dbl.endsWith("SAR"))
            assertTrue("Expected EUR code for $tag: $lng", lng.endsWith("EUR"))
            assertTrue("Expected Latin digits for $tag: $intVal", intVal.all { it in '0'..'9' })
            assertTrue("Expected Latin digits in percent for $tag: $pct", pct.any { it in '0'..'9' })
            forbiddenWords.forEach { word ->
                assertFalse("Hardcoded currency word '$word' in $bd", bd.contains(word))
            }
        }
        assertEquals("1,200", CurrencyFormatter.format(BigDecimal("1200"), "", Locale.ENGLISH))
    }

    @Test
    fun dateFormatter_formatsWithLatinDigitsAcrossAllLanguages() {
        val date = LocalDate.of(2026, 12, 19)
        val instant = Instant.parse("2026-12-19T10:15:00Z")
        for (tag in listOf("en", "ar", "fa")) {
            val locale = Locale.forLanguageTag(tag)
            val formattedDate = DateFormatter.formatDate(date, locale = locale)
            val formattedInstant = DateFormatter.formatInstant(instant, locale = locale)
            assertEquals("2026/12/19", formattedDate)
            assertTrue(
                "Expected Latin digits for $tag: $formattedInstant",
                formattedInstant.all { it in '0'..'9' || it == '/' || it == ':' || it == ' ' }
            )
        }
    }

    @Test
    fun layoutDirections_andFiveTabBottomNav_areConfiguredCorrectly() {
        assertEquals(LayoutDirection.Rtl, AppLanguage.ARABIC.direction)
        assertEquals(LayoutDirection.Rtl, AppLanguage.PERSIAN.direction)
        assertEquals(LayoutDirection.Ltr, AppLanguage.ENGLISH.direction)
        assertEquals(5, ProEstateDestinations.BOTTOM_NAV_ITEMS.size)
        assertEquals(
            listOf(
                ProEstateDestinations.DASHBOARD_ROUTE,
                ProEstateDestinations.PROPERTIES_ROUTE,
                ProEstateDestinations.LEASES_ROUTE,
                ProEstateDestinations.FINANCE_ROUTE,
                ProEstateDestinations.MORE_ROUTE
            ),
            ProEstateDestinations.BOTTOM_NAV_ITEMS.map { it.route }
        )
    }

    @Test
    fun formatStrings_acceptExpectedArgumentTypesAcrossAllLocales() {
        val stringEntryRegex = Regex("""<string\s+name="([^"]+)"[^>]*>([\s\S]*?)</string>""")
        val targetKeys = setOf(
            "units_count_fmt",
            "properties_count_fmt",
            "rooms_value_fmt",
            "installment_number_fmt",
            "installment_option_fmt"
        )

        for (localeDir in localeDirs) {
            val locale = when (localeDir) {
                "values-ar" -> Locale.forLanguageTag("ar")
                "values-fa" -> Locale.forLanguageTag("fa")
                else -> Locale.ENGLISH
            }
            val map = mutableMapOf<String, String>()
            for (fileName in stringFiles) {
                stringEntryRegex.findAll(File(resDir, "$localeDir/$fileName").readText()).forEach { match ->
                    if (match.groupValues[1] in targetKeys) {
                        map[match.groupValues[1]] = match.groupValues[2]
                    }
                }
            }
            val nonLatinDigitRegex = Regex("""[\u0660-\u0669\u06F0-\u06F9]""")
            val unitsFormatted = String.format(locale, map.getValue("units_count_fmt"), CurrencyFormatter.formatInt(3, locale))
            val propsFormatted = String.format(locale, map.getValue("properties_count_fmt"), CurrencyFormatter.formatInt(5, locale))
            val roomsFormatted = String.format(
                locale,
                map.getValue("rooms_value_fmt"),
                CurrencyFormatter.formatInt(2, locale),
                CurrencyFormatter.formatInt(1, locale)
            )
            val instFormatted = String.format(locale, map.getValue("installment_number_fmt"), CurrencyFormatter.formatInt(4, locale))
            val instOptFormatted = String.format(
                locale,
                map.getValue("installment_option_fmt"),
                CurrencyFormatter.formatInt(4, locale),
                "500 USD",
                "2026/12/19"
            )
            for (formatted in listOf(unitsFormatted, propsFormatted, roomsFormatted, instFormatted, instOptFormatted)) {
                assertTrue("Blank formatted value in $localeDir", formatted.isNotBlank())
                assertFalse("Non-Latin digit in $localeDir: $formatted", nonLatinDigitRegex.containsMatchIn(formatted))
            }
            assertTrue("Expected Latin '3' in $localeDir: $unitsFormatted", unitsFormatted.contains("3"))
        }

        val appCardsContent = File(srcDir, "ui/components/AppCards.kt").readText()
        assertTrue(
            "AppCards.kt must pass CurrencyFormatter.formatInt to %1\$s units_count_fmt",
            appCardsContent.contains("CurrencyFormatter.formatInt(property.totalUnitsCount)")
        )
    }

    @Test
    fun stringResources_useLatinDigitsOnly_andDistinctMoreSubtitles() {
        val stringEntryRegex = Regex("""<string\s+name="([^"]+)"[^>]*>([\s\S]*?)</string>""")
        val nonLatinDigitRegex = Regex("""[\u0660-\u0669\u06F0-\u06F9]""")

        for (locale in localeDirs) {
            val entries = mutableMapOf<String, String>()
            for (fileName in stringFiles) {
                val file = File(resDir, "$locale/$fileName")
                stringEntryRegex.findAll(file.readText()).forEach { match ->
                    val key = match.groupValues[1]
                    val value = match.groupValues[2]
                    assertFalse(
                        "Non-Latin digit found in $locale/$fileName:$key -> $value",
                        nonLatinDigitRegex.containsMatchIn(value)
                    )
                    entries[key] = value
                }
            }
            assertTrue(
                "maintenance_sub should not duplicate maintenance_title in $locale",
                entries.getValue("maintenance_sub") != entries.getValue("maintenance_title")
            )
            assertTrue(
                "notifications_sub should not duplicate notifications_title in $locale",
                entries.getValue("notifications_sub") != entries.getValue("notifications_title")
            )
        }
    }

    @Test
    fun directionAndDecimalHelpers_isolateMixedTokensAndTrimTrailingZeros() {
        val lri = "\u2066"
        val pdi = "\u2069"

        assertEquals("${lri}0 USD$pdi", formatBidiCurrency(BigDecimal.ZERO, "USD"))
        assertEquals("${lri}0%$pdi", formatBidiPercent(0.0))
        assertEquals("${lri}#L-2026-601$pdi", ltrIsolate("#L-2026-601"))
        assertEquals("${lri}+963991222222$pdi", ltrIsolate("+963991222222"))
        // Double-wrapping must be avoided.
        assertEquals("${lri}0 USD$pdi", ltrIsolate(ltrIsolate("0 USD")))
        assertEquals("", ltrIsolate(""))

        val mixed = bidiMixedText("#REC-900 • POSTED → VOIDED • 750 USD")
        assertTrue("Expected isolated #REC-900 in $mixed", mixed.contains("${lri}#REC-900$pdi"))
        assertTrue("Expected isolated status transition in $mixed", mixed.contains("${lri}POSTED → VOIDED$pdi"))
        assertTrue("Expected isolated amount in $mixed", mixed.contains("${lri}750 USD$pdi"))

        assertEquals("1000", formatEditableDecimal(BigDecimal("1000.0")))
        assertEquals("125.5", formatEditableDecimal(BigDecimal("125.50")))
        assertEquals("0", formatEditableDecimal(BigDecimal("0.00")))
    }

    @Test
    fun removedUnusedKeys_stayAbsent_andAllFormatStringsFormatCleanlyAcrossLocales() {
        val removedKeys = setOf(
            "payments_title",
            "payments_empty",
            "payments_empty_sub",
            "installments_empty",
            "installments_empty_sub",
            "units_empty",
            "units_empty_sub"
        )
        val stringEntryRegex = Regex("""<string\s+name="([^"]+)"[^>]*>([\s\S]*?)</string>""")
        val specRegex = Regex("""%(\d+)\$([sd])""")
        val nonLatinDigitRegex = Regex("""[\u0660-\u0669\u06F0-\u06F9]""")

        for (localeDir in localeDirs) {
            val locale = when (localeDir) {
                "values-ar" -> Locale.forLanguageTag("ar")
                "values-fa" -> Locale.forLanguageTag("fa")
                else -> Locale.ENGLISH
            }
            val entries = mutableMapOf<String, String>()
            for (fileName in stringFiles) {
                val file = File(resDir, "$localeDir/$fileName")
                stringEntryRegex.findAll(file.readText()).forEach { match ->
                    val key = match.groupValues[1]
                    val value = match.groupValues[2]
                    assertFalse("Removed unused key '$key' reappeared in $localeDir/$fileName", key in removedKeys)
                    entries[key] = value
                }
            }

            // Verify lease termination messages format an Int arg (matching LeaseViewModel.kt:283,287) with Latin digits
            for (key in listOf("msg_lease_terminated_cancelled_fmt", "msg_lease_terminated_partial_fmt")) {
                val formatted = String.format(locale, entries.getValue(key), 5)
                assertTrue("Expected Latin '5' in $localeDir:$key -> $formatted", formatted.contains("5"))
                assertFalse("Non-Latin digit in $localeDir:$key -> $formatted", nonLatinDigitRegex.containsMatchIn(formatted))
            }

            // Format every string containing % across all 12 XML files
            for ((key, value) in entries) {
                if (!value.contains('%')) continue
                val matches = specRegex.findAll(value).toList()
                assertTrue("Unexpected unindexed format specifier in $localeDir:$key -> $value", matches.isNotEmpty())
                val maxIndex = matches.maxOf { it.groupValues[1].toInt() }
                val args = Array<Any>(maxIndex) { "sample" }
                for (m in matches) {
                    val idx = m.groupValues[1].toInt() - 1
                    args[idx] = if (m.groupValues[2] == "d") 5 else "sample"
                }
                val formatted = String.format(locale, value, *args)
                assertTrue("Blank formatted string for $localeDir:$key", formatted.isNotBlank())
            }
        }
    }
}
