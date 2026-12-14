package com.majasociet.nafusitemobileapp.shared.firebase

import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.majasociet.nafusitemobileapp.di.ApplicationScope
import com.majasociet.nafusitemobileapp.features.notifications.domain.repository.MAX_NOTIFICATIONS
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the small data every customer needs ready on the phone, even offline: the signed-in customer's addresses,
 * cart and latest notifications, and the delivery fee settings. "Keep synced" makes Firebase keep these paths fresh while the app is
 * online and protects them from being dropped when the disk cache is full. The catalog is left out on purpose; the
 * copy from the last visit is enough for browsing.
 *
 * On sign-out the account's paths are released and writes that never reached the server are discarded, so one
 * account's queued change can never be sent after someone else signs in.
 *
 * @param database the Firebase database
 * @param currentUser tells who is signed in
 * @param scope app-wide scope the watcher runs in
 */
@Singleton
class SyncKeeper @Inject constructor(
    private val database: FirebaseDatabase,
    private val currentUser: CurrentUserProvider,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private var started = false

    /** Starts watching the session. Safe to call more than once. */
    fun start() {
        if (started) return
        started = true
        database.reference.child("config").child("delivery").keepSynced(true)
        scope.launch {
            var kept: List<Query> = emptyList()
            currentUser.observeUserId().collect { userId ->
                kept.forEach { it.keepSynced(false) }
                if (userId == null) {
                    if (kept.isNotEmpty()) database.purgeOutstandingWrites()
                    kept = emptyList()
                } else {
                    val user = database.reference.child("users").child(userId)
                    // The same query the inbox listens to, so the phone's copy is the one it reads offline
                    val inbox = database.reference.child("notifications").child(userId).limitToLast(MAX_NOTIFICATIONS)
                    kept = listOf(user.child("addresses"), user.child("cart"), inbox)
                    kept.forEach { it.keepSynced(true) }
                }
            }
        }
    }
}
