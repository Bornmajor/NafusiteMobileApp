package com.majasociet.nafusitemobileapp.features.addresses.data.repository

import com.majasociet.nafusitemobileapp.features.addresses.data.model.SavedAddressRemote
import com.majasociet.nafusitemobileapp.features.addresses.domain.model.MAX_ADDRESSES
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressUpdatesTest {

    private val input = AddressInput(" Home ", " Amina ", "0712 345 678", " Nairobi ", " Kilimani ", " Block B ")

    private fun stored(id: String, primary: Boolean = false, createdAt: Long = 0) =
        StoredAddress(id, SavedAddressRemote(primary = primary, createdAt = createdAt))

    @Test
    fun `first address becomes the default and fields are trimmed with the phone normalised`() {
        val updates = AddressUpdates.forSave(emptyList(), null, "new1", input, now = 50).getOrThrow()

        assertEquals(
            mapOf(
                "new1/label" to "Home",
                "new1/recipientName" to "Amina",
                "new1/phone" to "+254712345678",
                "new1/county" to "Nairobi",
                "new1/area" to "Kilimani",
                "new1/additionalInfo" to "Block B",
                "new1/town" to null,
                "new1/street" to null,
                "new1/primary" to true,
                "new1/createdAt" to 50L,
            ),
            updates,
        )
    }

    @Test
    fun `later address is not the default`() {
        val updates = AddressUpdates.forSave(listOf(stored("a", primary = true)), null, "new1", input, 50).getOrThrow()

        assertEquals(false, updates["new1/primary"])
    }

    @Test
    fun `editing changes only the typed fields, not default or created time`() {
        val updates = AddressUpdates.forSave(listOf(stored("a", primary = true)), "a", "unused", input, 50).getOrThrow()

        assertEquals(setOf("a/label", "a/recipientName", "a/phone", "a/county", "a/area", "a/additionalInfo", "a/town", "a/street"), updates.keys)
    }

    @Test
    fun `editing an address that is gone fails with not found`() {
        val error = AddressUpdates.forSave(emptyList(), "gone", "x", input, 0).exceptionOrNull() as UserFacingException

        assertEquals(ErrorKind.NotFound, error.kind)
    }

    @Test
    fun `adding beyond the limit fails but editing at the limit works`() {
        val full = (1..MAX_ADDRESSES).map { stored("a$it") }

        assertTrue(AddressUpdates.forSave(full, null, "new", input, 0).isFailure)
        assertTrue(AddressUpdates.forSave(full, "a1", "new", input, 0).isSuccess)
    }

    @Test
    fun `a county that is not on the list fails`() {
        assertTrue(AddressUpdates.forSave(emptyList(), null, "n", input.copy(county = "Atlantis"), 0).isFailure)
    }

    @Test
    fun `editing an old address removes its town and street`() {
        val updates = AddressUpdates.forSave(listOf(stored("a")), "a", "x", input, 0).getOrThrow()

        assertEquals(null, updates["a/town"])
        assertEquals(null, updates["a/street"])
        assertTrue(updates.containsKey("a/town") && updates.containsKey("a/street"))
    }

    @Test
    fun `invalid phone fails`() {
        assertTrue(AddressUpdates.forSave(emptyList(), null, "n", input.copy(phone = "123"), 0).isFailure)
    }

    @Test
    fun `deleting the default promotes the oldest remaining address`() {
        val existing = listOf(stored("a", primary = true, createdAt = 1), stored("c", createdAt = 30), stored("b", createdAt = 20))

        assertEquals(mapOf("a" to null, "b/primary" to true), AddressUpdates.forDelete(existing, "a").getOrThrow())
    }

    @Test
    fun `deleting a non default address only removes it`() {
        val existing = listOf(stored("a", primary = true), stored("b"))

        assertEquals(mapOf<String, Any?>("b" to null), AddressUpdates.forDelete(existing, "b").getOrThrow())
    }

    @Test
    fun `deleting the only address leaves no default to set`() {
        assertEquals(mapOf<String, Any?>("a" to null), AddressUpdates.forDelete(listOf(stored("a", primary = true)), "a").getOrThrow())
    }

    @Test
    fun `deleting a missing address is an empty update`() {
        assertTrue(AddressUpdates.forDelete(listOf(stored("a")), "zzz").getOrThrow().isEmpty())
    }

    @Test
    fun `set default flags exactly one address in a single update`() {
        val existing = listOf(stored("a", primary = true), stored("b"), stored("c"))

        assertEquals(
            mapOf("a/primary" to false, "b/primary" to true, "c/primary" to false),
            AddressUpdates.forSetDefault(existing, "b").getOrThrow(),
        )
    }

    @Test
    fun `set default of a missing address fails`() {
        assertTrue(AddressUpdates.forSetDefault(listOf(stored("a")), "zzz").isFailure)
    }
}
