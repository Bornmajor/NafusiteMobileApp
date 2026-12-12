package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.auth.domain.repository.AuthRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationViewModelTest {

    private val authRepository: AuthRepository = mockk()
    private val savedState = SavedStateHandle()
    private lateinit var viewModel: RegistrationViewModel

    /** A date of birth that is certainly over 18, in the app's dd/MM/yyyy format. */
    private val adultDob: String = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        .format(Calendar.getInstance().apply { add(Calendar.YEAR, -30) }.time)

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        viewModel = RegistrationViewModel(authRepository, savedState)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fillBasicInfo(first: String = "John", last: String = "Doe", email: String = "john@example.com") {
        viewModel.onFirstNameChange(first)
        viewModel.onLastNameChange(last)
        viewModel.onEmailChange(email)
        viewModel.onDateOfBirthChange(adultDob)
    }

    @Test
    fun `next is enabled only when every field of step 1 is filled`() {
        assertFalse(viewModel.state.value.basicInfoComplete)
        viewModel.onFirstNameChange("John")
        viewModel.onLastNameChange("Doe")
        viewModel.onEmailChange("john@example.com")
        assertFalse(viewModel.state.value.basicInfoComplete)
        viewModel.onDateOfBirthChange(adultDob)
        assertTrue(viewModel.state.value.basicInfoComplete)
    }

    @Test
    fun `valid step 1 asks to go to preferences`() = runTest {
        fillBasicInfo()

        viewModel.effects.test {
            viewModel.submitBasicInfo()
            assertEquals(RegistrationEffect.GoToPreferences, awaitItem())
        }
    }

    @Test
    fun `invalid step 1 shows a message on each bad field and stays`() = runTest {
        fillBasicInfo(first = "John Paul", last = "Doe Smith", email = "nope")

        viewModel.effects.test {
            viewModel.submitBasicInfo()
            expectNoEvents()
        }
        val state = viewModel.state.value
        assertEquals("First name must be a single word", state.firstNameError)
        assertEquals("Last name must be a single word", state.lastNameError)
        assertEquals("Invalid email address", state.emailError)
    }

    @Test
    fun `under 18 shows an age message`() = runTest {
        fillBasicInfo()
        val teen = SimpleDateFormat("dd/MM/yyyy", Locale.US)
            .format(Calendar.getInstance().apply { add(Calendar.YEAR, -10) }.time)
        viewModel.onDateOfBirthChange(teen)

        viewModel.submitBasicInfo()

        assertEquals("You must be at least 18 years old", viewModel.state.value.dateError)
    }

    @Test
    fun `typing clears that field's message`() {
        fillBasicInfo(email = "nope")
        viewModel.submitBasicInfo()

        viewModel.onEmailChange("nope2")

        assertEquals("", viewModel.state.value.emailError)
    }

    @Test
    fun `step 2 needs a choice before going on`() = runTest {
        viewModel.effects.test {
            viewModel.submitPreferences()
            expectNoEvents()

            viewModel.onPreferencesChange(setOf("Rings"))
            viewModel.submitPreferences()
            assertEquals(RegistrationEffect.GoToPassword, awaitItem())
        }
    }

    @Test
    fun `register is enabled only for a strong matching password`() {
        viewModel.onPasswordChange("weak")
        viewModel.onConfirmPasswordChange("weak")
        assertFalse(viewModel.state.value.passwordReady)

        viewModel.onPasswordChange("Password1!")
        assertEquals("Passwords do not match", viewModel.state.value.confirmPasswordError)
        assertFalse(viewModel.state.value.passwordReady)

        viewModel.onConfirmPasswordChange("Password1!")
        assertEquals("", viewModel.state.value.confirmPasswordError)
        assertTrue(viewModel.state.value.passwordReady)
    }

    @Test
    fun `registering sends everything typed across the steps and then resets the form`() = runTest {
        fillBasicInfo()
        viewModel.onPreferencesChange(setOf("Rings"))
        viewModel.onPasswordChange("Password1!")
        viewModel.onConfirmPasswordChange("Password1!")
        coEvery {
            authRepository.registerNewUser("john@example.com", "John", "Doe", adultDob, "Password1!", listOf("Rings"))
        } returns Result.success(Unit)

        viewModel.effects.test {
            viewModel.submitRegistration()
            assertEquals(RegistrationEffect.Registered, awaitItem())
        }

        assertEquals(RegistrationState(), viewModel.state.value)
    }

    @Test
    fun `a failed registration keeps the form and reports a friendly message`() = runTest {
        fillBasicInfo()
        viewModel.onPreferencesChange(setOf("Rings"))
        viewModel.onPasswordChange("Password1!")
        viewModel.onConfirmPasswordChange("Password1!")
        coEvery { authRepository.registerNewUser(any(), any(), any(), any(), any(), any()) } returns
            Result.failure(UserFacingException("That email is already registered."))

        viewModel.effects.test {
            viewModel.submitRegistration()
            assertEquals(RegistrationEffect.RegistrationFailed("That email is already registered."), awaitItem())
        }

        assertFalse(viewModel.state.value.isLoading)
        assertEquals("john@example.com", viewModel.state.value.email)
    }

    @Test
    fun `register does nothing while the password is not ready`() = runTest {
        viewModel.submitRegistration()
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.registerNewUser(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `typed details survive a recreated ViewModel but passwords do not`() {
        fillBasicInfo()
        viewModel.onPreferencesChange(setOf("Rings", "Anklets"))
        viewModel.onPasswordChange("Password1!")

        val recreated = RegistrationViewModel(authRepository, savedState)

        assertEquals("John", recreated.state.value.firstName)
        assertEquals("john@example.com", recreated.state.value.email)
        assertEquals(adultDob, recreated.state.value.dateOfBirth)
        assertEquals(setOf("Rings", "Anklets"), recreated.state.value.preferences)
        assertEquals("", recreated.state.value.password)
    }
}
