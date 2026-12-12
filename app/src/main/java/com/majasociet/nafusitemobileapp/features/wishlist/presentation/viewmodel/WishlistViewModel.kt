package com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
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
 * Keeps the saved product ids in sync with the database and turns them into products for the wishlist screen.
 * Screens that show product cards also use it to fill and toggle the hearts.
 */
@HiltViewModel
class WishlistViewModel @Inject constructor(
    private val wishlistRepository: WishlistRepository,
    private val productsRepository: ProductsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(WishlistState())
    val state = _state.asStateFlow()

    // Short messages for the UI to show as toasts, such as "Please sign in to continue."
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var catalog: List<Product> = emptyList()
    private var listenJob: Job? = null

    init {
        loadCatalog()
    }

    /**
     * Saves the product when it is not wishlisted, or removes it when it is.
     *
     * @param productId id of the product whose heart was tapped
     */
    fun toggle(productId: String) {
        val wishlisted = productId !in _state.value.likedIds
        viewModelScope.launch {
            wishlistRepository.setWishlisted(productId, wishlisted)
                .onFailure { exception ->
                    Timber.e(exception, "Failed to update the wishlist")
                    _messages.emit(exception.userMessage)
                }
        }
    }

    /**
     * Loads the catalog used to turn saved ids into products; called again by the retry button.
     */
    fun loadCatalog() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeWishlist()
        viewModelScope.launch {
            productsRepository.getProducts()
                .onSuccess { products ->
                    catalog = products
                    _state.update { it.copy(isLoading = false, products = savedProducts(it.likedIds)) }
                }
                .onFailure { exception ->
                    Timber.e(exception, "Failed to load products for the wishlist")
                    _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                }
        }
    }

    /**
     * Listens to the wishlist and updates the saved ids and products when it changes.
     */
    private fun observeWishlist() {
        // Restart the listener: a failed Firebase listener ends and would otherwise stay dead
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            wishlistRepository.observeWishlist()
                .catch { exception ->
                    _state.update { it.copy(error = exception.userMessage) }
                }
                .collect { ids ->
                    _state.update { it.copy(likedIds = ids, products = savedProducts(ids)) }
                }
        }
    }

    private fun savedProducts(ids: Set<String>): List<Product> = catalog.filter { it.id in ids }
}
