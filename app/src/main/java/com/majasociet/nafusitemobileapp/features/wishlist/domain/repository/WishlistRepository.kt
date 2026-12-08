package com.majasociet.nafusitemobileapp.features.wishlist.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * The signed-in user's wishlist: the ids of the products they saved.
 */
interface WishlistRepository {
    /**
     * Emits the saved product ids now and whenever they change.
     * Emits an empty set while nobody is signed in, and follows the account when the user changes.
     */
    fun observeWishlist(): Flow<Set<String>>

    /**
     * Saves or removes a product. Fails with [com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException]
     * when nobody is signed in.
     */
    suspend fun setWishlisted(productId: String, wishlisted: Boolean): Result<Unit>
}
