package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

/** One-time things the registration ViewModel asks a screen to do, such as moving to the next step. */
sealed interface RegistrationEffect {
    /** Step 1 passed validation, so show the preferences step. */
    data object GoToPreferences : RegistrationEffect

    /** Step 2 is done, so show the password step. */
    data object GoToPassword : RegistrationEffect

    /** The account was created, so go to login. */
    data object Registered : RegistrationEffect

    /**
     * Creating the account failed.
     *
     * @param message friendly text to show
     */
    data class RegistrationFailed(val message: String) : RegistrationEffect
}
