package com.majasociet.nafusitemobileapp.shared.connectivity

import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import javax.inject.Inject

/** How long a lost connection must last before it is reported as offline. */
const val OFFLINE_GRACE_MS = 2_000L

/**
 * [ConnectivityRepository] based on Firebase's own connection state at .info/connected, which is true only while
 * the app is really talking to the server.
 *
 * @param database the Firebase database
 */
class FirebaseConnectivityRepository @Inject constructor(
    private val database: FirebaseDatabase,
) : ConnectivityRepository {

    override fun observeIsOnline(): Flow<Boolean> =
        database.getReference(".info/connected")
            .observeSnapshots()
            .map { it.getValue(Boolean::class.java) == true }
            .transformLatest { connected ->
                if (connected) {
                    emit(true)
                } else {
                    delay(OFFLINE_GRACE_MS)
                    emit(false)
                }
            }
            .distinctUntilChanged()
}
