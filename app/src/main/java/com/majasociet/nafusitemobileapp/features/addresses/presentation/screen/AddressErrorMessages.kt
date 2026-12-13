package com.majasociet.nafusitemobileapp.features.addresses.presentation.screen

import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressError

/** The text shown under a field for each kind of address problem. */
internal fun AddressError.message(): String = when (this) {
    AddressError.RECIPIENT_BLANK -> "Enter the recipient's name"
    AddressError.PHONE_INVALID -> "Enter a valid Kenyan number, e.g. 0712 345 678"
    AddressError.TOWN_BLANK -> "Enter the town or area"
    AddressError.STREET_BLANK -> "Enter the street, building or landmark"
}
