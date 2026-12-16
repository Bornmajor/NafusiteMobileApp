package com.majasociet.nafusitemobileapp.features.orders.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import javax.inject.Inject

/**
 * Turns the cart into an order: checks the prices are still current and places the order as pending payment.
 * The cart is left as it is. Its items are removed only once the order has been paid, see [RemoveOrderedItemsFromCart],
 * so nothing changes on the cart screen while the customer is still paying.
 */
class PlaceOrder @Inject constructor(
    private val orders: OrderRepository,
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
    ): Result<Order> {
        val draft = OrderDraft.fromCart(lines, address, deliveryFee)
            .getOrElse { return Result.failure(UserFacingException(it.message ?: "We couldn't prepare your order.")) }

        lines.forEach { line ->
            val current = products.getProductById(line.product.id).getOrElse { return Result.failure(it) }
            if (current.price != line.product.price) {
                return Result.failure(UserFacingException("Some prices have changed. Please review your order."))
            }
        }

        return orders.placeOrder(draft, orderId)
    }
}
