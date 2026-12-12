package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.Runs
import io.mockk.verify
import io.mockk.just
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.SavedStateHandle
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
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
    private val catalog = MutableStateFlow(Result.success(Catalog(emptyList(), emptyList())))

    private val ring = Product(id = "1", name = "Ring", category = "rings")
    private val necklace = Product(id = "2", name = "Necklace", category = "necklaces")

    private fun savedState() = SavedStateHandle(
        mapOf(
            Screen.CategoryProductsScreen::categoryId.name to "rings",
            Screen.CategoryProductsScreen::categoryTitle.name to "Rings"
        )
    )

    @Before
    fun setUp() {
        every { productsRepository.observeCatalog() } returns catalog
        every { productsRepository.retryCatalog() } just Runs
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows only the products of the requested category`() = runTest {
        catalog.value = Result.success(Catalog(emptyList(), listOf(ring, necklace)))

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
        catalog.value = Result.success(Catalog(emptyList(), listOf(ring)))

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)

        assertEquals(true, viewModel.state.value.isLoading)
    }

    @Test
    fun `exposes an error message when loading fails`() = runTest {
        catalog.value = Result.failure(UserFacingException("Offline"))

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.error)
        assertFalse(state.isLoading)
        assertEquals(emptyList<Product>(), state.products)
    }

    @Test
    fun `retry restarts the shared listener and recovers`() = runTest {
        catalog.value = Result.failure(UserFacingException("Offline"))

        val viewModel = CategoryProductsViewModel(savedState(), productsRepository)
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)

        catalog.value = Result.success(Catalog(emptyList(), listOf(ring)))
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(listOf(ring), viewModel.state.value.products)
        assertNull(viewModel.state.value.error)
        verify { productsRepository.retryCatalog() }
    }
}
