package com.majasociet.nafusitemobileapp.features.wishlist.data.repository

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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistRepositoryImplTest {

    private val database: FirebaseDatabase = mockk()
    private val currentUser: CurrentUserProvider = mockk()
    private val root: DatabaseReference = mockk()
    private val wishlistRef: DatabaseReference = mockk()
    private lateinit var repository: WishlistRepositoryImpl

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { database.reference } returns root
        every { root.child("users") } returns root
        every { root.child("uid1") } returns root
        every { root.child("wishlist") } returns wishlistRef
        repository = WishlistRepositoryImpl(database, currentUser)
    }

    @After
    fun tearDown() {
        unmockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    private fun snapshotWithKeys(vararg keys: String): DataSnapshot {
        val snapshot: DataSnapshot = mockk()
        every { snapshot.children } returns keys.map { key ->
            mockk<DataSnapshot> { every { this@mockk.key } returns key }
        }
        return snapshot
    }

    @Test
    fun `observeWishlist emits an empty set when nobody is signed in`() = runTest {
        every { currentUser.observeUserId() } returns flowOf(null)

        repository.observeWishlist().test {
            assertEquals(emptySet<String>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `observeWishlist emits the saved product ids`() = runTest {
        every { currentUser.observeUserId() } returns flowOf("uid1")
        val listener = slot<ValueEventListener>()
        every { wishlistRef.addValueEventListener(capture(listener)) } returns mockk()
        every { wishlistRef.removeEventListener(any<ValueEventListener>()) } returns Unit

        repository.observeWishlist().test {
            listener.captured.onDataChange(snapshotWithKeys("p1", "p2"))
            assertEquals(setOf("p1", "p2"), awaitItem())

            listener.captured.onDataChange(snapshotWithKeys("p2"))
            assertEquals(setOf("p2"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        verify { wishlistRef.removeEventListener(any<ValueEventListener>()) }
    }

    @Test
    fun `setWishlisted true writes the product under the user`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val item: DatabaseReference = mockk()
        val task: Task<Void> = mockk()
        every { wishlistRef.child("p1") } returns item
        every { item.setValue(true) } returns task
        coEvery { task.await() } returns mockk()

        val result = repository.setWishlisted("p1", true)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { item.setValue(true) }
    }

    @Test
    fun `setWishlisted false removes the product`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val item: DatabaseReference = mockk()
        val task: Task<Void> = mockk()
        every { wishlistRef.child("p1") } returns item
        every { item.removeValue() } returns task
        coEvery { task.await() } returns mockk()

        val result = repository.setWishlisted("p1", false)

        assertTrue(result.isSuccess)
        verify(exactly = 1) { item.removeValue() }
    }

    @Test
    fun `setWishlisted fails when nobody is signed in`() = runTest {
        every { currentUser.currentUserId() } returns null

        val result = repository.setWishlisted("p1", true)

        assertTrue(result.exceptionOrNull() is NotSignedInException)
    }

    @Test
    fun `setWishlisted returns the database error`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val item: DatabaseReference = mockk()
        val task: Task<Void> = mockk()
        every { wishlistRef.child("p1") } returns item
        every { item.setValue(true) } returns task
        coEvery { task.await() } throws Exception("Permission denied")

        val result = repository.setWishlisted("p1", true)

        assertEquals("We couldn't update your wishlist. Please try again.", result.exceptionOrNull()?.message)
    }
}
