package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

/** One-time things the order detail screen is asked to do. */
sealed interface OrderDetailEffect {
    /**
     * Show a short message.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : OrderDetailEffect
}
