package com.majasociet.nafusitemobileapp.features.carts.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.errors.toUserMessage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.carts.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.carts.domain.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Lightweight cart access for screens that only show a cart badge or add one item from a product card.
 */
@HiltViewModel
class CartQuickViewModel @Inject constructor(
    private val cartRepository: CartRepository
) : ViewModel() {

    private var quantities: Map<String, Int> = emptyMap()

    private val _count = MutableStateFlow(0)
    /** Total number of items in the cart, counting quantities. */
    val count: StateFlow<Int> = _count.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            cartRepository.observeCart()
                .catch { Timber.e(it, "Cart listener failed") }
                .collect { cart ->
                    quantities = cart
                    _count.value = cart.values.sum()
                }
        }
    }

    /** Adds one of the product to the cart. */
    fun add(productId: String) {
        val current = quantities[productId] ?: 0
        if (current >= MAX_CART_QUANTITY) {
            _messages.tryEmit("You've reached the limit for this item.")
            return
        }
        viewModelScope.launch {
            cartRepository.setQuantity(productId, current + 1)
                .onSuccess { _messages.emit("Added to cart") }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to add $productId to the cart")
                    _messages.emit(exception.toUserMessage("Couldn't add to your cart."))
                }
        }
    }
}
