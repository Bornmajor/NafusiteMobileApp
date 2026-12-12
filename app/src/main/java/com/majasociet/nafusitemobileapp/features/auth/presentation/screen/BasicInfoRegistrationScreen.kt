package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.auth.presentation.components.AuthOnboardingScaffold
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationEffect
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationState
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationViewModel
import com.majasociet.nafusitemobileapp.shared.components.AppDatePicker
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.CustomTextField
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Registration step 1: name, email and date of birth. The values and their validation live in the ViewModel.
 *
 * @param viewModel the registration form
 * @param navigateNext called when the details are valid and the preferences step should open
 */
@Composable
fun BasicInfoRegistrationScreen(
    viewModel: RegistrationViewModel,
    navigateNext: () -> Unit,
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    CollectEffects(viewModel.effects) { effect ->
        if (effect is RegistrationEffect.GoToPreferences) navigateNext()
    }

    BasicInfoRegistrationContent(
        state = state,
        onFirstNameChange = viewModel::onFirstNameChange,
        onLastNameChange = viewModel::onLastNameChange,
        onEmailChange = viewModel::onEmailChange,
        onDateOfBirthChange = viewModel::onDateOfBirthChange,
        onNext = viewModel::submitBasicInfo,
    )
}

/**
 * Stateless layout of registration step 1.
 *
 * @param state the typed values and their messages
 * @param onFirstNameChange called when the first name changes
 * @param onLastNameChange called when the last name changes
 * @param onEmailChange called when the email changes
 * @param onDateOfBirthChange called when a date is picked
 * @param onNext called when the user taps Next
 */
@Composable
fun BasicInfoRegistrationContent(
    state: RegistrationState,
    onFirstNameChange: (String) -> Unit,
    onLastNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onDateOfBirthChange: (String) -> Unit,
    onNext: () -> Unit,
) {
    AuthOnboardingScaffold(
        currentStep = 1,
        bottomAction = onNext,
        canProceed = state.basicInfoComplete,
        content = {
            Column(
                modifier = Modifier.padding(
                    top = AppTheme.spacing.medium,
                    bottom = AppTheme.spacing.medium
                )
            ) {
                Text(
                    "We need to know a little more about you please fill in the fields below",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.padding(AppTheme.spacing.small))
                CustomTextField(
                    label = "First Name",
                    value = state.firstName,
                    onValueChange = onFirstNameChange,
                    placeholder = "Enter your first name",
                    error = state.firstNameError
                )
                CustomTextField(
                    label = "Last Name",
                    value = state.lastName,
                    onValueChange = onLastNameChange,
                    placeholder = "Enter your last name",
                    error = state.lastNameError
                )
                CustomTextField(
                    label = "Email",
                    value = state.email,
                    onValueChange = onEmailChange,
                    placeholder = "Enter your email address",
                    error = state.emailError
                )

                AppDatePicker(
                    label = "Date of Birth",
                    selectedValue = state.dateOfBirth,
                    onDateSelected = onDateOfBirthChange,
                    errorMessage = state.dateError.ifEmpty { null }
                )
            }
        }
    )
}
