package com.majasociet.nafusitemobileapp.features.products.data.repository

import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.products.data.models.ProductDto
import com.majasociet.nafusitemobileapp.features.products.data.models.toDomain
import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Products repository implementation: every call reads the Realtime Database.
 * There is no caching yet; see docs/TODO.md for the in-memory cache with a Mutex that can be restored.
 * @param database - firebase database
 */
class ProductsRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
): ProductsRepository {

    override suspend fun getCategories(): Result<List<Category>> {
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

    override suspend fun getProducts(): Result<List<Product>> {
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

    override suspend fun getProductById(productId: String): Result<Product> {
        return try {
            // Read just this product's node instead of the whole catalog
            val snapshot = database.reference.child("products").child(productId).get().await()
            val dto = snapshot.getValue(ProductDto::class.java)
                ?: return Result.failure(NoSuchElementException("Product not found"))

            Result.success(dto.toDomain(id = snapshot.key ?: productId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
