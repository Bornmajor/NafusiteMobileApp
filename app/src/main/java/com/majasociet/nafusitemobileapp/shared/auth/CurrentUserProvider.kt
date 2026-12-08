package com.majasociet.nafusitemobileapp.shared.auth

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * Tells the data layer who is signed in, so per-user data (cart, wishlist) can follow the account.
 */
class CurrentUserProvider @Inject constructor(
    private val auth: FirebaseAuth
) {
    /** The signed-in user's id, or null when nobody is signed in. */
    fun currentUserId(): String? = auth.currentUser?.uid

    /** Emits the signed-in user's id now and every time the user signs in or out. */
    fun observeUserId(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()
}
