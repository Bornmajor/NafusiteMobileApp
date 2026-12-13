package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

/** One-time things the address form asks its screen to do. */
sealed interface AddressFormEffect {
    /** The address was saved; the screen goes back to the list. */
    data object Saved : AddressFormEffect

    /**
     * Show a short message, such as a failure.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : AddressFormEffect
}
