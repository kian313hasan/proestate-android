package com.proestate.app.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.proestate.app.core.util.CurrencyFormatter
import java.math.BigDecimal

private const val LRI = "\u2066"
private const val PDI = "\u2069"

private val HASH_TOKEN_REGEX = Regex("""#[^\s|•,()]+""")
private val AMOUNT_CURRENCY_REGEX = Regex("""\b\d[\d.,]*\s+[A-Z]{3}\b""")
private val STATUS_ARROW_REGEX = Regex("""\b[A-Z_]+\s*→\s*[A-Z_]+\b""")

/**
 * Wraps a text token in Unicode Left-to-Right Isolate (LRI..PDI) so numbers,
 * currency codes, phone numbers, '#' identifiers, and formatted dates keep
 * consistent LTR order inside RTL (ar/fa) paragraphs without leaking into neighbors.
 */
fun ltrIsolate(text: String): String {
    if (text.isEmpty()) return text
    if (text.startsWith(LRI) && text.endsWith(PDI)) return text
    return "$LRI$text$PDI"
}

/** Formats a monetary value via CurrencyFormatter and isolates it as LTR for BiDi-safe display. */
fun formatBidiCurrency(amount: BigDecimal, currencyCode: String = ""): String =
    ltrIsolate(CurrencyFormatter.format(amount, currencyCode))

/** Formats a percentage value via CurrencyFormatter and isolates it as LTR for BiDi-safe display. */
fun formatBidiPercent(value: Double): String =
    ltrIsolate("${CurrencyFormatter.formatPercent(value)}%")

/**
 * Isolates common mixed-direction tokens inside already-formatted sentences:
 * '#id' tokens, '123 USD' currency amounts, and 'OLD → NEW' status transitions.
 */
fun bidiMixedText(text: String): String {
    if (text.isEmpty()) return text
    val withArrows = STATUS_ARROW_REGEX.replace(text) { m -> wrapIfNotIsolated(text, m) }
    val withAmounts = AMOUNT_CURRENCY_REGEX.replace(withArrows) { m -> wrapIfNotIsolated(withArrows, m) }
    return HASH_TOKEN_REGEX.replace(withAmounts) { m -> wrapIfNotIsolated(withAmounts, m) }
}

private fun wrapIfNotIsolated(source: String, match: MatchResult): String {
    val start = match.range.first
    val end = match.range.last
    val beforeIsLri = start > 0 && source[start - 1] == '\u2066'
    val afterIsPdi = end + 1 < source.length && source[end + 1] == '\u2069'
    return if (beforeIsLri && afterIsPdi) match.value else ltrIsolate(match.value)
}

/** Formats a BigDecimal for editable numeric text fields without trailing decimal zeros. */
fun formatEditableDecimal(value: BigDecimal): String =
    if (value.compareTo(BigDecimal.ZERO) == 0) "0" else value.stripTrailingZeros().toPlainString()

/** Formats a Double for editable numeric text fields without trailing decimal zeros. */
fun formatEditableDouble(value: Double): String =
    formatEditableDecimal(BigDecimal.valueOf(value))

/**
 * Navigation back icon using AutoMirrored vector so it follows LocalLayoutDirection
 * (right in RTL for ar/fa, left in LTR for en).
 */
@Composable
fun BackArrowIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = null,
        modifier = modifier.size(20.dp),
        tint = tint
    )
}

/**
 * Navigation forward icon using AutoMirrored vector so it follows LocalLayoutDirection
 * (left in RTL for ar/fa, right in LTR for en).
 */
@Composable
fun ForwardArrowIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        modifier = modifier.size(20.dp),
        tint = tint
    )
}

@Composable
fun RowScope.BackArrowWithText(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        BackArrowIcon(modifier = Modifier.padding(end = 4.dp))
        Text(text = text)
    }
}

@Composable
fun RowScope.ForwardArrowWithText(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(end = 4.dp)
    )
    ForwardArrowIcon()
}
