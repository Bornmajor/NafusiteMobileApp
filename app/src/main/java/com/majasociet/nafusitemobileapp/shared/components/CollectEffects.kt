package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import kotlinx.coroutines.flow.Flow

/**
 * Runs [onEffect] for each one-time effect from a ViewModel, but only while the screen is visible.
 * Effects that arrive while the screen is in the background wait in the channel and are handled when it
 * comes back.
 *
 * @param effects the ViewModel's `effects` flow
 * @param onEffect what to do for each effect; always the latest lambda is used
 */
@Composable
fun <T> CollectEffects(effects: Flow<T>, onEffect: (T) -> Unit) {
    val latest by rememberUpdatedState(onEffect)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(effects, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            effects.collect { latest(it) }
        }
    }
}

/**
 * Shows a toast for each effect that carries a message. For ViewModels whose only effect is a message.
 *
 * @param effects the ViewModel's `effects` flow
 * @param message the text of an effect, or null to ignore it
 */
@Composable
fun <T> ToastEffects(effects: Flow<T>, message: (T) -> String?) {
    val context = LocalContext.current
    CollectEffects(effects) { effect ->
        message(effect)?.let { ToastUtils.show(context, it) }
    }
}
