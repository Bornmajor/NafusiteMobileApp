package com.majasociet.nafusitemobileapp.features.products.domain.repository

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product

/**
 * Products repository interface.
 * Successful catalog results are cached in memory, so later calls do not hit the network again.
 */
interface ProductsRepository {
    /**
     * Loads every category.
     * @return the categories, or a failure
     */
    suspend fun getCategories(): Result<List<Category>>
    /**
     * Loads every product.
     * @return the products, or a failure
     */
    suspend fun getProducts(): Result<List<Product>>

    /**
     * Get a single product by id.
     * Fails with [NoSuchElementException] when no product has that id.
     * @param productId id of the product to load
     * @return the product, or a failure
     */
    suspend fun getProductById(productId: String): Result<Product>
}
