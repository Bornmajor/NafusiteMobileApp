package com.majasociet.nafusitemobileapp.features.addresses.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedAddressRemoteTest {

    @Test
    fun `a new address maps straight across`() {
        val address = SavedAddressRemote(
            label = "Home", recipientName = "Amina", phone = "+254712345678",
            county = "Nairobi", area = "Kilimani", additionalInfo = "Block B", primary = true,
        ).toDomain("a1")

        assertEquals("Nairobi", address.county)
        assertEquals("Kilimani", address.area)
        assertEquals("Block B", address.additionalInfo)
        assertTrue(address.isDefault)
        assertTrue(address.isComplete)
    }

    @Test
    fun `an address saved before counties keeps its town and street but is incomplete`() {
        val address = SavedAddressRemote(
            recipientName = "Amina", phone = "+254712345678", town = "Nairobi", street = "Moi Avenue",
        ).toDomain("old")

        assertEquals("Nairobi", address.area)
        assertEquals("Moi Avenue", address.additionalInfo)
        assertFalse(address.isComplete)
    }
}
