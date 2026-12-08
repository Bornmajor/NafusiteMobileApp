package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import com.majasociet.nafusitemobileapp.navigation.Screen

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryProductsViewModelTest {

    private val productsRepository: ProductsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()

    private val ring = Product(id = "1", name = "Ring", category = "rings")
    private val necklace = Product(id = "2", name = "Necklace", category = "necklaces")

    private fun savedState() = SavedStateHandle(
        mapOf(
            Screen.ListProductsByCategoryScreen::categoryId.name to "rings",
            Screen.ListProductsByCategoryScreen::categoryTitle.name to "Rings"
        )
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
    fun `shows only the products of the requested category`() = runTest {
        coEvery { productsRepository.getProducts() } returns Result.success(listOf(ring, necklace))

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("Rings", state.categoryTitle)
        assertEquals(listOf(ring), state.products)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `is loading before the products arrive`() = runTest {
        coEvery { productsRepository.getProducts() } returns Result.success(listOf(ring))

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)

        assertEquals(true, viewModel.state.value.isLoading)
    }

    @Test
    fun `exposes an error message when loading fails`() = runTest {
        coEvery { productsRepository.getProducts() } returns Result.failure(Exception("Offline"))

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.error)
        assertFalse(state.isLoading)
        assertEquals(emptyList<Product>(), state.products)
    }

    @Test
    fun `load retries after a failure`() = runTest {
        coEvery { productsRepository.getProducts() } returnsMany listOf(
            Result.failure(Exception("Offline")),
            Result.success(listOf(ring))
        )

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)
        advanceUntilIdle()
        viewModel.load()
        advanceUntilIdle()

        assertEquals(listOf(ring), viewModel.state.value.products)
        assertNull(viewModel.state.value.error)
        coVerify(exactly = 2) { productsRepository.getProducts() }
    }
}
