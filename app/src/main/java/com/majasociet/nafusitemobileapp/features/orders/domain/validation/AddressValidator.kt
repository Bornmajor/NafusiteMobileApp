package com.majasociet.nafusitemobileapp.features.orders.domain.validation

import com.majasociet.nafusitemobileapp.features.orders.domain.model.KenyaCounties

/** Checks and normalises Kenyan mobile numbers. */
object KenyanPhone {
    private val pattern = Regex("^(?:\\+?254|0)([17]\\d{8})$")

    /** Returns the number as +254XXXXXXXXX, or null if it is not a valid Kenyan mobile number. */
    fun normalize(input: String): String? {
        val cleaned = input.filterNot { it == ' ' || it == '-' }
        return pattern.matchEntire(cleaned)?.let { "+254" + it.groupValues[1] }
    }
}

/** What can be wrong with an address form. */
enum class AddressError { RECIPIENT_BLANK, PHONE_INVALID, COUNTY_INVALID, AREA_BLANK }

/** Raw text from the address form. [additionalInfo] and [label] are optional. */
data class AddressInput(
    val label: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val county: String = "",
    val area: String = "",
    val additionalInfo: String = "",
)

object AddressValidator {
    /** Returns every problem found; empty means the input is valid. */
    fun validate(input: AddressInput): Set<AddressError> = buildSet {
        if (input.recipientName.isBlank()) add(AddressError.RECIPIENT_BLANK)
        if (KenyanPhone.normalize(input.phone) == null) add(AddressError.PHONE_INVALID)
        if (!KenyaCounties.contains(input.county.trim())) add(AddressError.COUNTY_INVALID)
        if (input.area.isBlank()) add(AddressError.AREA_BLANK)
    }
}
