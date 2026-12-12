package com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel

import android.net.Uri
import com.majasociet.nafusitemobileapp.features.profile.domain.model.User


/**
 * UI State for the profile screen.
 * @param isLoading true while the profile is loading or being saved
 * @param user the loaded profile, null until it arrives
 * @param error message to show when loading or saving failed
 * @param form what is typed on the edit-profile screen
 */
data class ProfileState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val error: String?,
    val form: ProfileForm = ProfileForm(),
)

/**
 * The edit-profile form.
 *
 * @param firstName entered first name
 * @param lastName entered last name
 * @param imageUri newly picked profile photo, null when unchanged
 */
data class ProfileForm(
    val firstName: String = "",
    val lastName: String = "",
    val imageUri: Uri? = null,
) {
    /** True when Save should be enabled. */
    val canSave: Boolean get() = firstName.isNotEmpty() && lastName.isNotEmpty()
}