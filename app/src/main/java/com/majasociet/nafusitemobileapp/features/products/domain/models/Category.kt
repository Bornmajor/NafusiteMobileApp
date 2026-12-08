package com.majasociet.nafusitemobileapp.features.products.domain.models

/**
 * A group of products, such as rings or necklaces.
 *
 * @param id unique id, matching [Product.category]
 * @param title name shown to the user
 */
data class Category(
    val id: String,
    val title: String,
)