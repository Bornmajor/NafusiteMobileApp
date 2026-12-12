package com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
import com.majasociet.nafusitemobileapp.features.wishlist.domain.usecase.ObserveWishlistItems
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.Runs
import io.mockk.just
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

    private val catalog = MutableStateFlow(Result.success(Catalog(emptyList(), emptyList())))

    private val ring = Product(id = "1", name = "Ring")
    private val necklace = Product(id = "2", name = "Necklace")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { wishlistRepository.observeWishlist() } returns savedIds
        catalog.value = Result.success(Catalog(emptyList(), listOf(ring, necklace)))
        every { productsRepository.observeCatalog() } returns catalog
        every { productsRepository.retryCatalog() } just Runs
    }

    private fun createViewModel() =
        WishlistViewModel(wishlistRepository, productsRepository, ObserveWishlistItems(wishlistRepository, productsRepository))

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `starts empty and stops loading once the catalog arrives`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(emptyList<Product>(), viewModel.state.value.products)
        assertEquals(emptySet<String>(), viewModel.state.value.likedIds)
    }

    @Test
    fun `saved ids become products in catalog order`() = runTest {
        savedIds.value = setOf("2", "1")

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(setOf("2", "1"), viewModel.state.value.likedIds)
        assertEquals(listOf(ring, necklace), viewModel.state.value.products)
    }

    @Test
    fun `follows changes to the saved ids`() = runTest {
        val viewModel = createViewModel()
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

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(setOf("1", "gone"), viewModel.state.value.likedIds)
        assertEquals(listOf(ring), viewModel.state.value.products)
    }

    @Test
    fun `toggle saves a product that is not saved yet`() = runTest {
        coEvery { wishlistRepository.setWishlisted("1", true) } returns Result.success(Unit)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggle("1")
        advanceUntilIdle()

        coVerify(exactly = 1) { wishlistRepository.setWishlisted("1", true) }
    }

    @Test
    fun `toggle removes a product that is already saved`() = runTest {
        savedIds.value = setOf("1")
        coEvery { wishlistRepository.setWishlisted("1", false) } returns Result.success(Unit)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggle("1")
        advanceUntilIdle()

        coVerify(exactly = 1) { wishlistRepository.setWishlisted("1", false) }
    }

    @Test
    fun `toggle failure is reported as a message`() = runTest {
        coEvery { wishlistRepository.setWishlisted("1", true) } returns Result.failure(NotSignedInException())
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.toggle("1")
            advanceUntilIdle()
            assertEquals(WishlistEffect.ShowMessage("Please sign in to continue."), awaitItem())
        }
    }

    @Test
    fun `shows an error and recovers when the catalog fails to load`() = runTest {
        catalog.value = Result.failure(UserFacingException("We couldn't load the shop."))
        savedIds.value = setOf("1")

        val viewModel = createViewModel()
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)

        catalog.value = Result.success(Catalog(emptyList(), listOf(ring)))
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.error)
        assertEquals(listOf(ring), viewModel.state.value.products)
    }
}
