package com.majasociet.nafusitemobileapp.features.cart.domain.model

import com.majasociet.nafusitemobileapp.features.products.domain.model.Product

/** The most of one product a customer can put in the cart. */
const val MAX_CART_QUANTITY = 99

/** One row of the cart: a product and how many of it. */
data class CartLine(
    val product: Product,
    val quantity: Int,
) {
    val subtotal: Int get() = product.price * quantity
}
