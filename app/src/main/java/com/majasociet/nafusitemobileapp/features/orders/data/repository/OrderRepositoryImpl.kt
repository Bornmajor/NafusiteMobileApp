package com.majasociet.nafusitemobileapp.features.orders.data.repository

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.orders.data.model.OrderRemote
import com.majasociet.nafusitemobileapp.features.orders.data.model.toDomain
import com.majasociet.nafusitemobileapp.features.orders.data.model.toRemote
import com.majasociet.nafusitemobileapp.features.orders.domain.model.DeliveryConfig
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Payment
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentMethod
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.mapErrors
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import com.majasociet.nafusitemobileapp.shared.firebase.awaitOrQueue
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Temporary Firebase-direct orders, for development only: the app works out the totals and writes the order
 * itself, which a real shop must not allow. A backend will replace this class.
 *
 * Orders live at orders/{orderId} with the owner in userId; the customer's list is a query on userId.
 */
class OrderRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val currentUser: CurrentUserProvider,
) : OrderRepository {

    override fun newOrderId(): String =
        ordersRef().push().key ?: throw IllegalStateException("Could not create an order id")

    override suspend fun placeOrder(draft: OrderDraft, orderId: String): Result<Order> =
        safeCall("We couldn't place your order. Please try again.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            val now = System.currentTimeMillis()
            val order = Order(
                id = orderId,
                userId = userId,
                status = OrderStatus.PENDING_PAYMENT,
                items = draft.items,
                deliveryFee = draft.deliveryFee,
                address = draft.address,
                payment = Payment(PaymentMethod.GOOGLE_PAY, PaymentStatus.PENDING),
                createdAt = now,
                updatedAt = now,
            )
            ordersRef().child(orderId).setValue(order.toRemote()).await()
            order
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeOrders(): Flow<List<Order>> =
        currentUser.observeUserId().flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                ordersRef().orderByChild("userId").equalTo(userId).observeSnapshots().map { snapshot ->
                    snapshot.children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null
                        child.getValue(OrderRemote::class.java)?.toDomain(id)
                    }.filterNot { it.isArchived }.sortedByDescending { it.createdAt }
                }
            }
        }.mapErrors("We couldn't load your orders.")

    override fun observeOrder(orderId: String): Flow<Order?> =
        ordersRef().child(orderId).observeSnapshots()
            .map { it.getValue(OrderRemote::class.java)?.toDomain(orderId) }
            .mapErrors("We couldn't load that order.")

    override suspend fun cancel(orderId: String): Result<Unit> =
        safeCall("We couldn't cancel your order. Please try again.") {
            val ref = ordersRef().child(orderId)
            val current = ref.get().await().getValue(OrderRemote::class.java)?.toDomain(orderId)
                ?: throw UserFacingException("That order is no longer available.", ErrorKind.NotFound)
            if (!current.isCancellableByCustomer) {
                throw UserFacingException("This order can't be cancelled any more.")
            }
            ref.updateChildren(
                mapOf("status" to OrderStatus.CANCELLED.name, "updatedAt" to System.currentTimeMillis())
            ).await()
            Unit
        }

    override suspend fun archive(orderId: String): Result<WriteOutcome> =
        safeCall("We couldn't delete that order. Please try again.") {
            val ref = ordersRef().child(orderId)
            // Answers from the phone's own copy at once when offline; get() could wait on the network
            val current = ref.observeSnapshots().first().getValue(OrderRemote::class.java)?.toDomain(orderId)
                ?: throw UserFacingException("That order is no longer available.", ErrorKind.NotFound)
            when {
                current.isArchived -> WriteOutcome.SYNCED
                !current.isDeletableByCustomer -> throw UserFacingException("This order can't be deleted yet.")
                // Only a marker is written, never the order itself; the rules allow nothing else here
                else -> ref.child("archivedAt").setValue(System.currentTimeMillis()).awaitOrQueue()
            }
        }

    override fun observeDeliveryConfig(): Flow<DeliveryConfig> =
        database.reference.child("config").child("delivery").observeSnapshots()
            .map { snapshot ->
                DeliveryConfig(
                    defaultFee = (snapshot.child("fee").getValue(Int::class.java) ?: 0).coerceAtLeast(0),
                    zones = buildMap {
                        snapshot.child("zones").children.forEach { zone ->
                            val key = zone.key ?: return@forEach
                            zone.getValue(Int::class.java)?.takeIf { it >= 0 }?.let { put(key, it) }
                        }
                    },
                    freeOver = snapshot.child("freeOver").getValue(Int::class.java)?.takeIf { it > 0 },
                )
            }
            .mapErrors("We couldn't load the delivery fee.")

    private fun ordersRef(): DatabaseReference = database.reference.child("orders")
}
