package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.navigation.Screen
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lists the products of one category, filtered from the shared live catalog.
 * The category id and title come from the navigation arguments.
 */
@HiltViewModel
class CategoryProductsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val categoryId: String =
        savedStateHandle[Screen.CategoryProductsScreen::categoryId.name] ?: ""
    private val categoryTitle: String =
        savedStateHandle[Screen.CategoryProductsScreen::categoryTitle.name] ?: ""

    private val _state = MutableStateFlow(CategoryProductsState(categoryTitle = categoryTitle))
    val state = _state.asStateFlow()

    private var observeJob: Job? = null

    init {
        load()
    }

    /**
     * Starts listening to the catalog; called again by the retry button, which also restarts the shared listener.
     */
    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            productsRepository.observeCatalog()
                .catch { exception -> _state.update { it.copy(isLoading = false, error = exception.userMessage) } }
                .collect { result ->
                    result
                        .onSuccess { catalog ->
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    error = null,
                                    products = catalog.products.filter { product -> product.category == categoryId }
                                )
                            }
                        }
                        .onFailure { exception ->
                            _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                        }
                }
        }
    }

    /**
     * Retry button: restarts the shared catalog listener, then listens again.
     */
    fun retry() {
        productsRepository.retryCatalog()
        load()
    }
}
