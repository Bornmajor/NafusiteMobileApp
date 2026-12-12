package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import timber.log.Timber
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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
    private val authRepository: AuthRepository
): ViewModel() {

    // immutable state flow for auth state only access via model
   private val _state = MutableStateFlow<AuthState>(AuthState())
    // One-time effects: navigation and toasts
    private val _effects = EffectChannel<AuthEffect>()

    val state = _state.asStateFlow() // expose immutable state flow to UI
    val effects: Flow<AuthEffect> = _effects.flow

    /**
     * Register user
     * @param email - user email
     * @param firstName - user first name
     * @param lastName - user last name
     * @param dateOfBirth - user date of birth
     * @param password - user password
     */
    fun registerUser(
        email:String,
        firstName:String,
        lastName: String,
        dateOfBirth:String,
        password:String,
        selectedPreferences: List<String>
    ){
        //Show loader
        _state.update {
            it.copy(
                isLoading = true
            )
        }

        viewModelScope.launch {
            val result = authRepository.registerNewUser(
                email = email,
                firstName = firstName,
                lastName = lastName,
                dateOfBirth = dateOfBirth,
                password = password,
                preferences = selectedPreferences
            )

            result.onSuccess {
                _state.update {
                    it.copy(
                      isLoading = false
                    )
                }
                _effects.send(AuthEffect.Registered)
            }

            result.onFailure { exception ->
                Timber.e(exception, "Auth request failed")
                _state.update {
                    it.copy(
                        isLoading = false
                    )
                }
                _effects.send(AuthEffect.RegistrationFailed(exception.userMessage))

            }
        }
    }

    /**
     * Login user
     * @param email - user email
     * @param password - user password
     */
    fun loginUser(
        email: String,
        password:String
    ){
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

            result.onSuccess { userId ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        isLogin = true
                    )
                }
                _effects.send(AuthEffect.LoggedIn(userId))
            }

            result.onFailure { exception ->
                Timber.e(exception, "Auth request failed")
                _state.update {
                    it.copy(
                        isLoading = false
                    )
                }
                _effects.send(AuthEffect.LoginFailed(exception.userMessage))
            }
        }

    }

    /**
     * Signs out of Firebase and clears the logged-in flag in the UI state.
     */
    fun logoutUser(){
        authRepository.logout()
        _state.update {
            it.copy(
                isLogin = false
            )
        }
    }

}

