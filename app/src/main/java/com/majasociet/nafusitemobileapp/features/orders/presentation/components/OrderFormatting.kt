package com.majasociet.nafusitemobileapp.features.orders.presentation.components

import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderProgress
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStep
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Customer-facing name of an order status. */
fun OrderStatus.label(): String = when (this) {
    OrderStatus.PENDING_PAYMENT -> "Pending payment"
    OrderStatus.PAID -> "Paid"
    OrderStatus.CONFIRMED -> "Confirmed"
    OrderStatus.OUT_FOR_DELIVERY -> "Out for delivery"
    OrderStatus.DELIVERED -> "Delivered"
    OrderStatus.CANCELLED -> "Cancelled"
    OrderStatus.UNKNOWN -> "Updating"
}

/** Customer-facing name of a payment status. */
fun PaymentStatus.label(): String = when (this) {
    PaymentStatus.PENDING -> "Not paid yet"
    PaymentStatus.PAID -> "Paid"
    PaymentStatus.FAILED -> "Payment failed"
}

/** @param millis epoch milliseconds; formatted like "13 Dec 2026, 14:05" in the phone's language */
fun formatOrderDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))

/** @param millis epoch milliseconds; formatted like "13 Dec" in the phone's language */
fun formatShortDate(millis: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))

/** Customer-facing name of a milestone. */
fun OrderStep.title(): String = when (this) {
    OrderStep.ORDERED -> "Ordered"
    OrderStep.PAYMENT -> "Payment"
    OrderStep.CONFIRMED -> "Confirmed"
    OrderStep.OUT_FOR_DELIVERY -> "Out for delivery"
    OrderStep.DELIVERED -> "Delivered"
}

/** What is happening while this milestone is the one being waited on. */
fun OrderStep.waitingText(): String = when (this) {
    OrderStep.ORDERED -> "Placing your order"
    OrderStep.PAYMENT -> "Waiting for your payment"
    OrderStep.CONFIRMED -> "We're confirming your order"
    OrderStep.OUT_FOR_DELIVERY -> "We're preparing your order"
    OrderStep.DELIVERED -> "On its way to you"
}

/** Big headline of the order screen: where the order is, in plain words. */
fun OrderProgress.headline(): String = when {
    isUnknown -> "Updating"
    isCancelled -> "Order cancelled"
    current == null -> "Delivered"
    else -> when (current!!.step) {
        OrderStep.PAYMENT -> "Waiting for payment"
        OrderStep.CONFIRMED -> "Confirming your order"
        OrderStep.OUT_FOR_DELIVERY -> "Preparing your order"
        OrderStep.DELIVERED -> "On its way"
        OrderStep.ORDERED -> "Placing your order"
    }
}

/** One supporting line under the headline. */
fun OrderProgress.supportingText(): String = when {
    isUnknown -> "We're checking the latest status of this order."
    isCancelled -> "This order was cancelled. You can place a new one from your cart."
    current == null -> "Your order has been delivered. Thank you for shopping with us."
    else -> when (current!!.step) {
        OrderStep.PAYMENT -> "Pay to confirm your order."
        OrderStep.CONFIRMED -> "Your payment is in. We'll confirm your order shortly."
        OrderStep.OUT_FOR_DELIVERY -> "Your order is confirmed and being packed."
        OrderStep.DELIVERED -> "Your order is out for delivery."
        OrderStep.ORDERED -> ""
    }
}

/** Short progress label for the order list, like "Step 2 of 5 · Payment". */
fun OrderProgress.listLabel(): String = when {
    isUnknown -> "Updating"
    isCancelled -> "Cancelled"
    current == null -> "Delivered"
    else -> "Step $currentNumber of $total · ${current!!.step.title()}"
}
