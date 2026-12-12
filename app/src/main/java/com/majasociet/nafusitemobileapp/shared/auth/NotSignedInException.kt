package com.majasociet.nafusitemobileapp.shared.auth

import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException

/** Thrown, as a failed Result, when a per-user action is attempted without a signed-in user. */
class NotSignedInException : UserFacingException("Please sign in to continue.", ErrorKind.NotSignedIn)
