package com.majasociet.nafusitemobileapp.shared.connectivity

import kotlinx.coroutines.flow.Flow

/** Whether the app can reach the Firebase server right now. */
interface ConnectivityRepository {

    /**
     * Emits true while connected and false while not, live. A drop shorter than a couple of seconds is ignored, so
     * the app starting up or a brief network blip does not flash an "offline" message.
     */
    fun observeIsOnline(): Flow<Boolean>
}
