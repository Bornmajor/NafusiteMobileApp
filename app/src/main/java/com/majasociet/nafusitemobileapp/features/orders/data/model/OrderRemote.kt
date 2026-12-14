package com.majasociet.nafusitemobileapp.features.orders.data.model

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderItem
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Payment
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentMethod
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentStatus

/**
 * Firebase Realtime Database shapes of an order. Defaults and no-arg constructors let Firebase
 * build them by reflection. Enums are stored as text. [subtotal] and [total] are saved so they
 * can be read in the console and checked by a backend; the domain recomputes them from the items.
 */
data class OrderRemote(
    val userId: String = "",
    val status: String = "",
    val items: List<OrderItemRemote> = emptyList(),
    val subtotal: Int = 0,
    val deliveryFee: Int = 0,
    val total: Int = 0,
    val address: AddressRemote = AddressRemote(),
    val payment: PaymentRemote = PaymentRemote(),
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    /** Set when the customer deletes the order; the order itself is kept. */
    val archivedAt: Long? = null,
)

data class OrderItemRemote(
    val productId: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val unitPrice: Int = 0,
    val quantity: Int = 0,
)

data class AddressRemote(
    val label: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val county: String = "",
    val area: String = "",
    val additionalInfo: String = "",
    /** Only read, for orders placed before counties existed. */
    val town: String? = null,
    val street: String? = null,
)

data class PaymentRemote(
    val method: String = "",
    val status: String = "",
    val reference: String? = null,
)

/** Maps the database model to the domain model, using the node key as the order id. */
fun OrderRemote.toDomain(id: String): Order = Order(
    id = id,
    userId = userId,
    status = OrderStatus.fromValue(status),
    items = items.map { it.toDomain() },
    deliveryFee = deliveryFee,
    address = address.toDomain(id = ""),
    payment = payment.toDomain(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt,
)

fun OrderItemRemote.toDomain(): OrderItem = OrderItem(productId, name, imageUrl, unitPrice, quantity)

fun AddressRemote.toDomain(id: String): Address = Address(
    id = id,
    label = label,
    recipientName = recipientName,
    phone = phone,
    county = county,
    area = area.ifBlank { town.orEmpty() },
    additionalInfo = additionalInfo.ifBlank { street.orEmpty() },
)

fun PaymentRemote.toDomain(): Payment =
    Payment(PaymentMethod.fromValue(method), PaymentStatus.fromValue(status), reference)

fun Order.toRemote(): OrderRemote = OrderRemote(
    userId = userId,
    status = status.name,
    items = items.map { OrderItemRemote(it.productId, it.name, it.imageUrl, it.unitPrice, it.quantity) },
    subtotal = subtotal,
    deliveryFee = deliveryFee,
    total = total,
    address = address.toRemote(),
    payment = PaymentRemote(payment.method.name, payment.status.name, payment.reference),
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt,
)

fun Address.toRemote(): AddressRemote = AddressRemote(label, recipientName, phone, county, area, additionalInfo)
