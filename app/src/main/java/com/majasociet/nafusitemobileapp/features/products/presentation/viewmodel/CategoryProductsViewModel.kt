package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Shows the products that belong to one category.
 * The category id and title come from the navigation arguments.
 */
@HiltViewModel
class CategoryProductsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val categoryId: String =
        savedStateHandle[Screen.ListProductsByCategoryScreen::categoryId.name] ?: ""
    private val categoryTitle: String =
        savedStateHandle[Screen.ListProductsByCategoryScreen::categoryTitle.name] ?: ""

    private val _state = MutableStateFlow(CategoryProductsState(categoryTitle = categoryTitle))
    val state = _state.asStateFlow()

    init {
        load()
    }

    /**
     * Loads the products of this screen's category; called again by the retry button.
     */
    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            productsRepository.getProducts()
                .onSuccess { all ->
                    _state.update {
                        it.copy(isLoading = false, products = all.filter { product -> product.category == categoryId })
                    }
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load products for category $categoryId")
                    _state.update { it.copy(isLoading = false, error = "Couldn't load products. Please try again.") }
                }
        }
    }
}
