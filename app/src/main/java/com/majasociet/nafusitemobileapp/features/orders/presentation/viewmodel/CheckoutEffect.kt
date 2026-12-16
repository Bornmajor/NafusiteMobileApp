package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

/** One-time things the checkout screen is asked to do. */
sealed interface CheckoutEffect {
    /**
     * Show a short message, such as a failure.
     *
     * @param text friendly text to show
     */
    data class ShowMessage(val text: String) : CheckoutEffect

    /**
     * The order was placed; open its detail screen.
     *
     * @param orderId id of the new order
     */
    data class OrderPlaced(val orderId: String) : CheckoutEffect
}
