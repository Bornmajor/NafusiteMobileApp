package com.majasociet.nafusitemobileapp.features.orders.domain.repository

import com.majasociet.nafusitemobileapp.features.orders.domain.model.DeliveryConfig
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import kotlinx.coroutines.flow.Flow

/** The signed-in customer's orders. Failures are returned as [Result.failure] or end a flow with a user-facing error. */
interface OrderRepository {

    /** A fresh order id. Create one per checkout attempt and reuse it when retrying, so a retry cannot make two orders. */
    fun newOrderId(): String

    /**
     * Creates the order as pending payment.
     *
     * @param draft the items, address and fee to order
     * @param orderId id from [newOrderId]
     * @return the placed order, or a failure if nobody is signed in or the write fails
     */
    suspend fun placeOrder(draft: OrderDraft, orderId: String): Result<Order>

    /** The customer's orders, newest first, without the ones they deleted. Updates live, and is empty when signed out. */
    fun observeOrders(): Flow<List<Order>>

    /** One order, live. Emits null if it does not exist. */
    fun observeOrder(orderId: String): Flow<Order?>

    /**
     * Cancels an order the customer may still cancel, that is one that is not paid yet.
     *
     * @param orderId id of the order
     * @return failure if the order cannot be cancelled any more or the write fails
     */
    suspend fun cancel(orderId: String): Result<Unit>

    /**
     * Deletes a finished order from the customer's list. The order is not removed: it is marked as archived, so the
     * shop keeps its records. Offline, the change is applied on the phone and sent later.
     *
     * @param orderId id of the order
     * @return how the change was saved, or a failure if the order is not finished, does not exist or the write fails
     */
    suspend fun archive(orderId: String): Result<WriteOutcome>

    /**
     * The delivery fee settings from the store, live: a default fee, optional fees per county and an optional
     * free-delivery threshold. Missing settings give a fee of 0. The flow fails with a user-facing error if they
     * cannot be read.
     */
    fun observeDeliveryConfig(): Flow<DeliveryConfig>
}
