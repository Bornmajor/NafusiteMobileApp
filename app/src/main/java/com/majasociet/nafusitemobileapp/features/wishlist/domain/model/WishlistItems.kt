package com.majasociet.nafusitemobileapp.features.wishlist.domain.model

import com.majasociet.nafusitemobileapp.features.products.domain.model.Product

/**
 * What the wishlist looks like right now.
 *
 * @param likedIds ids of every saved product, used to fill the hearts on product cards
 * @param products the saved products that still exist in the catalog, in catalog order
 */
data class WishlistItems(
    val likedIds: Set<String>,
    val products: List<Product>,
)
