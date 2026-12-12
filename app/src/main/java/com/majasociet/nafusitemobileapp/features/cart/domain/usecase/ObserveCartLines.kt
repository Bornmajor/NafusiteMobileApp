package com.majasociet.nafusitemobileapp.features.cart.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Joins the cart quantities with the shared catalog, so a screen gets ready-to-show lines that stay up to
 * date when either the cart or the catalog changes. Products that no longer exist are skipped.
 *
 * @param cartRepository source of product ids and quantities
 * @param productsRepository source of the shared catalog
 */
class ObserveCartLines @Inject constructor(
    private val cartRepository: CartRepository,
    private val productsRepository: ProductsRepository,
) {
    /**
     * @return the cart lines in catalog order, or a failure when the catalog cannot be loaded; a cart listener
     * error ends the flow with a user-facing exception
     */
    operator fun invoke(): Flow<Result<List<CartLine>>> =
        combine(cartRepository.observeCart(), productsRepository.observeCatalog()) { quantities, catalog ->
            catalog.map { current ->
                current.products.mapNotNull { product ->
                    quantities[product.id]?.let { CartLine(product, it) }
                }
            }
        }
}
