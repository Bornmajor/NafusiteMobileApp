package com.majasociet.nafusitemobileapp.features.orders.domain.usecase

import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RemoveOrderedItemsFromCartTest {

    private val cart: CartRepository = mockk()
    private val remove = RemoveOrderedItemsFromCart(cart)

    // sampleOrder buys 2 of product p1 and 1 of product p2

    @Before
    fun setUp() {
        coEvery { cart.setQuantity(any(), any()) } returns Result.success(Unit)
    }

    @Test
    fun `takes out exactly what was ordered`() = runTest {
        every { cart.observeCart() } returns flowOf(mapOf("p1" to 2, "p2" to 1, "p3" to 4))

        assertTrue(remove(sampleOrder()).isSuccess)

        coVerify { cart.setQuantity("p1", 0) }
        coVerify { cart.setQuantity("p2", 0) }
        coVerify(exactly = 0) { cart.setQuantity("p3", any()) }
    }

    @Test
    fun `keeps the extra when more was added after ordering`() = runTest {
        every { cart.observeCart() } returns flowOf(mapOf("p1" to 5, "p2" to 1))

        remove(sampleOrder())

        coVerify { cart.setQuantity("p1", 3) }
    }

    @Test
    fun `leaves alone a product that is no longer in the cart`() = runTest {
        every { cart.observeCart() } returns flowOf(mapOf("p2" to 1))

        remove(sampleOrder())

        coVerify(exactly = 0) { cart.setQuantity("p1", any()) }
        coVerify { cart.setQuantity("p2", 0) }
    }

    @Test
    fun `reports a failure but still tries the other items`() = runTest {
        every { cart.observeCart() } returns flowOf(mapOf("p1" to 2, "p2" to 1))
        coEvery { cart.setQuantity("p1", any()) } returns Result.failure(UserFacingException("Nope"))

        assertTrue(remove(sampleOrder()).isFailure)

        coVerify { cart.setQuantity("p2", 0) }
    }
}
