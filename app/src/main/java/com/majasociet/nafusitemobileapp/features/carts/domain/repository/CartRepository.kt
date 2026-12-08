package com.majasociet.nafusitemobileapp.features.carts.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Reads and updates the signed-in user's cart. Failures are returned as [Result.failure] rather than thrown.
 */
interface CartRepository {

    /** Emits product id to quantity for the signed-in user; empty when signed out. */
    fun observeCart(): Flow<Map<String, Int>>

    /**
     * Sets how many of a product are in the cart. The quantity is clamped to the allowed range
     * and a quantity of 0 or less removes the product.
     * Fails with NotSignedInException when nobody is signed in.
     */
    suspend fun setQuantity(productId: String, quantity: Int): Result<Unit>
}
