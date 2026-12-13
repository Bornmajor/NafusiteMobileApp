package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutEffect
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutState
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Checkout step 2: everything about the order in one place, before it is placed.
 *
 * @param viewModel the checkout ViewModel shared with the delivery location step
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 * @param navigateToOrder called with the new order's id once it is placed
 */
@Composable
fun CheckoutReviewScreen(
    viewModel: CheckoutViewModel,
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    navigateToOrder: (orderId: String) -> Unit,
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is CheckoutEffect.ShowMessage -> ToastUtils.show(context, effect.text)
            is CheckoutEffect.OrderPlaced -> {
                ToastUtils.show(
                    context,
                    if (effect.cartCleared) "Order placed successfully"
                    else "Order placed, but we couldn't empty your cart."
                )
                navigateToOrder(effect.orderId)
            }
        }
    }

    ProfileScaffold(
        title = "Review order",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            CheckoutReviewContent(state = state, onRetry = viewModel::retry, onChangeLocation = navigateBack)
        },
        bottomAction = {
            if (!state.isOnline) {
              Text(
                  text = "You're offline. Connect to the internet to place your order.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error
              )
            }
            AppButton(
                text = "Place order · ${formatPrice(state.total)}",
                disabled = !state.canPlace,
                isLoading = state.isPlacing,
                modifier = Modifier.fillMaxWidth(),
                onClick = viewModel::onPlaceOrder
            )
        }
    )
}

/**
 * Stateless layout of the review step.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped after a failed load
 * @param onChangeLocation called when "Change" is tapped, to go back to the delivery location step
 */
@Composable
fun CheckoutReviewContent(
    state: CheckoutState,
    onRetry: () -> Unit,
    onChangeLocation: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        CheckoutStepHeader(step = 2, name = "Review")

        CheckoutLoadGate(state = state, onRetry = onRetry) {
            Text("Items (${state.itemCount})", style = MaterialTheme.typography.titleMedium)
            state.lines.forEach { line ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${line.quantity} x ${line.product.name}", modifier = Modifier.weight(1f))
                    Text(formatPrice(line.subtotal))
                }
            }
            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Deliver to", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onChangeLocation) { Text("Change") }
            }
            state.selectedAddress?.let { address ->
                Text("${address.recipientName}, ${address.phone}")
                Text(address.location)
            }
            HorizontalDivider()

            SummaryRow("Subtotal", formatPrice(state.subtotal))
            SummaryRow("Delivery", if (state.deliveryFee == 0) "Free" else formatPrice(state.deliveryFee))
            state.amountToFreeDelivery?.let {
                Text(
                    text = "Add ${formatPrice(it)} more for free delivery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            SummaryRow("Total", formatPrice(state.total), emphasised = true)
            HorizontalDivider()

            Text("Payment", style = MaterialTheme.typography.titleSmall)
            Text(
                "You'll choose how to pay after the order is placed.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasised: Boolean = false) {
    val style = if (emphasised) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = style)
        Text(value, style = style)
    }
}
