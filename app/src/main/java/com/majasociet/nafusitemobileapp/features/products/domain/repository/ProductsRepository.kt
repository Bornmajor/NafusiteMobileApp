package com.majasociet.nafusitemobileapp.features.products.domain.repository

import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import kotlinx.coroutines.flow.Flow

/**
 * Products repository interface: the catalog of categories and products.
 * The catalog is one shared, live stream, so every screen sees the same data and a change in the
 * database reaches all of them without reloading.
 */
interface ProductsRepository {
    /**
     * The whole catalog, kept up to date. One database listener is shared by every collector and is
     * stopped shortly after the last one leaves; a new collector instantly receives the latest catalog.
     * A failure arrives as a failed Result (with a friendly message) instead of ending the flow.
     *
     * @return the catalog, or a failure
     */
    fun observeCatalog(): Flow<Result<Catalog>>

    /**
     * Starts the catalog listener again after a failure, for a retry button.
     */
    fun retryCatalog()

    /**
     * Loads every category once.
     * @return the categories, or a failure
     */
    suspend fun getCategories(): Result<List<Category>>

    /**
     * Loads every product once.
     * @return the products, or a failure
     */
    suspend fun getProducts(): Result<List<Product>>

    /**
     * Get a single product by id.
     * Fails with kind NotFound when no product has that id.
     * @param productId id of the product to load
     * @return the product, or a failure
     */
    suspend fun getProductById(productId: String): Result<Product>
}
