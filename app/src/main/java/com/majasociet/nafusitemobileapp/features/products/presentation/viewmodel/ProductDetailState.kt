package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * UI State for the product detail screen.
 * @param isLoading true while the product is loading
 * @param product the loaded product, null until it arrives
 * @param quantityInCart how many of this product are in the user's cart
 * @param error message to show when loading failed, null otherwise
 */
data class ProductDetailState(
    val isLoading: Boolean = true,
    val product: Product? = null,
    val quantityInCart: Int = 0,
    val error: String? = null
)
