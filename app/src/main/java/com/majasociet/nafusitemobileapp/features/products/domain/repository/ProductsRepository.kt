package com.majasociet.nafusitemobileapp.features.products.domain.repository

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * Products repository interface.
 * Successful catalog results are cached in memory, so later calls do not hit the network again.
 */
interface ProductsRepository {
    // Get categories
    suspend fun getCategories(): Result<List<Category>>
    // Get all products
    suspend fun getProducts(): Result<List<Product>>

    /**
     * Get a single product by id.
     * Fails with [NoSuchElementException] when no product has that id.
     */
    suspend fun getProductById(productId: String): Result<Product>
}
