package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationState
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test

class BasicInfoRegistrationScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(state: RegistrationState, onNext: () -> Unit = {}, onFirstNameChange: (String) -> Unit = {}) {
        composeTestRule.setContent {
            BasicInfoRegistrationContent(
                state = state,
                onFirstNameChange = onFirstNameChange,
                onLastNameChange = {},
                onEmailChange = {},
                onDateOfBirthChange = {},
                onNext = onNext,
            )
        }
    }

    @Test
    fun basicInfoScreen_initialState_buttonIsDisabled() {
        show(RegistrationState())

        composeTestRule.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test
    fun basicInfoScreen_completeState_enablesButtonAndTriggersNext() {
        val onNext = mockk<() -> Unit>(relaxed = true)
        show(
            RegistrationState(firstName = "John", lastName = "Doe", email = "john@example.com", dateOfBirth = "01/01/1990"),
            onNext = onNext
        )

        composeTestRule.onNodeWithText("Next").assertIsEnabled().performClick()

        verify(exactly = 1) { onNext() }
    }

    @Test
    fun basicInfoScreen_typing_reportsTheChange() {
        val onFirstNameChange = mockk<(String) -> Unit>(relaxed = true)
        show(RegistrationState(), onFirstNameChange = onFirstNameChange)

        composeTestRule.onNodeWithText("First Name").performTextInput("John")

        verify { onFirstNameChange("John") }
    }

    @Test
    fun basicInfoScreen_showsFieldMessages() {
        show(RegistrationState(emailError = "Invalid email address", firstNameError = "First name must be a single word"))

        composeTestRule.onNodeWithText("Invalid email address").assertExists()
        composeTestRule.onNodeWithText("First name must be a single word").assertExists()
    }
}
