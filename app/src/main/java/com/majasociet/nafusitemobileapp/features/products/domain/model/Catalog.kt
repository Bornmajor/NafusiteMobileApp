package com.majasociet.nafusitemobileapp.features.products.domain.model

/**
 * The whole shop at one moment: every category and every product.
 *
 * @param categories all categories
 * @param products all products
 */
data class Catalog(
    val categories: List<Category>,
    val products: List<Product>,
)
