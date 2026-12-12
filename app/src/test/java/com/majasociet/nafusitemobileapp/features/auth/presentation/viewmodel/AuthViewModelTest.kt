package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.auth.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.just
import io.mockk.Runs
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private lateinit var viewModel: AuthViewModel
    private val authRepository: AuthRepository = mockk()
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = AuthViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `registerUser success should emit SubmitRegistrationSuccess event`() = runTest {
        // Given
        val email = "test@example.com"
        val firstName = "John"
        val lastName = "Doe"
        val dob = "1990-01-01"
        val password = "password123"
        val preferences = listOf("Tech", "Science")

        coEvery {
            authRepository.registerNewUser(email, firstName, lastName, dob, password, preferences)
        } returns Result.success(Unit)

        // When & Then
        viewModel.effects.test {
            viewModel.registerUser(email, firstName, lastName, dob, password, preferences)
            val event = awaitItem()
            assert(event is AuthEffect.Registered)
        }

        viewModel.state.test {
            // Initial state
            assertEquals(false, awaitItem().isLoading)
        }
    }

    @Test
    fun `registerUser failure should emit SubmitRegistrationFailure event`() = runTest {
        // Given
        val errorMessage = "Registration failed"
        coEvery {
            authRepository.registerNewUser(any(), any(), any(), any(), any(), any())
        } returns Result.failure(UserFacingException(errorMessage))

        // When & Then
        viewModel.effects.test {
            viewModel.registerUser("test@example.com", "John", "Doe", "1990-01-01", "password", emptyList())
            val event = awaitItem()
            assert(event is AuthEffect.RegistrationFailed)
            assertEquals(errorMessage, (event as AuthEffect.RegistrationFailed).message)
        }
    }

    @Test
    fun `loginUser success should update state and emit SubmitLoginSuccess event`() = runTest {
        // Given
        val email = "test@example.com"
        val password = "password123"
        val userId = "user123"

        coEvery {
            authRepository.loginUser(email, password)
        } returns Result.success(userId)

        // When & Then
        viewModel.effects.test {
            viewModel.loginUser(email, password)
            val event = awaitItem()
            assert(event is AuthEffect.LoggedIn)
            assertEquals(userId, (event as AuthEffect.LoggedIn).userId)
        }

        assertEquals(true, viewModel.state.value.isLogin)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun `loginUser failure should emit SubmitLoginFailure event`() = runTest {
        // Given
        val errorMessage = "Invalid credentials"
        coEvery {
            authRepository.loginUser(any(), any())
        } returns Result.failure(UserFacingException(errorMessage))

        // When & Then
        viewModel.effects.test {
            viewModel.loginUser("test@example.com", "wrong_password")
            val event = awaitItem()
            assert(event is AuthEffect.LoginFailed)
            assertEquals(errorMessage, (event as AuthEffect.LoginFailed).message)
        }

        assertEquals(false, viewModel.state.value.isLogin)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun `logoutUser signs out and sets isLogin to false`() = runTest {
        // Given
        every { authRepository.logout() } just Runs

        // When
        viewModel.logoutUser()

        // Then
        verify(exactly = 1) { authRepository.logout() }
        assertEquals(false, viewModel.state.value.isLogin)
    }
}
