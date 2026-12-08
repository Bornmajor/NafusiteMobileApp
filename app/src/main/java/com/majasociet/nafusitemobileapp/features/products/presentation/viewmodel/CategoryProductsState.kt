package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * UI State for the products of a single category.
 */
data class CategoryProductsState(
    val isLoading: Boolean = true,
    val categoryTitle: String = "",
    val products: List<Product> = emptyList(),
    val error: String? = null
)
