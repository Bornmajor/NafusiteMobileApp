package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.SavedAddress
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressError
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.features.profile.domain.model.User
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import com.majasociet.nafusitemobileapp.shared.auth.Session
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddressFormViewModelTest {

    private val repository: AddressRepository = mockk()
    private val profileRepository: ProfileRepository = mockk()
    private val session = MutableStateFlow<Session>(Session.SignedIn("u1"))
    private val sessionProvider: SessionProvider = mockk { every { this@mockk.session } returns this@AddressFormViewModelTest.session }

    private val valid = AddressInput("Home", "Amina", "0712345678", "Nairobi", "Kilimani", "Block B")
    private val saved = Address("a1", "Work", "Brian", "+254722000111", "Kiambu", "Thika", "Gate 4", isDefault = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { profileRepository.getUserProfile(any()) } returns Result.success(User(id = "u1", firstName = "Amina", lastName = "Otieno"))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(id: String? = null, extra: Map<String, Any?> = emptyMap()) =
        AddressFormViewModel(repository, profileRepository, sessionProvider, SavedStateHandle(mapOf<String, Any?>("addressId" to id) + extra))

    private fun AddressFormViewModel.fill(input: AddressInput = valid) {
        onLabelChange(input.label)
        onRecipientNameChange(input.recipientName)
        onPhoneChange(input.phone)
        onCountyChange(input.county)
        onAreaChange(input.area)
        onAdditionalInfoChange(input.additionalInfo)
    }

    @Test
    fun `new form starts with the customer name and shows no errors`() {
        val state = viewModel().state.value

        assertFalse(state.isEditing)
        assertEquals(AddressInput(recipientName = "Amina Otieno"), state.form)
        assertTrue(state.visibleErrors.isEmpty())
    }

    @Test
    fun `saving an invalid form shows every error and sends nothing`() {
        val vm = viewModel()
        vm.onRecipientNameChange("")

        vm.save()

        assertEquals(
            setOf(AddressError.RECIPIENT_BLANK, AddressError.PHONE_INVALID, AddressError.COUNTY_INVALID, AddressError.AREA_BLANK),
            vm.state.value.visibleErrors,
        )
        coVerify(exactly = 0) { repository.save(any(), any()) }
    }

    @Test
    fun `errors clear as the fields are fixed after a failed attempt`() {
        val vm = viewModel()
        vm.save()

        vm.onPhoneChange("0712345678")

        assertFalse(AddressError.PHONE_INVALID in vm.state.value.visibleErrors)
        assertTrue(AddressError.COUNTY_INVALID in vm.state.value.visibleErrors)
    }

    @Test
    fun `saving a valid new form calls the repository without an id and emits Saved`() = runTest {
        coEvery { repository.save(valid, null) } returns Result.success(SavedAddress("a9", WriteOutcome.SYNCED))
        val vm = viewModel()
        vm.fill()

        vm.effects.test {
            vm.save()
            assertEquals(AddressFormEffect.Saved("a9"), awaitItem())
        }
        assertFalse(vm.state.value.isSaving)
        coVerify(exactly = 1) { repository.save(valid, null) }
    }

    @Test
    fun `a failed save keeps the form and sends the message`() = runTest {
        coEvery { repository.save(any(), any()) } returns Result.failure(UserFacingException("No connection"))
        val vm = viewModel()
        vm.fill()

        vm.effects.test {
            vm.save()
            assertEquals(AddressFormEffect.ShowMessage("No connection"), awaitItem())
        }
        assertEquals(valid, vm.state.value.form)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun `editing loads the address into the form and saves with its id`() = runTest {
        coEvery { repository.getAddress("a1") } returns Result.success(saved)
        val expected = AddressInput("Work", "Brian", "+254722000111", "Kiambu", "Thika", "Gate 4")
        coEvery { repository.save(expected, "a1") } returns Result.success(SavedAddress("a1", WriteOutcome.SYNCED))

        val vm = viewModel("a1")

        assertTrue(vm.state.value.isEditing)
        assertEquals(expected, vm.state.value.form)
        vm.save()
        coVerify(exactly = 1) { repository.save(expected, "a1") }
    }

    @Test
    fun `a failed load shows the error and retry loads again`() {
        coEvery { repository.getAddress("a1") } returns Result.failure(UserFacingException("Gone"))
        val vm = viewModel("a1")
        assertEquals("Gone", vm.state.value.loadError)

        coEvery { repository.getAddress("a1") } returns Result.success(saved)
        vm.retryLoad()

        assertEquals(null, vm.state.value.loadError)
        assertEquals("Brian", vm.state.value.form.recipientName)
    }

    @Test
    fun `typed text is restored from saved state and an edit is not reloaded`() {
        val vm = viewModel("a1", mapOf("prefilled" to true, "recipientName" to "Typed"))

        assertEquals("Typed", vm.state.value.form.recipientName)
        coVerify(exactly = 0) { repository.getAddress(any()) }
    }

    @Test
    fun `typing is written to saved state`() {
        val handle = SavedStateHandle()
        val vm = AddressFormViewModel(repository, profileRepository, sessionProvider, handle)

        vm.onAreaChange("Nakuru")

        assertEquals("Nakuru", handle.get<String>("area"))
        assertNotNull(vm.state.value)
    }

    @Test
    fun `changing the county clears the area but keeping it does not`() {
        val vm = viewModel()
        vm.onCountyChange("Nairobi")
        vm.onAreaChange("Kilimani")

        vm.onCountyChange("Nairobi")
        assertEquals("Kilimani", vm.state.value.form.area)

        vm.onCountyChange("Mombasa")
        assertEquals("", vm.state.value.form.area)
    }

    @Test
    fun `suggestions follow the county and what is typed`() {
        val vm = viewModel()
        vm.onCountyChange("Nai")
        assertTrue("Nairobi" in vm.state.value.countyOptions)
        assertTrue(vm.state.value.areaOptions.isEmpty())

        vm.onCountyChange("Nairobi")
        vm.onAreaChange("kili")
        assertEquals(listOf("Kilimani"), vm.state.value.areaOptions)
    }

    @Test
    fun `a failed profile load leaves the name empty`() {
        coEvery { profileRepository.getUserProfile(any()) } returns Result.failure(UserFacingException("No connection"))

        assertEquals("", viewModel().state.value.form.recipientName)
    }

    @Test
    fun `signed out leaves the name empty and does not load the profile`() {
        session.value = Session.SignedOut

        assertEquals("", viewModel().state.value.form.recipientName)
        coVerify(exactly = 0) { profileRepository.getUserProfile(any()) }
    }

    @Test
    fun `a name already typed or restored is not replaced`() {
        val vm = viewModel(extra = mapOf("recipientName" to "Brian"))

        assertEquals("Brian", vm.state.value.form.recipientName)
        coVerify(exactly = 0) { profileRepository.getUserProfile(any()) }
    }

    @Test
    fun `editing does not prefill the customer name`() {
        coEvery { repository.getAddress("a1") } returns Result.success(saved)

        assertEquals("Brian", viewModel("a1").state.value.form.recipientName)
    }

    @Test
    fun `saving while offline tells the screen it is queued`() = runTest {
        coEvery { repository.save(valid, null) } returns Result.success(SavedAddress("a9", WriteOutcome.QUEUED))
        val vm = viewModel()
        vm.fill()

        vm.effects.test {
            vm.save()
            assertEquals(AddressFormEffect.Saved("a9", queued = true), awaitItem())
        }
    }
}
