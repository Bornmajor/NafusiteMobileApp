# Architecture

Nafusite is a single-module Android app written in Kotlin with Jetpack Compose. It follows MVVM with
unidirectional data flow, and organises code by feature. This page explains how the pieces fit together
and why. For setup and a feature overview, see the [README](../README.md).

## Layers and packages

Code is grouped by feature first, then by layer inside each feature:

```text
com.majasociet.nafusitemobileapp
├── features
│   ├── auth        # registration, login, preference selection
│   ├── products    # catalog, categories, product detail, search logic
│   ├── search      # search screen
│   ├── wishlist    # per-user saved products
│   ├── carts       # per-user cart
│   ├── profile     # profile and settings
│   ├── home        # home tab
│   └── orders      # placeholder, planned
│       └── <each feature>
│           ├── presentation   # screens, components, ViewModels, UI state
│           ├── domain         # models, repository interfaces, pure logic
│           ├── data           # repository implementations, DTOs, mappers
│           └── navigation     # the feature's nav graph, where it has one
├── shared          # components, utils, constants, auth and Firebase helpers
├── navigation      # Screen routes, AppNavHost, bottom tab graph
├── di              # Hilt modules
└── ui.theme        # Material 3 theme, typography, spacing
```

Dependencies point inwards: `presentation` depends on `domain`, and `data` implements `domain`
interfaces. `domain` has no Android or Firebase imports, so its logic is plain Kotlin and easy to test.

## Data flow

```text
Firebase  ->  Repository (data)  ->  ViewModel  ->  Compose screen
                 Result<T> / Flow       StateFlow       collectAsStateWithLifecycle
```

- **State in:** each screen collects its ViewModel's `StateFlow` and renders it. Screens are split into a
  stateful wrapper and a stateless `...Content` composable, so the layout can be previewed and tested with
  plain state objects.
- **Events out:** clicks and text input call ViewModel functions. ViewModels never hold UI references.
- **One-off events** such as toasts use a `SharedFlow` of messages (`MessageToasts`), and navigation is
  triggered by callbacks passed down from the nav graph.
- **Errors:** repositories return `Result<T>` instead of throwing, and ViewModels turn failures into
  user-facing messages and log the cause with Timber.

## Dependency injection

Hilt wires the app together. `@HiltAndroidApp` on the application, `@AndroidEntryPoint` on `MainActivity`,
`@HiltViewModel` ViewModels with `@Inject constructor`, and a `RepositoryModule` that binds every
repository interface to its implementation with `@Binds`. Firebase clients are provided by a separate module.
Route arguments reach ViewModels through `SavedStateHandle`.

## Navigation

Navigation Compose with type-safe `@Serializable` routes defined in `navigation/Screen.kt`. Routes that need
arguments are data classes, such as `ProductDetailScreen(productId)`. The four bottom tabs
(Home, Wishlist, Cart, Orders) share one scaffold; other screens sit on top of them.

## Firebase data model

Realtime Database, with the catalog read-only for the app and user data private to each user:

| Path | Content |
| --- | --- |
| `categories`, `products` | catalog, read through DTOs and mapped to domain models |
| `users/{uid}` | profile |
| `users/{uid}/wishlist/{productId}` | `true` |
| `users/{uid}/cart/{productId}` | quantity, 1 to 99 |

Security rules for the per-user paths are in [FIREBASE_RULES.md](FIREBASE_RULES.md).

Two small pieces keep Firebase out of the rest of the code:

- `CurrentUserProvider` exposes the signed-in user id as a `Flow`, so wishlist and cart data follow
  sign-in and sign-out automatically and are empty when signed out.
- `DatabaseReference.observeSnapshots()` turns a `ValueEventListener` into a cold `Flow`, removing the
  listener when collection stops.

## Catalog loading and search

`ProductsRepositoryImpl` reads the catalog from Firebase on every call; a single product is read directly
from `products/{id}`. There is no cache for now, so screens that need the catalog each load it themselves.
The in-memory cache with a `Mutex` was removed on purpose and is recorded in [TODO.md](TODO.md) so it can
be restored. Search is a pure function in `domain` (`ProductSearch`) that is unit tested separately from
the UI.

## Testing

- **Unit tests** (JUnit 4, MockK, Turbine, coroutines test) cover ViewModels, repositories, search and
  utilities. Firebase tasks are mocked, and `Dispatchers.setMain` with a test dispatcher drives ViewModels.
- **UI tests** (Compose testing, instrumented) cover the registration screens.
- **CI** runs the unit tests and builds the debug APK on every pull request, see the README.

## Decisions worth knowing

- **Feature-first packages** keep related code together and make it cheap to delete or extract a feature.
- **Repository interfaces in `domain`** let ViewModels be tested with mocks and keep the UI independent of
  Firebase.
- **Per-user data under `users/{uid}`** lets one owner-only rule protect carts and wishlists.
- **Known gaps:** the Cloudinary API secret is compiled into the app (development only, see the README),
  the release APK is debug-signed, and checkout, orders and payments are not built yet.
