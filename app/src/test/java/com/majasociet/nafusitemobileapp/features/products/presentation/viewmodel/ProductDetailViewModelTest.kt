package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.navigation.Screen
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.cart.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailViewModelTest {

    private val productsRepository: ProductsRepository = mockk()
    private val cartRepository: CartRepository = mockk()
    private val cart = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val testDispatcher = StandardTestDispatcher()
    private val product = Product(id = "p1", name = "Gold Ring", price = 12_500, category = "rings")

    private fun savedState() = SavedStateHandle(
        mapOf(Screen.ProductDetailScreen::productId.name to "p1")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { cartRepository.observeCart() } returns cart
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads the product with the id from navigation`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns Result.success(product)

        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()

        assertEquals(product, viewModel.state.value.product)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `shows a not-available message when the product does not exist`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns
            Result.failure(NoSuchElementException("Product not found"))

        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()

        assertNull(viewModel.state.value.product)
        assertEquals("This product is no longer available.", viewModel.state.value.error)
    }

    @Test
    fun `shows a retry message when loading fails and recovers on retry`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returnsMany listOf(
            Result.failure(Exception("Offline")),
            Result.success(product)
        )

        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.error?.contains("try again", ignoreCase = true) == true)

        viewModel.load()
        advanceUntilIdle()

        assertEquals(product, viewModel.state.value.product)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `reflects how many are already in the cart`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns Result.success(product)
        cart.value = mapOf("p1" to 2, "other" to 5)

        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.quantityInCart)
    }

    @Test
    fun `addToCart adds one more and confirms`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns Result.success(product)
        coEvery { cartRepository.setQuantity("p1", 3) } returns Result.success(Unit)
        cart.value = mapOf("p1" to 2)
        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.addToCart()
            advanceUntilIdle()
            assertEquals(ProductDetailEffect.ShowMessage("Added to cart"), awaitItem())
        }
        coVerify(exactly = 1) { cartRepository.setQuantity("p1", 3) }
    }

    @Test
    fun `addToCart reports a failure such as not being signed in`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns Result.success(product)
        coEvery { cartRepository.setQuantity("p1", 1) } returns
            Result.failure(NotSignedInException())
        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.addToCart()
            advanceUntilIdle()
            assertEquals(ProductDetailEffect.ShowMessage("Please sign in to continue."), awaitItem())
        }
    }

    @Test
    fun `addToCart stops at the maximum quantity`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns Result.success(product)
        cart.value = mapOf("p1" to MAX_CART_QUANTITY)
        val viewModel = ProductDetailViewModel(savedState(), productsRepository, cartRepository)
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.addToCart()
            advanceUntilIdle()
            assertEquals(ProductDetailEffect.ShowMessage("You've reached the limit for this item."), awaitItem())
        }
        coVerify(exactly = 0) { cartRepository.setQuantity(any(), any()) }
    }
}
