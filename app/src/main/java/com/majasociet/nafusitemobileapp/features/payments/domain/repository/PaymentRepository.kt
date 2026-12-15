package com.majasociet.nafusitemobileapp.features.payments.domain.repository

import com.majasociet.nafusitemobileapp.features.payments.domain.model.PaymentReceipt

/** Pays orders through our payments server. Failures are returned as [Result.failure] with a message safe to show. */
interface PaymentRepository {

    /**
     * Asks the server to charge a Google Pay token for an order. The server decides the amount from the order it
     * stores, never from the phone, and marks the order paid. The order screen then updates through its live listener.
     *
     * @param orderId id of the order to pay
     * @param googlePayToken the token Google Pay gave for this payment
     * @return the receipt, or a failure such as a declined card, no connection or an order that cannot be paid any more
     */
    suspend fun payWithGooglePay(orderId: String, googlePayToken: String): Result<PaymentReceipt>
}
