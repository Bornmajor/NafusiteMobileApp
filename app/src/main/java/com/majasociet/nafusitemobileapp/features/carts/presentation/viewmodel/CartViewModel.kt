package com.majasociet.nafusitemobileapp.features.carts.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.carts.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.carts.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.carts.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
 * Keeps the cart in sync with the database and joins it with the catalog to build the cart lines.
 */
@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CartState())
    val state = _state.asStateFlow()

    // Short messages for the UI to show as toasts
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var catalog: List<Product> = emptyList()
    private var quantities: Map<String, Int> = emptyMap()
    private var listenJob: Job? = null

    init {
        loadCatalog()
    }

    /** Adds [delta] (can be negative) to a product's quantity; going to 0 removes it. */
    fun changeQuantity(productId: String, delta: Int) {
        val current = quantities[productId] ?: 0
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
     * Loads the catalog needed to turn cart ids into products; called again by the retry button.
     */
    fun loadCatalog() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeCart()
        viewModelScope.launch {
            productsRepository.getProducts()
                .onSuccess { products ->
                    catalog = products
                    _state.update { it.copy(isLoading = false, lines = buildLines()) }
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load products for the cart")
                    _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                }
        }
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
                    _messages.emit(exception.userMessage)
                }
        }
    }

    /**
     * Listens to the cart and rebuilds the lines whenever it changes.
     */
    private fun observeCart() {
        // Restart the listener: a failed Firebase listener ends and would otherwise stay dead
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            cartRepository.observeCart()
                .catch { exception ->
                    _state.update { it.copy(error = exception.userMessage) }
                }
                .collect { map ->
                    quantities = map
                    _state.update { it.copy(lines = buildLines()) }
                }
        }
    }

    /**
     * Joins the cart quantities with the catalog, skipping products that no longer exist.
     *
     * @return cart lines in catalog order
     */
    private fun buildLines(): List<CartLine> =
        catalog.mapNotNull { product ->
            quantities[product.id]?.let { CartLine(product, it) }
        }
}
