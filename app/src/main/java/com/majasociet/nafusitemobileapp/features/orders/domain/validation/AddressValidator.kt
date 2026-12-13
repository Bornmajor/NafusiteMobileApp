package com.majasociet.nafusitemobileapp.features.orders.domain.validation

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
enum class AddressError { RECIPIENT_BLANK, PHONE_INVALID, TOWN_BLANK, STREET_BLANK }

/** Raw text from the address form. */
data class AddressInput(
    val label: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val town: String = "",
    val street: String = "",
)

object AddressValidator {
    /** Returns every problem found; empty means the input is valid. */
    fun validate(input: AddressInput): Set<AddressError> = buildSet {
        if (input.recipientName.isBlank()) add(AddressError.RECIPIENT_BLANK)
        if (KenyanPhone.normalize(input.phone) == null) add(AddressError.PHONE_INVALID)
        if (input.town.isBlank()) add(AddressError.TOWN_BLANK)
        if (input.street.isBlank()) add(AddressError.STREET_BLANK)
    }
}
