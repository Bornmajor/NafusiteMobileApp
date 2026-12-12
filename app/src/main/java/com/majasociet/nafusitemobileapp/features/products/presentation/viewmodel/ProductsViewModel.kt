package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Shows the shop's categories and products on the home screen, straight from the shared live catalog.
 */
@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val productsRepository: ProductsRepository
): ViewModel() {

    private val _state = MutableStateFlow(ProductsState())
    val state = _state.asStateFlow()

    private var observeJob: Job? = null

    init {
        observe()
    }

    /**
     * Tries again after a failure: restarts the shared catalog listener and this screen's collection.
     */
    fun retry() {
        productsRepository.retryCatalog()
        observe()
    }

    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            productsRepository.observeCatalog()
                .catch { exception ->
                    Timber.e(exception, "Catalog flow failed")
                    _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                }
                .collect { result ->
                    result
                        .onSuccess { catalog ->
                            _state.update {
                                it.copy(isLoading = false, error = null, categories = catalog.categories, products = catalog.products)
                            }
                        }
                        .onFailure { exception ->
                            _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                        }
                }
        }
    }
}
