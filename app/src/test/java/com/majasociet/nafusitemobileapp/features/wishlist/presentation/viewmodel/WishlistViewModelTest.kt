package com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistViewModelTest {

    private val wishlistRepository: WishlistRepository = mockk()
    private val productsRepository: ProductsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()
    private val savedIds = MutableStateFlow<Set<String>>(emptySet())

    private val ring = Product(id = "1", name = "Ring")
    private val necklace = Product(id = "2", name = "Necklace")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { wishlistRepository.observeWishlist() } returns savedIds
        coEvery { productsRepository.getProducts() } returns Result.success(listOf(ring, necklace))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `starts empty and stops loading once the catalog arrives`() = runTest {
        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(emptyList<Product>(), viewModel.state.value.products)
        assertEquals(emptySet<String>(), viewModel.state.value.likedIds)
    }

    @Test
    fun `saved ids become products in catalog order`() = runTest {
        savedIds.value = setOf("2", "1")

        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        assertEquals(setOf("2", "1"), viewModel.state.value.likedIds)
        assertEquals(listOf(ring, necklace), viewModel.state.value.products)
    }

    @Test
    fun `follows changes to the saved ids`() = runTest {
        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        savedIds.value = setOf("1")
        advanceUntilIdle()
        assertEquals(listOf(ring), viewModel.state.value.products)

        savedIds.value = emptySet()
        advanceUntilIdle()
        assertEquals(emptyList<Product>(), viewModel.state.value.products)
    }

    @Test
    fun `ids of products missing from the catalog still fill hearts but are not listed`() = runTest {
        savedIds.value = setOf("1", "gone")

        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        assertEquals(setOf("1", "gone"), viewModel.state.value.likedIds)
        assertEquals(listOf(ring), viewModel.state.value.products)
    }

    @Test
    fun `toggle saves a product that is not saved yet`() = runTest {
        coEvery { wishlistRepository.setWishlisted("1", true) } returns Result.success(Unit)
        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        viewModel.toggle("1")
        advanceUntilIdle()

        coVerify(exactly = 1) { wishlistRepository.setWishlisted("1", true) }
    }

    @Test
    fun `toggle removes a product that is already saved`() = runTest {
        savedIds.value = setOf("1")
        coEvery { wishlistRepository.setWishlisted("1", false) } returns Result.success(Unit)
        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        viewModel.toggle("1")
        advanceUntilIdle()

        coVerify(exactly = 1) { wishlistRepository.setWishlisted("1", false) }
    }

    @Test
    fun `toggle failure is reported as a message`() = runTest {
        coEvery { wishlistRepository.setWishlisted("1", true) } returns Result.failure(NotSignedInException())
        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.toggle("1")
            advanceUntilIdle()
            assertEquals(WishlistEffect.ShowMessage("Please sign in to continue."), awaitItem())
        }
    }

    @Test
    fun `shows an error and recovers when the catalog fails to load`() = runTest {
        coEvery { productsRepository.getProducts() } returnsMany listOf(
            Result.failure(Exception("Offline")),
            Result.success(listOf(ring))
        )
        savedIds.value = setOf("1")

        val viewModel = WishlistViewModel(wishlistRepository, productsRepository)
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)

        viewModel.loadCatalog()
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.error)
        assertEquals(listOf(ring), viewModel.state.value.products)
    }
}
