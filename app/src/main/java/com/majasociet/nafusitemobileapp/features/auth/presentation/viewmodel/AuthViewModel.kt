package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import timber.log.Timber
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import com.majasociet.nafusitemobileapp.shared.utils.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Auth view model - handles authentication logic
 * @param authRepository - auth repository
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    sessionProvider: SessionProvider,
    private val savedState: SavedStateHandle,
): ViewModel() {

    // immutable state flow for auth state only access via model
    private val _state = MutableStateFlow(
        AuthState(login = LoginForm(email = savedState.get<String>(KEY_LOGIN_EMAIL) ?: ""))
    )
    // One-time effects: navigation and toasts
    private val _effects = EffectChannel<AuthEffect>()

    val state = _state.asStateFlow() // expose immutable state flow to UI
    val effects: Flow<AuthEffect> = _effects.flow

    init {
        // Firebase decides who is signed in; sign-in, sign-out and an expired account all arrive here
        viewModelScope.launch {
            sessionProvider.session.collect { session -> _state.update { it.copy(session = session) } }
        }
    }

    /**
     * Updates the typed email, clears its message, and remembers it across process death.
     * @param email text in the email field
     */
    fun onLoginEmailChange(email: String) {
        savedState[KEY_LOGIN_EMAIL] = email
        _state.update { it.copy(login = it.login.copy(email = email, emailError = "")) }
    }

    /**
     * Updates the typed password and clears its message.
     * @param password text in the password field
     */
    fun onLoginPasswordChange(password: String) {
        _state.update { it.copy(login = it.login.copy(password = password, passwordError = "")) }
    }

    /**
     * Validates the login form and, when it passes, sends the login request with the typed values.
     */
    fun submitLogin() {
        val form = _state.value.login
        if (!ValidationUtils.isValidEmail(form.email)) {
            _state.update { it.copy(login = it.login.copy(emailError = "Invalid email address")) }
            return
        }
        loginUser(form.email, form.password)
    }

    private fun loginUser(
        email: String,
        password: String
    ) {
        _state.update{
            it.copy(
                isLoading = true
            )
        }
        viewModelScope.launch {
            val result = authRepository.loginUser(
                email = email,
                password = password
            )

            result.onSuccess {
                _state.update {
                    it.copy(
                        isLoading = false
                    )
                }
                _effects.send(AuthEffect.LoggedIn)
            }

            result.onFailure { exception ->
                Timber.e(exception, "Auth request failed")
                _state.update {
                    it.copy(
                        isLoading = false,
                        login = it.login.copy(passwordError = "Authentication failed")
                    )
                }
                _effects.send(AuthEffect.LoginFailed(exception.userMessage))
            }
        }

    }

    /**
     * Signs out of Firebase. The session then changes to signed out by itself.
     */
    fun logoutUser() {
        authRepository.logout()
    }


    private companion object {
        const val KEY_LOGIN_EMAIL = "login_email"
    }
}
