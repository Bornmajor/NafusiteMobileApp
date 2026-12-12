package com.majasociet.nafusitemobileapp.shared.auth

/** Whether someone is signed in, as reported by Firebase Authentication. */
sealed interface Session {
    /** Firebase has not answered yet, which only lasts a moment after the app starts. */
    data object Loading : Session

    /** Nobody is signed in. */
    data object SignedOut : Session

    /**
     * Someone is signed in.
     *
     * @param userId id of the signed-in user
     */
    data class SignedIn(val userId: String) : Session
}
