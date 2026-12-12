package com.majasociet.nafusitemobileapp.shared.errors

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.database.DatabaseException
import java.io.IOException

/** Shown when nothing more specific is known. */
const val GENERIC_ERROR_MESSAGE = "Something went wrong. Please try again."

internal const val INVALID_LOGIN_MESSAGE = "Incorrect email or password."
internal const val EMAIL_TAKEN_MESSAGE = "That email is already registered."
internal const val WEAK_PASSWORD_MESSAGE = "Choose a stronger password."
internal const val TOO_MANY_ATTEMPTS_MESSAGE = "Too many attempts. Please try again later."
internal const val NO_CONNECTION_MESSAGE = "Check your internet connection and try again."
internal const val NO_ACCESS_MESSAGE = "You don't have access to that."
internal const val NOT_AVAILABLE_MESSAGE = "That item is no longer available."

/**
 * Turns any exception into text that is safe and friendly to show to a user.
 * Firebase and network errors are mapped to fixed messages, [UserFacingException]s keep their own
 * message, and everything else falls back to [fallback]. The raw exception is never shown, so log it
 * separately (for example with Timber) before calling this.
 *
 * Wrong password and unknown account share one message on purpose, so the app does not reveal which
 * emails have accounts.
 *
 * @param fallback message for errors that have no specific mapping
 * @return a user-facing message
 */
fun Throwable.toUserMessage(fallback: String = GENERIC_ERROR_MESSAGE): String = when (this) {
    is UserFacingException -> message?.takeIf { it.isNotBlank() } ?: fallback
    // Must come before the credentials case: a weak password is a kind of invalid credential
    is FirebaseAuthWeakPasswordException -> WEAK_PASSWORD_MESSAGE
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException -> INVALID_LOGIN_MESSAGE
    is FirebaseAuthUserCollisionException -> EMAIL_TAKEN_MESSAGE
    is FirebaseTooManyRequestsException -> TOO_MANY_ATTEMPTS_MESSAGE
    is FirebaseNetworkException, is IOException -> NO_CONNECTION_MESSAGE
    is NoSuchElementException -> NOT_AVAILABLE_MESSAGE
    is DatabaseException ->
        if (message?.contains("permission", ignoreCase = true) == true) NO_ACCESS_MESSAGE else fallback
    else -> fallback
}
