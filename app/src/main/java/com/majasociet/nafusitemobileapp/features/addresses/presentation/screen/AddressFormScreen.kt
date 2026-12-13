package com.majasociet.nafusitemobileapp.features.addresses.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel.AddressFormEffect
import com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel.AddressFormState
import com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel.AddressFormViewModel
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressError
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.CustomTextField
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme
import androidx.compose.ui.platform.LocalContext

/**
 * Form to add a delivery address, or to change one when the navigation argument carries its id.
 *
 * @param navigateBack called when the back button is tapped and after a successful save
 * @param navigateToSearch called when the search button is tapped
 */
@Composable
fun AddressFormScreen(
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    viewModel: AddressFormViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AddressFormEffect.Saved -> {
                ToastUtils.show(context, "Address saved")
                navigateBack()
            }
            is AddressFormEffect.ShowMessage -> ToastUtils.show(context, effect.text)
        }
    }

    ProfileScaffold(
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            AddressFormContent(
                state = state,
                onLabelChange = viewModel::onLabelChange,
                onRecipientNameChange = viewModel::onRecipientNameChange,
                onPhoneChange = viewModel::onPhoneChange,
                onTownChange = viewModel::onTownChange,
                onStreetChange = viewModel::onStreetChange,
                onRetry = viewModel::retryLoad,
            )
        },
        bottomAction = {
            AppButton(
                text = "Save",
                isLoading = state.isSaving,
                disabled = state.isLoading || state.loadError != null,
                modifier = Modifier.fillMaxWidth(),
                onClick = viewModel::save
            )
        }
    )
}

/**
 * Stateless form layout.
 *
 * @param state what to show, including errors
 * @param onRetry called when "Try again" is tapped after the address to edit failed to load
 */
@Composable
fun AddressFormContent(
    state: AddressFormState,
    onLabelChange: (String) -> Unit,
    onRecipientNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onTownChange: (String) -> Unit,
    onStreetChange: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        Text(
            text = if (state.isEditing) "Edit address" else "New address",
            style = MaterialTheme.typography.titleLarge
        )

        when {
            state.isLoading -> AppLoaderUI(modifier = Modifier.fillMaxWidth(), message = "Loading address...")

            state.loadError != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                ErrorMessage(message = state.loadError)
                AppButton(text = "Try again", onClick = onRetry)
            }

            else -> {
                val errors = state.visibleErrors
                fun error(e: AddressError) = if (e in errors) e.message() else ""

                CustomTextField(
                    value = state.form.label,
                    onValueChange = onLabelChange,
                    label = "Label (optional)",
                    placeholder = "Home, Work...",
                    error = ""
                )
                CustomTextField(
                    value = state.form.recipientName,
                    onValueChange = onRecipientNameChange,
                    label = "Recipient name",
                    placeholder = "Who receives the order",
                    error = error(AddressError.RECIPIENT_BLANK)
                )
                CustomTextField(
                    value = state.form.phone,
                    onValueChange = onPhoneChange,
                    label = "Phone number",
                    placeholder = "0712 345 678",
                    error = error(AddressError.PHONE_INVALID)
                )
                CustomTextField(
                    value = state.form.town,
                    onValueChange = onTownChange,
                    label = "Town or area",
                    placeholder = "Nairobi",
                    error = error(AddressError.TOWN_BLANK)
                )
                CustomTextField(
                    value = state.form.street,
                    onValueChange = onStreetChange,
                    label = "Street, building or landmark",
                    placeholder = "Moi Avenue, near...",
                    maxLines = 3,
                    error = error(AddressError.STREET_BLANK)
                )
            }
        }
    }
}
