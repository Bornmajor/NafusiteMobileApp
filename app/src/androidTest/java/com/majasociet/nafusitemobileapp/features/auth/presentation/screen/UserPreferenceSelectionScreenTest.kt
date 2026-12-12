package com.majasociet.nafusitemobileapp.features.auth.presentation.screen

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test

class UserPreferenceSelectionScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun preferenceScreen_displaysOptions() {
        composeTestRule.setContent {
            UserPreferenceSelectionContent(selected = emptySet(), onSelectionChange = {}, onNext = {})
        }

        composeTestRule.onNodeWithText("Necklaces").assertExists()
        composeTestRule.onNodeWithText("Bracelets").assertExists()
        composeTestRule.onNodeWithText("Luxury Watches").assertExists()
    }

    @Test
    fun preferenceScreen_nothingSelected_buttonDisabled() {
        composeTestRule.setContent {
            UserPreferenceSelectionContent(selected = emptySet(), onSelectionChange = {}, onNext = {})
        }

        composeTestRule.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test
    fun preferenceScreen_tappingAnItem_reportsTheNewSelection() {
        val onSelectionChange = mockk<(Set<String>) -> Unit>(relaxed = true)
        composeTestRule.setContent {
            UserPreferenceSelectionContent(selected = emptySet(), onSelectionChange = onSelectionChange, onNext = {})
        }

        composeTestRule.onNodeWithText("Necklaces").performClick()

        verify { onSelectionChange(setOf("Necklaces")) }
    }

    @Test
    fun preferenceScreen_withSelection_enablesNext() {
        val onNext = mockk<() -> Unit>(relaxed = true)
        composeTestRule.setContent {
            UserPreferenceSelectionContent(selected = setOf("Necklaces"), onSelectionChange = {}, onNext = onNext)
        }

        composeTestRule.onNodeWithText("Next").assertIsEnabled().performClick()

        verify(exactly = 1) { onNext() }
    }
}
