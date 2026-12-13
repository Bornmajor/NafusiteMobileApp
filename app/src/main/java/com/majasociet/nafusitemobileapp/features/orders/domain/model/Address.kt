package com.majasociet.nafusitemobileapp.features.orders.domain.model

/**
 * A delivery address. [phone] is stored normalised, e.g. +254712345678. [isDefault] marks the one used first at
 * checkout. [county] is one of [KenyaCounties]; [area] is the town or neighbourhood; [additionalInfo] is an optional
 * building, floor or landmark.
 */
data class Address(
    val id: String,
    val label: String,
    val recipientName: String,
    val phone: String,
    val county: String,
    val area: String,
    val additionalInfo: String = "",
    val isDefault: Boolean = false,
) {
    /**
     * False for an address saved before counties existed. Such an address cannot be used for a delivery until
     * the customer edits it.
     */
    val isComplete: Boolean get() = KenyaCounties.contains(county) && area.isNotBlank()

    /** One line for display, e.g. "Kilimani, Nairobi" or "Kilimani, Nairobi - Block B, 3rd floor". */
    val location: String
        get() = listOf(area, county).filter { it.isNotBlank() }.joinToString(", ") +
            if (additionalInfo.isBlank()) "" else " - $additionalInfo"
}
