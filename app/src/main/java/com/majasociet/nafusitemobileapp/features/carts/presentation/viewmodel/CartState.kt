package com.majasociet.nafusitemobileapp.features.carts.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.carts.domain.model.CartLine

/**
 * UI State for the cart.
 * @param lines - cart products that exist in the catalog, in catalog order
 * @param isLoading true while the catalog is loading
 * @param error message to show when loading failed, null otherwise
 */
data class CartState(
    val isLoading: Boolean = true,
    val lines: List<CartLine> = emptyList(),
    val error: String? = null
) {
    /** Sum of every line, in the same unit as Product.price. */
    val total: Int get() = lines.sumOf { it.subtotal }

    /** Number of items counting quantities. */
    val itemCount: Int get() = lines.sumOf { it.quantity }
}
