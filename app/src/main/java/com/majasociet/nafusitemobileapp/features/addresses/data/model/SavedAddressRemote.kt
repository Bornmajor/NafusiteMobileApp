package com.majasociet.nafusitemobileapp.features.addresses.data.model

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address

/**
 * Firebase shape of a saved address at users/{uid}/addresses/{id}. Needs defaults and a no-arg constructor
 * for Firebase reflection. The default flag is called [primary] because Firebase would read a Kotlin
 * property named isDefault as "default".
 */
data class SavedAddressRemote(
    val label: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val town: String = "",
    val street: String = "",
    val primary: Boolean = false,
    val createdAt: Long = 0,
)

/** Maps the database model to the domain model, using the node key as the address id. */
fun SavedAddressRemote.toDomain(id: String): Address =
    Address(id, label, recipientName, phone, town, street, isDefault = primary)
