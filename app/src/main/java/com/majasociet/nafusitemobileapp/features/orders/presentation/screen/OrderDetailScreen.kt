package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.formatOrderDate
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.label
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrderDetailEffect
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrderDetailState
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrderDetailViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * One order: status, items, address, totals and payment. The status updates live. While the order is
 * unpaid it can be cancelled.
 *
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 */
@Composable
fun OrderDetailScreen(
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    viewModel: OrderDetailViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OrderDetailEffect.ShowMessage -> ToastUtils.show(context, effect.text)
        }
    }

    ProfileScaffold(
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            OrderDetailContent(
                state = state,
                onRetry = viewModel::retry,
                onConfirmCancel = viewModel::onCancelConfirmed,
                onDismissCancel = viewModel::onCancelDismissed,
            )
        },
        bottomAction = {
            if (state.canCancel) {
                AppButton(
                    text = "Cancel order",
                    isOutlined = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = viewModel::onCancelRequested
                )
            }
        }
    )
}

/**
 * Stateless order detail layout.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped after a failed load
 * @param onConfirmCancel called when cancelling is confirmed in the dialog
 * @param onDismissCancel called when the dialog is dismissed
 */
@Composable
fun OrderDetailContent(
    state: OrderDetailState,
    onRetry: () -> Unit,
    onConfirmCancel: () -> Unit,
    onDismissCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        Text("Order", style = MaterialTheme.typography.titleLarge)

        val order = state.order
        when {
            state.isLoading -> AppLoaderUI(
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.large),
                message = "Loading order..."
            )

            state.error != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                ErrorMessage(message = state.error)
                AppButton(text = "Try again", onClick = onRetry)
            }

            order == null -> Text("This order is no longer available.")

            else -> {
                Text(
                    order.status.label(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("Placed ${formatOrderDate(order.createdAt)}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()

                order.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.quantity} x ${item.name}", modifier = Modifier.weight(1f))
                        Text(formatPrice(item.lineTotal))
                    }
                }
                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal"); Text(formatPrice(order.subtotal))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Delivery"); Text(if (order.deliveryFee == 0) "Free" else formatPrice(order.deliveryFee))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", style = MaterialTheme.typography.titleMedium)
                    Text(formatPrice(order.total), style = MaterialTheme.typography.titleMedium)
                }
                HorizontalDivider()

                Text("Delivery address", style = MaterialTheme.typography.titleSmall)
                Text("${order.address.recipientName}, ${order.address.phone}")
                Text("${order.address.street}, ${order.address.town}")
                HorizontalDivider()

                Text("Payment", style = MaterialTheme.typography.titleSmall)
                Text(order.payment.status.label())
            }
        }
    }

    if (state.showCancelConfirm) {
        AlertDialog(
            onDismissRequest = onDismissCancel,
            title = { Text("Cancel this order?") },
            text = { Text("The order will be cancelled. You can place a new one from your cart.") },
            confirmButton = { TextButton(onClick = onConfirmCancel) { Text("Cancel order") } },
            dismissButton = { TextButton(onClick = onDismissCancel) { Text("Keep order") } }
        )
    }
}
