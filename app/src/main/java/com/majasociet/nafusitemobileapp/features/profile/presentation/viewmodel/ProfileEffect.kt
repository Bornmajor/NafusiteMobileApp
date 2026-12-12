package com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel

/** One-time things the profile ViewModel asks a screen to do, such as showing a toast. */
sealed interface ProfileEffect {
    /** The profile was saved. */
    data object ProfileUpdated : ProfileEffect

    /**
     * Saving the profile or uploading the photo failed.
     *
     * @param message friendly text to show
     */
    data class UpdateFailed(val message: String) : ProfileEffect

    /**
     * Loading the profile failed.
     *
     * @param message friendly text to show
     */
    data class LoadFailed(val message: String) : ProfileEffect
}
