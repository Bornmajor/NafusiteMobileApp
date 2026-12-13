package com.majasociet.nafusitemobileapp.features.orders.domain.model

/**
 * The delivery fee settings from config/delivery in the database.
 *
 * @param defaultFee fee in whole shillings for counties that have no fee of their own
 * @param zones fee per county, keyed by [KenyaCounties.key]
 * @param freeOver subtotal at or above which delivery is free, or null when there is no such offer
 */
data class DeliveryConfig(
    val defaultFee: Int = 0,
    val zones: Map<String, Int> = emptyMap(),
    val freeOver: Int? = null,
) {
    /**
     * The delivery fee for an order.
     *
     * @param county the delivery county; null or unlisted uses [defaultFee]
     * @param subtotal the items total, compared with [freeOver]
     * @return the fee in whole shillings, never negative; 0 when the order qualifies for free delivery
     */
    fun feeFor(county: String?, subtotal: Int): Int {
        if (freeOver != null && subtotal >= freeOver) return 0
        val fee = county?.let { zones[KenyaCounties.key(it)] } ?: defaultFee
        return fee.coerceAtLeast(0)
    }

    /** How much more the customer must spend for free delivery, or null when there is no offer or it is reached. */
    fun amountToFreeDelivery(subtotal: Int): Int? =
        freeOver?.takeIf { subtotal < it }?.let { it - subtotal }
}
