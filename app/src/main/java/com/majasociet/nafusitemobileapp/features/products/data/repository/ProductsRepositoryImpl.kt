package com.majasociet.nafusitemobileapp.features.products.data.repository

import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.products.data.model.ProductRemote
import com.majasociet.nafusitemobileapp.features.products.data.model.toDomain
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Products repository implementation: every call reads the Realtime Database.
 * There is no caching yet; see docs/TODO.md for the in-memory cache with a Mutex that can be restored.
 * Failures come back as a user-facing exception with a friendly message.
 * @param database - firebase database
 */
class ProductsRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
): ProductsRepository {

    override suspend fun getCategories(): Result<List<Category>> =
        safeCall("We couldn't load the categories. Please try again.") {
            val snapshot = database.reference.child("categories").get().await()
            snapshot.children.map { child ->
                // The node key is the slug ("bracelets", "rings"); the title is an inner field
                Category(
                    id = child.key ?: "",
                    title = child.child("title").getValue(String::class.java) ?: ""
                )
            }
        }

    override suspend fun getProducts(): Result<List<Product>> =
        safeCall("We couldn't load the products. Please try again.") {
            val snapshot = database.reference.child("products").get().await()
            snapshot.children.mapNotNull { child ->
                // Parse the JSON into our database model and attach the node key as the id
                child.getValue(ProductRemote::class.java)?.toDomain(id = child.key ?: "")
            }
        }

    override suspend fun getProductById(productId: String): Result<Product> =
        safeCall("We couldn't load that product. Please try again.") {
            // Read just this product's node instead of the whole catalog
            val snapshot = database.reference.child("products").child(productId).get().await()
            val dto = snapshot.getValue(ProductRemote::class.java)
                ?: throw UserFacingException("That item is no longer available.", ErrorKind.NotFound)
            dto.toDomain(id = snapshot.key ?: productId)
        }
}
