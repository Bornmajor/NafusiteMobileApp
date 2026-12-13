package com.majasociet.nafusitemobileapp.features.orders.presentation.components

import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderProgress
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStep
import com.majasociet.nafusitemobileapp.features.orders.domain.model.ProgressStep
import com.majasociet.nafusitemobileapp.features.orders.domain.model.StepState
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderFormattingTest {

    private fun progress(vararg states: StepState, cancelled: Boolean = false, unknown: Boolean = false) =
        OrderProgress(OrderStep.entries.zip(states.toList()).map { (s, st) -> ProgressStep(s, st) }, cancelled, unknown)

    private val unpaid = progress(StepState.DONE, StepState.CURRENT, StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING)

    @Test
    fun `an unpaid order reads as waiting for payment`() {
        assertEquals("Waiting for payment", unpaid.headline())
        assertEquals("Waiting for your payment", OrderStep.PAYMENT.waitingText())
    }

    @Test
    fun `delivered cancelled and unknown have their own wording`() {
        val delivered = progress(StepState.DONE, StepState.DONE, StepState.DONE, StepState.DONE, StepState.DONE)
        val cancelled = progress(StepState.DONE, StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING, cancelled = true)
        val unknown = progress(StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING, StepState.UPCOMING, unknown = true)

        assertEquals("Delivered", delivered.headline())
        assertEquals("Order cancelled", cancelled.headline())
        assertEquals("Updating", unknown.headline())
    }
}
