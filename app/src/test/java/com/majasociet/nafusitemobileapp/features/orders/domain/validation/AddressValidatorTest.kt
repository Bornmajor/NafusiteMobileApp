package com.majasociet.nafusitemobileapp.features.orders.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressValidatorTest {

    @Test
    fun `accepted phone formats normalise to plus 254`() {
        listOf("0712345678", "0112345678", "+254712345678", "254712345678", "+254 712-345 678", "0712 345 678")
            .forEach { assertEquals(it, "+254" + it.filter(Char::isDigit).takeLast(9), KenyanPhone.normalize(it)) }
    }

    @Test
    fun `rejected phone numbers return null`() {
        listOf("", "071234567", "07123456789", "0212345678", "+255712345678", "07123abc78", "abc")
            .forEach { assertNull(it, KenyanPhone.normalize(it)) }
    }

    private val valid = AddressInput("Home", "Amina", "0712345678", "Nairobi", "Moi Avenue")

    @Test
    fun `valid input has no errors`() {
        assertTrue(AddressValidator.validate(valid).isEmpty())
    }

    @Test
    fun `label is optional`() {
        assertTrue(AddressValidator.validate(valid.copy(label = "")).isEmpty())
    }

    @Test
    fun `reports every problem at once`() {
        val errors = AddressValidator.validate(AddressInput(recipientName = " ", phone = "123", town = "", street = " "))
        assertEquals(
            setOf(AddressError.RECIPIENT_BLANK, AddressError.PHONE_INVALID, AddressError.TOWN_BLANK, AddressError.STREET_BLANK),
            errors,
        )
    }
}
