package com.majasociet.nafusitemobileapp.features.wishlist.data.repository

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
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
 * Stores the wishlist at users/{uid}/wishlist/{productId} = true in the Realtime Database.
 */
class WishlistRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val currentUser: CurrentUserProvider,
) : WishlistRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeWishlist(): Flow<Set<String>> =
        currentUser.observeUserId().flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptySet())
            } else {
                wishlistRef(userId).observeSnapshots().map { snapshot ->
                    snapshot.children.mapNotNull { it.key }.toSet()
                }
            }
        }.mapErrors("We couldn't load your wishlist.")

    override suspend fun setWishlisted(productId: String, wishlisted: Boolean): Result<Unit> =
        safeCall("We couldn't update your wishlist. Please try again.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            val item = wishlistRef(userId).child(productId)
            if (wishlisted) item.setValue(true).await() else item.removeValue().await()
            Unit
        }

    /**
     * Database location of a user's wishlist.
     *
     * @param userId id of the signed-in user
     */
    private fun wishlistRef(userId: String): DatabaseReference =
        database.reference.child("users").child(userId).child("wishlist")
}
