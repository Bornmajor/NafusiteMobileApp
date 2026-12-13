package com.majasociet.nafusitemobileapp.features.orders.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import javax.inject.Inject

/** An order that was placed, and whether the cart could be emptied afterwards. */
data class PlacedOrder(val order: Order, val cartCleared: Boolean)

/**
 * Turns the cart into an order: checks the prices are still current, places the order, then empties the cart.
 * The cart is emptied only after the order is saved, and a failure to empty it does not undo the order.
 */
class PlaceOrder @Inject constructor(
    private val orders: OrderRepository,
    private val cart: CartRepository,
    private val products: ProductsRepository,
) {
    /**
     * @param lines the cart lines the customer saw at checkout
     * @param address where to deliver
     * @param deliveryFee delivery fee in whole shillings
     * @param orderId id from [OrderRepository.newOrderId], kept across retries
     * @return the placed order, or a failure with a message that is safe to show
     */
    suspend operator fun invoke(
        lines: List<CartLine>,
        address: Address,
        deliveryFee: Int,
        orderId: String,
    ): Result<PlacedOrder> {
        val draft = OrderDraft.fromCart(lines, address, deliveryFee)
            .getOrElse { return Result.failure(UserFacingException(it.message ?: "We couldn't prepare your order.")) }

        lines.forEach { line ->
            val current = products.getProductById(line.product.id).getOrElse { return Result.failure(it) }
            if (current.price != line.product.price) {
                return Result.failure(UserFacingException("Some prices have changed. Please review your order."))
            }
        }

        val order = orders.placeOrder(draft, orderId).getOrElse { return Result.failure(it) }
        val cleared = cart.clear().isSuccess
        return Result.success(PlacedOrder(order, cleared))
    }
}
