package com.majasociet.nafusitemobileapp.features.cart.data.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CartRepositoryImplTest {

    private val database: FirebaseDatabase = mockk()
    private val currentUser: CurrentUserProvider = mockk()
    private val root: DatabaseReference = mockk()
    private val cartRef: DatabaseReference = mockk()
    private lateinit var repository: CartRepositoryImpl

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { database.reference } returns root
        every { root.child("users") } returns root
        every { root.child("uid1") } returns root
        every { root.child("cart") } returns cartRef
        repository = CartRepositoryImpl(database, currentUser)
    }

    @After
    fun tearDown() {
        unmockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    private fun child(key: String, quantity: Int?): DataSnapshot = mockk {
        every { this@mockk.key } returns key
        every { getValue(Int::class.java) } returns quantity
    }

    private fun snapshotOf(vararg children: DataSnapshot): DataSnapshot = mockk {
        every { this@mockk.children } returns children.toList()
    }

    private fun stubWrite(productId: String): Pair<DatabaseReference, Task<Void>> {
        every { currentUser.currentUserId() } returns "uid1"
        val item: DatabaseReference = mockk()
        val task: Task<Void> = mockk()
        every { cartRef.child(productId) } returns item
        coEvery { task.await() } returns mockk()
        return item to task
    }

    @Test
    fun `observeCart emits an empty map when nobody is signed in`() = runTest {
        every { currentUser.observeUserId() } returns flowOf(null)

        repository.observeCart().test {
            assertEquals(emptyMap<String, Int>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `observeCart maps products to quantities and skips invalid entries`() = runTest {
        every { currentUser.observeUserId() } returns flowOf("uid1")
        val listener = slot<ValueEventListener>()
        every { cartRef.addValueEventListener(capture(listener)) } returns mockk()
        every { cartRef.removeEventListener(any<ValueEventListener>()) } returns Unit

        repository.observeCart().test {
            listener.captured.onDataChange(
                snapshotOf(child("p1", 2), child("p2", 0), child("p3", null), child("p4", 500))
            )
            assertEquals(mapOf("p1" to 2, "p4" to 99), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setQuantity writes the quantity`() = runTest {
        val (item, task) = stubWrite("p1")
        every { item.setValue(3) } returns task

        val result = repository.setQuantity("p1", 3)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { item.setValue(3) }
    }

    @Test
    fun `setQuantity clamps to the maximum`() = runTest {
        val (item, task) = stubWrite("p1")
        every { item.setValue(99) } returns task

        val result = repository.setQuantity("p1", 1000)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { item.setValue(99) }
    }

    @Test
    fun `setQuantity of zero removes the product`() = runTest {
        val (item, task) = stubWrite("p1")
        every { item.removeValue() } returns task

        val result = repository.setQuantity("p1", 0)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { item.removeValue() }
    }

    @Test
    fun `setQuantity fails when nobody is signed in`() = runTest {
        every { currentUser.currentUserId() } returns null

        val result = repository.setQuantity("p1", 1)

        assertTrue(result.exceptionOrNull() is NotSignedInException)
    }

    @Test
    fun `setQuantity returns the database error`() = runTest {
        val (item, task) = stubWrite("p1")
        every { item.setValue(1) } returns task
        coEvery { task.await() } throws Exception("Permission denied")

        val result = repository.setQuantity("p1", 1)

        assertEquals("We couldn't update your cart. Please try again.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `clear removes the whole cart`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val task: Task<Void> = mockk()
        coEvery { task.await() } returns mockk()
        every { cartRef.removeValue() } returns task

        assertTrue(repository.clear().isSuccess)
        verify(exactly = 1) { cartRef.removeValue() }
    }

    @Test
    fun `clear fails when nobody is signed in`() = runTest {
        every { currentUser.currentUserId() } returns null

        assertTrue(repository.clear().exceptionOrNull() is NotSignedInException)
    }
}
