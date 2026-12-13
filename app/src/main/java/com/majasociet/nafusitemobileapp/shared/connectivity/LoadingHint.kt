package com.majasociet.nafusitemobileapp.shared.connectivity

import androidx.compose.runtime.compositionLocalOf

/** How long a screen may wait for data while online before it says it is taking longer than usual. */
const val SLOW_LOADING_MS = 10_000L

/**
 * Whether the phone can reach the server, for any screen to read. Provided once at the top of the app. Defaults to
 * true so previews and tests behave as if online.
 */
val LocalIsOnline = compositionLocalOf { true }

/** What a screen that is still waiting for data should tell the customer. */
enum class LoadingHint {
    /** Show the screen's own loading message. */
    NORMAL,

    /** Offline: say so instead of spinning. The data arrives by itself when the connection returns. */
    OFFLINE,

    /** Online but the data is slow to arrive. */
    SLOW,
}

/**
 * Chooses what a loading screen says. Realtime Database listeners never report an offline error, they just wait, so
 * the connection state is what tells us why nothing has arrived.
 *
 * @param isOnline whether the phone can reach the server
 * @param waitedLong true once the screen has waited [SLOW_LOADING_MS] with no data
 */
fun loadingHint(isOnline: Boolean, waitedLong: Boolean): LoadingHint = when {
    !isOnline -> LoadingHint.OFFLINE
    waitedLong -> LoadingHint.SLOW
    else -> LoadingHint.NORMAL
}
