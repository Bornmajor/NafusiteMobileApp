package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

/** One-time things the Orders tab is asked to do. */
sealed interface OrdersEffect {
    /**
     * Show a short message.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : OrdersEffect
}
