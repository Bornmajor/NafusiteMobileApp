package com.majasociet.nafusitemobileapp.features.addresses.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel.AddressesEffect
import com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel.AddressesState
import com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel.AddressesViewModel
import com.majasociet.nafusitemobileapp.features.addresses.domain.model.MAX_ADDRESSES
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * The saved delivery addresses, with add, edit, delete and make-default.
 *
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 * @param navigateToForm called with an address id to edit it, or null to add a new one
 */
@Composable
fun AddressListScreen(
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    navigateToForm: (addressId: String?) -> Unit,
    viewModel: AddressesViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    ToastEffects(viewModel.effects) { (it as? AddressesEffect.ShowMessage)?.text }

    ProfileScaffold(
        title = "Delivery addresses",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            AddressListContent(
                state = state,
                onRetry = viewModel::retry,
                onEdit = { navigateToForm(it.id) },
                onDelete = viewModel::onDeleteRequested,
                onSetDefault = viewModel::onSetDefault,
                onConfirmDelete = viewModel::onDeleteConfirmed,
                onDismissDelete = viewModel::onDeleteDismissed,
            )
        },
        bottomAction = {
            if (!state.isLoading && state.error == null) {
                AppButton(
                    text = if (state.canAdd) "Add address" else "Limit of $MAX_ADDRESSES reached",
                    disabled = !state.canAdd,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { navigateToForm(null) }
                )
            }
        }
    )
}

/**
 * Stateless list layout: a loader, an error with retry, an empty message or the address cards.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped
 * @param onEdit called with the address to edit
 * @param onDelete called with the address the customer wants to delete
 * @param onSetDefault called with the id of the address to make default
 * @param onConfirmDelete called when deleting is confirmed in the dialog
 * @param onDismissDelete called when the dialog is dismissed
 */
@Composable
fun AddressListContent(
    state: AddressesState,
    onRetry: () -> Unit,
    onEdit: (Address) -> Unit,
    onDelete: (Address) -> Unit,
    onSetDefault: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
    ) {
        if (state.isOffline) {
            Text(
                text = "Offline. Showing your saved addresses; changes will sync when you're back online.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        when {
            state.isLoading -> AppLoaderUI(
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.large),
                message = "Loading your addresses..."
            )

            state.error != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                ErrorMessage(message = state.error)
                AppButton(text = "Try again", onClick = onRetry)
            }

            state.addresses.isEmpty() -> Column(
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "No saved addresses", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Add one so checkout can deliver to you.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            else -> state.addresses.forEach { address ->
                AddressCard(
                    address = address,
                    onEdit = { onEdit(address) },
                    onDelete = { onDelete(address) },
                    onSetDefault = { onSetDefault(address.id) }
                )
            }
        }
    }

    state.pendingDelete?.let { address ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete address?") },
            text = { Text("${address.recipientName}, ${address.location} will be removed.") },
            confirmButton = { TextButton(onClick = onConfirmDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text("Cancel") } }
        )
    }
}

/** One saved address with its actions. */
@Composable
private fun AddressCard(
    address: Address,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extraSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = address.label.ifBlank { address.recipientName },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (address.isDefault) {
                    Text(
                        text = "Default",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Text(text = address.recipientName)
            Text(text = address.phone)
            Text(text = address.location)
            if (!address.isComplete) {
                Text(
                    text = "Update this location before using it at checkout.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)) {
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onDelete) { Text("Delete") }
                if (!address.isDefault) TextButton(onClick = onSetDefault) { Text("Make default") }
            }
        }
    }
}
