package com.proestate.app.domain.validation

import androidx.annotation.StringRes
import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.uiRes
import java.math.BigDecimal
import java.time.LocalDate

/**
 * نتيجة التحقق — إما ناجح أو يحمل قائمة أخطاء مترجمة (UiText).
 */
sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val errors: List<UiText>) : ValidationResult()
}

sealed class NumericParseResult {
    data class Valid(val value: BigDecimal) : NumericParseResult()
    data class Invalid(@param:StringRes val errorRes: Int) : NumericParseResult()
}

/**
 * مدقق المدخلات المالية والعقود لـ ProEstate.
 * الرسائل تُحوَّل إلى نص حسب لغة التطبيق عند العرض عبر UiText.asString().
 */
object FinancialValidator {

    /** Upper bound matching PostgreSQL NUMERIC(12,2) monetary columns and RPC parameters. */
    val MAX_MONEY_AMOUNT: BigDecimal = BigDecimal("9999999999.99")

    /** Upper bound matching PostgreSQL NUMERIC(8,2) for units.area_sqm. */
    val MAX_AREA_SQM: BigDecimal = BigDecimal("999999.99")

    private const val MAX_DECIMAL_SCALE = 2
    private val PLAIN_UNSIGNED_DECIMAL_REGEX = Regex("^(?:[0-9]+(?:\\.[0-9]+)?|\\.[0-9]+)$")

    fun parseMonetaryInput(
        raw: String,
        allowZero: Boolean = false,
        allowBlankAsZero: Boolean = false
    ): NumericParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (allowBlankAsZero) {
                NumericParseResult.Valid(BigDecimal.ZERO)
            } else {
                NumericParseResult.Invalid(
                    if (allowZero) R.string.val_amount_non_negative else R.string.err_invalid_amount
                )
            }
        }
        if (trimmed.contains('e', ignoreCase = true)) {
            return NumericParseResult.Invalid(R.string.val_number_format_invalid)
        }
        if (trimmed.startsWith('-')) {
            return NumericParseResult.Invalid(
                if (allowZero) R.string.val_amount_non_negative else R.string.err_invalid_amount
            )
        }
        if (!PLAIN_UNSIGNED_DECIMAL_REGEX.matches(trimmed)) {
            return NumericParseResult.Invalid(R.string.val_number_format_invalid)
        }
        val parsed = trimmed.toBigDecimalOrNull()
            ?: return NumericParseResult.Invalid(R.string.val_number_format_invalid)
        if (parsed.stripTrailingZeros().scale().coerceAtLeast(0) > MAX_DECIMAL_SCALE) {
            return NumericParseResult.Invalid(R.string.val_decimal_places_max)
        }
        if (!allowZero && parsed.signum() <= 0) {
            return NumericParseResult.Invalid(R.string.err_invalid_amount)
        }
        if (allowZero && parsed.signum() < 0) {
            return NumericParseResult.Invalid(R.string.val_amount_non_negative)
        }
        if (parsed > MAX_MONEY_AMOUNT) {
            return NumericParseResult.Invalid(R.string.val_amount_out_of_range)
        }
        return NumericParseResult.Valid(parsed)
    }

    fun parseUnitAreaInput(raw: String): NumericParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return NumericParseResult.Valid(BigDecimal.ZERO)
        }
        if (trimmed.contains('e', ignoreCase = true)) {
            return NumericParseResult.Invalid(R.string.val_number_format_invalid)
        }
        if (trimmed.startsWith('-') || !PLAIN_UNSIGNED_DECIMAL_REGEX.matches(trimmed)) {
            return NumericParseResult.Invalid(R.string.val_area_invalid)
        }
        val parsed = trimmed.toBigDecimalOrNull()
            ?: return NumericParseResult.Invalid(R.string.val_area_invalid)
        if (parsed.stripTrailingZeros().scale().coerceAtLeast(0) > MAX_DECIMAL_SCALE) {
            return NumericParseResult.Invalid(R.string.val_decimal_places_max)
        }
        if (parsed.signum() < 0) {
            return NumericParseResult.Invalid(R.string.val_area_invalid)
        }
        if (parsed > MAX_AREA_SQM) {
            return NumericParseResult.Invalid(R.string.val_area_out_of_range)
        }
        return NumericParseResult.Valid(parsed)
    }

    private fun result(errors: List<UiText>): ValidationResult =
        if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)

    // ── الإيجار والتأمين ────────────────────────────────────────

    fun validateRentAmount(amount: BigDecimal?): ValidationResult {
        val errors = mutableListOf<UiText>()
        if (amount == null) {
            errors += uiRes(R.string.val_rent_required)
        } else {
            if (amount <= BigDecimal.ZERO) errors += uiRes(R.string.val_rent_positive)
            if (amount > BigDecimal("999999999.99")) errors += uiRes(R.string.val_rent_max)
        }
        return result(errors)
    }

    fun validateDepositAmount(deposit: BigDecimal?, rentAmount: BigDecimal?): ValidationResult {
        val errors = mutableListOf<UiText>()
        if (deposit == null) {
            errors += uiRes(R.string.val_deposit_required)
        } else {
            if (deposit < BigDecimal.ZERO) errors += uiRes(R.string.val_deposit_negative)
            if (rentAmount != null && deposit > rentAmount * BigDecimal("12")) {
                errors += uiRes(R.string.val_deposit_too_high)
            }
        }
        return result(errors)
    }

    // ── تواريخ العقد ────────────────────────────────────────────

    fun validateLeaseDates(startDate: LocalDate?, endDate: LocalDate?): ValidationResult {
        val errors = mutableListOf<UiText>()
        if (startDate == null) errors += uiRes(R.string.val_start_required)
        if (endDate == null) errors += uiRes(R.string.val_end_required)

        if (startDate != null && endDate != null) {
            if (!endDate.isAfter(startDate)) {
                errors += uiRes(R.string.val_end_after_start)
            }
            val maxDurationYears = 30
            if (endDate.isAfter(startDate.plusYears(maxDurationYears.toLong()))) {
                errors += uiRes(R.string.val_lease_max_years_fmt, maxDurationYears)
            }
            val minDurationDays = 7
            if (endDate.isBefore(startDate.plusDays(minDurationDays.toLong()))) {
                errors += uiRes(R.string.val_lease_min_days_fmt, minDurationDays)
            }
        }
        return result(errors)
    }

    // ── المدفوعات ───────────────────────────────────────────────

    fun validatePaymentAmount(
        paymentAmount: BigDecimal?,
        expectedAmount: BigDecimal?
    ): ValidationResult {
        val errors = mutableListOf<UiText>()
        if (paymentAmount == null) {
            errors += uiRes(R.string.val_payment_required)
        } else {
            if (paymentAmount <= BigDecimal.ZERO) {
                errors += uiRes(R.string.val_payment_positive)
            }
            if (expectedAmount != null && paymentAmount > expectedAmount * BigDecimal("1.5")) {
                errors += uiRes(R.string.val_payment_too_large)
            }
        }
        return result(errors)
    }

    fun validatePaymentDate(paymentDate: LocalDate?): ValidationResult {
        if (paymentDate == null) return ValidationResult.Invalid(listOf(uiRes(R.string.val_payment_date_required)))
        if (paymentDate.isAfter(LocalDate.now().plusDays(1))) {
            return ValidationResult.Invalid(listOf(uiRes(R.string.val_payment_date_future)))
        }
        return ValidationResult.Valid
    }

    // ── المصروفات ───────────────────────────────────────────────

    fun validateExpenseAmount(amount: BigDecimal?): ValidationResult {
        val errors = mutableListOf<UiText>()
        if (amount == null) {
            errors += uiRes(R.string.val_expense_required)
        } else {
            if (amount <= BigDecimal.ZERO) errors += uiRes(R.string.val_expense_positive)
            if (amount > BigDecimal("999999999.99")) errors += uiRes(R.string.val_expense_max)
        }
        return result(errors)
    }

    fun validateExpenseDescription(description: String?): ValidationResult {
        val trimmed = description?.trim() ?: ""
        return when {
            trimmed.isBlank() -> ValidationResult.Invalid(listOf(uiRes(R.string.val_expense_desc_required)))
            trimmed.length > 500 -> ValidationResult.Invalid(listOf(uiRes(R.string.val_expense_desc_too_long)))
            else -> ValidationResult.Valid
        }
    }

    // ── نصوص المدخلات (fieldName يُمرَّر مترجماً من الشاشة) ─────────

    fun validateRequired(value: String?, fieldName: String): ValidationResult {
        return if (value.isNullOrBlank()) {
            ValidationResult.Invalid(listOf(uiRes(R.string.val_field_required_fmt, fieldName)))
        } else {
            ValidationResult.Valid
        }
    }

    fun validateMinLength(value: String?, minLength: Int, fieldName: String): ValidationResult {
        if (value.isNullOrBlank()) return ValidationResult.Valid // يُتحقق منه بـ validateRequired
        return if (value.trim().length < minLength) {
            ValidationResult.Invalid(listOf(uiRes(R.string.val_min_length_fmt, fieldName, minLength)))
        } else {
            ValidationResult.Valid
        }
    }

    fun validateEmail(email: String?): ValidationResult {
        if (email.isNullOrBlank()) return ValidationResult.Valid
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\$")
        return if (!emailRegex.matches(email.trim())) {
            ValidationResult.Invalid(listOf(uiRes(R.string.val_email_invalid)))
        } else {
            ValidationResult.Valid
        }
    }

    fun validatePhone(phone: String?): ValidationResult {
        if (phone.isNullOrBlank()) return ValidationResult.Valid
        val cleaned = phone.trim().replace(Regex("[\\s\\-()]"), "")
        return if (cleaned.length < 7 || cleaned.length > 15 || !cleaned.matches(Regex("\\+?[0-9]+"))) {
            ValidationResult.Invalid(listOf(uiRes(R.string.val_phone_invalid)))
        } else {
            ValidationResult.Valid
        }
    }

    // ── دمج النتائج ─────────────────────────────────────────────

    fun combine(vararg results: ValidationResult): ValidationResult {
        val allErrors = results
            .filterIsInstance<ValidationResult.Invalid>()
            .flatMap { it.errors }
        return result(allErrors)
    }
}