package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.auth.domain.repository.AuthRepository
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import com.majasociet.nafusitemobileapp.shared.utils.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Holds the whole registration form across its three steps, so going back keeps what was typed and the steps
 * need no navigation arguments. It validates each step and creates the account at the end. Everything except
 * the passwords is kept in [SavedStateHandle], so it survives the process being killed.
 *
 * @param authRepository creates the account
 * @param savedState keeps the typed values across process death
 */
@HiltViewModel
class RegistrationViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<RegistrationEffect>()

    /** One-time effects for the screens: next step, success or failure. */
    val effects: Flow<RegistrationEffect> = _effects.flow

    /** @param value text in the first name field */
    fun onFirstNameChange(value: String) = edit(KEY_FIRST_NAME, value) { it.copy(firstName = value, firstNameError = "") }

    /** @param value text in the last name field */
    fun onLastNameChange(value: String) = edit(KEY_LAST_NAME, value) { it.copy(lastName = value, lastNameError = "") }

    /** @param value text in the email field */
    fun onEmailChange(value: String) = edit(KEY_EMAIL, value) { it.copy(email = value, emailError = "") }

    /** @param value the picked date of birth */
    fun onDateOfBirthChange(value: String) = edit(KEY_DOB, value) { it.copy(dateOfBirth = value, dateError = "") }

    /**
     * Validates step 1. Shows a message on every invalid field, or asks the screen to go to the next step.
     */
    fun submitBasicInfo() {
        val current = _state.value
        val firstNameError = if (ValidationUtils.isSingleWord(current.firstName)) "" else "First name must be a single word"
        val lastNameError = if (ValidationUtils.isSingleWord(current.lastName)) "" else "Last name must be a single word"
        val emailError = if (ValidationUtils.isValidEmail(current.email)) "" else "Invalid email address"
        val dateError = if (ValidationUtils.isOlderThan18(current.dateOfBirth)) "" else "You must be at least 18 years old"

        _state.update {
            it.copy(firstNameError = firstNameError, lastNameError = lastNameError, emailError = emailError, dateError = dateError)
        }
        if (listOf(firstNameError, lastNameError, emailError, dateError).all { it.isEmpty() }) {
            _effects.send(RegistrationEffect.GoToPreferences)
        }
    }

    /** @param value the interests currently selected */
    fun onPreferencesChange(value: Set<String>) {
        savedState[KEY_PREFERENCES] = ArrayList(value)
        _state.update { it.copy(preferences = value) }
    }

    /**
     * Moves from step 2 to step 3 once at least one interest is chosen.
     */
    fun submitPreferences() {
        if (_state.value.preferencesChosen) _effects.send(RegistrationEffect.GoToPassword)
    }

    /** @param value text in the password field */
    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, confirmPasswordError = confirmError(value, it.confirmPassword)) }
    }

    /** @param value text in the confirmation field */
    fun onConfirmPasswordChange(value: String) {
        _state.update { it.copy(confirmPassword = value, confirmPasswordError = confirmError(it.password, value)) }
    }

    /**
     * Creates the account from everything typed in the three steps.
     */
    fun submitRegistration() {
        val current = _state.value
        if (!current.passwordReady || current.isLoading) return

        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            authRepository.registerNewUser(
                email = current.email,
                firstName = current.firstName,
                lastName = current.lastName,
                dateOfBirth = current.dateOfBirth,
                password = current.password,
                preferences = current.preferences.toList()
            )
                .onSuccess {
                    clearSaved()
                    _state.value = RegistrationState()
                    _effects.send(RegistrationEffect.Registered)
                }
                .onFailure { exception ->
                    Timber.e(exception, "Registration failed")
                    _state.update { it.copy(isLoading = false) }
                    _effects.send(RegistrationEffect.RegistrationFailed(exception.userMessage))
                }
        }
    }

    private fun confirmError(password: String, confirm: String) =
        if (confirm.isNotEmpty() && confirm != password) "Passwords do not match" else ""

    private fun edit(key: String, value: String, change: (RegistrationState) -> RegistrationState) {
        savedState[key] = value
        _state.update(change)
    }

    private fun restoreState() = RegistrationState(
        firstName = savedState[KEY_FIRST_NAME] ?: "",
        lastName = savedState[KEY_LAST_NAME] ?: "",
        email = savedState[KEY_EMAIL] ?: "",
        dateOfBirth = savedState[KEY_DOB] ?: "",
        preferences = savedState.get<ArrayList<String>>(KEY_PREFERENCES)?.toSet() ?: emptySet(),
    )

    private fun clearSaved() {
        listOf(KEY_FIRST_NAME, KEY_LAST_NAME, KEY_EMAIL, KEY_DOB, KEY_PREFERENCES).forEach { savedState.remove<Any>(it) }
    }

    private companion object {
        const val KEY_FIRST_NAME = "reg_first_name"
        const val KEY_LAST_NAME = "reg_last_name"
        const val KEY_EMAIL = "reg_email"
        const val KEY_DOB = "reg_dob"
        const val KEY_PREFERENCES = "reg_preferences"
    }
}
