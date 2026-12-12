package com.majasociet.nafusitemobileapp.features.wishlist.domain.usecase

import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.model.WishlistItems
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Joins the saved product ids with the shared catalog, so a screen gets ready-to-show products that stay up
 * to date when either the wishlist or the catalog changes.
 *
 * @param wishlistRepository source of the saved ids
 * @param productsRepository source of the shared catalog
 */
class ObserveWishlistItems @Inject constructor(
    private val wishlistRepository: WishlistRepository,
    private val productsRepository: ProductsRepository,
) {
    /**
     * @return the wishlist, or a failure when the catalog cannot be loaded; a wishlist listener error ends
     * the flow with a user-facing exception
     */
    operator fun invoke(): Flow<Result<WishlistItems>> =
        combine(wishlistRepository.observeWishlist(), productsRepository.observeCatalog()) { ids, catalog ->
            catalog.map { WishlistItems(likedIds = ids, products = it.products.filter { product -> product.id in ids }) }
        }
}
