package com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.auth.Session
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import timber.log.Timber
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.profile.domain.model.User
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Profile view model - handles profile logic
 * @param profileRepository - profile repository
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    sessionProvider: SessionProvider,
): ViewModel() {


    // immutable state flow for profile state only access via model
    private val _state = MutableStateFlow<ProfileState>(ProfileState(
        error = null
    ))

    // expose immutable state flow to UI
    val state = _state.asStateFlow()

    // One-time effects: toasts
    private val _effects = EffectChannel<ProfileEffect>()
    val effects: Flow<ProfileEffect> = _effects.flow

    init {
        // Load the profile of whoever is signed in, also after the app restarts, and forget it on sign out
        viewModelScope.launch {
            sessionProvider.session.collect { session ->
                when (session) {
                    is Session.SignedIn -> getUserProfile(session.userId)
                    Session.SignedOut -> _state.value = ProfileState(error = null)
                    Session.Loading -> Unit
                }
            }
        }
    }

    /**
     * Get user profile
     * @param userId - user id
     */
    fun getUserProfile(userId: String){
        _state.update {
            it.copy(
                isLoading = true
            )
        }

        viewModelScope.launch {
            val result = profileRepository.getUserProfile(userId)

            result.onSuccess { fetchedUser ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        user = fetchedUser,
                        form = ProfileForm(firstName = fetchedUser.firstName, lastName = fetchedUser.lastName)
                    )
                }
            }.onFailure { exception ->
                Timber.e(exception, "Profile request failed")
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = exception.userMessage
                    )
                }
                _effects.send(ProfileEffect.LoadFailed(exception.userMessage))
            }
        }
    }

    /** @param value text in the first name field */
    fun onFirstNameChange(value: String) = _state.update { it.copy(form = it.form.copy(firstName = value)) }

    /** @param value text in the last name field */
    fun onLastNameChange(value: String) = _state.update { it.copy(form = it.form.copy(lastName = value)) }

    /** @param uri the photo picked from the gallery */
    fun onImagePicked(uri: Uri) = _state.update { it.copy(form = it.form.copy(imageUri = uri)) }

    /**
     * Saves the typed names and the picked photo onto the loaded profile. Does nothing until the profile is
     * loaded and both names are filled in.
     */
    fun saveProfile() {
        val current = _state.value
        val loaded = current.user ?: return
        if (!current.form.canSave) return
        updateProfileWithImage(
            user = loaded.copy(firstName = current.form.firstName, lastName = current.form.lastName),
            imageUri = current.form.imageUri
        )
    }

    /**
     * Uploads the new photo when there is one, then saves the profile.
     * @param user - user profile with the edited fields
     * @param imageUri - new photo, null when unchanged
     */
    private fun updateProfileWithImage(user: User, imageUri: Uri?) {
        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            // 1. If there's a new image, upload it first
            val finalUser = if (imageUri != null) {
                val uploadResult = profileRepository.uploadProfileImage(imageUri)

                uploadResult.getOrElse { error ->
                    _state.update { it.copy(isLoading = false, error = error.userMessage) }
                    _effects.send(ProfileEffect.UpdateFailed(error.userMessage))
                    return@launch
                }.let { cloudinaryUrl ->
                    user.copy(profileImgUrl = cloudinaryUrl)
                }
            } else {
                user
            }

            // 2. Now update Firebase with the user (including new image URL if uploaded)
            val updateResult = profileRepository.updateUserProfile(finalUser)

            updateResult.onSuccess {
                _state.update { it.copy(isLoading = false, user = finalUser, form = it.form.copy(imageUri = null)) }
                _effects.send(ProfileEffect.ProfileUpdated)
            }.onFailure { exception ->
                Timber.e(exception, "Profile request failed")
                _state.update { it.copy(isLoading = false, error = exception.userMessage) }
                _effects.send(ProfileEffect.UpdateFailed(exception.userMessage))
            }
        }
    }
}

