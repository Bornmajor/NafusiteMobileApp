package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectionBannerState

/**
 * A slim strip under the status bar that says when the phone is offline or has just come back online. It
 * pushes the content down by its own height instead of covering it, and takes no space while online.
 *
 * While the strip is on screen it uses up the status bar space, so the screens below do not pad for the status bar
 * a second time. Both sides use the same height, so nothing jumps when it appears or goes away.
 *
 * @param state what the strip shows
 * @param content the app below the strip
 */
@Composable
fun ConnectionBannerHost(state: ConnectionBannerState, content: @Composable () -> Unit) {
    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = state != ConnectionBannerState.HIDDEN

    // Keep the last visible text while the strip slides away
    var shown by remember { mutableStateOf(ConnectionBannerState.OFFLINE) }
    LaunchedEffect(state) { if (state != ConnectionBannerState.HIDDEN) shown = state }

    val coversStatusBar = visibleState.currentState || visibleState.targetState

    Column(modifier = Modifier.fillMaxWidth()) {
        if (coversStatusBar) {
            Box(modifier = Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
        }
        AnimatedVisibility(
            visibleState = visibleState,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            val offline = shown == ConnectionBannerState.OFFLINE
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(if (offline) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (offline) "You're offline. Showing saved data." else "Back online",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = if (offline) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (coversStatusBar) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)
        ) {
            content()
        }
    }
}
