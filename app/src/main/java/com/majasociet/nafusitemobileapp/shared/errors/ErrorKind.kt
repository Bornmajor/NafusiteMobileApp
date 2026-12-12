package com.majasociet.nafusitemobileapp.shared.errors

/**
 * What went wrong, so code can react without parsing message text, for example sending a signed-out user
 * to login or offering a retry when offline.
 */
enum class ErrorKind {
    /** Wrong email or password, or no such account. */
    InvalidCredentials,

    /** An account with that email already exists. */
    EmailTaken,

    /** The chosen password is too weak. */
    WeakPassword,

    /** The server asked the app to slow down. */
    TooManyAttempts,

    /** No connection or the request timed out. */
    Network,

    /** The database rules refused the request. */
    NoAccess,

    /** The action needs a signed-in user. */
    NotSignedIn,

    /** The requested item does not exist. */
    NotFound,

    /** Anything else. */
    Unknown
}
