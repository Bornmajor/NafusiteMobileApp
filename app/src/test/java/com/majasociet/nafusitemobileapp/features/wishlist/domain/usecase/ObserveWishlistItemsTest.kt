package com.majasociet.nafusitemobileapp.features.wishlist.domain.usecase

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveWishlistItemsTest {

    private val wishlistRepository: WishlistRepository = mockk()
    private val productsRepository: ProductsRepository = mockk()
    private val ids = MutableStateFlow(setOf("p1"))
    private val catalog = MutableStateFlow(
        Result.success(
            Catalog(
                categories = emptyList(),
                products = listOf(Product(id = "p1", name = "Ring"), Product(id = "p2", name = "Bag")),
            )
        )
    )

    private fun useCase(): ObserveWishlistItems {
        every { wishlistRepository.observeWishlist() } returns ids
        every { productsRepository.observeCatalog() } returns catalog
        return ObserveWishlistItems(wishlistRepository, productsRepository)
    }

    @Test
    fun `joins saved ids with the catalog`() = runTest {
        useCase().invoke().test {
            val items = awaitItem().getOrThrow()
            assertEquals(setOf("p1"), items.likedIds)
            assertEquals(listOf("p1"), items.products.map { it.id })
        }
    }

    @Test
    fun `updates when the wishlist changes`() = runTest {
        useCase().invoke().test {
            awaitItem()
            ids.value = setOf("p1", "p2")
            assertEquals(listOf("p1", "p2"), awaitItem().getOrThrow().products.map { it.id })
        }
    }

    @Test
    fun `skips saved ids that are not in the catalog`() = runTest {
        ids.value = setOf("p1", "gone")

        useCase().invoke().test {
            val items = awaitItem().getOrThrow()
            assertEquals(setOf("p1", "gone"), items.likedIds)
            assertEquals(listOf("p1"), items.products.map { it.id })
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
