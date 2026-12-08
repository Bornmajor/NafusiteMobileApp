package com.majasociet.nafusitemobileapp.shared.auth

/** Thrown, as a failed Result, when a per-user action is attempted without a signed-in user. */
class NotSignedInException : Exception("Please sign in to continue.")
