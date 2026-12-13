package com.majasociet.nafusitemobileapp.features.addresses.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.addresses.data.model.SavedAddressRemote
import com.majasociet.nafusitemobileapp.features.addresses.data.model.toDomain
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.mapErrors
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Stores addresses at users/{uid}/addresses/{addressId}. Every change is one multi-path write planned by
 * [AddressUpdates].
 */
class AddressRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val currentUser: CurrentUserProvider,
) : AddressRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAddresses(): Flow<List<Address>> =
        currentUser.observeUserId().flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                addressesRef(userId).observeSnapshots().map { snapshot ->
                    sorted(snapshot.toStored()).map { it.remote.toDomain(it.id) }
                }
            }
        }.mapErrors("We couldn't load your addresses.")

    override suspend fun getAddress(id: String): Result<Address> =
        safeCall("We couldn't load that address.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            val stored = addressesRef(userId).child(id).get().await()
            val remote = stored.getValue(SavedAddressRemote::class.java)
                ?: throw UserFacingException("That address is no longer available.", ErrorKind.NotFound)
            remote.toDomain(id)
        }

    override suspend fun save(input: AddressInput, id: String?): Result<String> {
        var savedId: String? = null
        return write("We couldn't save your address. Please try again.") { ref, existing ->
            val newId = ref.push().key ?: throw IllegalStateException("No key for new address")
            savedId = id ?: newId
            AddressUpdates.forSave(existing, id, newId, input, System.currentTimeMillis())
        }.map { checkNotNull(savedId) }
    }

    override suspend fun delete(id: String): Result<Unit> =
        write("We couldn't delete that address. Please try again.") { _, existing ->
            AddressUpdates.forDelete(existing, id)
        }

    override suspend fun setDefault(id: String): Result<Unit> =
        write("We couldn't change your default address. Please try again.") { _, existing ->
            AddressUpdates.forSetDefault(existing, id)
        }

    /**
     * Reads the current addresses, plans the change and writes it in one go.
     *
     * @param fallback friendly message if the write fails
     * @param plan builds the multi-path update from the current addresses
     */
    private suspend fun write(
        fallback: String,
        plan: (DatabaseReference, List<StoredAddress>) -> Result<Map<String, Any?>>,
    ): Result<Unit> = safeCall(fallback) {
        val userId = currentUser.currentUserId() ?: throw NotSignedInException()
        val ref = addressesRef(userId)
        val existing = ref.get().await().toStored()
        val updates = plan(ref, existing).getOrThrow()
        if (updates.isNotEmpty()) ref.updateChildren(updates).await()
        Unit
    }

    private fun DataSnapshot.toStored(): List<StoredAddress> = children.mapNotNull { child ->
        val id = child.key ?: return@mapNotNull null
        child.getValue(SavedAddressRemote::class.java)?.let { StoredAddress(id, it) }
    }

    /** Default first, then oldest first. */
    private fun sorted(list: List<StoredAddress>): List<StoredAddress> =
        list.sortedWith(compareByDescending<StoredAddress> { it.remote.primary }.thenBy { it.remote.createdAt })

    private fun addressesRef(userId: String): DatabaseReference =
        database.reference.child("users").child(userId).child("addresses")
}
