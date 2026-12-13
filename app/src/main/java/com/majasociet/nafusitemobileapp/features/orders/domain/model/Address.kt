package com.majasociet.nafusitemobileapp.features.orders.domain.model

/** A delivery address. [phone] is stored normalised, e.g. +254712345678. [isDefault] marks the one used first at checkout. */
data class Address(
    val id: String,
    val label: String,
    val recipientName: String,
    val phone: String,
    val town: String,
    val street: String,
    val isDefault: Boolean = false,
)
