package com.majasociet.nafusitemobileapp.features.orders.data.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.majasociet.nafusitemobileapp.features.orders.data.model.OrderRemote
import com.majasociet.nafusitemobileapp.features.orders.data.model.toRemote
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleAddress
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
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

class OrderRepositoryImplTest {

    private val database: FirebaseDatabase = mockk()
    private val currentUser: CurrentUserProvider = mockk()
    private val root: DatabaseReference = mockk()
    private val orders: DatabaseReference = mockk()
    private val order: DatabaseReference = mockk()
    private lateinit var repository: OrderRepositoryImpl

    private val draft = OrderDraft(sampleOrder().items, sampleAddress(), 300)

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { database.reference } returns root
        every { root.child("orders") } returns orders
        every { orders.child("o1") } returns order
        repository = OrderRepositoryImpl(database, currentUser)
    }

    @After
    fun tearDown() {
        unmockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    private fun <T> taskOf(value: T): Task<T> = mockk<Task<T>>().also { coEvery { it.await() } returns value }

    private fun snapshotOf(remote: OrderRemote?): DataSnapshot = mockk {
        every { getValue(OrderRemote::class.java) } returns remote
    }

    @Test
    fun `observeOrders is empty when nobody is signed in`() = runTest {
        every { currentUser.observeUserId() } returns flowOf(null)

        repository.observeOrders().test {
            assertEquals(emptyList<Any>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `placeOrder saves a pending unpaid order owned by the user`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val saved = slot<OrderRemote>()
        every { order.setValue(capture(saved)) } returns taskOf(mockk<Void>())

        val placed = repository.placeOrder(draft, "o1").getOrThrow()

        assertEquals("o1", placed.id)
        assertEquals("uid1", saved.captured.userId)
        assertEquals("PENDING_PAYMENT", saved.captured.status)
        assertEquals("PENDING", saved.captured.payment.status)
        assertEquals(6200, saved.captured.subtotal)
        assertEquals(6500, saved.captured.total)
    }

    @Test
    fun `placeOrder fails when nobody is signed in`() = runTest {
        every { currentUser.currentUserId() } returns null

        assertTrue(repository.placeOrder(draft, "o1").exceptionOrNull() is NotSignedInException)
    }

    @Test
    fun `placeOrder returns the database error`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val task: Task<Void> = mockk()
        coEvery { task.await() } throws Exception("Permission denied")
        every { order.setValue(any<OrderRemote>()) } returns task

        assertTrue(repository.placeOrder(draft, "o1").isFailure)
    }

    @Test
    fun `cancel updates the status of an unpaid order`() = runTest {
        every { order.get() } returns taskOf(snapshotOf(sampleOrder(OrderStatus.PENDING_PAYMENT).toRemote()))
        val updates = slot<Map<String, Any>>()
        every { order.updateChildren(capture(updates)) } returns taskOf(mockk<Void>())

        assertTrue(repository.cancel("o1").isSuccess)
        assertEquals("CANCELLED", updates.captured["status"])
    }

    @Test
    fun `cancel is refused once the order is paid`() = runTest {
        every { order.get() } returns taskOf(snapshotOf(sampleOrder(OrderStatus.PAID).toRemote()))

        val result = repository.cancel("o1")

        assertEquals("This order can't be cancelled any more.", result.exceptionOrNull()?.message)
        verify(exactly = 0) { order.updateChildren(any()) }
    }

    @Test
    fun `cancel of a missing order fails`() = runTest {
        every { order.get() } returns taskOf(snapshotOf(null))

        assertTrue(repository.cancel("o1").isFailure)
    }

    @Test
    fun `delivery fee follows the store setting and is never negative`() = runTest {
        val fee: DatabaseReference = mockk()
        every { root.child("config") } returns root
        every { root.child("delivery") } returns root
        every { root.child("fee") } returns fee
        val listener = slot<ValueEventListener>()
        every { fee.addValueEventListener(capture(listener)) } returns mockk()
        every { fee.removeEventListener(any<ValueEventListener>()) } returns Unit
        fun snapshot(value: Int?) = mockk<DataSnapshot> { every { getValue(Int::class.java) } returns value }

        repository.observeDeliveryFee().test {
            listener.captured.onDataChange(snapshot(250))
            assertEquals(250, awaitItem())
            listener.captured.onDataChange(snapshot(-5))
            assertEquals(0, awaitItem())
            listener.captured.onDataChange(snapshot(null))
            cancelAndIgnoreRemainingEvents()
        }
    }
}
