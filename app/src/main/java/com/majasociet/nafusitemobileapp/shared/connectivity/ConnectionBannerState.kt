package com.majasociet.nafusitemobileapp.shared.connectivity

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest

/** What the connection strip at the top of the app shows. */
enum class ConnectionBannerState {
    /** Online as usual: nothing is shown and no space is used. */
    HIDDEN,

    /** The phone cannot reach the server; shown until the connection returns. */
    OFFLINE,

    /** The connection just returned; shown briefly, then hidden. */
    BACK_ONLINE,
}

/** How long "Back online" stays visible. */
const val BACK_ONLINE_MS = 2_000L

/**
 * Turns the online flag into what the strip should show. Starting up online shows nothing. Going offline shows
 * [ConnectionBannerState.OFFLINE] until the connection returns, then [ConnectionBannerState.BACK_ONLINE] for
 * [BACK_ONLINE_MS], then nothing.
 *
 * @param backOnlineMs how long "Back online" stays visible
 */
fun Flow<Boolean>.toBannerState(backOnlineMs: Long = BACK_ONLINE_MS): Flow<ConnectionBannerState> = flow {
    var wasOffline = false
    emitAll(
        this@toBannerState.transformLatest { online ->
            if (!online) {
                wasOffline = true
                emit(ConnectionBannerState.OFFLINE)
            } else {
                if (wasOffline) {
                    emit(ConnectionBannerState.BACK_ONLINE)
                    delay(backOnlineMs)
                    wasOffline = false
                }
                emit(ConnectionBannerState.HIDDEN)
            }
        }.distinctUntilChanged()
    )
}
