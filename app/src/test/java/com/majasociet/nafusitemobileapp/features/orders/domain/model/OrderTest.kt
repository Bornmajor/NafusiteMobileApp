package com.majasociet.nafusitemobileapp.features.orders.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal fun sampleAddress() = Address("a1", "Home", "Amina Otieno", "+254712345678", "Nairobi", "Kilimani", "Block B, 3rd floor")

internal fun sampleOrder(status: OrderStatus = OrderStatus.PENDING_PAYMENT) = Order(
    id = "o1",
    userId = "u1",
    status = status,
    items = listOf(
        OrderItem("p1", "Gold ring", "https://img/1", 2500, 2),
        OrderItem("p2", "Silver chain", "https://img/2", 1200, 1),
    ),
    deliveryFee = 300,
    address = sampleAddress(),
    payment = Payment(PaymentMethod.GOOGLE_PAY, PaymentStatus.PENDING),
    createdAt = 1000,
    updatedAt = 2000,
)

class OrderTest {

    @Test
    fun `totals come from the items and the fee`() {
        val order = sampleOrder()
        assertEquals(6200, order.subtotal)
        assertEquals(6500, order.total)
    }

    @Test
    fun `line total is price times quantity`() {
        assertEquals(5000, OrderItem("p", "n", "", 2500, 2).lineTotal)
    }

    @Test
    fun `customer can cancel only before paying`() {
        assertTrue(sampleOrder(OrderStatus.PENDING_PAYMENT).isCancellableByCustomer)
        OrderStatus.entries.filter { it != OrderStatus.PENDING_PAYMENT }.forEach {
            assertFalse(it.name, sampleOrder(it).isCancellableByCustomer)
        }
    }

    @Test
    fun `order is final when delivered or cancelled`() {
        assertTrue(sampleOrder(OrderStatus.DELIVERED).isFinal)
        assertFalse(sampleOrder(OrderStatus.PAID).isFinal)
    }

    @Test
    fun `only a finished order that is not deleted yet can be deleted`() {
        assertTrue(sampleOrder(OrderStatus.DELIVERED).isDeletableByCustomer)
        assertTrue(sampleOrder(OrderStatus.CANCELLED).isDeletableByCustomer)
        listOf(
            OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, OrderStatus.CONFIRMED,
            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.UNKNOWN
        ).forEach { assertFalse(it.name, sampleOrder(it).isDeletableByCustomer) }
    }

    @Test
    fun `a deleted order is archived and cannot be deleted again`() {
        val deleted = sampleOrder(OrderStatus.DELIVERED).copy(archivedAt = 5L)

        assertTrue(deleted.isArchived)
        assertFalse(deleted.isDeletableByCustomer)
        assertFalse(sampleOrder(OrderStatus.DELIVERED).isArchived)
    }

}
