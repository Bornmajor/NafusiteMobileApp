package com.majasociet.nafusitemobileapp.features.orders.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Takes the items of a paid order out of the cart. Only what was ordered is removed: if the customer added more of
 * a product after placing the order, the extra stays in the cart, and products that were not in the order are untouched.
 */
class RemoveOrderedItemsFromCart @Inject constructor(
    private val cart: CartRepository,
) {
    /**
     * @param order the order that was just paid
     * @return failure if the cart could not be updated; the payment is not affected by it
     */
    suspend operator fun invoke(order: Order): Result<Unit> = try {
        val inCart = cart.observeCart().first()
        var result: Result<Unit> = Result.success(Unit)
        for (item in order.items) {
            val have = inCart[item.productId] ?: continue
            // A quantity of 0 or less removes the product from the cart.
            val update = cart.setQuantity(item.productId, have - item.quantity)
            if (update.isFailure) result = update
        }
        result
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
