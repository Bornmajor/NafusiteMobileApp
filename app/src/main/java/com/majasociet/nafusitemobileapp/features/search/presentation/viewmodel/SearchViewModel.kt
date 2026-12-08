package com.majasociet.nafusitemobileapp.features.search.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.products.domain.search.searchProducts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Searches the cached catalog by name, description and category.
 * Typing is debounced so the list is not refiltered on every keystroke.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")
    private var products: List<Product> = emptyList()
    private var categories: List<Category> = emptyList()

    init {
        loadCatalog()
        observeQuery()
    }

    /**
     * Updates the text field immediately and queues the debounced search.
     *
     * @param query text typed by the user
     */
    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query) }
        queryInput.value = query
    }

    /**
     * Loads products and categories to search in; called again by the retry button.
     */
    fun loadCatalog() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val productsResult = async { productsRepository.getProducts() }
            val categoriesResult = async { productsRepository.getCategories() }

            productsResult.await()
                .onSuccess { loaded ->
                    products = loaded
                    // Category titles only improve matching, so a failure here is not fatal
                    categories = categoriesResult.await().getOrDefault(emptyList())
                    _state.update { it.copy(isLoading = false) }
                    updateResults()
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load the catalog for search")
                    _state.update { it.copy(isLoading = false, error = "Couldn't load products. Please try again.") }
                }
        }
    }

    /**
     * Waits 300 ms after typing stops, then updates the searched query and results.
     */
    @OptIn(FlowPreview::class)
    private fun observeQuery() {
        viewModelScope.launch {
            queryInput
                .debounce(SEARCH_DEBOUNCE_MS)
                .distinctUntilChanged()
                .collect { query ->
                    _state.update { it.copy(searchedQuery = query) }
                    updateResults()
                }
        }
    }

    /**
     * Filters the catalog for the current query.
     */
    private fun updateResults() {
        _state.update { it.copy(results = searchProducts(products, categories, it.searchedQuery)) }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
