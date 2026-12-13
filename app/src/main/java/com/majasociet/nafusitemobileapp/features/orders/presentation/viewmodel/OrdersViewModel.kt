package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Shows the customer's order history. It updates live when an order changes. */
@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: OrderRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OrdersState())
    val state = _state.asStateFlow()

    private var job: Job? = null

    init {
        observe()
    }

    /** Loads again after a failure. */
    fun retry() = observe()

    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        job?.cancel()
        job = viewModelScope.launch {
            repository.observeOrders()
                .catch { error -> _state.update { it.copy(isLoading = false, error = error.userMessage) } }
                .collect { orders -> _state.update { it.copy(isLoading = false, error = null, orders = orders) } }
        }
    }
}
