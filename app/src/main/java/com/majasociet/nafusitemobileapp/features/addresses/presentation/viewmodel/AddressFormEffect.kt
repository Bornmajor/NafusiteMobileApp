package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

/** One-time things the address form asks its screen to do. */
sealed interface AddressFormEffect {
    /**
     * The address was saved; the screen goes back.
     *
     * @param addressId id of the saved address, so a caller such as checkout can select it
     * @param queued true when the phone is offline and the address will sync later
     */
    data class Saved(val addressId: String, val queued: Boolean = false) : AddressFormEffect

    /**
     * Show a short message, such as a failure.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : AddressFormEffect
}
