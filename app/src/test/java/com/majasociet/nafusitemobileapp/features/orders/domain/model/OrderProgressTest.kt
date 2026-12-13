package com.majasociet.nafusitemobileapp.features.orders.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderProgressTest {

    private val address = Address("a1", "Home", "Amina", "+254712345678", "Nairobi", "Kilimani")

    private fun order(status: OrderStatus, payment: PaymentStatus = PaymentStatus.PENDING) = Order(
        id = "o1", userId = "u1", status = status,
        items = listOf(OrderItem("p1", "Ring", "", 1000, 1)),
        deliveryFee = 300, address = address,
        payment = Payment(PaymentMethod.GOOGLE_PAY, payment), createdAt = 1L, updatedAt = 2L,
    )

    private fun states(o: Order) = o.progress().steps.map { it.state }

    @Test
    fun `a new unpaid order waits on payment`() {
        val progress = order(OrderStatus.PENDING_PAYMENT).progress()

        assertEquals(
            listOf(StepState.DONE, StepState.CURRENT, StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING),
            progress.steps.map { it.state }
        )
        assertEquals(OrderStep.PAYMENT, progress.current?.step)
        assertEquals(2, progress.currentNumber)
        assertEquals(1, progress.doneCount)
    }

    @Test
    fun `each status moves the current step forward`() {
        assertEquals(OrderStep.CONFIRMED, order(OrderStatus.PAID).progress().current?.step)
        assertEquals(OrderStep.OUT_FOR_DELIVERY, order(OrderStatus.CONFIRMED).progress().current?.step)
        assertEquals(OrderStep.DELIVERED, order(OrderStatus.OUT_FOR_DELIVERY).progress().current?.step)
    }

    @Test
    fun `a delivered order has every step done and no current step`() {
        val progress = order(OrderStatus.DELIVERED).progress()

        assertTrue(progress.steps.all { it.state == StepState.DONE })
        assertNull(progress.current)
        assertNull(progress.currentNumber)
        assertFalse(progress.isCancelled)
    }

    @Test
    fun `a cancelled unpaid order stopped after ordering`() {
        val progress = order(OrderStatus.CANCELLED).progress()

        assertTrue(progress.isCancelled)
        assertNull(progress.current)
        assertEquals(1, progress.doneCount)
    }

    @Test
    fun `a cancelled paid order got past payment`() {
        val progress = order(OrderStatus.CANCELLED, PaymentStatus.PAID).progress()

        assertTrue(progress.isCancelled)
        assertEquals(2, progress.doneCount)
        assertNull(progress.current)
    }

    @Test
    fun `an unknown status shows nothing reached`() {
        val progress = order(OrderStatus.UNKNOWN).progress()

        assertTrue(progress.isUnknown)
        assertTrue(states(order(OrderStatus.UNKNOWN)).all { it == StepState.UPCOMING })
        assertNull(progress.current)
    }

    @Test
    fun `there are always five steps in order`() {
        OrderStatus.entries.forEach {
            assertEquals(OrderStep.entries, order(it).progress().steps.map { s -> s.step })
        }
    }
}
