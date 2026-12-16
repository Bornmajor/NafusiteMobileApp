package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.usecase.RemoveOrderedItemsFromCart
import com.majasociet.nafusitemobileapp.features.payments.domain.repository.PaymentRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrdersViewModelsTest {

    private val repository: OrderRepository = mockk()
    private val connectivity: ConnectivityRepository = mockk()
    private val payments: PaymentRepository = mockk()
    private val removeFromCart: RemoveOrderedItemsFromCart = mockk(relaxed = true)
    private val online = MutableStateFlow(true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    // Orders list

    @Test
    fun `orders list shows the orders and follows live changes`() {
        val orders = MutableStateFlow(emptyList<Order>())
        every { repository.observeOrders() } returns orders
        val vm = OrdersViewModel(repository)
        assertFalse(vm.state.value.isLoading)
        assertTrue(vm.state.value.orders.isEmpty())

        orders.value = listOf(sampleOrder())

        assertEquals(1, vm.state.value.orders.size)
    }

    @Test
    fun `orders list failure shows the message and retry loads again`() {
        var attempts = 0
        every { repository.observeOrders() } answers {
            attempts++
            if (attempts == 1) flow { throw UserFacingException("No connection") } else MutableStateFlow(listOf(sampleOrder()))
        }
        val vm = OrdersViewModel(repository)
        assertEquals("No connection", vm.state.value.error)

        vm.retry()

        assertNull(vm.state.value.error)
        assertEquals(1, vm.state.value.orders.size)
    }

    @Test
    fun `swiping a finished order asks first and deletes nothing yet`() {
        every { repository.observeOrders() } returns MutableStateFlow(emptyList())
        val vm = OrdersViewModel(repository)
        val delivered = sampleOrder(OrderStatus.DELIVERED)

        vm.onDeleteRequested(delivered)

        assertEquals(delivered, vm.state.value.pendingDelete)
        coVerify(exactly = 0) { repository.archive(any()) }
    }

    @Test
    fun `an order still in progress cannot be swiped to delete`() {
        every { repository.observeOrders() } returns MutableStateFlow(emptyList())
        val vm = OrdersViewModel(repository)

        OrderStatus.entries.filter { !it.isFinal }.forEach { vm.onDeleteRequested(sampleOrder(it)) }

        assertNull(vm.state.value.pendingDelete)
    }

    @Test
    fun `confirming archives the order and says it was deleted`() = runTest {
        every { repository.observeOrders() } returns MutableStateFlow(emptyList())
        coEvery { repository.archive("o1") } returns Result.success(WriteOutcome.SYNCED)
        val vm = OrdersViewModel(repository)
        vm.onDeleteRequested(sampleOrder(OrderStatus.CANCELLED))

        vm.effects.test {
            vm.onDeleteConfirmed()
            assertEquals(OrdersEffect.ShowMessage("Order deleted"), awaitItem())
        }
        assertNull(vm.state.value.pendingDelete)
        coVerify { repository.archive("o1") }
    }

    @Test
    fun `a delete saved only on the phone says it will sync`() = runTest {
        every { repository.observeOrders() } returns MutableStateFlow(emptyList())
        coEvery { repository.archive("o1") } returns Result.success(WriteOutcome.QUEUED)
        val vm = OrdersViewModel(repository)
        vm.onDeleteRequested(sampleOrder(OrderStatus.DELIVERED))

        vm.effects.test {
            vm.onDeleteConfirmed()
            assertEquals(OrdersEffect.ShowMessage("Order deleted. It will sync when you're back online."), awaitItem())
        }
    }

    @Test
    fun `backing out of the dialog deletes nothing`() {
        every { repository.observeOrders() } returns MutableStateFlow(emptyList())
        val vm = OrdersViewModel(repository)
        vm.onDeleteRequested(sampleOrder(OrderStatus.DELIVERED))

        vm.onDeleteDismissed()
        vm.onDeleteConfirmed()

        assertNull(vm.state.value.pendingDelete)
        coVerify(exactly = 0) { repository.archive(any()) }
    }

    @Test
    fun `a failed delete shows its message`() = runTest {
        every { repository.observeOrders() } returns MutableStateFlow(emptyList())
        coEvery { repository.archive("o1") } returns Result.failure(UserFacingException("Can't delete"))
        val vm = OrdersViewModel(repository)
        vm.onDeleteRequested(sampleOrder(OrderStatus.DELIVERED))

        vm.effects.test {
            vm.onDeleteConfirmed()
            assertEquals(OrdersEffect.ShowMessage("Can't delete"), awaitItem())
        }
    }

    // Order detail

    private fun detail(order: MutableStateFlow<Order?>): OrderDetailViewModel {
        every { repository.observeOrder("o1") } returns order
        every { connectivity.observeIsOnline() } returns online
        return OrderDetailViewModel(repository, payments, removeFromCart, connectivity, SavedStateHandle(mapOf("orderId" to "o1")))
    }

    @Test
    fun `detail follows the live order`() {
        val order = MutableStateFlow<Order?>(sampleOrder(OrderStatus.PENDING_PAYMENT))
        val vm = detail(order)
        assertTrue(vm.state.value.canCancel)

        order.value = sampleOrder(OrderStatus.PAID)

        assertEquals(OrderStatus.PAID, vm.state.value.order?.status)
        assertFalse(vm.state.value.canCancel)
    }

    @Test
    fun `detail of a missing order says not found`() {
        assertTrue(detail(MutableStateFlow(null)).state.value.notFound)
    }

    @Test
    fun `cancel asks first and only cancels after confirming`() = runTest {
        coEvery { repository.cancel("o1") } returns Result.success(Unit)
        val vm = detail(MutableStateFlow(sampleOrder()))

        vm.onCancelRequested()
        assertTrue(vm.state.value.showCancelConfirm)
        coVerify(exactly = 0) { repository.cancel(any()) }

        vm.effects.test {
            vm.onCancelConfirmed()
            assertEquals(OrderDetailEffect.ShowMessage("Order cancelled"), awaitItem())
        }
        assertFalse(vm.state.value.showCancelConfirm)
        assertFalse(vm.state.value.isCancelling)
    }

    @Test
    fun `dismissing the dialog cancels nothing`() {
        val vm = detail(MutableStateFlow(sampleOrder()))
        vm.onCancelRequested()

        vm.onCancelDismissed()

        assertFalse(vm.state.value.showCancelConfirm)
        coVerify(exactly = 0) { repository.cancel(any()) }
    }

    @Test
    fun `a failed cancel shows the message`() = runTest {
        coEvery { repository.cancel("o1") } returns Result.failure(UserFacingException("Can't cancel"))
        val vm = detail(MutableStateFlow(sampleOrder()))

        vm.effects.test {
            vm.onCancelConfirmed()
            assertEquals(OrderDetailEffect.ShowMessage("Can't cancel"), awaitItem())
        }
    }

    @Test
    fun `a paid order cannot be cancelled from the view model either`() {
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.PAID)))

        vm.onCancelConfirmed()

        coVerify(exactly = 0) { repository.cancel(any()) }
    }

    @Test
    fun `cancelling waits until the phone is online`() {
        val vm = detail(MutableStateFlow(sampleOrder()))
        assertTrue(vm.state.value.canCancel)

        online.value = false

        assertTrue(vm.state.value.showCancel)
        assertFalse(vm.state.value.canCancel)
        vm.onCancelConfirmed()
        coVerify(exactly = 0) { repository.cancel(any()) }
    }

    @Test
    fun `delete is offered for a finished order, cancel for an unpaid one, and neither in between`() {
        val delivered = detail(MutableStateFlow(sampleOrder(OrderStatus.DELIVERED))).state.value
        assertTrue(delivered.showDelete)
        assertFalse(delivered.showCancel)

        val unpaid = detail(MutableStateFlow(sampleOrder(OrderStatus.PENDING_PAYMENT))).state.value
        assertTrue(unpaid.showCancel)
        assertFalse(unpaid.showDelete)

        val paid = detail(MutableStateFlow(sampleOrder(OrderStatus.PAID))).state.value
        assertFalse(paid.showCancel)
        assertFalse(paid.showDelete)
    }

    @Test
    fun `delete asks first, then archives and leaves the screen`() = runTest {
        coEvery { repository.archive("o1") } returns Result.success(WriteOutcome.SYNCED)
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.DELIVERED)))

        vm.onDeleteRequested()
        assertTrue(vm.state.value.showDeleteConfirm)
        coVerify(exactly = 0) { repository.archive(any()) }

        vm.effects.test {
            vm.onDeleteConfirmed()
            assertEquals(OrderDetailEffect.Deleted("Order deleted"), awaitItem())
        }
        assertFalse(vm.state.value.showDeleteConfirm)
        assertFalse(vm.state.value.isDeleting)
    }

    @Test
    fun `dismissing the delete dialog deletes nothing`() {
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.DELIVERED)))
        vm.onDeleteRequested()

        vm.onDeleteDismissed()

        assertFalse(vm.state.value.showDeleteConfirm)
        coVerify(exactly = 0) { repository.archive(any()) }
    }

    @Test
    fun `a failed delete stays on the screen and shows the message`() = runTest {
        coEvery { repository.archive("o1") } returns Result.failure(UserFacingException("Can't delete"))
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.DELIVERED)))

        vm.effects.test {
            vm.onDeleteConfirmed()
            assertEquals(OrderDetailEffect.ShowMessage("Can't delete"), awaitItem())
        }
    }

    @Test
    fun `an order still in progress cannot be deleted from the view model either`() {
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.PAID)))

        vm.onDeleteConfirmed()

        coVerify(exactly = 0) { repository.archive(any()) }
    }

    @Test
    fun `deleting works while offline and says it will sync`() = runTest {
        coEvery { repository.archive("o1") } returns Result.success(WriteOutcome.QUEUED)
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.DELIVERED)))
        online.value = false
        assertTrue(vm.state.value.canDelete)

        vm.effects.test {
            vm.onDeleteConfirmed()
            assertEquals(OrderDetailEffect.Deleted("Order deleted. It will sync when you're back online."), awaitItem())
        }
    }

}
