package com.majasociet.nafusitemobileapp.features.orders.presentation.components

import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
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
