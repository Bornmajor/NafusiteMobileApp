package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.cart.domain.usecase.ObserveCartLines
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.usecase.PlaceOrder
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Checkout: shows the cart, the chosen address and the totals, and places the order.
 * One order id is made per checkout attempt and kept until the order succeeds, so retrying after a
 * network failure cannot create two orders.
 */
@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val observeCartLines: ObserveCartLines,
    private val addressRepository: AddressRepository,
    private val orderRepository: OrderRepository,
    private val productsRepository: ProductsRepository,
    private val placeOrder: PlaceOrder,
) : ViewModel() {

    private val _state = MutableStateFlow(CheckoutState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<CheckoutEffect>()

    /** One-time effects for the screen. */
    val effects: Flow<CheckoutEffect> = _effects.flow

    private var attemptOrderId: String? = null
    private var loadJob: Job? = null

    init {
        load()
    }

    /** Loads again after a failure. */
    fun retry() {
        productsRepository.retryCatalog()
        load()
    }

    /** Opens the choose-address dialog. */
    fun onChangeAddress() = _state.update { it.copy(showAddressPicker = true) }

    /** Closes the choose-address dialog. */
    fun onAddressPickerDismissed() = _state.update { it.copy(showAddressPicker = false) }

    /** @param id id of the address the customer picked */
    fun onAddressSelected(id: String) =
        _state.update { it.copy(selectedAddressId = id, showAddressPicker = false) }

    /** Places the order for the current cart and address. Does nothing if it cannot be placed yet. */
    fun onPlaceOrder() {
        val current = _state.value
        val address = current.selectedAddress
        if (!current.canPlace || address == null) return
        _state.update { it.copy(isPlacing = true) }
        val orderId = attemptOrderId ?: orderRepository.newOrderId().also { attemptOrderId = it }
        viewModelScope.launch {
            placeOrder(current.lines, address, current.deliveryFee, orderId)
                .onSuccess { placed ->
                    attemptOrderId = null
                    _state.update { it.copy(isPlacing = false) }
                    _effects.send(CheckoutEffect.OrderPlaced(placed.order.id, placed.cartCleared))
                }
                .onFailure { error ->
                    _state.update { it.copy(isPlacing = false) }
                    _effects.send(CheckoutEffect.ShowMessage(error.userMessage))
                }
        }
    }

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val fee = orderRepository.getDeliveryFee().getOrElse { error ->
                _state.update { it.copy(isLoading = false, error = error.userMessage) }
                return@launch
            }
            combine(observeCartLines(), addressRepository.observeAddresses()) { lines, addresses -> lines to addresses }
                .catch { error -> _state.update { it.copy(isLoading = false, error = error.userMessage) } }
                .collect { (linesResult, addresses) ->
                    linesResult
                        .onSuccess { lines ->
                            _state.update {
                                it.copy(isLoading = false, error = null, lines = lines, addresses = addresses, deliveryFee = fee)
                            }
                        }
                        .onFailure { error -> _state.update { it.copy(isLoading = false, error = error.userMessage) } }
                }
        }
    }
}
