package com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.NotificationType
import com.majasociet.nafusitemobileapp.features.notifications.domain.repository.NotificationRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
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
class NotificationsViewModelTest {

    private val repository: NotificationRepository = mockk()
    private val inbox = MutableStateFlow(emptyList<Notification>())

    private val unreadOrder = Notification("a", "Order shipped", "On its way", 300, false, NotificationType.ORDER, "order1")
    private val unreadPromo = Notification("b", "Sale", "20% off", 200, false, NotificationType.PROMO)
    private val read = Notification("c", "Welcome", "Hello", 100, true, NotificationType.INFO)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.observeNotifications() } returns inbox
        coEvery { repository.markRead(any()) } returns Result.success(Unit)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = NotificationsViewModel(repository)

    @Test
    fun `shows the inbox once loaded and counts the unread`() {
        inbox.value = listOf(unreadOrder, unreadPromo, read)

        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(3, state.notifications.size)
        assertEquals(2, state.unreadCount)
        assertTrue(state.hasUnread)
        assertNull(state.error)
    }

    @Test
    fun `an empty inbox is loaded, not loading`() {
        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertTrue(state.notifications.isEmpty())
        assertFalse(state.hasUnread)
    }

    @Test
    fun `the count follows changes`() {
        val vm = viewModel()

        inbox.value = listOf(unreadOrder)
        assertEquals(1, vm.state.value.unreadCount)

        inbox.value = listOf(unreadOrder.copy(isRead = true))
        assertEquals(0, vm.state.value.unreadCount)
    }

    @Test
    fun `opening an unread message marks it read`() {
        inbox.value = listOf(unreadPromo)

        viewModel().onOpen(unreadPromo)

        coVerify { repository.markRead(listOf("b")) }
    }

    @Test
    fun `opening a read message does not write again`() {
        viewModel().onOpen(read)

        coVerify(exactly = 0) { repository.markRead(any()) }
    }

    @Test
    fun `opening a message about an order opens that order`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onOpen(unreadOrder)
            assertEquals(NotificationsEffect.OpenOrder("order1"), awaitItem())
        }
    }

    @Test
    fun `opening a message with no order only marks it read`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onOpen(unreadPromo)
            expectNoEvents()
        }
        coVerify { repository.markRead(listOf("b")) }
    }

    @Test
    fun `mark all as read sends every unread id`() {
        inbox.value = listOf(unreadOrder, unreadPromo, read)

        viewModel().onMarkAllRead()

        coVerify { repository.markRead(listOf("a", "b")) }
    }

    @Test
    fun `mark all as read with nothing unread writes nothing`() {
        inbox.value = listOf(read)

        viewModel().onMarkAllRead()

        coVerify(exactly = 0) { repository.markRead(any()) }
    }

    @Test
    fun `a failed update shows its message`() = runTest {
        coEvery { repository.markRead(any()) } returns Result.failure(UserFacingException("Could not update"))
        val vm = viewModel()

        vm.effects.test {
            vm.onOpen(unreadPromo)
            assertEquals(NotificationsEffect.ShowMessage("Could not update"), awaitItem())
        }
    }

    @Test
    fun `a failed load shows the message and retry loads again`() {
        var attempts = 0
        every { repository.observeNotifications() } answers {
            attempts++
            if (attempts == 1) flow { throw UserFacingException("No connection") } else inbox
        }
        val vm = viewModel()

        assertEquals("No connection", vm.state.value.error)
        assertFalse(vm.state.value.isLoading)

        inbox.value = listOf(read)
        vm.retry()

        assertNull(vm.state.value.error)
        assertEquals(1, vm.state.value.notifications.size)
    }
}
