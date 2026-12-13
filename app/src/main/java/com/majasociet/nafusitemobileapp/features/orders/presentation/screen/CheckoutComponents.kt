package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutState
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.components.SegmentedStepper
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * The header of a checkout step: a two-segment stepper and a "Step n of 2" line.
 *
 * @param step 1 for delivery location, 2 for review
 * @param name name of the step
 */
@Composable
internal fun CheckoutStepHeader(step: Int, name: String) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)) {
        SegmentedStepper(totalSteps = 2, currentStep = step)
        Text(
            text = "Step $step of 2 · $name",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Shows a loader, an error with retry, or an empty-cart message instead of [content] while checkout is not
 * ready; otherwise shows [content].
 *
 * @param state the shared checkout state
 * @param onRetry called when "Try again" is tapped after a failed load
 * @param content the step's own content, shown once everything has loaded and the cart is not empty
 */
@Composable
internal fun CheckoutLoadGate(state: CheckoutState, onRetry: () -> Unit, content: @Composable () -> Unit) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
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

        else -> content()
    }
}
