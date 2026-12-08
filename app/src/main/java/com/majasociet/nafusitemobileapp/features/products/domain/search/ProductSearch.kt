package com.majasociet.nafusitemobileapp.features.products.domain.search

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * Finds products that match every word of [query] in their name, description or category title.
 * Matching ignores case. A blank query matches nothing.
 */
fun searchProducts(
    products: List<Product>,
    categories: List<Category>,
    query: String
): List<Product> {
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()

    val categoryTitles = categories.associate { it.id to it.title }

    return products.filter { product ->
        val searchable = listOf(
            product.name,
            product.description,
            categoryTitles[product.category].orEmpty()
        ).joinToString(separator = " ").lowercase()
        words.all { word -> searchable.contains(word) }
    }
}
