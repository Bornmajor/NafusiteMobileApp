package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product


/**
 * UI State for the Products/Home screens.
 * @param isLoading true while the catalog is loading
 * @param products every product in the catalog
 * @param categories every category in the catalog
 * @param error message to show when loading failed, null otherwise
 */
data class ProductsState(
    val isLoading: Boolean = false,
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val error: String? = null
)
