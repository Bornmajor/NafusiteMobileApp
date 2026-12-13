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

/** Shown when a change is saved on the phone and waits for the connection. */
const val SAVED_OFFLINE_MESSAGE = "Saved. It will sync when you're back online."
