package com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import com.majasociet.nafusitemobileapp.features.cart.domain.usecase.ObserveCartLines
import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import io.mockk.coEvery
import io.mockk.Runs
import io.mockk.just
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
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
class CartViewModelTest {

    private val cartRepository: CartRepository = mockk()
    private val productsRepository: ProductsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()
    private val cart = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val catalog = MutableStateFlow(Result.success(Catalog(emptyList(), emptyList())))

    private val ring = Product(id = "1", name = "Ring", price = 1_000)
    private val necklace = Product(id = "2", name = "Necklace", price = 2_500)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { cartRepository.observeCart() } returns cart
        catalog.value = Result.success(Catalog(emptyList(), listOf(ring, necklace)))
        every { productsRepository.observeCatalog() } returns catalog
        every { productsRepository.retryCatalog() } just Runs
        coEvery { cartRepository.setQuantity(any(), any()) } returns Result.success(Unit)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = CartViewModel(cartRepository, productsRepository, ObserveCartLines(cartRepository, productsRepository))

    @Test
    fun `starts empty and stops loading once the catalog arrives`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(emptyList<CartLine>(), viewModel.state.value.lines)
        assertEquals(0, viewModel.state.value.total)
    }

    @Test
    fun `builds lines with total and item count`() = runTest {
        cart.value = mapOf("2" to 1, "1" to 3)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(listOf(CartLine(ring, 3), CartLine(necklace, 1)), state.lines)
        assertEquals(3 * 1_000 + 2_500, state.total)
        assertEquals(4, state.itemCount)
    }

    @Test
    fun `ignores cart entries for products missing from the catalog`() = runTest {
        cart.value = mapOf("1" to 1, "gone" to 4)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf(CartLine(ring, 1)), viewModel.state.value.lines)
    }

    @Test
    fun `follows changes to the cart`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        cart.value = mapOf("1" to 2)
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.itemCount)

        cart.value = emptyMap()
        advanceUntilIdle()
        assertEquals(0, viewModel.state.value.itemCount)
    }

    @Test
    fun `changeQuantity adds to the current quantity`() = runTest {
        cart.value = mapOf("1" to 2)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.changeQuantity("1", 1)
        advanceUntilIdle()

        coVerify(exactly = 1) { cartRepository.setQuantity("1", 3) }
    }

    @Test
    fun `decreasing from one removes the product`() = runTest {
        cart.value = mapOf("1" to 1)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.changeQuantity("1", -1)
        advanceUntilIdle()

        coVerify(exactly = 1) { cartRepository.setQuantity("1", 0) }
    }

    @Test
    fun `quantity never goes above the maximum`() = runTest {
        cart.value = mapOf("1" to 99)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.changeQuantity("1", 1)
        advanceUntilIdle()

        coVerify(exactly = 0) { cartRepository.setQuantity(any(), any()) }
    }

    @Test
    fun `remove deletes the product`() = runTest {
        cart.value = mapOf("1" to 5)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.remove("1")
        advanceUntilIdle()

        coVerify(exactly = 1) { cartRepository.setQuantity("1", 0) }
    }

    @Test
    fun `a failed update is reported as a message`() = runTest {
        cart.value = mapOf("1" to 1)
        coEvery { cartRepository.setQuantity("1", 2) } returns Result.failure(NotSignedInException())
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.changeQuantity("1", 1)
            advanceUntilIdle()
            assertEquals(CartEffect.ShowMessage("Please sign in to continue."), awaitItem())
        }
    }

    @Test
    fun `shows an error and recovers when the catalog fails to load`() = runTest {
        catalog.value = Result.failure(UserFacingException("We couldn't load the shop."))
        cart.value = mapOf("1" to 1)

        val viewModel = createViewModel()
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)

        catalog.value = Result.success(Catalog(emptyList(), listOf(ring)))
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.error)
        assertEquals(listOf(CartLine(ring, 1)), viewModel.state.value.lines)
    }
}
