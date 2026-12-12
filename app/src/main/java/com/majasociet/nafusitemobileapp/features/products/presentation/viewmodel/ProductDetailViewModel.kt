package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.errors.toUserMessage
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.carts.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.carts.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Loads one product by the id passed through navigation.
 */
@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productsRepository: ProductsRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val productId: String =
        savedStateHandle[Screen.ProductDetailScreen::productId.name] ?: ""

    private val _state = MutableStateFlow(ProductDetailState())
    val state = _state.asStateFlow()

    // Short messages for the UI to show as toasts
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
        observeCart()
    }

    /** Adds [quantity] more of this product to the cart, up to the maximum. */
    fun addToCart(quantity: Int = 1) {
        val current = _state.value.quantityInCart
        if (current >= MAX_CART_QUANTITY) {
            _messages.tryEmit("You've reached the limit for this item.")
            return
        }
        val target = (current + quantity.coerceAtLeast(1)).coerceAtMost(MAX_CART_QUANTITY)
        viewModelScope.launch {
            cartRepository.setQuantity(productId, target)
                .onSuccess { _messages.emit("Added to cart") }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to add $productId to the cart")
                    _messages.emit(exception.toUserMessage("Couldn't add to your cart."))
                }
        }
    }

    /**
     * Keeps [ProductDetailState.quantityInCart] in step with the cart.
     */
    private fun observeCart() {
        viewModelScope.launch {
            cartRepository.observeCart()
                .catch { Timber.e(it, "Cart listener failed") }
                .collect { cart ->
                    _state.update { it.copy(quantityInCart = cart[productId] ?: 0) }
                }
        }
    }

    /**
     * Loads the product from navigation; called again by the retry button.
     */
    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            productsRepository.getProductById(productId)
                .onSuccess { product ->
                    _state.update { it.copy(isLoading = false, product = product) }
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load product $productId")
                    val message = if (exception is NoSuchElementException) {
                        "This product is no longer available."
                    } else {
                        "Couldn't load this product. Please try again."
                    }
                    _state.update { it.copy(isLoading = false, error = message) }
                }
        }
    }
}
