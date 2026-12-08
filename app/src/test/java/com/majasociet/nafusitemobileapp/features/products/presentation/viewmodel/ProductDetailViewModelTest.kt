package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.navigation.Screen
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private val testDispatcher = StandardTestDispatcher()
    private val product = Product(id = "p1", name = "Gold Ring", price = 12_500, category = "rings")

    private fun savedState() = SavedStateHandle(
        mapOf(Screen.ProductDetailScreen::productId.name to "p1")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads the product with the id from navigation`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns Result.success(product)

        val viewModel = ProductDetailViewModel(savedState(), productsRepository)
        advanceUntilIdle()

        assertEquals(product, viewModel.state.value.product)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `shows a not-available message when the product does not exist`() = runTest {
        coEvery { productsRepository.getProductById("p1") } returns
            Result.failure(NoSuchElementException("Product not found"))

        val viewModel = ProductDetailViewModel(savedState(), productsRepository)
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

        val viewModel = ProductDetailViewModel(savedState(), productsRepository)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.error?.contains("try again", ignoreCase = true) == true)

        viewModel.load()
        advanceUntilIdle()

        assertEquals(product, viewModel.state.value.product)
        assertNull(viewModel.state.value.error)
    }
}
