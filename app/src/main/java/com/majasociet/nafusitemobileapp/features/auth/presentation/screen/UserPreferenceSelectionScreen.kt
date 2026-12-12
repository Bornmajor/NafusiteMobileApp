package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.majasociet.nafusitemobileapp.features.auth.presentation.components.AuthOnboardingScaffold
import com.majasociet.nafusitemobileapp.shared.components.MultiSelectPillGroup
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Screen in registration journey where user selects their preferences.
 * @param onPreferenceConfirm - on preference confirm
 */
@Composable
fun UserPreferenceSelectionScreen(
    onPreferenceConfirm:(List<String>) -> Unit
){
    // List of catalog choices to feed into the component
    val productCategories = remember {
        listOf("Necklaces", "Bracelets", "Earrings", "Luxury Watches", "Leather Bags", "Rings", "Anklets", "Premium Wallets")
    }
    // Track chosen pills using a State Set
    var selectedCategories by remember { mutableStateOf(setOf<String>()) }

    AuthOnboardingScaffold(
        currentStep = 2,
        bottomAction = { onPreferenceConfirm(selectedCategories.toList()) },
        canProceed = selectedCategories.isNotEmpty(),
        content = {
            Column(
                modifier = Modifier.padding(
                    top = AppTheme.spacing.large,
                    bottom = AppTheme.spacing.large
                )
            ){
                Text(
                    "What kind of products are you interested in?",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier =  Modifier.padding(AppTheme.spacing.medium))

                MultiSelectPillGroup(
                    items = productCategories,
                    selectedItems = selectedCategories,
                    onSelectionChanged = { newSelection ->
                        selectedCategories = newSelection
                    }
                )
            }

        }
    )

}