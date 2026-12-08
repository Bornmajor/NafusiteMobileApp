package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Lists every product category.
 */
@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CategoriesState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    /**
     * Loads the categories; called again by the retry button.
     */
    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            productsRepository.getCategories()
                .onSuccess { categories ->
                    _state.update { it.copy(isLoading = false, categories = categories) }
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load categories")
                    _state.update { it.copy(isLoading = false, error = "Couldn't load categories. Please try again.") }
                }
        }
    }
}
