package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.features.orders.domain.model.PaymentStatus
import com.majasociet.nafusitemobileapp.features.orders.domain.model.progress
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.OrderProgressTimeline
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.headline
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.supportingText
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
import com.google.pay.button.PayButton
import com.majasociet.nafusitemobileapp.features.payments.domain.GooglePayRequests
import com.majasociet.nafusitemobileapp.features.payments.presentation.GooglePayResult
import com.majasociet.nafusitemobileapp.features.payments.presentation.rememberGooglePay
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * One order: status, items, address, totals and payment. The status updates live. While the order is
 * unpaid it can be cancelled, and once it is finished it can be deleted, which only hides it.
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

    val launchGooglePay = rememberGooglePay(
        onAvailability = viewModel::onGooglePayAvailability,
        onResult = { result ->
            when (result) {
                is GooglePayResult.Approved -> viewModel.onGooglePayResult(result.paymentDataJson)
                GooglePayResult.Cancelled -> viewModel.onGooglePayCancelled()
                GooglePayResult.Failed -> viewModel.onGooglePayFailed()
            }
        }
    )

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OrderDetailEffect.ShowMessage -> ToastUtils.show(context, effect.text)
            is OrderDetailEffect.LaunchGooglePay -> launchGooglePay(effect.requestJson)
            is OrderDetailEffect.Deleted -> {
                ToastUtils.show(context, effect.text)
                navigateBack()
            }
        }
    }

    ProfileScaffold(
        title = "Order",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            OrderDetailContent(
                state = state,
                onRetry = viewModel::retry,
                onConfirmCancel = viewModel::onCancelConfirmed,
                onDismissCancel = viewModel::onCancelDismissed,
                onConfirmDelete = viewModel::onDeleteConfirmed,
                onDismissDelete = viewModel::onDeleteDismissed,
            )
        },
        bottomAction = {
            // A Column, because the scaffold's bottom area stacks its children on top of each other
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
            ) {
                state.offlineNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (state.showPayButton) {
                    if (state.isPaying) {
                        Text("Processing your payment...", style = MaterialTheme.typography.bodyMedium)
                    }
                    PayButton(
                        onClick = viewModel::onPayClicked,
                        allowedPaymentMethods = GooglePayRequests.allowedPaymentMethodsJson(),
                        enabled = state.canPay,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (state.showPayUnavailable) {
                    Text(
                        text = "Google Pay is not available on this phone, so this order cannot be paid here yet.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (state.showCancel) {
                    AppButton(
                        text = "Cancel order",
                        isOutlined = true,
                        disabled = !state.canCancel,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = viewModel::onCancelRequested
                    )
                } else if (state.showDelete) {
                    AppButton(
                        text = "Delete order",
                        isOutlined = true,
                        disabled = !state.canDelete,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = viewModel::onDeleteRequested
                    )
                }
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
 * @param onConfirmDelete called when deleting is confirmed in the dialog
 * @param onDismissDelete called when the delete dialog is dismissed
 */
@Composable
fun OrderDetailContent(
    state: OrderDetailState,
    onRetry: () -> Unit,
    onConfirmCancel: () -> Unit,
    onDismissCancel: () -> Unit,
    onConfirmDelete: () -> Unit = {},
    onDismissDelete: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        val order = state.order
        when {
            state.isLoading -> AppLoaderUI(
                onRetry = onRetry,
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
                val progress = order.progress()
                val first = order.items.firstOrNull()
                if (first != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = first.imageUrl,
                            contentDescription = first.name,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(first.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            val more = order.items.size - 1
                            Text(
                                text = (if (more > 0) "+ $more more ${if (more == 1) "item" else "items"} · " else "") +
                                    formatPrice(order.total),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Text(
                    progress.headline(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = AppTheme.spacing.small)
                )
                Text(progress.supportingText(), style = MaterialTheme.typography.bodyMedium)
                if (!progress.isUnknown) {
                    Spacer(Modifier.height(AppTheme.spacing.small))
                    OrderProgressTimeline(progress = progress, placedAt = order.createdAt, updatedAt = order.updatedAt)
                }
                HorizontalDivider()

                Text("Order details", style = MaterialTheme.typography.titleMedium)
                Text("Ordered ${formatOrderDate(order.createdAt)}", style = MaterialTheme.typography.bodySmall)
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
                Text(order.address.location)
                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Payment", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = order.payment.status.label(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (order.payment.status == PaymentStatus.PAID) FontWeight.Bold else FontWeight.Normal,
                        color = when (order.payment.status) {
                            PaymentStatus.PAID -> AppTheme.success
                            PaymentStatus.FAILED -> MaterialTheme.colorScheme.error
                            PaymentStatus.PENDING -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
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

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete this order?") },
            text = { Text("It will be removed from your orders. We keep a record of it, so we can still help you with it.") },
            confirmButton = { TextButton(onClick = onConfirmDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text("Keep") } }
        )
    }
}
