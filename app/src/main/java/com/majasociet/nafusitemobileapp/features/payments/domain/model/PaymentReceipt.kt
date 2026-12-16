package com.majasociet.nafusitemobileapp.features.payments.domain.model

/**
 * What the payments server answers once an order is paid.
 *
 * @param reference the payment's reference, kept on the order
 * @param alreadyPaid true when the order was paid before this request, for example after a double tap, so nothing was charged again
 */
data class PaymentReceipt(
    val reference: String,
    val alreadyPaid: Boolean,
)
