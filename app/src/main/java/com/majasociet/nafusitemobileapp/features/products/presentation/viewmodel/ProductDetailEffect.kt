package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

/** One-time things the product detail ViewModel asks its screen to do. */
sealed interface ProductDetailEffect {
    /**
     * Show a short message, such as "Added to cart".
     *
     * @param text friendly message to show
     */
    data class ShowMessage(val text: String) : ProductDetailEffect
}
