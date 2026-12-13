package com.majasociet.nafusitemobileapp.features.orders.domain.model

/**
 * Where an order is in its life. Moves only forward, see [canMoveTo].
 * [UNKNOWN] stands in for a value this app version does not recognise, so such an order still
 * shows instead of crashing; nothing can move out of it.
 */
enum class OrderStatus {
    PENDING_PAYMENT,
    PAID,
    CONFIRMED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED,
    UNKNOWN;

    /** Statuses an order may move to from this one. */
    val allowedNext: Set<OrderStatus>
        get() = when (this) {
            PENDING_PAYMENT -> setOf(PAID, CANCELLED)
            PAID -> setOf(CONFIRMED, CANCELLED)
            CONFIRMED -> setOf(OUT_FOR_DELIVERY, CANCELLED)
            OUT_FOR_DELIVERY -> setOf(DELIVERED)
            DELIVERED, CANCELLED, UNKNOWN -> emptySet()
        }

    fun canMoveTo(next: OrderStatus): Boolean = next in allowedNext

    /** True when the order is finished and will not change again. */
    val isFinal: Boolean get() = this == DELIVERED || this == CANCELLED

    companion object {
        /** Parses the stored text, falling back to [UNKNOWN] for anything unrecognised. */
        fun fromValue(value: String?): OrderStatus =
            entries.firstOrNull { it.name == value && it != UNKNOWN } ?: UNKNOWN
    }
}
