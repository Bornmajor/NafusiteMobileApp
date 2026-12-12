package com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.Runs
import io.mockk.just
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    private val productsRepository: ProductsRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()
    private val catalog = MutableStateFlow(Result.success(Catalog(emptyList(), emptyList())))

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
    fun `loads the categories on creation`() = runTest {
        val categories = listOf(Category("rings", "Rings"), Category("necklaces", "Necklaces"))
        catalog.value = Result.success(Catalog(categories, emptyList()))

        val viewModel = CategoriesViewModel(productsRepository)
        advanceUntilIdle()

        assertEquals(categories, viewModel.state.value.categories)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `exposes an error message when loading fails`() = runTest {
        catalog.value = Result.failure(UserFacingException("Offline"))

        val viewModel = CategoriesViewModel(productsRepository)
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }
}
