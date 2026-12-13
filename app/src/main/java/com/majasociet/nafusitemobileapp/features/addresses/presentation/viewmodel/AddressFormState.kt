package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.orders.domain.model.AreaSuggestions
import com.majasociet.nafusitemobileapp.features.orders.domain.model.KenyaCounties
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressError
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressValidator

/**
 * UI state of the add and edit address form.
 *
 * @param isEditing true when an existing address is being changed
 * @param isLoading true while the address to edit is loading
 * @param isSaving true while the save is running
 * @param loadError message when the address to edit could not be loaded, null otherwise
 * @param form what the customer has typed so far
 * @param showErrors true after the first save attempt, so errors do not appear while still typing the first time
 */
data class AddressFormState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val form: AddressInput = AddressInput(),
    val showErrors: Boolean = false,
) {
    /** Every problem with the current text, whether or not it is shown yet. */
    val allErrors: Set<AddressError> get() = AddressValidator.validate(form)

    /** Counties matching what is typed in the county field. */
    val countyOptions: List<String> get() = KenyaCounties.matching(form.county).filter { !it.equals(form.county.trim(), ignoreCase = true) }

    /** Area suggestions for the chosen county and what is typed in the area field. */
    val areaOptions: List<String> get() = AreaSuggestions.suggest(form.county, form.area)

    /** The problems to show next to the fields. */
    val visibleErrors: Set<AddressError> get() = if (showErrors) allErrors else emptySet()
}
