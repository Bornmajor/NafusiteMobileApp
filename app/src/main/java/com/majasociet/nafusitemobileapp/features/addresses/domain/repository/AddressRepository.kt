package com.majasociet.nafusitemobileapp.features.addresses.domain.repository

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import kotlinx.coroutines.flow.Flow

/**
 * The result of saving an address.
 *
 * @param id id of the saved address
 * @param outcome whether the server confirmed it or it waits to sync
 */
data class SavedAddress(val id: String, val outcome: WriteOutcome)

/** The signed-in customer's saved delivery addresses. Works offline: reads come from the phone and edits queue. */
interface AddressRepository {

    /**
     * The saved addresses, default first and then oldest first. Updates live, and is empty when signed out.
     * The flow fails with a [com.majasociet.nafusitemobileapp.shared.errors.UserFacingException] if loading fails.
     */
    fun observeAddresses(): Flow<List<Address>>

    /**
     * Reads one saved address, for the edit form.
     *
     * @param id id of the address
     * @return the address, or a failure if it no longer exists
     */
    suspend fun getAddress(id: String): Result<Address>

    /**
     * Adds a new address ([id] null) or changes an existing one. The first address saved becomes the default.
     * The phone is stored normalised to +254.
     *
     * @param input what the customer typed
     * @param id id of the address to change, or null to add one
     * @return the id of the saved address and whether the server confirmed it or it is queued while offline, or a
     * failure if the phone or county is invalid, the limit of addresses is reached or saving fails
     */
    suspend fun save(input: AddressInput, id: String? = null): Result<SavedAddress>

    /**
     * Deletes an address. If it was the default, the oldest remaining address becomes the default.
     *
     * @param id id of the address to delete
     * @return whether the server confirmed it or it is queued while offline
     */
    suspend fun delete(id: String): Result<WriteOutcome>

    /**
     * Makes one address the default and clears the flag on all others in a single write.
     *
     * @param id id of the address to make default
     * @return whether the server confirmed it or it is queued while offline
     */
    suspend fun setDefault(id: String): Result<WriteOutcome>
}
