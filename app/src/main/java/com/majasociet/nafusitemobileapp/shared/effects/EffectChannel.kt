package com.majasociet.nafusitemobileapp.shared.effects

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * One-time events from a ViewModel to its screen, such as a toast or "go to the next screen".
 *
 * Backed by a [Channel], so an effect sent while nobody is collecting (the app is in the background, or
 * the screen is rotating) is kept and delivered later, and each effect is delivered exactly once.
 * That also means a single collector: collect [flow] from one place per ViewModel.
 *
 * @param T the feature's sealed effect type
 */
class EffectChannel<T> {
    private val channel = Channel<T>(Channel.BUFFERED)

    /** The effects, in the order they were sent. */
    val flow: Flow<T> = channel.receiveAsFlow()

    /**
     * Queues an effect without suspending.
     *
     * @param effect what the screen should do once
     */
    fun send(effect: T) {
        channel.trySend(effect)
    }
}
