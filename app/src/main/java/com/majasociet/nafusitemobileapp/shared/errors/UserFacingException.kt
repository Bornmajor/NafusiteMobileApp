package com.majasociet.nafusitemobileapp.shared.errors

/**
 * An error whose [message] is already written for the user, so [toUserMessage] shows it as is.
 * Repositories throw or return this for failures they detect themselves; technical details belong in the log.
 *
 * @param message plain, friendly text safe to show on screen
 * @param cause the underlying exception, kept for logging
 */
open class UserFacingException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
