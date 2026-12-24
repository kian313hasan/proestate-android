package com.proestate.app.ui.screens.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizationCurrencyInputTest {

    @Test
    fun sanitizeCurrencyCodeInput_filtersNonAsciiLettersUppercasesAndTruncates() {
        assertEquals("USD", sanitizeCurrencyCodeInput("usd"))
        assertEquals("", sanitizeCurrencyCodeInput("123"))
        assertEquals("", sanitizeCurrencyCodeInput("   "))
        assertEquals("USD", sanitizeCurrencyCodeInput("u1s2d3"))
        assertEquals("EUR", sanitizeCurrencyCodeInput("eurx"))
        assertEquals("SAR", sanitizeCurrencyCodeInput(" s-a_r! "))
    }

    @Test
    fun isValidCurrencyCode_acceptsOnlyThreeUppercaseAsciiLetters() {
        assertTrue(isValidCurrencyCode("USD"))
        assertTrue(isValidCurrencyCode("SAR"))
        assertFalse(isValidCurrencyCode("US"))
        assertFalse(isValidCurrencyCode("USDD"))
        assertFalse(isValidCurrencyCode("usd"))
        assertFalse(isValidCurrencyCode("123"))
        assertFalse(isValidCurrencyCode("   "))
        assertFalse(isValidCurrencyCode("U1D"))
    }
}
