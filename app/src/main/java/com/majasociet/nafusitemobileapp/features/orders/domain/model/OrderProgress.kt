package com.majasociet.nafusitemobileapp.features.orders.domain.model

/** The milestones of an order, in the order they happen. */
enum class OrderStep { ORDERED, PAYMENT, CONFIRMED, OUT_FOR_DELIVERY, DELIVERED }

/** Where one milestone stands: reached, being waited on, or still ahead. */
enum class StepState { DONE, CURRENT, UPCOMING }

/** One milestone and where it stands. */
data class ProgressStep(val step: OrderStep, val state: StepState)

/**
 * How far an order has got, for the progress tracker. Built from an order with [Order.progress].
 *
 * @param steps every milestone in order; a reached one is DONE, the one being waited on is CURRENT
 * @param isCancelled true when the order was cancelled; the steps then show how far it got
 * @param isUnknown true when the status is not recognised; the steps are then all UPCOMING and should not be drawn
 */
data class OrderProgress(
    val steps: List<ProgressStep>,
    val isCancelled: Boolean = false,
    val isUnknown: Boolean = false,
) {
    val total: Int get() = steps.size
    val doneCount: Int get() = steps.count { it.state == StepState.DONE }

    /** The milestone being waited on, or null when the order is delivered, cancelled or unknown. */
    val current: ProgressStep? get() = steps.firstOrNull { it.state == StepState.CURRENT }

    /** 1-based position of [current], or null when there is none. */
    val currentNumber: Int? get() = current?.let { steps.indexOf(it) + 1 }
}

/** Works out the progress of this order from its status and payment. */
fun Order.progress(): OrderProgress {
    val reached: Int = when (status) {
        OrderStatus.PENDING_PAYMENT -> 1
        OrderStatus.PAID -> 2
        OrderStatus.CONFIRMED -> 3
        OrderStatus.OUT_FOR_DELIVERY -> 4
        OrderStatus.DELIVERED -> 5
        // A cancelled order never says where it stopped; payment tells whether it got past paying
        OrderStatus.CANCELLED -> if (payment.status == PaymentStatus.PAID) 2 else 1
        OrderStatus.UNKNOWN -> 0
    }
    val waiting = status != OrderStatus.CANCELLED && status != OrderStatus.UNKNOWN && reached < OrderStep.entries.size
    val steps = OrderStep.entries.mapIndexed { index, step ->
        val state = when {
            index < reached -> StepState.DONE
            index == reached && waiting -> StepState.CURRENT
            else -> StepState.UPCOMING
        }
        ProgressStep(step, state)
    }
    return OrderProgress(steps, isCancelled = status == OrderStatus.CANCELLED, isUnknown = status == OrderStatus.UNKNOWN)
}
