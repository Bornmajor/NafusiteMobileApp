package com.majasociet.nafusitemobileapp.features.search.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val productsRepository: ProductsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()

    private val goldRing = Product(id = "1", name = "Gold Band", category = "rings")
    private val silverNecklace = Product(id = "2", name = "Silver Chain", category = "necklaces")
    private val categories = listOf(Category("rings", "Rings"), Category("necklaces", "Necklaces"))

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { productsRepository.getProducts() } returns Result.success(listOf(goldRing, silverNecklace))
        coEvery { productsRepository.getCategories() } returns Result.success(categories)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `starts with no results once the catalog is loaded`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(emptyList<Product>(), viewModel.state.value.results)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `typing updates the query right away but results wait for the debounce`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        advanceUntilIdle()

        viewModel.onQueryChange("gold")
        advanceTimeBy(100)

        assertEquals("gold", viewModel.state.value.query)
        assertEquals("", viewModel.state.value.searchedQuery)
        assertEquals(emptyList<Product>(), viewModel.state.value.results)
    }

    @Test
    fun `results appear after the debounce delay`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        advanceUntilIdle()

        viewModel.onQueryChange("gold")
        advanceUntilIdle()

        assertEquals("gold", viewModel.state.value.searchedQuery)
        assertEquals(listOf(goldRing), viewModel.state.value.results)
    }

    @Test
    fun `fast typing only searches for the last query`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        advanceUntilIdle()

        viewModel.onQueryChange("g")
        advanceTimeBy(100)
        viewModel.onQueryChange("gol")
        advanceTimeBy(100)
        viewModel.onQueryChange("silver")
        advanceUntilIdle()

        assertEquals("silver", viewModel.state.value.searchedQuery)
        assertEquals(listOf(silverNecklace), viewModel.state.value.results)
    }

    @Test
    fun `clearing the query clears the results`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        viewModel.onQueryChange("gold")
        advanceUntilIdle()

        viewModel.onQueryChange("")
        advanceUntilIdle()

        assertEquals(emptyList<Product>(), viewModel.state.value.results)
    }

    @Test
    fun `searches by category title`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        viewModel.onQueryChange("necklaces")
        advanceUntilIdle()

        assertEquals(listOf(silverNecklace), viewModel.state.value.results)
    }

    @Test
    fun `a typed query is applied once a slow catalog finishes loading`() = runTest {
        val viewModel = SearchViewModel(productsRepository)
        viewModel.onQueryChange("gold")
        advanceUntilIdle()

        assertEquals(listOf(goldRing), viewModel.state.value.results)
    }

    @Test
    fun `shows an error and recovers when the catalog fails to load`() = runTest {
        coEvery { productsRepository.getProducts() } returnsMany listOf(
            Result.failure(Exception("Offline")),
            Result.success(listOf(goldRing))
        )

        val viewModel = SearchViewModel(productsRepository)
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)

        viewModel.loadCatalog()
        viewModel.onQueryChange("gold")
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf(goldRing), viewModel.state.value.results)
    }

    @Test
    fun `still searches when only the categories fail to load`() = runTest {
        coEvery { productsRepository.getCategories() } returns Result.failure(Exception("Offline"))

        val viewModel = SearchViewModel(productsRepository)
        viewModel.onQueryChange("gold")
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf(goldRing), viewModel.state.value.results)
    }
}
