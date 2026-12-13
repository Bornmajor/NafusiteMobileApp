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
 * Turns any exception into a [UserFacingException] with a friendly message and an [ErrorKind].
 * Firebase and network errors are mapped to fixed messages, a [UserFacingException] is returned unchanged,
 * and everything else gets [fallback]. The raw exception is kept as the cause for logging and is never
 * shown.
 *
 * Wrong password and unknown account share one message on purpose, so the app does not reveal which
 * emails have accounts.
 *
 * @param fallback message for errors that have no specific mapping
 * @return an exception that is safe to show to a user
 */
fun Throwable.toUserFacing(fallback: String = GENERIC_ERROR_MESSAGE): UserFacingException = when (this) {
    is UserFacingException ->
        if (message.isNullOrBlank()) UserFacingException(fallback, kind, this) else this
    // Must come before the credentials case: a weak password is a kind of invalid credential
    is FirebaseAuthWeakPasswordException ->
        UserFacingException(WEAK_PASSWORD_MESSAGE, ErrorKind.WeakPassword, this)
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException ->
        UserFacingException(INVALID_LOGIN_MESSAGE, ErrorKind.InvalidCredentials, this)
    is FirebaseAuthUserCollisionException ->
        UserFacingException(EMAIL_TAKEN_MESSAGE, ErrorKind.EmailTaken, this)
    is FirebaseTooManyRequestsException ->
        UserFacingException(TOO_MANY_ATTEMPTS_MESSAGE, ErrorKind.TooManyAttempts, this)
    is FirebaseNetworkException, is IOException ->
        UserFacingException(NO_CONNECTION_MESSAGE, ErrorKind.Network, this)
    is NoSuchElementException ->
        UserFacingException(NOT_AVAILABLE_MESSAGE, ErrorKind.NotFound, this)
    is DatabaseException ->
        if (message?.contains("permission", ignoreCase = true) == true) {
            UserFacingException(NO_ACCESS_MESSAGE, ErrorKind.NoAccess, this)
        } else if (message?.contains("offline", ignoreCase = true) == true) {
            // A one-off read with no connection and nothing cached: "Client is offline"
            UserFacingException(NO_CONNECTION_MESSAGE, ErrorKind.Network, this)
        } else {
            UserFacingException(fallback, ErrorKind.Unknown, this)
        }
    else -> UserFacingException(fallback, ErrorKind.Unknown, this)
}

/**
 * Same as [toUserFacing] but returns only the text.
 *
 * @param fallback message for errors that have no specific mapping
 * @return a user-facing message
 */
fun Throwable.toUserMessage(fallback: String = GENERIC_ERROR_MESSAGE): String =
    toUserFacing(fallback).message ?: fallback

/**
 * The text to show for a failure that came back from a repository. Repositories already return a
 * [UserFacingException], so this just reads its message; anything else gets the generic text as a safety net.
 */
val Throwable.userMessage: String
    get() = (this as? UserFacingException)?.message?.takeIf { it.isNotBlank() } ?: GENERIC_ERROR_MESSAGE
