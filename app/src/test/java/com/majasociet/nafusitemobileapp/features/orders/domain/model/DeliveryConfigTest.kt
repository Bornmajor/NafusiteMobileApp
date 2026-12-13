package com.majasociet.nafusitemobileapp.features.orders.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeliveryConfigTest {

    private val config = DeliveryConfig(defaultFee = 300, zones = mapOf("nairobi" to 200, "trans-nzoia" to 600), freeOver = 10_000)

    @Test
    fun `a county with its own fee uses it`() {
        assertEquals(200, config.feeFor("Nairobi", 2_000))
        assertEquals(600, config.feeFor("Trans Nzoia", 2_000))
    }

    @Test
    fun `an unlisted county or no county uses the default fee`() {
        assertEquals(300, config.feeFor("Mombasa", 2_000))
        assertEquals(300, config.feeFor(null, 2_000))
    }

    @Test
    fun `delivery is free at or above the threshold`() {
        assertEquals(0, config.feeFor("Nairobi", 10_000))
        assertEquals(0, config.feeFor("Mombasa", 25_000))
        assertEquals(200, config.feeFor("Nairobi", 9_999))
    }

    @Test
    fun `without a threshold delivery is never free by amount`() {
        assertEquals(300, DeliveryConfig(defaultFee = 300).feeFor("Mombasa", 1_000_000))
    }

    @Test
    fun `a negative fee is treated as zero`() {
        assertEquals(0, DeliveryConfig(defaultFee = -50).feeFor(null, 100))
        assertEquals(0, DeliveryConfig(zones = mapOf("nairobi" to -1)).feeFor("Nairobi", 100))
    }

    @Test
    fun `amount to free delivery counts down and then disappears`() {
        assertEquals(1_000, config.amountToFreeDelivery(9_000))
        assertNull(config.amountToFreeDelivery(10_000))
        assertNull(DeliveryConfig().amountToFreeDelivery(100))
    }

    @Test
    fun `county keys are lower case words joined by dashes`() {
        assertEquals("nairobi", KenyaCounties.key("Nairobi"))
        assertEquals("trans-nzoia", KenyaCounties.key("Trans Nzoia"))
        assertEquals("murang-a", KenyaCounties.key("Murang'a"))
        assertEquals("elgeyo-marakwet", KenyaCounties.key("Elgeyo-Marakwet"))
        assertEquals("nairobi", KenyaCounties.key("  Nairobi "))
    }

    @Test
    fun `every county has a distinct key`() {
        assertEquals(47, KenyaCounties.all.map { KenyaCounties.key(it) }.toSet().size)
    }
}
