package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.cart.domain.usecase.ObserveCartLines
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.model.DeliveryConfig
import com.majasociet.nafusitemobileapp.features.orders.domain.model.sampleOrder
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.usecase.PlaceOrder
import com.majasociet.nafusitemobileapp.features.orders.domain.usecase.PlacedOrder
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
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
class CheckoutViewModelTest {

    private val observeCartLines: ObserveCartLines = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val orderRepository: OrderRepository = mockk()
    private val productsRepository: ProductsRepository = mockk(relaxed = true)
    private val placeOrder: PlaceOrder = mockk()
    private val connectivity: ConnectivityRepository = mockk()
    private val online = MutableStateFlow(true)

    private val cartLines = MutableStateFlow(Result.success(emptyList<CartLine>()))
    private val addresses = MutableStateFlow(emptyList<Address>())
    private val config = MutableStateFlow(DeliveryConfig(defaultFee = 300))

    private val ring = Product(id = "1", name = "Ring", price = 2500)
    private val home = Address("a", "Home", "Amina", "+254712345678", "Nairobi", "Kilimani", isDefault = true)
    private val work = Address("b", "Work", "Amina", "+254712345678", "Kiambu", "Thika")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observeCartLines() } returns cartLines
        every { addressRepository.observeAddresses() } returns addresses
        every { orderRepository.observeDeliveryConfig() } returns config
        every { orderRepository.newOrderId() } returns "o1"
        every { connectivity.observeIsOnline() } returns online
        cartLines.value = Result.success(listOf(CartLine(ring, 2)))
        addresses.value = listOf(home, work)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = CheckoutViewModel(observeCartLines, addressRepository, orderRepository, productsRepository, placeOrder, connectivity)

    @Test
    fun `loads lines, default address and totals`() {
        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(home, state.selectedAddress)
        assertEquals(5000, state.subtotal)
        assertEquals(5300, state.total)
        assertTrue(state.canPlace)
    }

    @Test
    fun `a picked address replaces the default`() {
        val vm = viewModel()

        vm.onAddressSelected("b")

        assertEquals(work, vm.state.value.selectedAddress)
    }

    @Test
    fun `without an address the order cannot be placed`() = runTest {
        addresses.value = emptyList()
        val vm = viewModel()

        assertNull(vm.state.value.selectedAddress)
        assertFalse(vm.state.value.canPlace)
        vm.onPlaceOrder()
        coVerify(exactly = 0) { placeOrder(any(), any(), any(), any()) }
    }

    @Test
    fun `an empty cart cannot be ordered`() {
        cartLines.value = Result.success(emptyList())

        assertFalse(viewModel().state.value.canPlace)
    }

    @Test
    fun `a failed fee load shows the error and retry loads again`() {
        var attempts = 0
        every { orderRepository.observeDeliveryConfig() } answers {
            attempts++
            if (attempts == 1) flow { throw UserFacingException("No access") } else config
        }
        val vm = viewModel()
        assertEquals("No access", vm.state.value.error)

        vm.retry()

        assertNull(vm.state.value.error)
        assertEquals(300, vm.state.value.deliveryFee)
    }

    @Test
    fun `the fee follows live changes`() {
        val vm = viewModel()

        config.value = DeliveryConfig(defaultFee = 450)

        assertEquals(450, vm.state.value.deliveryFee)
        assertEquals(5450, vm.state.value.total)
    }

    @Test
    fun `placing the order emits OrderPlaced`() = runTest {
        coEvery { placeOrder(any(), home, 300, "o1") } returns Result.success(PlacedOrder(sampleOrder(), cartCleared = true))
        val vm = viewModel()

        vm.effects.test {
            vm.onPlaceOrder()
            assertEquals(CheckoutEffect.OrderPlaced("o1", true), awaitItem())
        }
        assertFalse(vm.state.value.isPlacing)
    }

    @Test
    fun `a failed order shows the message and a retry reuses the same order id`() = runTest {
        coEvery { placeOrder(any(), any(), any(), any()) } returns Result.failure(UserFacingException("No connection"))
        val vm = viewModel()

        vm.effects.test {
            vm.onPlaceOrder()
            assertEquals(CheckoutEffect.ShowMessage("No connection"), awaitItem())
            vm.onPlaceOrder()
            assertEquals(CheckoutEffect.ShowMessage("No connection"), awaitItem())
        }
        coVerify(exactly = 2) { placeOrder(any(), any(), any(), "o1") }
        io.mockk.verify(exactly = 1) { orderRepository.newOrderId() }
    }

    @Test
    fun `a new order id is made after a successful order`() = runTest {
        every { orderRepository.newOrderId() } returnsMany listOf("o1", "o2")
        coEvery { placeOrder(any(), any(), any(), any()) } returns Result.success(PlacedOrder(sampleOrder(), true))
        val vm = viewModel()

        vm.onPlaceOrder()
        vm.onPlaceOrder()

        coVerify(exactly = 1) { placeOrder(any(), any(), any(), "o1") }
        coVerify(exactly = 1) { placeOrder(any(), any(), any(), "o2") }
    }

    @Test
    fun `an address without a county blocks placing the order`() {
        addresses.value = listOf(home.copy(county = ""))

        assertFalse(viewModel().state.value.canPlace)
    }

    @Test
    fun `delivery fee follows the county of the selected address`() {
        config.value = DeliveryConfig(defaultFee = 300, zones = mapOf("nairobi" to 200, "kiambu" to 250))
        val vm = viewModel()

        assertEquals(200, vm.state.value.deliveryFee)
        vm.onAddressSelected("b")
        assertEquals(250, vm.state.value.deliveryFee)
        assertEquals(5250, vm.state.value.total)
    }

    @Test
    fun `free delivery over the threshold and the hint below it`() {
        config.value = DeliveryConfig(defaultFee = 300, freeOver = 6000)
        val vm = viewModel()

        assertEquals(300, vm.state.value.deliveryFee)
        assertEquals(1000, vm.state.value.amountToFreeDelivery)

        cartLines.value = Result.success(listOf(CartLine(ring, 3)))
        assertEquals(0, vm.state.value.deliveryFee)
        assertNull(vm.state.value.amountToFreeDelivery)
    }

    @Test
    fun `continue needs a complete selected address and a non empty cart`() {
        assertTrue(viewModel().state.value.canContinue)

        addresses.value = listOf(home.copy(county = ""))
        assertFalse(viewModel().state.value.canContinue)
    }

    @Test
    fun `an order cannot be placed while offline`() {
        val vm = viewModel()
        assertTrue(vm.state.value.canPlace)

        online.value = false

        assertFalse(vm.state.value.canPlace)
        assertTrue(vm.state.value.canContinue)

        online.value = true
        assertTrue(vm.state.value.canPlace)
    }
}
