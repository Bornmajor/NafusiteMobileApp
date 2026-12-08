package com.majasociet.nafusitemobileapp.features.search.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * UI State for the search screen.
 * @param query - what the user has typed so far
 * @param searchedQuery - the query the current [results] belong to (it trails [query] by the debounce delay)
 */
data class SearchState(
    val query: String = "",
    val searchedQuery: String = "",
    val isLoading: Boolean = true,
    val results: List<Product> = emptyList(),
    val error: String? = null
)
