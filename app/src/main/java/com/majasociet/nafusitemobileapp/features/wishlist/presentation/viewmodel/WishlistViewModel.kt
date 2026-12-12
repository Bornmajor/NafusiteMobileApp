package com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.usecase.ObserveWishlistItems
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
 * Shows the saved products for the wishlist screen and keeps the saved ids for the hearts on product cards.
 * Both come from [ObserveWishlistItems], which joins the wishlist with the shared catalog, so they update live.
 */
@HiltViewModel
class WishlistViewModel @Inject constructor(
    private val wishlistRepository: WishlistRepository,
    private val productsRepository: ProductsRepository,
    private val observeWishlistItems: ObserveWishlistItems,
) : ViewModel() {

    private val _state = MutableStateFlow(WishlistState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<WishlistEffect>()

    /** One-time effects for the screen, such as a toast. */
    val effects: Flow<WishlistEffect> = _effects.flow

    private var observeJob: Job? = null

    init {
        observe()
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
                    _effects.send(WishlistEffect.ShowMessage(exception.userMessage))
                }
        }
    }

    /**
     * Tries again after a failure: restarts the shared catalog listener and this screen's collection.
     */
    fun retry() {
        productsRepository.retryCatalog()
        observe()
    }

    /**
     * Collects the wishlist items and mirrors them into the state.
     */
    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeWishlistItems()
                .catch { exception ->
                    _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                }
                .collect { result ->
                    result
                        .onSuccess { items ->
                            _state.update {
                                it.copy(isLoading = false, error = null, likedIds = items.likedIds, products = items.products)
                            }
                        }
                        .onFailure { exception ->
                            _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                        }
                }
        }
    }
}
