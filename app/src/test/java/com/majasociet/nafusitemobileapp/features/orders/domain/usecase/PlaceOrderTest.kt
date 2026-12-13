package com.majasociet.nafusitemobileapp.features.orders.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleAddress
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaceOrderTest {

    private val orders: OrderRepository = mockk()
    private val cart: CartRepository = mockk()
    private val products: ProductsRepository = mockk()
    private val placeOrder = PlaceOrder(orders, cart, products)

    private val ring = Product(id = "1", name = "Ring", price = 2500)
    private val lines = listOf(CartLine(ring, 2))

    @Before
    fun setUp() {
        coEvery { products.getProductById("1") } returns Result.success(ring)
        coEvery { orders.placeOrder(any(), "o1") } returns Result.success(sampleOrder())
        coEvery { cart.clear() } returns Result.success(Unit)
    }

    @Test
    fun `places the order from the cart and then clears the cart`() = runTest {
        val result = placeOrder(lines, sampleAddress(), 300, "o1")

        assertTrue(result.getOrThrow().cartCleared)
        coVerify(exactly = 1) {
            orders.placeOrder(match<OrderDraft> { it.subtotal == 5000 && it.deliveryFee == 300 }, "o1")
        }
        coVerify(exactly = 1) { cart.clear() }
    }

    @Test
    fun `an empty cart fails without touching anything`() = runTest {
        val result = placeOrder(emptyList(), sampleAddress(), 0, "o1")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { orders.placeOrder(any(), any()) }
        coVerify(exactly = 0) { cart.clear() }
    }

    @Test
    fun `a changed price stops the order and keeps the cart`() = runTest {
        coEvery { products.getProductById("1") } returns Result.success(ring.copy(price = 3000))

        val result = placeOrder(lines, sampleAddress(), 0, "o1")

        assertEquals("Some prices have changed. Please review your order.", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { orders.placeOrder(any(), any()) }
        coVerify(exactly = 0) { cart.clear() }
    }

    @Test
    fun `a product that cannot be read stops the order`() = runTest {
        coEvery { products.getProductById("1") } returns Result.failure(UserFacingException("Gone"))

        assertEquals("Gone", placeOrder(lines, sampleAddress(), 0, "o1").exceptionOrNull()?.message)
        coVerify(exactly = 0) { orders.placeOrder(any(), any()) }
    }

    @Test
    fun `a failed order write keeps the cart`() = runTest {
        coEvery { orders.placeOrder(any(), any()) } returns Result.failure(UserFacingException("No connection"))

        val result = placeOrder(lines, sampleAddress(), 0, "o1")

        assertEquals("No connection", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { cart.clear() }
    }

    @Test
    fun `the order still succeeds when the cart cannot be cleared`() = runTest {
        coEvery { cart.clear() } returns Result.failure(UserFacingException("Nope"))

        val placed = placeOrder(lines, sampleAddress(), 0, "o1").getOrThrow()

        assertFalse(placed.cartCleared)
        assertEquals("o1", placed.order.id)
    }
}
