package com.majasociet.nafusitemobileapp.shared.auth

import com.majasociet.nafusitemobileapp.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The app's single answer to "is someone signed in?", taken from Firebase Authentication. Firebase saves the
 * signed-in user on the device, so the session is restored on the next launch without a flag of our own.
 *
 * @param currentUser source of the signed-in user id
 * @param appScope app-wide scope that keeps the session up to date
 */
@Singleton
class SessionProvider @Inject constructor(
    currentUser: CurrentUserProvider,
    @ApplicationScope appScope: CoroutineScope,
) {
    // How many sign-in or registration calls are running; the session does not change while it is above 0
    private val holds = MutableStateFlow(0)

    /** The current session; [Session.Loading] until Firebase answers. */
    val session: StateFlow<Session> = combine(currentUser.observeUserId(), holds) { userId, held -> userId to held }
        .filter { (_, held) -> held == 0 }
        .map { (userId, _) -> if (userId == null) Session.SignedOut else Session.SignedIn(userId) }
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, Session.Loading)

    /**
     * Runs [block] without publishing session changes, then publishes the final one. Firebase signs the user in
     * the moment sign-in or account creation succeeds, before the profile is checked or written, so without this
     * the app would briefly look signed in even when the whole attempt ends up failing.
     *
     * @param block the sign-in or registration work
     * @return what [block] returns
     */
    suspend fun <T> holdWhile(block: suspend () -> T): T {
        holds.update { it + 1 }
        try {
            return block()
        } finally {
            holds.update { it - 1 }
        }
    }
}
