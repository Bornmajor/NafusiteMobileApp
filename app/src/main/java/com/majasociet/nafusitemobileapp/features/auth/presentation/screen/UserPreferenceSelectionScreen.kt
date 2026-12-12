package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.auth.presentation.components.AuthOnboardingScaffold
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationEffect
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationViewModel
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.MultiSelectPillGroup
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Registration step 2: the user picks the products they are interested in. The choice lives in the ViewModel.
 *
 * @param viewModel the registration form
 * @param navigateNext called when the password step should open
 */
@Composable
fun UserPreferenceSelectionScreen(
    viewModel: RegistrationViewModel,
    navigateNext: () -> Unit,
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    CollectEffects(viewModel.effects) { effect ->
        if (effect is RegistrationEffect.GoToPassword) navigateNext()
    }

    UserPreferenceSelectionContent(
        selected = state.preferences,
        onSelectionChange = viewModel::onPreferencesChange,
        onNext = viewModel::submitPreferences,
    )
}

/**
 * Stateless layout of registration step 2.
 *
 * @param selected the interests currently chosen
 * @param onSelectionChange called with the new selection
 * @param onNext called when the user taps Next
 */
@Composable
fun UserPreferenceSelectionContent(
    selected: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    onNext: () -> Unit,
) {
    // List of catalog choices to feed into the component
    val productCategories = remember {
        listOf("Necklaces", "Bracelets", "Earrings", "Luxury Watches", "Leather Bags", "Rings", "Anklets", "Premium Wallets")
    }

    AuthOnboardingScaffold(
        currentStep = 2,
        bottomAction = onNext,
        canProceed = selected.isNotEmpty(),
        content = {
            Column(
                modifier = Modifier.padding(
                    top = AppTheme.spacing.large,
                    bottom = AppTheme.spacing.large
                )
            ) {
                Text(
                    "What kind of products are you interested in?",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.padding(AppTheme.spacing.medium))

                MultiSelectPillGroup(
                    items = productCategories,
                    selectedItems = selected,
                    onSelectionChanged = onSelectionChange
                )
            }
        }
    )
}
