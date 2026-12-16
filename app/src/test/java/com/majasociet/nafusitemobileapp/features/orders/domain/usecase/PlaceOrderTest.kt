package com.majasociet.nafusitemobileapp.features.orders.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaceOrderTest {

    private val orders: OrderRepository = mockk()
    private val products: ProductsRepository = mockk()
    private val placeOrder = PlaceOrder(orders, products)

    private val ring = Product(id = "1", name = "Ring", price = 2500)
    private val lines = listOf(CartLine(ring, 2))

    @Before
    fun setUp() {
        coEvery { products.getProductById("1") } returns Result.success(ring)
        coEvery { orders.placeOrder(any(), "o1") } returns Result.success(sampleOrder())
    }

    @Test
    fun `places the order from the cart as pending payment`() = runTest {
        val result = placeOrder(lines, sampleAddress(), 300, "o1")

        assertEquals("o1", result.getOrThrow().id)
        coVerify(exactly = 1) {
            orders.placeOrder(match<OrderDraft> { it.subtotal == 5000 && it.deliveryFee == 300 }, "o1")
        }
    }

    @Test
    fun `an empty cart fails without placing anything`() = runTest {
        val result = placeOrder(emptyList(), sampleAddress(), 0, "o1")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { orders.placeOrder(any(), any()) }
    }

    @Test
    fun `a changed price stops the order`() = runTest {
        coEvery { products.getProductById("1") } returns Result.success(ring.copy(price = 3000))

        val result = placeOrder(lines, sampleAddress(), 0, "o1")

        assertEquals("Some prices have changed. Please review your order.", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { orders.placeOrder(any(), any()) }
    }

    @Test
    fun `a product that cannot be read stops the order`() = runTest {
        coEvery { products.getProductById("1") } returns Result.failure(UserFacingException("Gone"))

        assertEquals("Gone", placeOrder(lines, sampleAddress(), 0, "o1").exceptionOrNull()?.message)
        coVerify(exactly = 0) { orders.placeOrder(any(), any()) }
    }

    @Test
    fun `a failed order write is returned`() = runTest {
        coEvery { orders.placeOrder(any(), any()) } returns Result.failure(UserFacingException("No connection"))

        assertEquals("No connection", placeOrder(lines, sampleAddress(), 0, "o1").exceptionOrNull()?.message)
    }
}
