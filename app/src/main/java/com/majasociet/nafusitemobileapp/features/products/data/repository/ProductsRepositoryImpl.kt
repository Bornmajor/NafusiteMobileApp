package com.majasociet.nafusitemobileapp.features.products.data.repository

import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.products.data.models.ProductDto
import com.majasociet.nafusitemobileapp.features.products.data.models.toDomain
import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Products repository implementation.
 * The catalog is small, so the first successful fetch of categories and products is kept in memory.
 * Failures are never cached, so the next call retries.
 * @param database - firebase database
 */
class ProductsRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
): ProductsRepository {

    private val categoriesLock = Mutex()
    private val productsLock = Mutex()
    private var cachedCategories: List<Category>? = null
    private var cachedProducts: List<Product>? = null

    override suspend fun getCategories(): Result<List<Category>> = categoriesLock.withLock {
        cachedCategories?.let { return Result.success(it) }
        fetchCategories().onSuccess { cachedCategories = it }
    }

    override suspend fun getProducts(): Result<List<Product>> = productsLock.withLock {
        cachedProducts?.let { return Result.success(it) }
        fetchProducts().onSuccess { cachedProducts = it }
    }

    override suspend fun getProductById(productId: String): Result<Product> {
        return getProducts().mapCatching { products ->
            products.firstOrNull { it.id == productId }
                ?: throw NoSuchElementException("Product not found")
        }
    }

    /**
     * Reads all categories from the Realtime Database.
     *
     * @return the categories, or a failure
     */
    private suspend fun fetchCategories(): Result<List<Category>> {
        return try {
            // Fetch the snapshot using Coroutine tasks await extension
            val snapshot = database.reference.child("categories").get().await()
            val categoryList = mutableListOf<Category>()

            for (childSnapshot in snapshot.children) {
                // 1. Parse the inner fields (e.g., title: "Bracelets")
                val title = childSnapshot.child("title").getValue(String::class.java) ?: ""

                // 2. Grab the actual node key slug ("bracelets", "rings")
                val id = childSnapshot.key ?: ""

                categoryList.add(Category(id = id, title = title))
            }

            Result.success(categoryList)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reads all products from the Realtime Database.
     *
     * @return the products, or a failure
     */
    private suspend fun fetchProducts(): Result<List<Product>> {
        return try {
            val snapshot = database.reference.child("products").get().await()
            val productList = mutableListOf<Product>()

            for (childSnapshot in snapshot.children) {
                // Parse the JSON directly into our database model
                val dto = childSnapshot.getValue(ProductDto::class.java)

                if (dto != null) {
                    // Attach the node key (e.g. "prod_212e61...") as the product id
                    productList.add(dto.toDomain(id = childSnapshot.key ?: ""))
                }
            }
            Result.success(productList)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
