package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * UI State for the products of a single category.
 * @param isLoading true while products are loading
 * @param categoryTitle title shown in the top bar
 * @param products the products of the category
 * @param error message to show when loading failed, null otherwise
 */
data class CategoryProductsState(
    val isLoading: Boolean = true,
    val categoryTitle: String = "",
    val products: List<Product> = emptyList(),
    val error: String? = null
)
