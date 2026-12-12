package com.majasociet.nafusitemobileapp.features.products.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.products.data.model.ProductRemote
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import io.mockk.unmockkStatic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.ValueEventListener
import io.mockk.slot
import app.cash.turbine.test
import app.cash.turbine.testIn
import app.cash.turbine.turbineScope
import com.majasociet.nafusitemobileapp.shared.errors.NO_ACCESS_MESSAGE
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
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
        repository = ProductsRepositoryImpl(database, CoroutineScope(SupervisorJob()))
    }

    private val scopes = mutableListOf<CoroutineScope>()

    /** An app scope that runs eagerly on the test scheduler and is cancelled after each test. */
    private fun TestScope.newAppScope(): CoroutineScope =
        CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob()).also { scopes += it }

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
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
        val product = ProductRemote(name = "Product 1")

        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot

        every { snapshot.children } returns listOf(childSnapshot)
        every { childSnapshot.key } returns "prod1"
        every { childSnapshot.getValue(ProductRemote::class.java) } returns product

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
        assertEquals("We couldn't load the products. Please try again.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getProducts reads the database on every call`() = runTest {
        // Given
        val task: Task<DataSnapshot> = mockk()
        val snapshot: DataSnapshot = mockk()
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot
        every { snapshot.children } returns emptyList()

        // When
        repository.getProducts()
        repository.getProducts()

        // Then
        verify(exactly = 2) { databaseReference.get() }
    }

    @Test
    fun `getProducts can succeed after an earlier failure`() = runTest {
        // Given
        val failingTask: Task<DataSnapshot> = mockk()
        val okTask: Task<DataSnapshot> = mockk()
        val snapshot: DataSnapshot = mockk()
        val child: DataSnapshot = mockk()
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.get() } returnsMany listOf(failingTask, okTask)
        coEvery { failingTask.await() } throws Exception("Offline")
        coEvery { okTask.await() } returns snapshot
        every { snapshot.children } returns listOf(child)
        every { child.key } returns "prod1"
        every { child.getValue(ProductRemote::class.java) } returns ProductRemote(name = "Name prod1")

        // When
        val failed = repository.getProducts()
        val retried = repository.getProducts()

        // Then
        assertTrue(failed.isFailure)
        assertEquals(1, retried.getOrNull()?.size)
    }

    @Test
    fun `getProductById reads only that product`() = runTest {
        // Given
        val task: Task<DataSnapshot> = mockk()
        val snapshot: DataSnapshot = mockk()
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.child("prod2") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot
        every { snapshot.key } returns "prod2"
        every { snapshot.getValue(ProductRemote::class.java) } returns ProductRemote(name = "Name prod2")

        // When
        val result = repository.getProductById("prod2")

        // Then
        assertTrue(result.isSuccess)
        assertEquals("prod2", result.getOrNull()?.id)
        assertEquals("Name prod2", result.getOrNull()?.name)
        verify(exactly = 1) { databaseReference.child("prod2") }
    }

    @Test
    fun `getProductById fails when the product does not exist`() = runTest {
        // Given
        val task: Task<DataSnapshot> = mockk()
        val snapshot: DataSnapshot = mockk()
        every { databaseReference.child("products") } returns databaseReference
        every { databaseReference.child("missing") } returns databaseReference
        every { databaseReference.get() } returns task
        coEvery { task.await() } returns snapshot
        every { snapshot.getValue(ProductRemote::class.java) } returns null

        // When
        val result = repository.getProductById("missing")

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UserFacingException)
        assertEquals(ErrorKind.NotFound, (result.exceptionOrNull() as UserFacingException).kind)
    }

    // --- shared live catalog ---

    private val categoriesRef: DatabaseReference = mockk()
    private val productsRef: DatabaseReference = mockk()
    private val categoriesListener = slot<ValueEventListener>()
    private val productsListener = slot<ValueEventListener>()

    private fun stubCatalogListeners() {
        every { databaseReference.child("categories") } returns categoriesRef
        every { databaseReference.child("products") } returns productsRef
        every { categoriesRef.addValueEventListener(capture(categoriesListener)) } returns mockk()
        every { productsRef.addValueEventListener(capture(productsListener)) } returns mockk()
        every { categoriesRef.removeEventListener(any<ValueEventListener>()) } returns Unit
        every { productsRef.removeEventListener(any<ValueEventListener>()) } returns Unit
    }

    private fun categoriesSnapshot(vararg titles: Pair<String, String>): DataSnapshot {
        val snapshot: DataSnapshot = mockk()
        every { snapshot.children } returns titles.map { (id, title) ->
            val child: DataSnapshot = mockk()
            val titleSnapshot: DataSnapshot = mockk()
            every { child.key } returns id
            every { child.child("title") } returns titleSnapshot
            every { titleSnapshot.getValue(String::class.java) } returns title
            child
        }
        return snapshot
    }

    private fun productsSnapshot(vararg ids: String): DataSnapshot {
        val snapshot: DataSnapshot = mockk()
        every { snapshot.children } returns ids.map { id ->
            val child: DataSnapshot = mockk()
            every { child.key } returns id
            every { child.getValue(ProductRemote::class.java) } returns ProductRemote(name = "Name $id")
            child
        }
        return snapshot
    }

    @Test
    fun `observeCatalog emits categories and products together`() = runTest {
        stubCatalogListeners()
        val repo = ProductsRepositoryImpl(database, newAppScope())

        repo.observeCatalog().test {
            categoriesListener.captured.onDataChange(categoriesSnapshot("rings" to "Rings"))
            productsListener.captured.onDataChange(productsSnapshot("p1", "p2"))

            val catalog = awaitItem().getOrThrow()
            assertEquals(listOf("rings"), catalog.categories.map { it.id })
            assertEquals(listOf("p1", "p2"), catalog.products.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeCatalog is live and picks up a new product`() = runTest {
        stubCatalogListeners()
        val repo = ProductsRepositoryImpl(database, newAppScope())

        repo.observeCatalog().test {
            categoriesListener.captured.onDataChange(categoriesSnapshot())
            productsListener.captured.onDataChange(productsSnapshot("p1"))
            assertEquals(1, awaitItem().getOrThrow().products.size)

            productsListener.captured.onDataChange(productsSnapshot("p1", "p2"))
            assertEquals(2, awaitItem().getOrThrow().products.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `two collectors share one pair of listeners`() = runTest {
        turbineScope {
        stubCatalogListeners()
        val repo = ProductsRepositoryImpl(database, newAppScope())

        val first = repo.observeCatalog().testIn(this)
        val second = repo.observeCatalog().testIn(this)
        categoriesListener.captured.onDataChange(categoriesSnapshot())
        productsListener.captured.onDataChange(productsSnapshot("p1"))

        assertEquals(1, first.awaitItem().getOrThrow().products.size)
        assertEquals(1, second.awaitItem().getOrThrow().products.size)
        verify(exactly = 1) { categoriesRef.addValueEventListener(any()) }
        verify(exactly = 1) { productsRef.addValueEventListener(any()) }
        first.cancel()
        second.cancel()
        }
    }

    @Test
    fun `a late collector instantly receives the latest catalog`() = runTest {
        turbineScope {
        stubCatalogListeners()
        val repo = ProductsRepositoryImpl(database, newAppScope())
        val early = repo.observeCatalog().testIn(this)
        categoriesListener.captured.onDataChange(categoriesSnapshot())
        productsListener.captured.onDataChange(productsSnapshot("p1"))
        early.awaitItem()

        repo.observeCatalog().test {
            assertEquals(1, awaitItem().getOrThrow().products.size)
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 1) { productsRef.addValueEventListener(any()) }
        early.cancel()
        }
    }

    @Test
    fun `a database error arrives as a friendly failure and retry starts again`() = runTest {
        stubCatalogListeners()
        val repo = ProductsRepositoryImpl(database, newAppScope())

        repo.observeCatalog().test {
            val error: DatabaseError = mockk()
            every { error.toException() } returns DatabaseException("Permission denied")
            categoriesListener.captured.onCancelled(error)

            val failure = awaitItem().exceptionOrNull() as UserFacingException
            assertEquals(NO_ACCESS_MESSAGE, failure.message)
            assertEquals(ErrorKind.NoAccess, failure.kind)

            repo.retryCatalog()
            categoriesListener.captured.onDataChange(categoriesSnapshot())
            productsListener.captured.onDataChange(productsSnapshot("p1"))
            assertEquals(1, awaitItem().getOrThrow().products.size)
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 2) { categoriesRef.addValueEventListener(any()) }
    }
}
