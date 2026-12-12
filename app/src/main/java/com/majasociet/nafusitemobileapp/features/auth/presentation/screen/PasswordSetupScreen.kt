package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.auth.presentation.components.AuthOnboardingScaffold
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationState
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationViewModel
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationEffect
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.PasswordTextField
import com.majasociet.nafusitemobileapp.shared.components.PasswordValidationBox
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Data and callbacks for the stateless password setup layout.
 *
 * @param password entered password
 * @param confirmPassword entered confirmation
 * @param passwordError password validation message, empty when valid
 * @param confirmPasswordError confirmation message, empty when it matches
 * @param onPasswordChange called when the password changes
 * @param onConfirmPasswordChange called when the confirmation changes
 */
@Immutable
data class PasswordSetupContentState(
    val password: String,
    val confirmPassword: String,
    val passwordError: String,
    val confirmPasswordError: String,
    val onPasswordChange: (String) -> Unit,
    val onConfirmPasswordChange: (String) -> Unit
)

/**
 * Registration step 3: password and confirmation. The values live in the ViewModel, which also creates the account.
 *
 * @param viewModel the registration form
 * @param navigateLogin called once the account is created
 */
@Composable
fun PasswordSetupScreen(
    viewModel: RegistrationViewModel,
    navigateLogin: () -> Unit
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is RegistrationEffect.Registered -> navigateLogin()
            is RegistrationEffect.RegistrationFailed -> ToastUtils.show(context, effect.message)
            else -> Unit
        }
    }

    PasswordSetupScreenContent(
        state = state,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onSubmit = viewModel::submitRegistration,
    )
}

/**
 * Stateless layout of registration step 3 with its Register button.
 *
 * @param state the typed passwords and messages
 * @param onPasswordChange called when the password changes
 * @param onConfirmPasswordChange called when the confirmation changes
 * @param onSubmit called when the user taps the button
 */
@Composable
fun PasswordSetupScreenContent(
    state: RegistrationState,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    AuthOnboardingScaffold(
        currentStep = 3,
        bottomAction = onSubmit,
        isButtonLoading = state.isLoading,
        canProceed = state.passwordReady,
        content = {
            PasswordSetupContent(
                state = PasswordSetupContentState(
                    password = state.password,
                    confirmPassword = state.confirmPassword,
                    passwordError = "",
                    confirmPasswordError = state.confirmPasswordError,
                    onPasswordChange = onPasswordChange,
                    onConfirmPasswordChange = onConfirmPasswordChange
                )
            )
        }
    )
}

/**
 * Stateless layout: only depends on provided state.
 * @param state - password setup content state
 */
@Composable
fun PasswordSetupContent(
    state: PasswordSetupContentState
) {
    Column(
        modifier = Modifier.padding(
            top = AppTheme.spacing.medium,
            bottom = AppTheme.spacing.medium
        )
    ) {
        Text(
            text = "Complete your signup by creating a password",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.padding(AppTheme.spacing.small))

        PasswordTextField(
            value = state.password,
            onValueChange = state.onPasswordChange,
            placeholder = "New password",
            error = state.passwordError
        )

        PasswordTextField(
            value = state.confirmPassword,
            onValueChange = state.onConfirmPasswordChange,
            placeholder = "Confirm new password",
            error = state.confirmPasswordError
        )

        PasswordValidationBox(
            isChecked = state.password.length >= 8,
            label = "At least 8 characters"
        )
        PasswordValidationBox(
            isChecked = state.password.any { it.isUpperCase() || it.isLowerCase() },
            label = "At least uppercase and lowercase letter"
        )
        PasswordValidationBox(
            isChecked = state.password.any { it.isDigit() },
            label = "At least one number"
        )
        PasswordValidationBox(
            isChecked = state.password.any { !it.isLetterOrDigit() },
            label = "At least one special character"
        )
        PasswordValidationBox(
            isChecked = state.password.isNotEmpty() &&
                    state.confirmPassword.isNotEmpty() &&
                    state.password == state.confirmPassword,
            label = "Passwords match"
        )
    }
}