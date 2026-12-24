package com.proestate.app.domain.validation

import com.proestate.app.R
import com.proestate.app.core.util.uiRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class FinancialValidatorTest {

    // ─── validateRentAmount ─────────────────────────────────────

    @Test
    fun testValidateRentAmountWithPositiveValueShouldReturnValid() {
        val result = FinancialValidator.validateRentAmount(BigDecimal("1000.00"))
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testValidateRentAmountWithZeroShouldReturnInvalid() {
        val result = FinancialValidator.validateRentAmount(BigDecimal.ZERO)
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(uiRes(R.string.val_rent_positive), errors[0])
    }

    @Test
    fun testValidateRentAmountWithNegativeValueShouldReturnInvalid() {
        val result = FinancialValidator.validateRentAmount(BigDecimal("-100.00"))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateRentAmountWithNullShouldReturnInvalid() {
        val result = FinancialValidator.validateRentAmount(null)
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(uiRes(R.string.val_rent_required), errors[0])
    }

    @Test
    fun testValidateRentAmountExceedsMaxShouldReturnInvalid() {
        val result = FinancialValidator.validateRentAmount(BigDecimal("10000000000.00"))
        assertTrue(result is ValidationResult.Invalid)
    }

    // ─── validateDepositAmount ──────────────────────────────────

    @Test
    fun testValidateDepositAmountWithNullShouldReturnInvalid() {
        val result = FinancialValidator.validateDepositAmount(null, BigDecimal("1000"))
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(uiRes(R.string.val_deposit_required), errors[0])
    }

    @Test
    fun testValidateDepositAmountNegativeShouldReturnInvalid() {
        val result = FinancialValidator.validateDepositAmount(BigDecimal("-100"), BigDecimal("1000"))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateDepositAmountTooHighShouldReturnInvalid() {
        val result = FinancialValidator.validateDepositAmount(BigDecimal("20000"), BigDecimal("1000"))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateDepositAmountValidShouldReturnValid() {
        val result = FinancialValidator.validateDepositAmount(BigDecimal("500"), BigDecimal("1000"))
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validateLeaseDates ─────────────────────────────────────

    @Test
    fun testValidateLeaseDatesWithValidDateRangeShouldReturnValid() {
        val start = LocalDate.now()
        val end = start.plusMonths(12)
        val result = FinancialValidator.validateLeaseDates(start, end)
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testValidateLeaseDatesWhenEndBeforeStartShouldReturnInvalid() {
        val start = LocalDate.now()
        val end = start.minusDays(1)
        val result = FinancialValidator.validateLeaseDates(start, end)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateLeaseDatesWhenEndEqualsStartShouldReturnInvalid() {
        val date = LocalDate.now()
        val result = FinancialValidator.validateLeaseDates(date, date)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateLeaseDatesWithNullStartShouldReturnInvalid() {
        val result = FinancialValidator.validateLeaseDates(null, LocalDate.now())
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateLeaseDatesWithNullEndShouldReturnInvalid() {
        val result = FinancialValidator.validateLeaseDates(LocalDate.now(), null)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateLeaseDatesExceeding30YearsShouldReturnInvalid() {
        val start = LocalDate.now()
        val end = start.plusYears(31)
        val result = FinancialValidator.validateLeaseDates(start, end)
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(uiRes(R.string.val_lease_max_years_fmt, 30), errors[0])
    }

    @Test
    fun testValidateLeaseDatesLessThan7DaysShouldReturnInvalid() {
        val start = LocalDate.now()
        val end = start.plusDays(5)
        val result = FinancialValidator.validateLeaseDates(start, end)
        assertTrue(result is ValidationResult.Invalid)
    }

    // ─── validateEmail ──────────────────────────────────────────

    @Test
    fun testValidateEmailWithValidEmailShouldReturnValid() {
        val result = FinancialValidator.validateEmail("test@example.com")
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testValidateEmailWithInvalidFormatShouldReturnInvalid() {
        val result = FinancialValidator.validateEmail("notanemail")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateEmailWithNullShouldReturnValid() {
        val result = FinancialValidator.validateEmail(null)
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testValidateEmailWithEmptyShouldReturnValid() {
        val result = FinancialValidator.validateEmail("")
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── combine ────────────────────────────────────────────────

    @Test
    fun testCombineWithAllValidResultsShouldReturnValid() {
        val result = FinancialValidator.combine(
            ValidationResult.Valid,
            ValidationResult.Valid,
            ValidationResult.Valid
        )
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testCombineWithOneInvalidResultShouldReturnInvalid() {
        val result = FinancialValidator.combine(
            ValidationResult.Valid,
            ValidationResult.Invalid(listOf(uiRes(R.string.val_rent_required))),
            ValidationResult.Valid
        )
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(1, errors.size)
        assertEquals(uiRes(R.string.val_rent_required), errors[0])
    }

    @Test
    fun testCombineWithMultipleInvalidResultsShouldMergeAllErrors() {
        val result = FinancialValidator.combine(
            ValidationResult.Invalid(listOf(uiRes(R.string.val_rent_required))),
            ValidationResult.Invalid(listOf(uiRes(R.string.val_deposit_required), uiRes(R.string.val_email_invalid)))
        )
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(3, errors.size)
    }

    // ─── validatePhone ──────────────────────────────────────────

    @Test
    fun testValidatePhoneWithValidPhoneShouldReturnValid() {
        val result = FinancialValidator.validatePhone("+963991234567")
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testValidatePhoneWithTooShortNumberShouldReturnInvalid() {
        val result = FinancialValidator.validatePhone("123")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidatePhoneWithNullShouldReturnValid() {
        val result = FinancialValidator.validatePhone(null)
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validatePaymentAmount ──────────────────────────────────

    @Test
    fun testValidatePaymentAmountWithNullShouldReturnInvalid() {
        val result = FinancialValidator.validatePaymentAmount(null, BigDecimal("1000"))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidatePaymentAmountWithZeroShouldReturnInvalid() {
        val result = FinancialValidator.validatePaymentAmount(BigDecimal.ZERO, BigDecimal("1000"))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidatePaymentAmountExceedsExpectedShouldReturnInvalid() {
        val result = FinancialValidator.validatePaymentAmount(BigDecimal("2000"), BigDecimal("1000"))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidatePaymentAmountValidShouldReturnValid() {
        val result = FinancialValidator.validatePaymentAmount(BigDecimal("500"), BigDecimal("1000"))
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validatePaymentDate ────────────────────────────────────

    @Test
    fun testValidatePaymentDateWithNullShouldReturnInvalid() {
        val result = FinancialValidator.validatePaymentDate(null)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidatePaymentDateWithFutureDateShouldReturnInvalid() {
        val result = FinancialValidator.validatePaymentDate(LocalDate.now().plusDays(2))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidatePaymentDateWithTodayShouldReturnValid() {
        val result = FinancialValidator.validatePaymentDate(LocalDate.now())
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validateExpenseAmount ──────────────────────────────────

    @Test
    fun testValidateExpenseAmountWithNullShouldReturnInvalid() {
        val result = FinancialValidator.validateExpenseAmount(null)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateExpenseAmountWithZeroShouldReturnInvalid() {
        val result = FinancialValidator.validateExpenseAmount(BigDecimal.ZERO)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateExpenseAmountValidShouldReturnValid() {
        val result = FinancialValidator.validateExpenseAmount(BigDecimal("500"))
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validateExpenseDescription ─────────────────────────────

    @Test
    fun testValidateExpenseDescriptionWithBlankShouldReturnInvalid() {
        val result = FinancialValidator.validateExpenseDescription("  ")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateExpenseDescriptionTooLongShouldReturnInvalid() {
        val result = FinancialValidator.validateExpenseDescription("a".repeat(501))
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testValidateExpenseDescriptionValidShouldReturnValid() {
        val result = FinancialValidator.validateExpenseDescription("Valid description")
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validateRequired ───────────────────────────────────────

    @Test
    fun testValidateRequiredWithBlankShouldReturnInvalid() {
        val result = FinancialValidator.validateRequired("  ", "Rent")
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(uiRes(R.string.val_field_required_fmt, "Rent"), errors[0])
    }

    @Test
    fun testValidateRequiredWithValidShouldReturnValid() {
        val result = FinancialValidator.validateRequired("Value", "Rent")
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── validateMinLength ──────────────────────────────────────

    @Test
    fun testValidateMinLengthWithShortValueShouldReturnInvalid() {
        val result = FinancialValidator.validateMinLength("ab", 5, "Name")
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertEquals(uiRes(R.string.val_min_length_fmt, "Name", 5), errors[0])
    }

    @Test
    fun testValidateMinLengthWithValidShouldReturnValid() {
        val result = FinancialValidator.validateMinLength("Valid Name", 5, "Name")
        assertTrue(result is ValidationResult.Valid)
    }

    // ─── parseMonetaryInput ─────────────────────────────────────

    @Test
    fun parseMonetaryInput_acceptsValidPlainNumbersAndBoundaries() {
        val cases = listOf(
            "1000" to BigDecimal("1000"),
            "12.5" to BigDecimal("12.5"),
            "333.33" to BigDecimal("333.33"),
            ".5" to BigDecimal("0.5"),
            "100.000" to BigDecimal("100.000"),
            " 250.50 " to BigDecimal("250.50"),
            "9999999999.99" to BigDecimal("9999999999.99")
        )
        for ((input, expected) in cases) {
            val res = FinancialValidator.parseMonetaryInput(input)
            assertTrue("Expected Valid for '$input' but got $res", res is NumericParseResult.Valid)
            assertEquals(0, (res as NumericParseResult.Valid).value.compareTo(expected))
        }
    }

    @Test
    fun parseMonetaryInput_handlesZeroAndBlankFlags() {
        assertEquals(
            NumericParseResult.Invalid(R.string.err_invalid_amount),
            FinancialValidator.parseMonetaryInput("0")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.err_invalid_amount),
            FinancialValidator.parseMonetaryInput("0.00")
        )
        val zeroAllowed = FinancialValidator.parseMonetaryInput("0", allowZero = true)
        assertTrue(zeroAllowed is NumericParseResult.Valid)
        assertEquals(0, (zeroAllowed as NumericParseResult.Valid).value.compareTo(BigDecimal.ZERO))

        assertEquals(
            NumericParseResult.Invalid(R.string.err_invalid_amount),
            FinancialValidator.parseMonetaryInput("   ")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.val_amount_non_negative),
            FinancialValidator.parseMonetaryInput("", allowZero = true)
        )
        val blankAsZero = FinancialValidator.parseMonetaryInput("  ", allowZero = true, allowBlankAsZero = true)
        assertTrue(blankAsZero is NumericParseResult.Valid)
        assertEquals(0, (blankAsZero as NumericParseResult.Valid).value.compareTo(BigDecimal.ZERO))
    }

    @Test
    fun parseMonetaryInput_rejectsNegativeValues() {
        assertEquals(
            NumericParseResult.Invalid(R.string.err_invalid_amount),
            FinancialValidator.parseMonetaryInput("-1")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.err_invalid_amount),
            FinancialValidator.parseMonetaryInput("-0.01")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.val_amount_non_negative),
            FinancialValidator.parseMonetaryInput("-5", allowZero = true)
        )
    }

    @Test
    fun parseMonetaryInput_rejectsNonNumericAndScientificNotation() {
        val invalidFormat = listOf(
            "abc", "12.3.4", ".", "100.", "1,000", "+100", "NaN", "Infinity",
            "1e50", "1E2", "1e-2", "1e+5", "2.5E3"
        )
        for (input in invalidFormat) {
            assertEquals(
                "Expected val_number_format_invalid for '$input'",
                NumericParseResult.Invalid(R.string.val_number_format_invalid),
                FinancialValidator.parseMonetaryInput(input)
            )
        }
    }

    @Test
    fun parseMonetaryInput_rejectsExcessScaleAndOutOfRange() {
        assertEquals(
            NumericParseResult.Invalid(R.string.val_decimal_places_max),
            FinancialValidator.parseMonetaryInput("10.123")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.val_decimal_places_max),
            FinancialValidator.parseMonetaryInput("0.001")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.val_decimal_places_max),
            FinancialValidator.parseMonetaryInput("9999999999.999")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.val_amount_out_of_range),
            FinancialValidator.parseMonetaryInput("10000000000.00")
        )
        assertEquals(
            NumericParseResult.Invalid(R.string.val_amount_out_of_range),
            FinancialValidator.parseMonetaryInput("999999999999.99")
        )
    }

    // ─── parseUnitAreaInput ─────────────────────────────────────

    @Test
    fun parseUnitAreaInput_acceptsBlankZeroDecimalsAndMaxBoundary() {
        val cases = listOf(
            "" to BigDecimal.ZERO,
            "   " to BigDecimal.ZERO,
            "0" to BigDecimal.ZERO,
            "120" to BigDecimal("120"),
            "85.75" to BigDecimal("85.75"),
            ".5" to BigDecimal("0.5"),
            "999999.99" to BigDecimal("999999.99")
        )
        for ((input, expected) in cases) {
            val res = FinancialValidator.parseUnitAreaInput(input)
            assertTrue("Expected Valid for '$input' but got $res", res is NumericParseResult.Valid)
            assertEquals(0, (res as NumericParseResult.Valid).value.compareTo(expected))
        }
    }

    @Test
    fun parseUnitAreaInput_rejectsNegativeNonNumericScientificScaleAndOutOfRange() {
        for (input in listOf("-10", "-0.5", "abc", "12..3", "100.")) {
            assertEquals(
                "Expected val_area_invalid for '$input'",
                NumericParseResult.Invalid(R.string.val_area_invalid),
                FinancialValidator.parseUnitAreaInput(input)
            )
        }
        for (input in listOf("1e50", "1e2", "5E1")) {
            assertEquals(
                "Expected val_number_format_invalid for '$input'",
                NumericParseResult.Invalid(R.string.val_number_format_invalid),
                FinancialValidator.parseUnitAreaInput(input)
            )
        }
        assertEquals(
            NumericParseResult.Invalid(R.string.val_decimal_places_max),
            FinancialValidator.parseUnitAreaInput("50.123")
        )
        for (input in listOf("1000000", "1000000.00")) {
            assertEquals(
                "Expected val_area_out_of_range for '$input'",
                NumericParseResult.Invalid(R.string.val_area_out_of_range),
                FinancialValidator.parseUnitAreaInput(input)
            )
        }
    }
}
