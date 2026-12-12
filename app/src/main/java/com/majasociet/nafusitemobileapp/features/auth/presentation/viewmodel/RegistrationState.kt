package com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.utils.ValidationUtils

/**
 * Everything typed during the three registration steps, with the validation messages.
 *
 * @param firstName entered first name
 * @param lastName entered last name
 * @param email entered email
 * @param dateOfBirth chosen date of birth, empty until picked
 * @param firstNameError first name message, empty when valid
 * @param lastNameError last name message, empty when valid
 * @param emailError email message, empty when valid
 * @param dateError age message, empty when valid
 * @param preferences product interests chosen in step 2
 * @param password entered password; never saved, so it is empty after the process is killed
 * @param confirmPassword entered confirmation; never saved
 * @param confirmPasswordError message shown when the confirmation differs, empty when it matches
 * @param isLoading true while the account is being created
 */
data class RegistrationState(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val dateOfBirth: String = "",
    val firstNameError: String = "",
    val lastNameError: String = "",
    val emailError: String = "",
    val dateError: String = "",
    val preferences: Set<String> = emptySet(),
    val password: String = "",
    val confirmPassword: String = "",
    val confirmPasswordError: String = "",
    val isLoading: Boolean = false,
) {
    /** True when every field of step 1 is filled in, so Next can be enabled. */
    val basicInfoComplete: Boolean
        get() = firstName.isNotEmpty() && lastName.isNotEmpty() && email.isNotEmpty() && dateOfBirth.isNotEmpty()

    /** True when step 2 has at least one interest chosen. */
    val preferencesChosen: Boolean get() = preferences.isNotEmpty()

    /** True when the password follows the rules and the confirmation matches, so Register can be enabled. */
    val passwordReady: Boolean
        get() = ValidationUtils.isValidPassword(password) && password == confirmPassword
}
