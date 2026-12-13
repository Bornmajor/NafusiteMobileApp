package com.majasociet.nafusitemobileapp.features.orders.domain.model

enum class PaymentMethod {
    GOOGLE_PAY;

    companion object {
        fun fromValue(value: String?): PaymentMethod = entries.firstOrNull { it.name == value } ?: GOOGLE_PAY
    }
}

enum class PaymentStatus {
    PENDING,
    PAID,
    FAILED;

    companion object {
        fun fromValue(value: String?): PaymentStatus = entries.firstOrNull { it.name == value } ?: PENDING
    }
}

/** How an order is paid and whether it has been. [reference] is null until the payment succeeds. */
data class Payment(
    val method: PaymentMethod,
    val status: PaymentStatus,
    val reference: String? = null,
)
