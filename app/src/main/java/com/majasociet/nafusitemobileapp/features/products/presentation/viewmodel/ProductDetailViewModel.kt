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
 * Loads one product by the id passed through navigation.
 */
@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val productId: String =
        savedStateHandle[Screen.ProductDetailScreen::productId.name] ?: ""

    private val _state = MutableStateFlow(ProductDetailState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            productsRepository.getProductById(productId)
                .onSuccess { product ->
                    _state.update { it.copy(isLoading = false, product = product) }
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load product $productId")
                    val message = if (exception is NoSuchElementException) {
                        "This product is no longer available."
                    } else {
                        "Couldn't load this product. Please try again."
                    }
                    _state.update { it.copy(isLoading = false, error = message) }
                }
        }
    }
}
