package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
class AddressesViewModelTest {

    private val repository: AddressRepository = mockk()
    private val connectivity: ConnectivityRepository = mockk()
    private val addresses = MutableStateFlow(emptyList<Address>())

    private val home = Address("a", "Home", "Amina", "+254712345678", "Nairobi", "Kilimani", isDefault = true)
    private val work = Address("b", "Work", "Amina", "+254712345678", "Kiambu", "Thika")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.observeAddresses() } returns addresses
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val online = MutableStateFlow(true)

    private fun viewModel(): AddressesViewModel {
        every { connectivity.observeIsOnline() } returns online
        return AddressesViewModel(repository, connectivity)
    }

    @Test
    fun `shows the addresses once loaded`() {
        addresses.value = listOf(home, work)

        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(listOf(home, work), state.addresses)
        assertNull(state.error)
    }

    @Test
    fun `updates when the saved addresses change`() {
        val vm = viewModel()

        addresses.value = listOf(home)

        assertEquals(listOf(home), vm.state.value.addresses)
    }

    @Test
    fun `a failed load shows the message and retry loads again`() {
        var attempts = 0
        every { repository.observeAddresses() } answers {
            attempts++
            if (attempts == 1) flow { throw UserFacingException("No connection") } else addresses
        }
        addresses.value = listOf(home)

        val vm = viewModel()
        assertEquals("No connection", vm.state.value.error)

        vm.retry()

        assertNull(vm.state.value.error)
        assertEquals(listOf(home), vm.state.value.addresses)
    }

    @Test
    fun `canAdd turns false at the limit`() {
        addresses.value = (1..10).map { home.copy(id = "id$it") }

        assertFalse(viewModel().state.value.canAdd)
    }

    @Test
    fun `delete asks first and only deletes after confirming`() = runTest {
        coEvery { repository.delete("b") } returns Result.success(WriteOutcome.SYNCED)
        val vm = viewModel()

        vm.onDeleteRequested(work)
        assertEquals(work, vm.state.value.pendingDelete)
        coVerify(exactly = 0) { repository.delete(any()) }

        vm.onDeleteConfirmed()

        assertNull(vm.state.value.pendingDelete)
        coVerify(exactly = 1) { repository.delete("b") }
    }

    @Test
    fun `dismissing the dialog deletes nothing`() {
        val vm = viewModel()
        vm.onDeleteRequested(work)

        vm.onDeleteDismissed()

        assertNull(vm.state.value.pendingDelete)
        coVerify(exactly = 0) { repository.delete(any()) }
    }

    @Test
    fun `a failed delete sends a message`() = runTest {
        coEvery { repository.delete("b") } returns Result.failure(UserFacingException("Could not delete"))
        val vm = viewModel()

        vm.effects.test {
            vm.onDeleteRequested(work)
            vm.onDeleteConfirmed()
            assertEquals(AddressesEffect.ShowMessage("Could not delete"), awaitItem())
        }
    }

    @Test
    fun `set default calls the repository and reports a failure`() = runTest {
        coEvery { repository.setDefault("b") } returns Result.failure(UserFacingException("Nope"))
        val vm = viewModel()

        vm.effects.test {
            vm.onSetDefault("b")
            assertEquals(AddressesEffect.ShowMessage("Nope"), awaitItem())
        }
        coVerify(exactly = 1) { repository.setDefault("b") }
    }

    @Test
    fun `the list knows when the phone is offline`() {
        val vm = viewModel()
        assertFalse(vm.state.value.isOffline)

        online.value = false

        assertTrue(vm.state.value.isOffline)
    }

    @Test
    fun `a change made offline says it will sync later`() = runTest {
        coEvery { repository.setDefault("b") } returns Result.success(WriteOutcome.QUEUED)
        val vm = viewModel()

        vm.effects.test {
            vm.onSetDefault("b")
            assertEquals(AddressesEffect.ShowMessage(SAVED_OFFLINE_MESSAGE), awaitItem())
        }
    }

    @Test
    fun `a confirmed change shows no message`() = runTest {
        coEvery { repository.setDefault("b") } returns Result.success(WriteOutcome.SYNCED)
        val vm = viewModel()

        vm.effects.test {
            vm.onSetDefault("b")
            expectNoEvents()
        }
    }
}
