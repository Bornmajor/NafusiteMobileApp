package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

/**
 * UI State for authentication screens.
 * @param isLogin true once the user has logged in
 * @param isLoading true while a login or registration request is running
 */
data class AuthState(
    val isLogin: Boolean = false,
    val isLoading: Boolean = false,
)
