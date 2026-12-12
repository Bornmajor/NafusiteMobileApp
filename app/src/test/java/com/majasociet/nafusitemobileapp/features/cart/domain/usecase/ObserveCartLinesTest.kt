package com.majasociet.nafusitemobileapp.features.cart.domain.usecase

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveCartLinesTest {

    private val cartRepository: CartRepository = mockk()
    private val productsRepository: ProductsRepository = mockk()
    private val quantities = MutableStateFlow(mapOf("p2" to 3))
    private val catalog = MutableStateFlow(
        Result.success(
            Catalog(
                categories = emptyList(),
                products = listOf(
                    Product(id = "p1", name = "Ring", price = 100),
                    Product(id = "p2", name = "Bag", price = 50),
                ),
            )
        )
    )

    private fun useCase(): ObserveCartLines {
        every { cartRepository.observeCart() } returns quantities
        every { productsRepository.observeCatalog() } returns catalog
        return ObserveCartLines(cartRepository, productsRepository)
    }

    @Test
    fun `builds lines with quantities and subtotals`() = runTest {
        useCase().invoke().test {
            val lines = awaitItem().getOrThrow()
            assertEquals(1, lines.size)
            assertEquals("p2", lines[0].product.id)
            assertEquals(3, lines[0].quantity)
            assertEquals(150, lines[0].subtotal)
        }
    }

    @Test
    fun `updates when the quantities change and keeps catalog order`() = runTest {
        useCase().invoke().test {
            awaitItem()
            quantities.value = mapOf("p2" to 1, "p1" to 2)
            assertEquals(listOf("p1", "p2"), awaitItem().getOrThrow().map { it.product.id })
        }
    }

    @Test
    fun `skips cart products that no longer exist`() = runTest {
        quantities.value = mapOf("p2" to 1, "gone" to 4)

        useCase().invoke().test {
            assertEquals(listOf("p2"), awaitItem().getOrThrow().map { it.product.id })
        }
    }

    @Test
    fun `reports a catalog failure`() = runTest {
        catalog.value = Result.failure(UserFacingException("We couldn't load the shop."))

        useCase().invoke().test {
            val result = awaitItem()
            assertTrue(result.isFailure)
            assertEquals("We couldn't load the shop.", result.exceptionOrNull()?.message)
        }
    }
}
