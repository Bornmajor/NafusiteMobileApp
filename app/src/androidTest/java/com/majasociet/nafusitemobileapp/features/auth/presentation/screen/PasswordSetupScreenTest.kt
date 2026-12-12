package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationState
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test

class PasswordSetupScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(
        state: RegistrationState,
        onPasswordChange: (String) -> Unit = {},
        onConfirmPasswordChange: (String) -> Unit = {},
    ) {
        composeTestRule.setContent {
            PasswordSetupScreenContent(
                state = state,
                onPasswordChange = onPasswordChange,
                onConfirmPasswordChange = onConfirmPasswordChange,
                onSubmit = {},
            )
        }
    }

    @Test
    fun passwordSetupScreen_initialState_buttonDisabled() {
        show(RegistrationState())

        composeTestRule.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test
    fun passwordSetupScreen_typing_reportsBothFields() {
        val onPasswordChange = mockk<(String) -> Unit>(relaxed = true)
        val onConfirmPasswordChange = mockk<(String) -> Unit>(relaxed = true)
        show(RegistrationState(), onPasswordChange, onConfirmPasswordChange)

        composeTestRule.onNodeWithText("New password").performTextInput("Password123!")
        composeTestRule.onNodeWithText("Confirm new password").performTextInput("Password123!")

        verify { onPasswordChange("Password123!") }
        verify { onConfirmPasswordChange("Password123!") }
    }

    @Test
    fun passwordSetupScreen_showsMismatchMessage() {
        show(RegistrationState(password = "Password123!", confirmPassword = "Other", confirmPasswordError = "Passwords do not match"))

        composeTestRule.onNodeWithText("Passwords do not match").assertExists()
    }
}
