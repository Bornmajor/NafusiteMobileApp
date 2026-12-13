package com.majasociet.nafusitemobileapp.features.orders.domain.model

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine

/** An order that is being prepared at checkout and has not been placed yet. */
data class OrderDraft(
    val items: List<OrderItem>,
    val address: Address,
    val deliveryFee: Int,
) {
    val subtotal: Int get() = items.sumOf { it.lineTotal }
    val total: Int get() = subtotal + deliveryFee

    companion object {
        /**
         * Builds a draft from the cart, copying product data into the items.
         * Fails with [IllegalArgumentException] if the cart is empty or holds a bad quantity or price,
         * or if the fee is negative.
         */
        fun fromCart(lines: List<CartLine>, address: Address, deliveryFee: Int): Result<OrderDraft> {
            if (lines.isEmpty()) return fail("The cart is empty")
            if (deliveryFee < 0) return fail("Delivery fee cannot be negative")
            lines.forEach { line ->
                if (line.quantity < 1) return fail("Quantity must be at least 1 for ${line.product.name}")
                if (line.product.price < 0) return fail("${line.product.name} has an invalid price")
            }
            val items = lines.map { line ->
                OrderItem(
                    productId = line.product.id,
                    name = line.product.name,
                    imageUrl = line.product.imageUrl,
                    unitPrice = line.product.price,
                    quantity = line.quantity,
                )
            }
            return Result.success(OrderDraft(items, address, deliveryFee))
        }

        private fun fail(message: String): Result<OrderDraft> =
            Result.failure(IllegalArgumentException(message))
    }
}
