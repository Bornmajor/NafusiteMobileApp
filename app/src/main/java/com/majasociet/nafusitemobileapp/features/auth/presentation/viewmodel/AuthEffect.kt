package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

/** One-time things the auth ViewModel asks a screen to do, such as navigating or showing an error toast. */
sealed interface AuthEffect {
    /** The user signed in, so show a confirmation. */
    data object LoggedIn : AuthEffect

    /**
     * Signing in failed.
     *
     * @param message friendly text to show
     */
    data class LoginFailed(val message: String) : AuthEffect
}
