package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.payments.domain.model.PaymentReceipt
import com.majasociet.nafusitemobileapp.features.orders.domain.usecase.RemoveOrderedItemsFromCart
import com.majasociet.nafusitemobileapp.features.payments.domain.repository.PaymentRepository
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderDetailPaymentTest {

    private val orders: OrderRepository = mockk()
    private val payments: PaymentRepository = mockk()
    private val removeFromCart: RemoveOrderedItemsFromCart = mockk(relaxed = true)
    private val connectivity: ConnectivityRepository = mockk()
    private val online = MutableStateFlow(true)
    private val approved = """{"paymentMethodData":{"tokenizationData":{"token":"gp-token"}}}"""

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun detail(order: MutableStateFlow<Order?> = MutableStateFlow(sampleOrder())): OrderDetailViewModel {
        every { orders.observeOrder("o1") } returns order
        every { connectivity.observeIsOnline() } returns online
        return OrderDetailViewModel(orders, payments, removeFromCart, connectivity, SavedStateHandle(mapOf("orderId" to "o1")))
    }

    @Test
    fun `the pay button shows only for an unpaid order on a phone that has Google Pay`() {
        val vm = detail()
        assertFalse(vm.state.value.showPayButton)

        vm.onGooglePayAvailability(true)

        assertTrue(vm.state.value.showPayButton)
        assertTrue(vm.state.value.canPay)
    }

    @Test
    fun `a phone without Google Pay gets a hint instead of the button`() {
        val vm = detail()

        vm.onGooglePayAvailability(false)

        assertFalse(vm.state.value.showPayButton)
        assertTrue(vm.state.value.showPayUnavailable)
    }

    @Test
    fun `a paid order has nothing to pay`() {
        val vm = detail(MutableStateFlow(sampleOrder(OrderStatus.PAID)))
        vm.onGooglePayAvailability(true)

        assertFalse(vm.state.value.showPay)
        assertFalse(vm.state.value.canPay)
    }

    @Test
    fun `offline the button cannot be used`() {
        val vm = detail()
        vm.onGooglePayAvailability(true)

        online.value = false

        assertTrue(vm.state.value.showPayButton)
        assertFalse(vm.state.value.canPay)
        online.value = true
    }

    @Test
    fun `tapping pay opens the sheet for the order total and blocks a second tap`() = runTest {
        val vm = detail()
        vm.onGooglePayAvailability(true)

        vm.effects.test {
            vm.onPayClicked()
            val effect = awaitItem() as OrderDetailEffect.LaunchGooglePay
            assertTrue(effect.requestJson.contains("6500.00"))
        }
        assertTrue(vm.state.value.isPaying)
        assertFalse(vm.state.value.canPay)
        assertFalse(vm.state.value.canCancel)
    }

    @Test
    fun `closing the sheet lets the customer try again`() {
        val vm = detail()
        vm.onGooglePayAvailability(true)
        vm.onPayClicked()

        vm.onGooglePayCancelled()

        assertTrue(vm.state.value.canPay)
    }

    @Test
    fun `an approved card sends the token and order id to the server`() = runTest {
        coEvery { payments.payWithGooglePay("o1", "gp-token") } returns Result.success(PaymentReceipt("ref", false))
        val vm = detail()
        vm.onGooglePayAvailability(true)
        vm.onPayClicked()

        vm.effects.test {
            skipItems(1) // the sheet request queued by the tap
            vm.onGooglePayResult(approved)
            assertEquals(OrderDetailEffect.ShowMessage("Payment received. Thank you!"), awaitItem())
        }
        coVerify { payments.payWithGooglePay("o1", "gp-token") }
        assertFalse(vm.state.value.isPaying)
    }

    @Test
    fun `a declined payment shows the server message and the order can be paid again`() = runTest {
        coEvery { payments.payWithGooglePay(any(), any()) } returns Result.failure(UserFacingException("Declined"))
        val vm = detail()
        vm.onGooglePayAvailability(true)
        vm.onPayClicked()

        vm.effects.test {
            skipItems(1) // the sheet request queued by the tap
            vm.onGooglePayResult(approved)
            assertEquals(OrderDetailEffect.ShowMessage("Declined"), awaitItem())
        }
        assertTrue(vm.state.value.canPay)
    }

    @Test
    fun `an answer without a token is not sent to the server`() = runTest {
        val vm = detail()
        vm.onGooglePayAvailability(true)
        vm.onPayClicked()

        vm.effects.test {
            skipItems(1) // the sheet request queued by the tap
            vm.onGooglePayResult("{}")
            assertTrue(awaitItem() is OrderDetailEffect.ShowMessage)
        }
        coVerify(exactly = 0) { payments.payWithGooglePay(any(), any()) }
        assertTrue(vm.state.value.canPay)
    }

    @Test
    fun `offline there is one note that names what needs a connection`() {
        val vm = detail()
        assertEquals(null, vm.state.value.offlineNote)

        online.value = false
        assertEquals("You are offline. Connect to the internet to cancel this order.", vm.state.value.offlineNote)

        vm.onGooglePayAvailability(true)
        assertEquals("You are offline. Connect to the internet to pay or cancel this order.", vm.state.value.offlineNote)
        online.value = true
        assertEquals(null, vm.state.value.offlineNote)
    }

    @Test
    fun `a paid order's items leave the cart only after the payment succeeds`() = runTest {
        coEvery { payments.payWithGooglePay(any(), any()) } returns Result.success(PaymentReceipt("ref", false))
        val vm = detail()
        vm.onGooglePayAvailability(true)
        vm.onPayClicked()

        vm.onGooglePayResult(approved)

        coVerify(exactly = 1) { removeFromCart(match { it.id == "o1" }) }
    }

    @Test
    fun `a failed payment leaves the cart alone`() = runTest {
        coEvery { payments.payWithGooglePay(any(), any()) } returns Result.failure(UserFacingException("Declined"))
        val vm = detail()
        vm.onGooglePayAvailability(true)
        vm.onPayClicked()

        vm.onGooglePayResult(approved)

        coVerify(exactly = 0) { removeFromCart(any()) }
    }
}
