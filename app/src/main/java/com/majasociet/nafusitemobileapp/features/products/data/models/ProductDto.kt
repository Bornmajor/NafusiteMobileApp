package com.majasociet.nafusitemobileapp.features.products.data.models

import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * Firebase Realtime Database shape of a product.
 * Needs default values and a no-arg constructor so Firebase can build it by reflection.
 */
data class ProductDto(
    val name: String = "",
    val description: String = "",
    val price: Int = 0,
    val imageUrl: String = "",
    val category: String = "",
)

/** Maps the database model to the domain model, using the node key as the product id. */
fun ProductDto.toDomain(id: String): Product = Product(
    id = id,
    name = name,
    description = description,
    price = price,
    imageUrl = imageUrl,
    category = category,
)
