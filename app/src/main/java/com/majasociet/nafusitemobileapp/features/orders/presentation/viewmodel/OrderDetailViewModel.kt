package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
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
 * Shows one order live, lets the customer cancel it while it is unpaid and delete it once it is finished. Deleting only
 * hides the order, the shop keeps it. The id comes from the navigation argument "orderId".
 */
@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val repository: OrderRepository,
    private val connectivity: ConnectivityRepository,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val orderId: String = savedState["orderId"] ?: ""

    private val _state = MutableStateFlow(OrderDetailState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<OrderDetailEffect>()

    /** One-time effects for the screen. */
    val effects: Flow<OrderDetailEffect> = _effects.flow

    private var job: Job? = null

    init {
        observe()
        viewModelScope.launch {
            connectivity.observeIsOnline().collect { online -> _state.update { it.copy(isOnline = online) } }
        }
    }

    /** Loads again after a failure. */
    fun retry() = observe()

    /** Asks the customer to confirm cancelling. */
    fun onCancelRequested() = _state.update { it.copy(showCancelConfirm = true) }

    /** The customer backed out of cancelling. */
    fun onCancelDismissed() = _state.update { it.copy(showCancelConfirm = false) }

    /** The customer confirmed: cancels the order. The screen updates through the live listener. */
    fun onCancelConfirmed() {
        if (!_state.value.canCancel) return
        _state.update { it.copy(showCancelConfirm = false, isCancelling = true) }
        viewModelScope.launch {
            repository.cancel(orderId)
                .onSuccess { _effects.send(OrderDetailEffect.ShowMessage("Order cancelled")) }
                .onFailure { _effects.send(OrderDetailEffect.ShowMessage(it.userMessage)) }
            _state.update { it.copy(isCancelling = false) }
        }
    }

    /** Asks the customer to confirm deleting. */
    fun onDeleteRequested() = _state.update { it.copy(showDeleteConfirm = true) }

    /** The customer backed out of deleting. */
    fun onDeleteDismissed() = _state.update { it.copy(showDeleteConfirm = false) }

    /** The customer confirmed: archives the order and leaves the screen. */
    fun onDeleteConfirmed() {
        if (!_state.value.canDelete) return
        _state.update { it.copy(showDeleteConfirm = false, isDeleting = true) }
        viewModelScope.launch {
            repository.archive(orderId)
                .onSuccess { _effects.send(OrderDetailEffect.Deleted(orderDeletedMessage(it))) }
                .onFailure { _effects.send(OrderDetailEffect.ShowMessage(it.userMessage)) }
            _state.update { it.copy(isDeleting = false) }
        }
    }

    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        job?.cancel()
        job = viewModelScope.launch {
            repository.observeOrder(orderId)
                .catch { error -> _state.update { it.copy(isLoading = false, error = error.userMessage) } }
                .collect { order ->
                    _state.update { it.copy(isLoading = false, error = null, order = order, notFound = order == null) }
                }
        }
    }
}
