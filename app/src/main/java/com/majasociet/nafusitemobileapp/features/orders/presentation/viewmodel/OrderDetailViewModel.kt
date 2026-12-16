package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.usecase.RemoveOrderedItemsFromCart
import com.majasociet.nafusitemobileapp.features.payments.domain.GooglePayRequests
import com.majasociet.nafusitemobileapp.features.payments.domain.repository.PaymentRepository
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
 * Shows one order live, lets the customer pay it with Google Pay, cancel it while it is unpaid and delete it once it is finished. Deleting only
 * hides the order, the shop keeps it. The id comes from the navigation argument "orderId".
 */
@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val repository: OrderRepository,
    private val paymentRepository: PaymentRepository,
    private val removeOrderedItemsFromCart: RemoveOrderedItemsFromCart,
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

    /** Google Pay said whether this phone can pay. Hides the button and shows a hint when it cannot. */
    fun onGooglePayAvailability(available: Boolean) =
        _state.update { it.copy(isGooglePayChecked = true, isGooglePayReady = available) }

    /** The customer tapped the Google Pay button: asks the screen to open the Google Pay sheet for the order total. */
    fun onPayClicked() {
        val current = _state.value
        val order = current.order
        if (!current.canPay || order == null) return
        _state.update { it.copy(isPaying = true) }
        viewModelScope.launch {
            _effects.send(OrderDetailEffect.LaunchGooglePay(GooglePayRequests.paymentDataJson(order.total)))
        }
    }

    /** The customer closed the Google Pay sheet without paying. */
    fun onGooglePayCancelled() = _state.update { it.copy(isPaying = false) }

    /** Google Pay failed before a payment was made, for example because the card could not be read. */
    fun onGooglePayFailed() {
        _state.update { it.copy(isPaying = false) }
        viewModelScope.launch { _effects.send(OrderDetailEffect.ShowMessage(PAY_FAILED_MESSAGE)) }
    }

    /**
     * Google Pay approved the card: sends the token to the server, which charges it and marks the order paid. The
     * screen then updates through the live order listener.
     *
     * @param paymentDataJson what Google Pay returned
     */
    fun onGooglePayResult(paymentDataJson: String) {
        val token = GooglePayRequests.tokenFrom(paymentDataJson)
        if (token == null) {
            onGooglePayFailed()
            return
        }
        val order = _state.value.order
        viewModelScope.launch {
            paymentRepository.payWithGooglePay(orderId, token)
                .onSuccess {
                    // The cart was left alone until now: take out what was just paid for. A failure here is not shown,
                    // the payment itself went through.
                    order?.let { removeOrderedItemsFromCart(it) }
                    _effects.send(OrderDetailEffect.ShowMessage(PAID_MESSAGE))
                }
                .onFailure { _effects.send(OrderDetailEffect.ShowMessage(it.userMessage)) }
            _state.update { it.copy(isPaying = false) }
        }
    }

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

private const val PAID_MESSAGE = "Payment received. Thank you!"
private const val PAY_FAILED_MESSAGE = "We couldn't start Google Pay. Please try again."
