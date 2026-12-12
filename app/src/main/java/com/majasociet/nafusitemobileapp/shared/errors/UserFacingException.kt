package com.majasociet.nafusitemobileapp.shared.errors

/**
 * An error whose [message] is already written for the user, so it is safe to show on screen.
 * Repositories return this inside a failed Result; technical details belong in the log and in [cause].
 *
 * @param message plain, friendly text safe to show on screen
 * @param kind what went wrong, for code that needs to react to it
 * @param cause the underlying exception, kept for logging
 */
open class UserFacingException(
    message: String,
    val kind: ErrorKind = ErrorKind.Unknown,
    cause: Throwable? = null
) : Exception(message, cause)
