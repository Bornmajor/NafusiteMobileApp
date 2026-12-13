package com.majasociet.nafusitemobileapp.features.addresses.data.model

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address

/**
 * Firebase shape of a saved address at users/{uid}/addresses/{id}. Needs defaults and a no-arg constructor
 * for Firebase reflection. The default flag is called [primary] because Firebase would read a Kotlin
 * property named isDefault as "default".
 *
 * [town] and [street] are only read, for addresses saved before counties existed; they are never written.
 */
data class SavedAddressRemote(
    val label: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val county: String = "",
    val area: String = "",
    val additionalInfo: String = "",
    val primary: Boolean = false,
    val createdAt: Long = 0,
    val town: String? = null,
    val street: String? = null,
)

/** Maps the database model to the domain model, using the node key as the address id. */
fun SavedAddressRemote.toDomain(id: String): Address = Address(
    id = id,
    label = label,
    recipientName = recipientName,
    phone = phone,
    county = county,
    area = area.ifBlank { town.orEmpty() },
    additionalInfo = additionalInfo.ifBlank { street.orEmpty() },
    isDefault = primary,
)
