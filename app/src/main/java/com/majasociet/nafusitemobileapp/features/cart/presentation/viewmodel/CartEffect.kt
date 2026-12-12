package com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel

/** One-time things the cart ViewModels ask a screen to do. */
sealed interface CartEffect {
    /**
     * Show a short message, such as "Added to cart".
     *
     * @param text friendly message to show
     */
    data class ShowMessage(val text: String) : CartEffect
}
