package com.majasociet.nafusitemobileapp.features.products.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.products.data.models.ProductDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import io.mockk.unmockkStatic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsRepositoryImplTest {

    private lateinit var repository: ProductsRepositoryImpl
    private val database: FirebaseDatabase = mockk()
    private val databaseReference: DatabaseReference = mockk()

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { database.reference } returns databaseReference
        repository = ProductsRepositoryImpl(database)
    }

    @After
    fun tearDown() {
        unmockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    @Test
    fun `getCategories success returns list of categories`() = runTest {
        // Given
        val task: Task<DataSnapshot> = mockk()
        val snapshot: DataSnapshot = mockk()
        val childSnapshot: DataSnapshot = mockk()
        val titleSnapshot: DataSnapshot = mockk()

        every { databaseReference.child("categories") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot

        every { snapshot.children } returns listOf(childSnapshot)
        every { childSnapshot.key } returns "cat1"
        every { childSnapshot.child("title") } returns titleSnapshot
        every { titleSnapshot.getValue(String::class.java) } returns "Category 1"

        // When
        val result = repository.getCategories()

        // Then
        assertTrue(result.isSuccess)
        val categories = result.getOrNull()
        assertEquals(1, categories?.size)
        assertEquals("cat1", categories?.get(0)?.id)
        assertEquals("Category 1", categories?.get(0)?.title)
    }

    @Test
    fun `getProducts success returns list of products`() = runTest {
        // Given
        val task: Task<DataSnapshot> = mockk()
        val snapshot: DataSnapshot = mockk()
        val childSnapshot: DataSnapshot = mockk()
        val product = ProductDto(name = "Product 1")

        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot

        every { snapshot.children } returns listOf(childSnapshot)
        every { childSnapshot.key } returns "prod1"
        every { childSnapshot.getValue(ProductDto::class.java) } returns product

        // When
        val result = repository.getProducts()

        // Then
        assertTrue(result.isSuccess)
        val products = result.getOrNull()
        assertEquals(1, products?.size)
        assertEquals("prod1", products?.get(0)?.id)
        assertEquals("Product 1", products?.get(0)?.name)
    }

    @Test
    fun `getProducts failure returns error`() = runTest {
        // Given
        val task: Task<DataSnapshot> = mockk()
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } throws Exception("Database error")

        // When
        val result = repository.getProducts()

        // Then
        assertTrue(result.isFailure)
        assertEquals("Database error", result.exceptionOrNull()?.message)
    }

    private fun stubProductsSnapshot(task: Task<DataSnapshot>, vararg ids: String) {
        val snapshot: DataSnapshot = mockk()
        val children = ids.map { id ->
            val child: DataSnapshot = mockk()
            every { child.key } returns id
            every { child.getValue(ProductDto::class.java) } returns ProductDto(name = "Name $id")
            child
        }
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot
        every { snapshot.children } returns children
    }

    @Test
    fun `getProducts serves the second call from the cache`() = runTest {
        // Given
        stubProductsSnapshot(mockk(), "prod1")

        // When
        val first = repository.getProducts()
        val second = repository.getProducts()

        // Then
        assertTrue(first.isSuccess)
        assertEquals(first.getOrNull(), second.getOrNull())
        verify(exactly = 1) { databaseReference.get() }
    }

    @Test
    fun `getProducts does not cache a failure so the next call retries`() = runTest {
        // Given
        val failingTask: Task<DataSnapshot> = mockk()
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returns failingTask
        coEvery { failingTask.await() } throws Exception("Offline")

        // When
        val failed = repository.getProducts()
        stubProductsSnapshot(mockk(), "prod1")
        val retried = repository.getProducts()

        // Then
        assertTrue(failed.isFailure)
        assertTrue(retried.isSuccess)
        assertEquals(1, retried.getOrNull()?.size)
    }

    @Test
    fun `getProductById returns the matching product`() = runTest {
        // Given
        stubProductsSnapshot(mockk(), "prod1", "prod2")

        // When
        val result = repository.getProductById("prod2")

        // Then
        assertTrue(result.isSuccess)
        assertEquals("prod2", result.getOrNull()?.id)
        assertEquals("Name prod2", result.getOrNull()?.name)
    }

    @Test
    fun `getProductById fails when the product does not exist`() = runTest {
        // Given
        stubProductsSnapshot(mockk(), "prod1")

        // When
        val result = repository.getProductById("missing")

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NoSuchElementException)
    }
}
