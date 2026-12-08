package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * UI State for the product detail screen.
 */
data class ProductDetailState(
    val isLoading: Boolean = true,
    val product: Product? = null,
    val quantityInCart: Int = 0,
    val error: String? = null
)
