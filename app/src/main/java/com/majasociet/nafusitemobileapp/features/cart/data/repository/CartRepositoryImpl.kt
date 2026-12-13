package com.majasociet.nafusitemobileapp.features.cart.data.repository

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.cart.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import com.majasociet.nafusitemobileapp.shared.errors.mapErrors
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Stores the cart at users/{uid}/cart/{productId} = quantity in the Realtime Database.
 */
class CartRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val currentUser: CurrentUserProvider,
) : CartRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCart(): Flow<Map<String, Int>> =
        currentUser.observeUserId().flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyMap())
            } else {
                cartRef(userId).observeSnapshots().map { snapshot ->
                    buildMap {
                        snapshot.children.forEach { child ->
                            val id = child.key ?: return@forEach
                            val quantity = child.getValue(Int::class.java) ?: return@forEach
                            if (quantity > 0) put(id, quantity.coerceAtMost(MAX_CART_QUANTITY))
                        }
                    }
                }
            }
        }.mapErrors("We couldn't load your cart.")

    override suspend fun setQuantity(productId: String, quantity: Int): Result<Unit> =
        safeCall("We couldn't update your cart. Please try again.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            val item = cartRef(userId).child(productId)
            if (quantity <= 0) {
                item.removeValue().await()
            } else {
                item.setValue(quantity.coerceAtMost(MAX_CART_QUANTITY)).await()
            }
            Unit
        }

    override suspend fun clear(): Result<Unit> =
        safeCall("We couldn't empty your cart.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            cartRef(userId).removeValue().await()
            Unit
        }

    /**
     * Database location of a user's cart.
     *
     * @param userId id of the signed-in user
     */
    private fun cartRef(userId: String): DatabaseReference =
        database.reference.child("users").child(userId).child("cart")
}
