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
import javax.inject.Inject

/**
 * Lists every product category, from the shared live catalog.
 */
@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CategoriesState())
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
                            _state.update { it.copy(isLoading = false, error = null, categories = catalog.categories) }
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
