package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category

/**
 * UI State for the screen that lists all categories.
 */
data class CategoriesState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val error: String? = null
)
