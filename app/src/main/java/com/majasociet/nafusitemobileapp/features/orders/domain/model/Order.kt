package com.majasociet.nafusitemobileapp.features.orders.domain.model

/** One product bought, copied at purchase time so later price or catalog changes do not alter it. */
data class OrderItem(
    val productId: String,
    val name: String,
    val imageUrl: String,
    val unitPrice: Int,
    val quantity: Int,
) {
    val lineTotal: Int get() = unitPrice * quantity
}

/** A placed order. Totals are always worked out from the items so they cannot drift apart. */
data class Order(
    val id: String,
    val userId: String,
    val status: OrderStatus,
    val items: List<OrderItem>,
    val deliveryFee: Int,
    val address: Address,
    val payment: Payment,
    val createdAt: Long,
    val updatedAt: Long,
    /** When the customer deleted the order, or null. The shop keeps archived orders; they are only hidden. */
    val archivedAt: Long? = null,
) {
    val subtotal: Int get() = items.sumOf { it.lineTotal }
    val total: Int get() = subtotal + deliveryFee

    /** A customer may cancel only before paying; refunds are a business decision for later. */
    val isCancellableByCustomer: Boolean get() = status == OrderStatus.PENDING_PAYMENT

    /** True while the customer can still pay: the order is waiting for payment and has not been paid. */
    val isPayableByCustomer: Boolean get() = status == OrderStatus.PENDING_PAYMENT && payment.status != PaymentStatus.PAID

    val isFinal: Boolean get() = status.isFinal

    /** True once the customer has deleted the order from their list. */
    val isArchived: Boolean get() = archivedAt != null

    /**
     * A customer may delete (archive) only a finished order, delivered or cancelled, and only once. Orders still in
     * progress stay visible so they cannot be lost track of; an unpaid order is cancelled first.
     */
    val isDeletableByCustomer: Boolean get() = status.isFinal && !isArchived
}
