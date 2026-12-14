package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Shows the customer's order history, live, and lets them delete a finished order. Deleting only hides it: the order is
 * archived and the shop keeps it.
 */
@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: OrderRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OrdersState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<OrdersEffect>()

    /** One-time effects for the screen, such as a toast. */
    val effects: Flow<OrdersEffect> = _effects.flow

    private var job: Job? = null

    init {
        observe()
    }

    /** Loads again after a failure. */
    fun retry() = observe()

    /**
     * Asks the customer to confirm deleting an order. Orders still in progress cannot be deleted.
     *
     * @param order the order that was swiped
     */
    fun onDeleteRequested(order: Order) {
        if (order.isDeletableByCustomer) _state.update { it.copy(pendingDelete = order) }
    }

    /** The customer backed out of deleting. */
    fun onDeleteDismissed() = _state.update { it.copy(pendingDelete = null) }

    /** The customer confirmed: archives the order. The list updates through the live listener. */
    fun onDeleteConfirmed() {
        val order = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            repository.archive(order.id)
                .onSuccess { _effects.send(OrdersEffect.ShowMessage(orderDeletedMessage(it))) }
                .onFailure { _effects.send(OrdersEffect.ShowMessage(it.userMessage)) }
        }
    }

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
