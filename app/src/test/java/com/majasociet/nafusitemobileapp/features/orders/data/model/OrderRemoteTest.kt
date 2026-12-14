package com.majasociet.nafusitemobileapp.features.orders.data.model

import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderRemoteTest {

    @Test
    fun `order survives a round trip to the remote shape`() {
        val order = sampleOrder(OrderStatus.PAID)

        val back = order.toRemote().toDomain(order.id)

        assertEquals(order.copy(address = order.address.copy(id = "")), back)
    }

    @Test
    fun `remote stores status as text and saves totals`() {
        val remote = sampleOrder(OrderStatus.OUT_FOR_DELIVERY).toRemote()

        assertEquals("OUT_FOR_DELIVERY", remote.status)
        assertEquals(6200, remote.subtotal)
        assertEquals(6500, remote.total)
    }

    @Test
    fun `unknown status text becomes unknown instead of failing`() {
        val remote = sampleOrder().toRemote().copy(status = "SOMETHING_NEW")

        assertEquals(OrderStatus.UNKNOWN, remote.toDomain("o1").status)
    }

    @Test
    fun `missing payment values fall back safely`() {
        val payment = PaymentRemote().toDomain()

        assertEquals(PaymentStatus.PENDING, payment.status)
    }

    @Test
    fun `an order placed before counties still shows its town and street`() {
        val old = sampleOrder().toRemote().let { it.copy(address = it.address.copy(county = "", area = "", additionalInfo = "", town = "Nairobi", street = "Moi Avenue")) }

        val address = old.toDomain("o1").address

        assertEquals("Nairobi", address.area)
        assertEquals("Moi Avenue", address.additionalInfo)
    }

    @Test
    fun `the deleted marker survives a round trip and is absent otherwise`() {
        val deleted = sampleOrder(OrderStatus.DELIVERED).copy(archivedAt = 9L)

        assertEquals(9L, deleted.toRemote().archivedAt)
        assertEquals(9L, deleted.toRemote().toDomain("o1").archivedAt)
        assertEquals(null, sampleOrder().toRemote().archivedAt)
    }

}
