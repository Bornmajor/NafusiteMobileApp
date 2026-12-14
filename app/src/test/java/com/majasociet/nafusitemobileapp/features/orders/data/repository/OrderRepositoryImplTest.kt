package com.majasociet.nafusitemobileapp.features.orders.data.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import com.majasociet.nafusitemobileapp.features.orders.data.model.OrderRemote
import com.majasociet.nafusitemobileapp.features.orders.data.model.toRemote
import com.majasociet.nafusitemobileapp.features.orders.domain.model.DeliveryConfig
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderDraft
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleAddress
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.awaitCancellation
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
    fun `delivery settings follow the store config`() = runTest {
        val delivery: DatabaseReference = mockk()
        every { root.child("config") } returns root
        every { root.child("delivery") } returns delivery
        val listener = slot<ValueEventListener>()
        every { delivery.addValueEventListener(capture(listener)) } returns mockk()
        every { delivery.removeEventListener(any<ValueEventListener>()) } returns Unit

        fun child(key: String?, value: Int?) = mockk<DataSnapshot> {
            every { this@mockk.key } returns key
            every { getValue(Int::class.java) } returns value
        }
        fun config(fee: Int?, zones: List<DataSnapshot>, freeOver: Int?) = mockk<DataSnapshot> {
            every { child("fee") } returns child("fee", fee)
            every { child("zones") } returns mockk { every { children } returns zones }
            every { child("freeOver") } returns child("freeOver", freeOver)
        }

        repository.observeDeliveryConfig().test {
            listener.captured.onDataChange(config(300, listOf(child("nairobi", 200), child("bad", -5), child("none", null)), 10000))
            assertEquals(DeliveryConfig(300, mapOf("nairobi" to 200), 10000), awaitItem())

            listener.captured.onDataChange(config(null, emptyList(), 0))
            assertEquals(DeliveryConfig(0, emptyMap(), null), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun stubOrder(remote: OrderRemote?) {
        val snapshot = snapshotOf(remote)
        // The first value of the listener is what the repository reads, as it comes from the phone's own copy
        every { order.addValueEventListener(any<ValueEventListener>()) } answers {
            firstArg<ValueEventListener>().onDataChange(snapshot)
            firstArg()
        }
        every { order.removeEventListener(any<ValueEventListener>()) } returns Unit
    }

    private fun stubArchiveWrite(task: Task<Void>): io.mockk.CapturingSlot<Any> {
        val archivedAt: DatabaseReference = mockk()
        val written = slot<Any>()
        every { order.child("archivedAt") } returns archivedAt
        every { archivedAt.setValue(capture(written)) } returns task
        return written
    }

    @Test
    fun `archive marks a delivered order with the time and writes nothing else`() = runTest {
        stubOrder(sampleOrder(OrderStatus.DELIVERED).toRemote())
        val written = stubArchiveWrite(taskOf(mockk<Void>()))

        val result = repository.archive("o1")

        assertEquals(WriteOutcome.SYNCED, result.getOrThrow())
        assertTrue(written.captured is Long)
    }

    @Test
    fun `archive also works for a cancelled order`() = runTest {
        stubOrder(sampleOrder(OrderStatus.CANCELLED).toRemote())
        stubArchiveWrite(taskOf(mockk<Void>()))

        assertTrue(repository.archive("o1").isSuccess)
    }

    @Test
    fun `archive is refused while the order is still in progress`() = runTest {
        listOf(OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, OrderStatus.CONFIRMED, OrderStatus.OUT_FOR_DELIVERY).forEach { status ->
            stubOrder(sampleOrder(status).toRemote())

            val result = repository.archive("o1")

            assertEquals(status.name, "This order can't be deleted yet.", result.exceptionOrNull()?.message)
        }
        verify(exactly = 0) { order.child("archivedAt") }
    }

    @Test
    fun `archive of an order that is already deleted succeeds without writing again`() = runTest {
        stubOrder(sampleOrder(OrderStatus.DELIVERED).toRemote().copy(archivedAt = 5L))

        assertEquals(WriteOutcome.SYNCED, repository.archive("o1").getOrThrow())
        verify(exactly = 0) { order.child("archivedAt") }
    }

    @Test
    fun `archive of a missing order fails as not found`() = runTest {
        stubOrder(null)

        val error = repository.archive("o1").exceptionOrNull() as UserFacingException

        assertEquals(ErrorKind.NotFound, error.kind)
    }

    @Test
    fun `archive the server never confirms is reported as queued, not hung`() = runTest {
        stubOrder(sampleOrder(OrderStatus.DELIVERED).toRemote())
        val task: Task<Void> = mockk()
        coEvery { task.await() } coAnswers { awaitCancellation() }
        stubArchiveWrite(task)

        assertEquals(WriteOutcome.QUEUED, repository.archive("o1").getOrThrow())
    }

    @Test
    fun `observeOrders hides deleted orders and lists the rest newest first`() = runTest {
        every { currentUser.observeUserId() } returns flowOf("uid1")
        val byUser: Query = mockk()
        val mine: Query = mockk()
        every { orders.orderByChild("userId") } returns byUser
        every { byUser.equalTo("uid1") } returns mine
        fun child(id: String, remote: OrderRemote): DataSnapshot = mockk {
            every { key } returns id
            every { getValue(OrderRemote::class.java) } returns remote
        }
        val old = sampleOrder(OrderStatus.DELIVERED).toRemote().copy(createdAt = 100)
        val deleted = sampleOrder(OrderStatus.DELIVERED).toRemote().copy(createdAt = 300, archivedAt = 5L)
        val recent = sampleOrder(OrderStatus.PAID).toRemote().copy(createdAt = 200)
        val snapshot: DataSnapshot = mockk { every { children } returns listOf(child("a", old), child("b", deleted), child("c", recent)) }
        every { mine.addValueEventListener(any<ValueEventListener>()) } answers {
            firstArg<ValueEventListener>().onDataChange(snapshot)
            firstArg()
        }
        every { mine.removeEventListener(any<ValueEventListener>()) } returns Unit

        repository.observeOrders().test {
            assertEquals(listOf("c", "a"), awaitItem().map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

}
