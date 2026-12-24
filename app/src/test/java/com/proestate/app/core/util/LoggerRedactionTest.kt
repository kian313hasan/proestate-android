package com.proestate.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoggerRedactionTest {

    @Test
    fun `redacts synthetic jwt token`() {
        val header = "eyJhbGciOiJIUzI1NiJ9"
        val payload = "eyJzdWIiOiJ0ZXN0LXVzZXIifQ"
        val signature = "dummysignature12345"
        val fakeJwt = "$header.$payload.$signature"
        val redacted = Logger.redact("session=$fakeJwt")
        assertFalse(redacted.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(redacted.contains("dummysignature12345"))
        assertTrue(redacted.contains("***"))
    }

    @Test
    fun `redacts synthetic bearer header`() {
        val redacted = Logger.redact("Header: Bearer dummy_access_token_value_12345")
        assertFalse(redacted.contains("dummy_access_token_value_12345"))
        assertTrue(redacted.contains("Bearer ***"))
    }

    @Test
    fun `redacts synthetic supabase publishable and secret keys`() {
        val pub = Logger.redact("init sb_publishable_dummy1234567890")
        val sec = Logger.redact("init sb_secret_dummy9876543210")

        assertEquals("init sb_publishable_***", pub)
        assertEquals("init sb_secret_***", sec)
    }

    @Test
    fun `redacts password and financial amounts in key-value and json formats`() {
        val kv = Logger.redact("password=secret123 amount=1500.00")
        assertFalse(kv.contains("secret123"))
        assertFalse(kv.contains("1500.00"))
        assertTrue(kv.contains("password=***"))
        assertTrue(kv.contains("amount=***"))

        val json = Logger.redact("""{"password": "my-secret-value", "amount": "250.75"}""")
        assertFalse(json.contains("my-secret-value"))
        assertFalse(json.contains("250.75"))
    }

    @Test
    fun `redacts synthetic email and phone number`() {
        val input = "Contact user@example.com at +1-555-010-1234"
        val redacted = Logger.redact(input)
        assertFalse(redacted.contains("user@example.com"))
        assertTrue(redacted.contains("***@example.com"))
        assertFalse(redacted.contains("555-010"))
        assertTrue(redacted.contains("***-***-1234"))
    }

    @Test
    fun `preserves non-sensitive diagnostic text`() {
        val plain = "Unmapped backend error: UNKNOWN_CODE_42"
        assertEquals(plain, Logger.redact(plain))
    }
}
