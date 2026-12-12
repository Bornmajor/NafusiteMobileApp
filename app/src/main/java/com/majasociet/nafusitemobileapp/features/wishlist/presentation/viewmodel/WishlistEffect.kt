package com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel

/** One-time things the wishlist ViewModel asks a screen to do. */
sealed interface WishlistEffect {
    /**
     * Show a short message, such as "Please sign in to continue."
     *
     * @param text friendly message to show
     */
    data class ShowMessage(val text: String) : WishlistEffect
}
