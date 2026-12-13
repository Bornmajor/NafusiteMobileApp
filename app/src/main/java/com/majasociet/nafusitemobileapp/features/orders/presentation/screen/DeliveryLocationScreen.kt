package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutState
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutViewModel
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Checkout step 1: confirm where to deliver. Saved addresses show as cards with the default preselected, and
 * a new location can be added without leaving checkout.
 *
 * @param viewModel the checkout ViewModel shared with the review step
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 * @param navigateToAddAddress called to open the add-address form
 * @param navigateToEditAddress called with an address id to open the edit form
 * @param navigateNext called when Continue is tapped
 */
@Composable
fun DeliveryLocationScreen(
    viewModel: CheckoutViewModel,
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    navigateToAddAddress: () -> Unit,
    navigateToEditAddress: (String) -> Unit,
    navigateNext: () -> Unit,
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    ProfileScaffold(
        title = "Checkout",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            DeliveryLocationContent(
                state = state,
                onRetry = viewModel::retry,
                onSelect = viewModel::onAddressSelected,
                onAdd = navigateToAddAddress,
                onEdit = navigateToEditAddress,
            )
        },
        bottomAction = {
            AppButton(
                text = "Continue",
                disabled = !state.canContinue,
                modifier = Modifier.fillMaxWidth(),
                onClick = navigateNext
            )
        }
    )
}

/**
 * Stateless layout of the delivery location step.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped after a failed load
 * @param onSelect called with the id of the address picked
 * @param onAdd called when "Add new location" is tapped
 * @param onEdit called with the id of an address whose Edit is tapped
 */
@Composable
fun DeliveryLocationContent(
    state: CheckoutState,
    onRetry: () -> Unit,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
    ) {
        CheckoutStepHeader(step = 1, name = "Delivery location")

        CheckoutLoadGate(state = state, onRetry = onRetry) {
            if (state.addresses.isEmpty()) {
                Text("Where should we deliver?", style = MaterialTheme.typography.titleMedium)
                Text("Add a delivery location to continue.", style = MaterialTheme.typography.bodyMedium)
                AppButton(text = "Add delivery location", onClick = onAdd)
            } else {
                Text("Confirm your delivery location", style = MaterialTheme.typography.titleMedium)
                val selectedId = state.selectedAddress?.id
                state.addresses.forEach { address ->
                    LocationCard(
                        address = address,
                        selected = address.id == selectedId,
                        onSelect = { onSelect(address.id) },
                        onEdit = { onEdit(address.id) },
                    )
                }
                TextButton(onClick = onAdd) { Text("Add new location") }
            }
        }
    }
}

@Composable
private fun LocationCard(address: Address, selected: Boolean, onSelect: () -> Unit, onEdit: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = if (selected) 6.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(AppTheme.spacing.small),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(
                modifier = Modifier.weight(1f).padding(top = AppTheme.spacing.small),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extraSmall)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)) {
                    Text(
                        text = address.label.ifBlank { address.recipientName },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    if (address.isDefault) {
                        Text("Default", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Text("${address.recipientName}, ${address.phone}")
                Text(address.location)
                if (!address.isComplete) {
                    Text(
                        text = "This address needs a county before it can be used.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = onEdit) { Text("Edit") }
            }
        }
    }
}
