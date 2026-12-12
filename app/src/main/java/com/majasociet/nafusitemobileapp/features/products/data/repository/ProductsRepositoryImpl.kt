package com.majasociet.nafusitemobileapp.features.products.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.di.ApplicationScope
import com.majasociet.nafusitemobileapp.features.products.data.model.ProductRemote
import com.majasociet.nafusitemobileapp.features.products.data.model.toDomain
import com.majasociet.nafusitemobileapp.features.products.domain.model.Catalog
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import com.majasociet.nafusitemobileapp.shared.errors.toUserFacing
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject

/**
 * Products repository implementation on the Realtime Database.
 *
 * The catalog is one live stream shared by the whole app: a single pair of listeners on `categories` and
 * `products` feeds every collector, so screens never download it separately and always agree. Failures come
 * back as a [UserFacingException] with a friendly message.
 *
 * @param database firebase database
 * @param appScope app-wide scope that keeps the shared listener alive between screens
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductsRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    @ApplicationScope appScope: CoroutineScope,
): ProductsRepository {

    // Emits once per retry; each emission restarts the listeners
    private val retryTrigger = MutableSharedFlow<Unit>(replay = 1).also { it.tryEmit(Unit) }

    private val sharedCatalog: Flow<Result<Catalog>> = retryTrigger
        .flatMapLatest { liveCatalog() }
        .shareIn(appScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = CATALOG_STOP_TIMEOUT_MS), replay = 1)

    override fun observeCatalog(): Flow<Result<Catalog>> = sharedCatalog

    override fun retryCatalog() {
        retryTrigger.tryEmit(Unit)
    }

    /**
     * Listens to categories and products together and maps them to a [Catalog]. An error becomes one failed
     * Result and ends this listener; [retryCatalog] starts a new one.
     */
    private fun liveCatalog(): Flow<Result<Catalog>> =
        combine(
            database.reference.child("categories").observeSnapshots(),
            database.reference.child("products").observeSnapshots(),
        ) { categories, products ->
            Result.success(Catalog(categories.toCategories(), products.toProducts()))
        }.catch { e ->
            Timber.e(e, CATALOG_FAILED)
            emit(Result.failure(e.toUserFacing(CATALOG_FAILED)))
        }

    override suspend fun getCategories(): Result<List<Category>> =
        safeCall("We couldn't load the categories. Please try again.") {
            database.reference.child("categories").get().await().toCategories()
        }

    override suspend fun getProducts(): Result<List<Product>> =
        safeCall("We couldn't load the products. Please try again.") {
            database.reference.child("products").get().await().toProducts()
        }

    override suspend fun getProductById(productId: String): Result<Product> =
        safeCall("We couldn't load that product. Please try again.") {
            // Read just this product's node instead of the whole catalog
            val snapshot = database.reference.child("products").child(productId).get().await()
            val dto = snapshot.getValue(ProductRemote::class.java)
                ?: throw UserFacingException("That item is no longer available.", ErrorKind.NotFound)
            dto.toDomain(id = snapshot.key ?: productId)
        }

    private companion object {
        const val CATALOG_FAILED = "We couldn't load the shop. Please try again."

        /** How long the listeners stay on after the last screen stops collecting. */
        const val CATALOG_STOP_TIMEOUT_MS = 5_000L
    }
}

/** Reads the `categories` node: the node key is the slug ("rings"), the title is an inner field. */
private fun DataSnapshot.toCategories(): List<Category> = children.map { child ->
    Category(
        id = child.key ?: "",
        title = child.child("title").getValue(String::class.java) ?: ""
    )
}

/** Reads the `products` node, attaching each node key as the product id. */
private fun DataSnapshot.toProducts(): List<Product> = children.mapNotNull { child ->
    child.getValue(ProductRemote::class.java)?.toDomain(id = child.key ?: "")
}
