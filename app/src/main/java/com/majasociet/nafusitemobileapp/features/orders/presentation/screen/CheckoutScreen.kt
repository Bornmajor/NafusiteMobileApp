package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutEffect
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutState
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutViewModel
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Checkout: review the items, pick the delivery address, see the totals and place the order.
 *
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 * @param navigateToAddAddress called to open the add-address form
 * @param navigateToOrder called with the new order's id once it is placed
 */
@Composable
fun CheckoutScreen(
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    navigateToAddAddress: () -> Unit,
    navigateToOrder: (orderId: String) -> Unit,
    viewModel: CheckoutViewModel = hiltViewModel(),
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
        title = "Checkout",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            CheckoutContent(
                state = state,
                onRetry = viewModel::retry,
                onChangeAddress = viewModel::onChangeAddress,
                onAddAddress = navigateToAddAddress,
                onAddressSelected = viewModel::onAddressSelected,
                onAddressPickerDismissed = viewModel::onAddressPickerDismissed,
            )
        },
        bottomAction = {
            AppButton(
                text = "Place order",
                disabled = !state.canPlace,
                isLoading = state.isPlacing,
                modifier = Modifier.fillMaxWidth(),
                onClick = viewModel::onPlaceOrder
            )
        }
    )
}

/**
 * Stateless checkout layout.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped after a failed load
 * @param onChangeAddress called to open the address picker
 * @param onAddAddress called when the customer has no address and taps "Add address"
 * @param onAddressSelected called with the id of the address picked in the dialog
 * @param onAddressPickerDismissed called when the dialog is dismissed
 */
@Composable
fun CheckoutContent(
    state: CheckoutState,
    onRetry: () -> Unit,
    onChangeAddress: () -> Unit,
    onAddAddress: () -> Unit,
    onAddressSelected: (String) -> Unit,
    onAddressPickerDismissed: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
    ) {
        when {
            state.isLoading -> AppLoaderUI(
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.large),
                message = "Preparing checkout..."
            )

            state.error != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                ErrorMessage(message = state.error)
                AppButton(text = "Try again", onClick = onRetry)
            }

            state.lines.isEmpty() -> Text("Your cart is empty.", style = MaterialTheme.typography.bodyMedium)

            else -> {
                Text("Items", style = MaterialTheme.typography.titleMedium)
                state.lines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${line.quantity} x ${line.product.name}",
                            modifier = Modifier.weight(1f)
                        )
                        Text(text = formatPrice(line.subtotal))
                    }
                }
                HorizontalDivider()

                Text("Deliver to", style = MaterialTheme.typography.titleMedium)
                val address = state.selectedAddress
                if (address == null) {
                    Text("You have no saved address yet.", style = MaterialTheme.typography.bodyMedium)
                    AppButton(text = "Add address", onClick = onAddAddress, isOutlined = true)
                } else {
                    Text(address.label.ifBlank { address.recipientName }, style = MaterialTheme.typography.titleSmall)
                    Text("${address.recipientName}, ${address.phone}")
                    Text(address.location)
                    if (!address.isComplete) {
                        Text(
                            text = "This address has no county. Choose another, or update it in Profile, Delivery addresses.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(onClick = onChangeAddress) { Text("Change address") }
                }
                HorizontalDivider()

                SummaryRow("Subtotal", formatPrice(state.subtotal))
                SummaryRow("Delivery", if (state.deliveryFee == 0) "Free" else formatPrice(state.deliveryFee))
                SummaryRow("Total", formatPrice(state.total), emphasised = true)
            }
        }
    }

    if (state.showAddressPicker) {
        AddressPickerDialog(
            addresses = state.addresses,
            selectedId = state.selectedAddress?.id,
            onSelect = onAddressSelected,
            onDismiss = onAddressPickerDismissed,
        )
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

@Composable
private fun AddressPickerDialog(
    addresses: List<Address>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose an address") },
        text = {
            Column {
                addresses.forEach { address ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = address.id == selectedId, onClick = { onSelect(address.id) })
                        Text(
                            text = "${address.label.ifBlank { address.recipientName }}: ${address.location}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
