package com.majasociet.nafusitemobileapp.features.addresses.domain.repository

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import kotlinx.coroutines.flow.Flow

/** The signed-in customer's saved delivery addresses. */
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
     * @return the id of the saved address, or a failure if the phone or county is invalid, the limit of addresses is
     * reached or saving fails
     */
    suspend fun save(input: AddressInput, id: String? = null): Result<String>

    /**
     * Deletes an address. If it was the default, the oldest remaining address becomes the default.
     *
     * @param id id of the address to delete
     */
    suspend fun delete(id: String): Result<Unit>

    /**
     * Makes one address the default and clears the flag on all others in a single write.
     *
     * @param id id of the address to make default
     */
    suspend fun setDefault(id: String): Result<Unit>
}
