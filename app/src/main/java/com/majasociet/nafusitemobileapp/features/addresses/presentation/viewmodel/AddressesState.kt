package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.addresses.domain.model.MAX_ADDRESSES
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address

/**
 * UI state of the address list.
 *
 * @param isLoading true until the first load finishes
 * @param addresses saved addresses, default first
 * @param error message to show when loading failed, null otherwise
 * @param pendingDelete the address waiting for the customer to confirm deleting, or null
 */
data class AddressesState(
    val isLoading: Boolean = true,
    val addresses: List<Address> = emptyList(),
    val error: String? = null,
    val pendingDelete: Address? = null,
) {
    /** False once the customer has reached the limit of saved addresses. */
    val canAdd: Boolean get() = addresses.size < MAX_ADDRESSES
}
