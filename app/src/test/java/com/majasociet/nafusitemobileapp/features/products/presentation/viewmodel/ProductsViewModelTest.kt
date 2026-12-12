package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.Runs
import io.mockk.just
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelTest {

    private val productsRepository: ProductsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()
    private val catalog = MutableStateFlow(Result.success(Catalog(emptyList(), emptyList())))

    @Before
    fun setUp() {
        every { productsRepository.observeCatalog() } returns catalog
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init calls loadShopContent and updates state with products and categories on success`() = runTest {
        // Given
        val categories = listOf(Category("1", "Category 1"))
        val products = listOf(Product("1", "Product 1"))
        
        catalog.value = Result.success(Catalog(categories, products))

        // When
        val viewModel = ProductsViewModel(productsRepository)
        advanceUntilIdle()

        // Then
        assertEquals(categories, viewModel.state.value.categories)
        assertEquals(products, viewModel.state.value.products)
        assertEquals(false, viewModel.state.value.isLoading)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun `shows a friendly error when the catalog fails`() = runTest {
        catalog.value = Result.failure(UserFacingException("We couldn't load the shop. Please try again."))

        val viewModel = ProductsViewModel(productsRepository)
        advanceUntilIdle()

        assertEquals("We couldn't load the shop. Please try again.", viewModel.state.value.error)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun `retry restarts the shared listener and recovers`() = runTest {
        every { productsRepository.retryCatalog() } just Runs
        catalog.value = Result.failure(UserFacingException("Offline"))
        val viewModel = ProductsViewModel(productsRepository)
        advanceUntilIdle()

        catalog.value = Result.success(Catalog(emptyList(), listOf(Product("1", "Ring"))))
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.error)
        assertEquals(1, viewModel.state.value.products.size)
    }
}
