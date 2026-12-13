package com.majasociet.nafusitemobileapp.features.orders.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationsTest {

    @Test
    fun `there are 47 distinct counties in alphabetical order`() {
        assertEquals(47, KenyaCounties.all.size)
        assertEquals(47, KenyaCounties.all.toSet().size)
        assertEquals(KenyaCounties.all.sortedBy { it.lowercase() }, KenyaCounties.all)
    }

    @Test
    fun `county matching ignores case and blank shows all`() {
        assertEquals(listOf("Nairobi"), KenyaCounties.matching("nairo"))
        assertEquals(47, KenyaCounties.matching("  ").size)
        assertTrue(KenyaCounties.matching("zzz").isEmpty())
    }

    @Test
    fun `contains is exact`() {
        assertTrue(KenyaCounties.contains("Nairobi"))
        assertFalse(KenyaCounties.contains("nairobi"))
    }

    @Test
    fun `area suggestions come from the chosen county only`() {
        assertTrue("Kilimani" in AreaSuggestions.suggest("Nairobi", ""))
        assertTrue("Kilimani" !in AreaSuggestions.suggest("Mombasa", ""))
        assertTrue(AreaSuggestions.suggest("Turkana", "").isEmpty())
        assertTrue(AreaSuggestions.suggest("", "kil").isEmpty())
    }

    @Test
    fun `area suggestions filter by what was typed and drop the exact match`() {
        assertEquals(listOf("Kilimani", "Kileleshwa"), AreaSuggestions.suggest("Nairobi", "kil"))
        assertTrue("Kilimani" !in AreaSuggestions.suggest("Nairobi", "Kilimani"))
    }

    @Test
    fun `area suggestions are limited`() {
        assertEquals(3, AreaSuggestions.suggest("Nairobi", "", limit = 3).size)
    }

    private fun address(county: String = "Nairobi", area: String = "Kilimani", info: String = "") =
        Address("a", "Home", "Amina", "+254712345678", county, area, info)

    @Test
    fun `an address is complete only with a listed county and an area`() {
        assertTrue(address().isComplete)
        assertFalse(address(county = "").isComplete)
        assertFalse(address(county = "Atlantis").isComplete)
        assertFalse(address(area = " ").isComplete)
    }

    @Test
    fun `location line joins area county and extra info`() {
        assertEquals("Kilimani, Nairobi", address().location)
        assertEquals("Kilimani, Nairobi - Block B", address(info = "Block B").location)
        assertEquals("Kilimani", address(county = "").location)
    }
}
