package com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.profile.domain.models.User


/**
 * UI State for the profile screen.
 * @param isLoading true while the profile is loading or being saved
 * @param user the loaded profile, null until it arrives
 * @param error message to show when loading or saving failed
 */
data class ProfileState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val error: String?
)