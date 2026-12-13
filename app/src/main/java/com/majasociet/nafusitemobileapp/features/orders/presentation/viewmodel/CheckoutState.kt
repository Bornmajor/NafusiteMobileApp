package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.model.DeliveryConfig

/**
 * UI state shared by the two checkout steps, delivery location and review.
 *
 * @param isLoading true until the cart, addresses and delivery settings have loaded
 * @param error message when loading failed, null otherwise
 * @param lines the cart lines being ordered
 * @param addresses saved delivery addresses, default first
 * @param selectedAddressId the address the customer picked, or null to use the default
 * @param deliveryConfig the store's delivery fee settings
 * @param isPlacing true while the order is being placed
 * @param isOnline false while the phone cannot reach the server; an order cannot be placed then, because prices
 * shown from the phone's copy could be out of date
 */
data class CheckoutState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val lines: List<CartLine> = emptyList(),
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: String? = null,
    val deliveryConfig: DeliveryConfig = DeliveryConfig(),
    val isPlacing: Boolean = false,
    val isOnline: Boolean = true,
) {
    /** The picked address, else the default one, else the first saved one; null when there are none. */
    val selectedAddress: Address?
        get() = addresses.firstOrNull { it.id == selectedAddressId }
            ?: addresses.firstOrNull { it.isDefault }
            ?: addresses.firstOrNull()

    val subtotal: Int get() = lines.sumOf { it.subtotal }
    val itemCount: Int get() = lines.sumOf { it.quantity }

    /** Delivery fee for the selected county; the default fee until an address is chosen. */
    val deliveryFee: Int get() = deliveryConfig.feeFor(selectedAddress?.county, subtotal)
    val total: Int get() = subtotal + deliveryFee

    /** How much more to spend for free delivery, or null when there is no such offer or it is reached. */
    val amountToFreeDelivery: Int? get() = deliveryConfig.amountToFreeDelivery(subtotal)

    /** True when the customer can leave the delivery location step: a complete address is selected. */
    val canContinue: Boolean
        get() = !isLoading && error == null && lines.isNotEmpty() && selectedAddress?.isComplete == true

    /** True when an order can be placed now. */
    val canPlace: Boolean get() = canContinue && !isPlacing && isOnline
}
