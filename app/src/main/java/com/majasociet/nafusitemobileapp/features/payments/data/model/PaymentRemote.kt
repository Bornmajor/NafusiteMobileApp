package com.majasociet.nafusitemobileapp.features.payments.data.model

/**
 * Body sent to the payments server. Only the order id and the token: the amount and the user are never sent, the
 * server works them out itself.
 */
data class PayOrderRequest(
    val orderId: String,
    val token: String,
)

/** The server's success answer. Fields are nullable because Gson ignores Kotlin defaults. */
data class PayOrderResponse(
    val status: String? = null,
    val reference: String? = null,
    val alreadyPaid: Boolean? = null,
)

/** The server's error answer: a plain sentence meant for the customer. */
data class PayErrorResponse(
    val error: String? = null,
)
