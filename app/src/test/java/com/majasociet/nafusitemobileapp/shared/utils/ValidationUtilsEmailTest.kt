package com.majasociet.nafusitemobileapp.shared.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsEmailTest {

    @Test
    fun `accepts normal addresses and trims spaces`() {
        assertTrue(ValidationUtils.isValidEmail("a@b.com"))
        assertTrue(ValidationUtils.isValidEmail("first.last+tag@mail.example.co.ke"))
        assertTrue(ValidationUtils.isValidEmail("  a@b.com  "))
    }

    @Test
    fun `rejects blank and malformed addresses`() {
        assertFalse(ValidationUtils.isValidEmail(""))
        assertFalse(ValidationUtils.isValidEmail("   "))
        assertFalse(ValidationUtils.isValidEmail("not-an-email"))
        assertFalse(ValidationUtils.isValidEmail("a@b"))
        assertFalse(ValidationUtils.isValidEmail("@b.com"))
        assertFalse(ValidationUtils.isValidEmail("a b@c.com"))
    }
}
