package com.majasociet.nafusitemobileapp.features.notifications.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification
import com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel.NotificationsEffect
import com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel.NotificationsState
import com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel.NotificationsViewModel
import com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel.timeAgo
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * The customer's inbox. Unread messages are bold with a dot; tapping one marks it read and, when it is about an
 * order, opens that order.
 *
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 * @param navigateToOrder called with the id of the order a message is about
 * @param viewModel supplies the inbox
 */
@Composable
fun NotificationsScreen(
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    navigateToOrder: (String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is NotificationsEffect.ShowMessage -> ToastUtils.show(context, effect.text)
            is NotificationsEffect.OpenOrder -> navigateToOrder(effect.orderId)
        }
    }

    ProfileScaffold(
        title = "Notifications",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            NotificationsContent(
                state = state,
                onRetry = viewModel::retry,
                onOpen = viewModel::onOpen,
                onMarkAllRead = viewModel::onMarkAllRead,
            )
        }
    )
}

/**
 * Stateless inbox layout: a loader, an error with retry, an empty message or the message cards.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped
 * @param onOpen called with the message that was tapped
 * @param onMarkAllRead called when "Mark all as read" is tapped
 */
@Composable
fun NotificationsContent(
    state: NotificationsState,
    onRetry: () -> Unit,
    onOpen: (Notification) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    // Ages such as "5m ago" are worked out from this; it refreshes each minute while the screen is open
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            now = System.currentTimeMillis()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        when {
            state.isLoading -> AppLoaderUI(
                onRetry = onRetry,
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.large),
                message = "Loading your notifications..."
            )

            state.error != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                ErrorMessage(message = state.error)
                AppButton(text = "Try again", onClick = onRetry)
            }

            state.notifications.isEmpty() -> Column(
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "No notifications yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Updates about your orders and offers will show up here.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            else -> {
                if (state.hasUnread) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onMarkAllRead) { Text("Mark all as read") }
                    }
                }
                state.notifications.forEach { notification ->
                    NotificationCard(
                        notification = notification,
                        age = timeAgo(then = notification.createdAt, now = now),
                        onClick = { onOpen(notification) }
                    )
                }
            }
        }
    }
}

/** One message: a dot when unread, the title, the text and how long ago it arrived. */
@Composable
private fun NotificationCard(notification: Notification, age: String, onClick: () -> Unit) {
    val unread = !notification.isRead
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics { if (unread) contentDescription = "Unread. ${notification.title}. ${notification.body}. $age" },
        shape = RoundedCornerShape(12.dp),
        color = if (unread) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(AppTheme.spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
            verticalAlignment = Alignment.Top
        ) {
            // A dot marks unread messages; read ones keep the space so the text lines up
            Box(modifier = Modifier.padding(top = 6.dp).size(10.dp)) {
                if (unread) {
                    Surface(
                        modifier = Modifier.size(10.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        content = {}
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal
                )
                Text(text = notification.body, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = age,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
