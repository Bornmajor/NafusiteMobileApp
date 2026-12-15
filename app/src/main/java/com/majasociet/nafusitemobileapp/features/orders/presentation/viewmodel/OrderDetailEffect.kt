package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

/** One-time things the order detail screen is asked to do. */
sealed interface OrderDetailEffect {
    /**
     * Show a short message.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : OrderDetailEffect

    /**
     * The order was deleted: show the message and leave the screen.
     *
     * @param text friendly text to show
     */
    data class Deleted(val text: String) : OrderDetailEffect

    /**
     * Open the Google Pay sheet.
     *
     * @param requestJson the Google Pay payment request, built from the order total
     */
    data class LaunchGooglePay(val requestJson: String) : OrderDetailEffect
}
