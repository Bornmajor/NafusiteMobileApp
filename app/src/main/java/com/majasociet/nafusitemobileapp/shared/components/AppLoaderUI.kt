package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.majasociet.nafusitemobileapp.shared.connectivity.LoadingHint
import com.majasociet.nafusitemobileapp.shared.connectivity.LocalIsOnline
import com.majasociet.nafusitemobileapp.shared.connectivity.SLOW_LOADING_MS
import com.majasociet.nafusitemobileapp.shared.connectivity.loadingHint
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme
import kotlinx.coroutines.delay

/**
 * Centred progress indicator with a message. It reads the connection state, so every loading screen explains
 * itself without extra code: offline it says so instead of spinning, and after [SLOW_LOADING_MS] online it says
 * the data is taking longer than usual. In both cases a "Try again" button appears, and the load is retried by itself
 * when the connection comes back, because a listener that failed or stalled does not always resume on its own.
 *
 * @param modifier modifier for the layout
 * @param message text shown under the indicator while loading normally
 * @param onRetry restarts the load; when null no button is shown and nothing is retried automatically
 */
@Composable
fun AppLoaderUI(
    modifier: Modifier = Modifier,
    message: String = "Loading content",
    onRetry: (() -> Unit)? = null,
){
    val isOnline = LocalIsOnline.current
    var waitedLong by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SLOW_LOADING_MS)
        waitedLong = true
    }
    val hint = loadingHint(isOnline = isOnline, waitedLong = waitedLong)

    // Load again once the connection returns after this screen was shown offline
    val latestRetry by rememberUpdatedState(onRetry)
    var wasOffline by remember { mutableStateOf(false) }
    LaunchedEffect(isOnline) {
        if (!isOnline) {
            wasOffline = true
        } else if (wasOffline) {
            wasOffline = false
            latestRetry?.invoke()
        }
    }

    Column(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small, Alignment.CenterVertically)
    ) {
        if (hint != LoadingHint.OFFLINE) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = when (hint) {
                LoadingHint.NORMAL -> message
                LoadingHint.SLOW -> "Taking longer than usual..."
                LoadingHint.OFFLINE -> "You're offline. We'll load this when you're back."
            },
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (hint != LoadingHint.NORMAL && onRetry != null) {
            AppButton(text = "Try again", onClick = onRetry)
        }
    }
}
