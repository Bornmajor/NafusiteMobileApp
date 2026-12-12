package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.cart.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

    private val _effects = EffectChannel<ProductDetailEffect>()

    /** One-time effects for the screen, such as a toast. */
    val effects: Flow<ProductDetailEffect> = _effects.flow

    init {
        load()
        observeCart()
    }

    /** Adds [quantity] more of this product to the cart, up to the maximum. */
    fun addToCart(quantity: Int = 1) {
        val current = _state.value.quantityInCart
        if (current >= MAX_CART_QUANTITY) {
            _effects.send(ProductDetailEffect.ShowMessage("You've reached the limit for this item."))
            return
        }
        val target = (current + quantity.coerceAtLeast(1)).coerceAtMost(MAX_CART_QUANTITY)
        viewModelScope.launch {
            cartRepository.setQuantity(productId, target)
                .onSuccess { _effects.send(ProductDetailEffect.ShowMessage("Added to cart")) }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to add $productId to the cart")
                    _effects.send(ProductDetailEffect.ShowMessage(exception.userMessage))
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
