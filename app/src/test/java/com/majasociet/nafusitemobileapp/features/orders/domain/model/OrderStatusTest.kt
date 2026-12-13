package com.majasociet.nafusitemobileapp.features.orders.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStatusTest {

    private val allowed = mapOf(
        OrderStatus.PENDING_PAYMENT to setOf(OrderStatus.PAID, OrderStatus.CANCELLED),
        OrderStatus.PAID to setOf(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
        OrderStatus.CONFIRMED to setOf(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.CANCELLED),
        OrderStatus.OUT_FOR_DELIVERY to setOf(OrderStatus.DELIVERED),
        OrderStatus.DELIVERED to emptySet(),
        OrderStatus.CANCELLED to emptySet(),
        OrderStatus.UNKNOWN to emptySet(),
    )

    @Test
    fun `every status move matches the table`() {
        for (from in OrderStatus.entries) {
            for (to in OrderStatus.entries) {
                assertEquals("$from -> $to", to in allowed.getValue(from), from.canMoveTo(to))
            }
        }
    }

    @Test
    fun `only delivered and cancelled are final`() {
        assertTrue(OrderStatus.DELIVERED.isFinal)
        assertTrue(OrderStatus.CANCELLED.isFinal)
        assertFalse(OrderStatus.PAID.isFinal)
        assertFalse(OrderStatus.UNKNOWN.isFinal)
    }

    @Test
    fun `fromValue parses known names and falls back to unknown`() {
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.fromValue("OUT_FOR_DELIVERY"))
        assertEquals(OrderStatus.UNKNOWN, OrderStatus.fromValue("SHIPPED_TO_MARS"))
        assertEquals(OrderStatus.UNKNOWN, OrderStatus.fromValue(null))
        assertEquals(OrderStatus.UNKNOWN, OrderStatus.fromValue("UNKNOWN"))
    }
}
