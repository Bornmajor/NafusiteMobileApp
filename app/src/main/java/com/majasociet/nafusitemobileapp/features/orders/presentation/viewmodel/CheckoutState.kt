package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address

/**
 * UI state of the checkout screen.
 *
 * @param isLoading true until the cart, addresses and delivery fee have loaded
 * @param error message when loading failed, null otherwise
 * @param lines the cart lines being ordered
 * @param addresses saved delivery addresses, default first
 * @param selectedAddressId the address the customer picked, or null to use the default
 * @param deliveryFee flat delivery fee in whole shillings
 * @param isPlacing true while the order is being placed
 * @param showAddressPicker true while the choose-address dialog is open
 */
data class CheckoutState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val lines: List<CartLine> = emptyList(),
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: String? = null,
    val deliveryFee: Int = 0,
    val isPlacing: Boolean = false,
    val showAddressPicker: Boolean = false,
) {
    /** The picked address, else the default one, else the first saved one; null when there are none. */
    val selectedAddress: Address?
        get() = addresses.firstOrNull { it.id == selectedAddressId }
            ?: addresses.firstOrNull { it.isDefault }
            ?: addresses.firstOrNull()

    val subtotal: Int get() = lines.sumOf { it.subtotal }
    val total: Int get() = subtotal + deliveryFee
    val itemCount: Int get() = lines.sumOf { it.quantity }

    /** True when an order can be placed now. */
    val canPlace: Boolean
        get() = !isLoading && error == null && !isPlacing && lines.isNotEmpty() && selectedAddress?.isComplete == true
}
