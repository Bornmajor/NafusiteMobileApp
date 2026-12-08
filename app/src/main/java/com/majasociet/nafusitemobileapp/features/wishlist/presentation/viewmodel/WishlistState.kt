package com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * UI State for the wishlist.
 * @param likedIds - ids of every saved product, used to fill the hearts on product cards
 * @param products - the saved products that exist in the catalog, for the wishlist screen
 * @param isLoading true while the catalog is loading
 * @param error message to show when loading failed, null otherwise
 */
data class WishlistState(
    val isLoading: Boolean = true,
    val likedIds: Set<String> = emptySet(),
    val products: List<Product> = emptyList(),
    val error: String? = null
)
