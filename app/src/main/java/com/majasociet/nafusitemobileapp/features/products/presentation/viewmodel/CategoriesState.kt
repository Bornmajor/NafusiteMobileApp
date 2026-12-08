package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category

/**
 * UI State for the screen that lists all categories.
 * @param isLoading true while categories are loading
 * @param categories the loaded categories
 * @param error message to show when loading failed, null otherwise
 */
data class CategoriesState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val error: String? = null
)
