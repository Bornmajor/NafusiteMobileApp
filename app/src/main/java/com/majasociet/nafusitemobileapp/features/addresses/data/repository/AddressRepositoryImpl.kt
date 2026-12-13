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
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import com.majasociet.nafusitemobileapp.shared.firebase.awaitOrQueue
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.flow.first
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.SavedAddress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
            // Answers from the phone's copy at once when offline; get() could wait on the network
            val stored = addressesRef(userId).child(id).observeSnapshots().first()
            val remote = stored.getValue(SavedAddressRemote::class.java)
                ?: throw UserFacingException("That address is no longer available.", ErrorKind.NotFound)
            remote.toDomain(id)
        }

    override suspend fun save(input: AddressInput, id: String?): Result<SavedAddress> {
        var savedId: String? = null
        return write("We couldn't save your address. Please try again.") { ref, existing ->
            val newId = ref.push().key ?: throw IllegalStateException("No key for new address")
            savedId = id ?: newId
            AddressUpdates.forSave(existing, id, newId, input, System.currentTimeMillis())
        }.map { SavedAddress(checkNotNull(savedId), it) }
    }

    override suspend fun delete(id: String): Result<WriteOutcome> =
        write("We couldn't delete that address. Please try again.") { _, existing ->
            AddressUpdates.forDelete(existing, id)
        }

    override suspend fun setDefault(id: String): Result<WriteOutcome> =
        write("We couldn't change your default address. Please try again.") { _, existing ->
            AddressUpdates.forSetDefault(existing, id)
        }

    /**
     * Reads the current addresses, plans the change and writes it in one go. Offline, the change is applied on the
     * phone straight away and reported as queued instead of waiting for the server.
     *
     * @param fallback friendly message if the write fails
     * @param plan builds the multi-path update from the current addresses
     */
    private suspend fun write(
        fallback: String,
        plan: (DatabaseReference, List<StoredAddress>) -> Result<Map<String, Any?>>,
    ): Result<WriteOutcome> = safeCall(fallback) {
        val userId = currentUser.currentUserId() ?: throw NotSignedInException()
        val ref = addressesRef(userId)
        // The first value of the listener comes from the phone's own copy at once, even offline; get() could wait
        // on the network
        val existing = ref.observeSnapshots().first().toStored()
        val updates = plan(ref, existing).getOrThrow()
        if (updates.isEmpty()) WriteOutcome.SYNCED else ref.updateChildren(updates).awaitOrQueue()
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
