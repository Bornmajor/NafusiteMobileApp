package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.auth.Session

/**
 * UI State for authentication screens.
 * @param session who is signed in, taken from Firebase; [Session.Loading] until it answers
 * @param isLoading true while a login or registration request is running
 * @param login what is typed on the login screen, with its validation messages
 */
data class AuthState(
    val session: Session = Session.Loading,
    val isLoading: Boolean = false,
    val login: LoginForm = LoginForm(),
)

/**
 * The login form.
 * @param email entered email
 * @param password entered password; never saved, so it is empty after the process is killed
 * @param emailError email validation message, empty when valid
 * @param passwordError password message, empty when valid
 */
data class LoginForm(
    val email: String = "",
    val password: String = "",
    val emailError: String = "",
    val passwordError: String = "",
) {
    /** True when the login button should be enabled. */
    val canSubmit: Boolean get() = email.isNotEmpty() && password.isNotEmpty()
}
