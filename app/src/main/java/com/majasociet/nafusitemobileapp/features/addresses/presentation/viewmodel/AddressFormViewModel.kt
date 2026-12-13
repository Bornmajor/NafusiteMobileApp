package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import com.majasociet.nafusitemobileapp.shared.auth.Session
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the add and edit address form. The id of the address to edit comes from the navigation argument
 * "addressId" (null to add). The typed text survives process death in [SavedStateHandle]; none of it is secret.
 */
@HiltViewModel
class AddressFormViewModel @Inject constructor(
    private val repository: AddressRepository,
    private val profileRepository: ProfileRepository,
    private val sessionProvider: SessionProvider,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val addressId: String? = savedState[ARG_ID]

    private val _state = MutableStateFlow(
        AddressFormState(
            isEditing = addressId != null,
            form = AddressInput(
                label = savedState[LABEL] ?: "",
                recipientName = savedState[NAME] ?: "",
                phone = savedState[PHONE] ?: "",
                county = savedState[COUNTY] ?: "",
                area = savedState[AREA] ?: "",
                additionalInfo = savedState[INFO] ?: "",
            ),
        )
    )
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<AddressFormEffect>()

    /** One-time effects for the screen. */
    val effects: Flow<AddressFormEffect> = _effects.flow

    init {
        if (addressId != null && savedState.get<Boolean>(PREFILLED) != true) loadForEdit(addressId)
        if (addressId == null && savedState.get<String>(NAME) == null) prefillRecipientName()
    }

    /**
     * A new address starts with the customer's own name, since they are usually the recipient. They can change it.
     * A failure to load the profile is ignored: the field simply stays empty.
     */
    private fun prefillRecipientName() {
        val userId = (sessionProvider.session.value as? Session.SignedIn)?.userId ?: return
        viewModelScope.launch {
            profileRepository.getUserProfile(userId).onSuccess { user ->
                val fullName = "${user.firstName} ${user.lastName}".trim()
                if (fullName.isNotEmpty() && _state.value.form.recipientName.isBlank()) onRecipientNameChange(fullName)
            }
        }
    }

    /** @param value text in the label field */
    fun onLabelChange(value: String) = edit(LABEL, value) { it.copy(label = value) }

    /** @param value text in the recipient name field */
    fun onRecipientNameChange(value: String) = edit(NAME, value) { it.copy(recipientName = value) }

    /** @param value text in the phone field */
    fun onPhoneChange(value: String) = edit(PHONE, value) { it.copy(phone = value) }

    /**
     * @param value text in the county field. Changing the county clears the area, because the area suggestions
     * belong to the county.
     */
    fun onCountyChange(value: String) {
        if (value != _state.value.form.county) onAreaChange("")
        edit(COUNTY, value) { it.copy(county = value) }
    }

    /** @param value text in the town or area field */
    fun onAreaChange(value: String) = edit(AREA, value) { it.copy(area = value) }

    /** @param value text in the additional info field */
    fun onAdditionalInfoChange(value: String) = edit(INFO, value) { it.copy(additionalInfo = value) }

    /** Reloads the address to edit after a failed load. */
    fun retryLoad() {
        addressId?.let { loadForEdit(it) }
    }

    /**
     * Saves the form. If something is invalid the errors are shown and nothing is sent.
     */
    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading) return
        if (current.allErrors.isNotEmpty()) {
            _state.update { it.copy(showErrors = true) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.save(current.form, addressId)
                                .onSuccess { saved ->
                    _state.update { it.copy(isSaving = false) }
                    _effects.send(AddressFormEffect.Saved(saved.id, queued = saved.outcome == WriteOutcome.QUEUED))
                }
                .onFailure { error ->
                    _state.update { it.copy(isSaving = false) }
                    _effects.send(AddressFormEffect.ShowMessage(error.userMessage))
                }
        }
    }

    private fun loadForEdit(id: String) {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            repository.getAddress(id)
                .onSuccess { address ->
                    val form = AddressInput(
                        label = address.label,
                        recipientName = address.recipientName,
                        phone = address.phone,
                        county = address.county,
                        area = address.area,
                        additionalInfo = address.additionalInfo,
                    )
                    savedState[PREFILLED] = true
                    savedState[LABEL] = form.label
                    savedState[NAME] = form.recipientName
                    savedState[PHONE] = form.phone
                    savedState[COUNTY] = form.county
                    savedState[AREA] = form.area
                    savedState[INFO] = form.additionalInfo
                    _state.update { it.copy(isLoading = false, form = form) }
                }
                .onFailure { error -> _state.update { it.copy(isLoading = false, loadError = error.userMessage) } }
        }
    }

    private fun edit(key: String, value: String, change: (AddressInput) -> AddressInput) {
        savedState[key] = value
        _state.update { it.copy(form = change(it.form)) }
    }

    private companion object {
        const val ARG_ID = "addressId"
        const val LABEL = "label"
        const val NAME = "recipientName"
        const val PHONE = "phone"
        const val COUNTY = "county"
        const val AREA = "area"
        const val INFO = "additionalInfo"
        const val PREFILLED = "prefilled"
    }
}
