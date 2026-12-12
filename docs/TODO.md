# TODO

Ideas and removed features to bring back later. Items are roughly in the order we plan to tackle them.

## 1. Restore the catalog cache (Mutex pattern)

**Status:** removed on purpose. Every call to `ProductsRepositoryImpl` now reads Firebase directly, so the
architecture stays simple while the rest of the features are brought in line (repository maps errors,
ViewModel exposes state and effects).

**Why it existed:** Home, Search, Categories, Category products, Detail, Wishlist and Cart all need the
catalog. Without a cache each one downloads it separately, and several screens often ask at the same
moment when the app opens.

**How it worked.** The repository kept the first successful result in memory and used a `Mutex` (a lock for
coroutines) so that when several screens asked at once, only the first one downloaded and the others waited,
then read the filled cache. There was one lock per list so categories and products could still load in
parallel. Failures were never stored, so the next call retried.

```kotlin
class ProductsRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
) : ProductsRepository {

    private val categoriesLock = Mutex()
    private val productsLock = Mutex()
    private var cachedCategories: List<Category>? = null   // null = not loaded yet, empty = loaded and empty
    private var cachedProducts: List<Product>? = null

    override suspend fun getCategories(): Result<List<Category>> = categoriesLock.withLock {
        cachedCategories?.let { return Result.success(it) }
        fetchCategories().onSuccess { cachedCategories = it }
    }

    override suspend fun getProducts(): Result<List<Product>> = productsLock.withLock {
        cachedProducts?.let { return Result.success(it) }
        fetchProducts().onSuccess { cachedProducts = it }
    }

    override suspend fun getProductById(productId: String): Result<Product> =
        getProducts().mapCatching { products ->
            products.firstOrNull { it.id == productId } ?: throw NoSuchElementException("Product not found")
        }

    // fetchCategories() and fetchProducts() are the plain Firebase reads that now live in
    // getCategories() and getProducts().
}
```

Tests that went with it (in `ProductsRepositoryImplTest`): a second `getProducts()` call must not hit
Firebase again (`verify(exactly = 1) { databaseReference.get() }`), and a failed load must not be cached so
the next call retries.

**Known limitation to fix when restoring:** the cache never refreshes while the app is running, so new
products added in Firebase appear only after a restart. Add a refresh (pull-to-refresh that clears the
cache) or an expiry time.

## 2. Single source of truth for the catalog
Expose the catalog from the repository as a `Flow`/`StateFlow` and let every ViewModel derive from it,
instead of each screen loading it separately. This would also replace the Mutex pattern above.

## 3. Share the "saved ids to products" join
`WishlistViewModel` and `CartViewModel` each match saved ids with the catalog. Move that into one place,
for example a use case such as `ObserveCartLines`.

## 4. Form state in ViewModels
Login, registration and edit-profile fields are held in the screens. Move them into the ViewModels so the
flow is fully unidirectional, easier to test, and survives process death.

## 5. State shape
Replace separate `isLoading`, `error` and data fields with a sealed `Loading / Success / Error` state so
impossible combinations cannot happen.

## 6. Session from Firebase
Derive "is the user signed in" from `CurrentUserProvider` instead of the in-memory `AuthState.isLogin` flag.

## 7. Messages in `strings.xml`
Move user-facing text out of Kotlin constants so the Language setting can translate it.

## 8. Timeouts and retry policy
Add timeouts and retry rules for Firebase calls.
