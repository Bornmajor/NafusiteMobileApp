package com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.cart.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.cart.domain.usecase.ObserveCartLines
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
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
import timber.log.Timber
import javax.inject.Inject

/**
 * Shows the cart lines and changes quantities. The lines come from [ObserveCartLines], which joins the cart
 * with the shared catalog, so they update live.
 */
@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val productsRepository: ProductsRepository,
    private val observeCartLines: ObserveCartLines,
) : ViewModel() {

    private val _state = MutableStateFlow(CartState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<CartEffect>()

    /** One-time effects for the screen, such as a toast. */
    val effects: Flow<CartEffect> = _effects.flow

    private var observeJob: Job? = null

    init {
        observe()
    }

    /** Adds [delta] (can be negative) to a product's quantity; going to 0 removes it. */
    fun changeQuantity(productId: String, delta: Int) {
        val current = _state.value.lines.firstOrNull { it.product.id == productId }?.quantity ?: 0
        val target = (current + delta).coerceIn(0, MAX_CART_QUANTITY)
        if (target == current) return
        setQuantity(productId, target)
    }

    /**
     * Removes a product from the cart.
     *
     * @param productId id of the product to remove
     */
    fun remove(productId: String) = setQuantity(productId, 0)

    /**
     * Tries again after a failure: restarts the shared catalog listener and this screen's collection.
     */
    fun retry() {
        productsRepository.retryCatalog()
        observe()
    }

    /**
     * Writes a quantity to the repository and reports a failure as a message.
     *
     * @param productId id of the product
     * @param quantity new quantity, 0 removes the product
     */
    private fun setQuantity(productId: String, quantity: Int) {
        viewModelScope.launch {
            cartRepository.setQuantity(productId, quantity)
                .onFailure { exception ->
                    Timber.e(exception, "Failed to update the cart")
                    _effects.send(CartEffect.ShowMessage(exception.userMessage))
                }
        }
    }

    /**
     * Collects the cart lines and mirrors them into the state.
     */
    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeCartLines()
                .catch { exception ->
                    _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                }
                .collect { result ->
                    result
                        .onSuccess { lines ->
                            _state.update { it.copy(isLoading = false, error = null, lines = lines) }
                        }
                        .onFailure { exception ->
                            _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                        }
                }
        }
    }
}
