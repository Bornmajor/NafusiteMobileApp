package com.majasociet.nafusitemobileapp.features.orders.domain.model

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderDraftTest {

    private fun line(id: String, price: Int, qty: Int) =
        CartLine(Product(id = id, name = "Item $id", price = price, imageUrl = "img$id"), qty)

    @Test
    fun `builds items from the cart and totals them`() {
        val draft = OrderDraft.fromCart(listOf(line("1", 2500, 2), line("2", 1200, 1)), sampleAddress(), 300).getOrThrow()

        assertEquals(2, draft.items.size)
        assertEquals(OrderItem("1", "Item 1", "img1", 2500, 2), draft.items[0])
        assertEquals(6200, draft.subtotal)
        assertEquals(6500, draft.total)
    }

    @Test
    fun `empty cart fails`() {
        assertTrue(OrderDraft.fromCart(emptyList(), sampleAddress(), 300).exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `quantity below one fails`() {
        assertTrue(OrderDraft.fromCart(listOf(line("1", 100, 0)), sampleAddress(), 0).isFailure)
    }

    @Test
    fun `negative price fails`() {
        assertTrue(OrderDraft.fromCart(listOf(line("1", -5, 1)), sampleAddress(), 0).isFailure)
    }

    @Test
    fun `negative fee fails and zero fee is fine`() {
        assertTrue(OrderDraft.fromCart(listOf(line("1", 100, 1)), sampleAddress(), -1).isFailure)
        assertTrue(OrderDraft.fromCart(listOf(line("1", 100, 1)), sampleAddress(), 0).isSuccess)
    }
}
