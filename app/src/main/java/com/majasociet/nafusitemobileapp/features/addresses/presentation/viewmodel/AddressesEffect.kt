package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

/** One-time things the address list asks its screen to do. */
sealed interface AddressesEffect {
    /**
     * Show a short message, such as a failure.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : AddressesEffect
}
