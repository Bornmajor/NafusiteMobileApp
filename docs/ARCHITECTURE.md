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
│   ├── cart        # per-user cart
│   ├── profile     # profile and settings
│   ├── home        # home tab
│   ├── notifications # inbox of messages from the shop
│   ├── payments    # Google Pay request and the call to the payments server
│   ├── settings    # theme and other settings
│   ├── legal       # terms, privacy, about
│   ├── support     # help and support
│   ├── addresses   # saved delivery addresses
│   └── orders      # order model, checkout, order history and detail, progress
│       └── <each feature>   (every folder is optional, but the names are fixed)
│           ├── presentation
│           │   ├── navigation  # <Name>Graph.kt, the feature's nav graph
│           │   ├── screen      # <Name>Screen.kt, stateful screen plus stateless Content
│           │   ├── components  # composables used only by this feature
│           │   └── viewmodel   # <Name>ViewModel.kt, <Name>State.kt
│           ├── domain
│           │   ├── model       # plain Kotlin models: Product, User, CartLine
│           │   └── repository  # <Name>Repository interfaces
│           └── data
│               ├── model       # <Name>Remote.kt, the shape stored on the server
│               ├── repository  # <Name>RepositoryImpl.kt
│               └── service     # <Name>Service.kt, remote API clients (Retrofit)
├── shared          # components, utils, constants, auth and Firebase helpers
├── navigation      # Screen routes, AppNavHost, bottom tab graph
├── di              # Hilt modules
└── ui.theme        # Material 3 theme, typography, spacing
```

Dependencies point inwards: `presentation` depends on `domain`, and `data` implements `domain`
interfaces. `domain` has no Android or Firebase imports, so its logic is plain Kotlin and easy to test.

## Naming rules

| Kind | Pattern | Example |
| --- | --- | --- |
| Feature folder | singular, lowercase | `cart`, `wishlist` |
| Domain model | plain noun | `Product`, `CartLine` |
| Data model | noun + `Remote`, with `toDomain()` and `toRemote()` mappers | `ProductRemote` |
| Domain repository | `<Name>Repository` | `ProductsRepository` |
| Data repository | `<Name>RepositoryImpl` | `ProductsRepositoryImpl` |
| Remote service | `<Name>Service` | `CloudinaryService` |
| Screen | `<Name>Screen` | `CartScreen` |
| Graph | `<Name>Graph` | `ProductsGraph` |
| ViewModel and state | `<Name>ViewModel`, `<Name>State` | `CartViewModel` |

Use a `Flow` for data that belongs to the user, changes while the app is open and is shown on several
screens (cart, wishlist, signed-in user). Use a `suspend` function returning `Result<T>` for data read once
(catalog, profile, login).

## Data flow

```text
Firebase  ->  Repository (data)  ->  ViewModel  ->  Compose screen
                 Result<T> / Flow       StateFlow       collectAsStateWithLifecycle
```

- **State in:** each screen collects its ViewModel's `StateFlow` and renders it. Screens are split into a
  stateful wrapper and a stateless `...Content` composable, so the layout can be previewed and tested with
  plain state objects.
- **Events out:** clicks and text input call ViewModel functions. ViewModels never hold UI references.
- **One-off effects** (a toast, "go to the next screen") are a sealed `<Name>Effect` sent through an
  `EffectChannel`, exposed as `effects: Flow<...>`. A Channel keeps an effect until a collector appears and
  delivers it exactly once, so it is neither lost nor repeated after a rotation (a `StateFlow` would replay it).
  Screens collect them with `CollectEffects`, which only runs while the screen is visible. Navigation is a
  callback passed down from the nav graph, called by the screen when it receives the effect.
- **Errors:** repositories map every failure to a `UserFacingException` (friendly message plus an `ErrorKind`)
  through `safeCall` and return `Result<T>`, so ViewModels only read `exception.userMessage`.
- **Shape of a ViewModel:** `val state: StateFlow<XState>` and, where it has one-time things,
  `val effects: Flow<XEffect>`.
- **Forms and the keyboard:** the app draws edge to edge, so the window is not resized for the keyboard.
  Form content uses `Modifier.formScroll()` (scroll plus `imePadding()`), and bottom action buttons are lifted
  with `imePadding()`. Do not stack it on a parent that already uses `safeDrawingPadding()`; pass
  `withImePadding = false` there.
- **Form state lives in the ViewModel:** typed values, field messages and validation are in the ViewModel's
  state (`LoginForm` in `AuthState`, `RegistrationState`, `ProfileForm`), and screens only draw them and call
  `onXChange` or `submit`. Text that is not private (email, names, interests) is also kept in `SavedStateHandle`
  so it survives process death; passwords never are. The multi-step registration shares one
  `RegistrationViewModel` tied to the registration graph, so steps need no navigation arguments and going back
  keeps what was typed. Purely visual state, such as whether a password is shown, stays in the composable.
- **Session:** whether someone is signed in comes only from Firebase Authentication through `SessionProvider`
  (`Loading`, `SignedOut`, `SignedIn(userId)`). There is no separate saved flag, so it cannot drift from Firebase.
  `AuthRepositoryImpl` wraps sign-in and registration in `holdWhile`, because Firebase reports the user as signed
  in before the profile is checked or written; the session only changes once the attempt has finished. The
  system splash stays on while the session is `Loading`, and `AppNavHost` picks its start graph from it.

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
| `categories`, `products` | catalog, read as `<Name>Remote` models and mapped to domain models |
| `users/{uid}` | profile |
| `users/{uid}/wishlist/{productId}` | `true` |
| `users/{uid}/cart/{productId}` | quantity, 1 to 99 |
| `users/{uid}/addresses/{id}` | delivery address: label, recipientName, phone (+254…), county (one of the 47), area, additionalInfo, `primary` (default flag), createdAt. Older addresses with town and street are still read but need a county before they can be used at checkout |
| `notifications/{uid}/{id}` | inbox message: title, body, createdAt, `read`, type (`order`, `promo`, `info`) and an optional orderId. Outside `users/{uid}` so the customer can only mark messages read or delete them; the shop (console now, backend later) creates them. The app loads the latest 50 |
| `orders/{orderId}` | order: userId, status, items (name, image and price copied at purchase), subtotal, deliveryFee, total, address copy, payment, timestamps. The customer's list is a query on `userId`. `archivedAt` is set when the customer deletes a finished order: it is hidden from their list but never removed |
| `config/delivery` | delivery fees in whole shillings, edited by hand in the console: `fee` (default), optional `zones/{county-key}` (fee for one county, e.g. `nairobi`, `trans-nzoia`) and optional `freeOver` (subtotal at or above which delivery is free). Missing settings give a fee of 0 |

Security rules for the per-user paths are in [FIREBASE_RULES.md](FIREBASE_RULES.md).

Two small pieces keep Firebase out of the rest of the code:

- `CurrentUserProvider` exposes the signed-in user id as a `Flow`, so wishlist and cart data follow
  sign-in and sign-out automatically and are empty when signed out.
- `DatabaseReference.observeSnapshots()` turns a `ValueEventListener` into a cold `Flow`, removing the
  listener when collection stops.

## Payments

Money is handled by a separate Node.js service, [nafusite-google-pay-server](https://github.com/Bornmajor/nafusite-google-pay-server).
The app only collects a payment token and reads the result.

```text
Order screen -> Google Pay sheet -> token -> payments server -> gateway
                                               |-> marks the order PAID in Firebase
Order screen <- live order listener <----------+-> writes a "Payment received" inbox message
```

| Step | Where | What happens |
| --- | --- | --- |
| 1 | `GooglePayRequests` (domain) | Builds the Google Pay JSON: card networks, the gateway name, and the total shown on the sheet (`"900.00"`, KES, KE) |
| 2 | `rememberGooglePay` (presentation) | Asks Google Pay if the phone can pay (`isReadyToPay`), opens the sheet, and returns the token. Runs in `ENVIRONMENT_TEST` |
| 3 | `OrderDetailViewModel` | Pulls the token out and calls `PaymentRepository.payWithGooglePay(orderId, token)` |
| 4 | `PaymentRepositoryImpl` (data) | Adds the Firebase login token as `Authorization: Bearer ...` and posts `{orderId, token}` to `POST /payments/google-pay` |
| 5 | Server | Verifies the login, reads the order total from the database, charges the gateway, marks the order `PAID` in a transaction, refunds if the order changed meanwhile |
| 6 | Order screen | Does nothing special: the live listener on the order sees `PAID` and the screen updates. On success the cart items that were ordered are removed (`RemoveOrderedItemsFromCart`) |

Rules the design keeps:

- **The phone never sends an amount or a user id.** The server uses the stored order total and the user from the verified
  login token, so the price cannot be changed from the phone.
- **Only the server marks an order paid.** The database rules do not let the app set `PAID`.
- **The payments HTTP client is separate from the Cloudinary one** (`@Named("payments")`), because the Cloudinary client adds
  the Cloudinary key and secret to every request, which must never go to our server. Payment bodies and the login header are
  not logged.
- **Errors say what failed.** A server that cannot be reached, a server error and a decline each have their own message;
  the Pay button is disabled while the phone is offline.
- **The cart is left alone while paying** and is emptied of the paid items only after success, so the cart screen does not
  change during checkout.
- **Debug and release.** Debug builds call `http://localhost:3000/` (reached with `adb reverse tcp:3000 tcp:3000`) and may use
  plain http to `localhost`; release builds stay https only and need a deployed server address (`PAYMENTS_BASE_URL`).

Going live needs a real gateway (replace `GooglePayRequests.GATEWAY` and `GATEWAY_MERCHANT_ID`, and add its adapter to the
server), a Google business profile and `ENVIRONMENT_PRODUCTION`. See [TODO.md](TODO.md).

## Catalog loading and search

`ProductsRepository.observeCatalog()` is one live catalog shared by the whole app. `ProductsRepositoryImpl`
listens to `categories` and `products` once (`observeSnapshots`), maps them to a `Catalog`, and shares the result
with `shareIn` on an app-wide `@ApplicationScope`. The listener stays on while any screen collects and stops 5
seconds after the last one leaves; a new screen instantly gets the latest value. A failure arrives as a failed
`Result` with a friendly message, and `retryCatalog()` starts the listener again. Home, Search, Categories and
Category products read the catalog directly; Wishlist and Cart join it with their saved ids through the
`ObserveWishlistItems` and `ObserveCartLines` use cases. A single product (detail) is read once from
`products/{id}`. Search is a pure function in `domain` (`ProductSearch`) that is unit tested separately from
the UI.

## Offline behaviour

Firebase's on-disk cache is switched on in `FirebaseModule` (`setPersistenceEnabled(true)`), so the app works on data it
has already loaded. It caches only what the app has read, not the whole database, within about 10 MB (oldest unused
data is dropped first).

| Data | Offline behaviour |
| --- | --- |
| Addresses, cart, notifications, delivery settings | Kept ready by `SyncKeeper` (`keepSynced`). Readable offline; edits are applied on the phone and queued |
| Catalog, wishlist, profile, orders | Readable offline from the last copy the app loaded. Prices and statuses can be out of date |
| Placing and cancelling an order | **Blocked while offline**, because a stale price could be queued and sent later. Later: payments too |

- **Writes.** Firebase applies a write to the phone's copy at once, so lists update immediately. The write task only
  completes when the server confirms, which can take forever offline. `awaitOrQueue()` waits up to 3 seconds and then
  returns `WriteOutcome.QUEUED`; the screen says "Saved. It will sync when you're back online." If the server later
  refuses the write, the local copy reverts by itself.
- **Reads before writes.** Repositories read the current value from the cache-backed listener (`observeSnapshots().first()`)
  rather than `get()`, which can wait on the network.
- **Connection state.** `ConnectivityRepository.observeIsOnline()` wraps `.info/connected` and ignores drops shorter
  than 2 seconds, so starting up or a blip does not flash an offline message.
- **Loading screens.** Realtime Database listeners never report an offline error: they wait and deliver data when the
  connection returns. So `AppLoaderUI` reads the connection state (`LocalIsOnline`, provided in `MainActivity`) and
  chooses the wording with `loadingHint()`: offline it says "You're offline. We'll load this when you're back." instead
  of spinning, and after 10 seconds online it says "Taking longer than usual...". No screen needs its own code for
  this. In both cases it also shows "Try again" and retries by itself when the connection returns, because a listener
  that failed or stalled does not always resume. One-off reads that fail with "Client is
  offline" are mapped to the same connection message as login.
- **Connection strip.** `ConnectionBannerHost` (in `MainActivity`) shows a slim strip under the status bar: "You're offline" while offline and "Back online" for 2 seconds after reconnecting. It pushes content down instead of
covering it and takes no space while online. While visible it uses up the status bar inset, so screens below do not
pad for it twice. The wording and timing live in `toBannerState()`, which has unit tests.
- **Sign-out.** `SyncKeeper` releases the account's paths and calls `purgeOutstandingWrites()`, so one account's queued
  change is never sent after someone else signs in. Cached data stays on the disk until the app data is cleared; other
  accounts cannot read it because they cannot ask for another user's path.

How to check by hand: open the addresses while online, switch to airplane mode, restart the app (addresses still show),
add one (it shows at once with the "will sync" message), then reconnect and confirm it appears in the Firebase console.

## Testing

- **Unit tests** (JUnit 4, MockK, Turbine, coroutines test) cover ViewModels, repositories, search and
  utilities. Firebase tasks are mocked, and `Dispatchers.setMain` with a test dispatcher drives ViewModels.
- **UI tests** (Compose testing, instrumented) cover the registration screens.
- **CI** runs the unit tests and builds the debug APK on every pull request, see the README.

## Decisions worth knowing

- **Realtime Database was chosen for its offline-first behaviour**: an on-disk cache, writes that queue until the
  connection returns, and live listeners that wait and resume by themselves. The cost is that listeners do not report
  being offline, which is why the app tracks the connection itself (`ConnectivityRepository`, the strip and the loading
  hints). Revisit this choice if the app ever needs complex queries or server-side rules beyond what the database allows.
- **The splash follows the theme through Android's night mode.** The system draws the splash before any of our code runs, so
  it can only use resources: `splash_background` has a light value and a dark one in `values-night`. To make it follow the
  in-app Light, Dark or System choice too, `MainActivity` saves the choice with `UiModeManager.setApplicationNightMode`
  (Android 12+, see `ThemeMode.toNightMode()`); the system remembers it for the next launch. On older versions the
  splash follows the phone. The status bar icons on the light splash cannot be changed from the theme on every phone.
- **Orders are never deleted.** "Delete order" in the app only sets `archivedAt` on a delivered or cancelled order and
  hides it from that customer. Orders are financial records, needed for refunds, disputes and accounts, and the rules
  allow nothing else to change. Restoring one is done by hand in the console.
- **The cart is emptied only after payment.** Placing an order leaves the cart alone, so the cart screen does not change while
  the customer is still paying. When a payment succeeds, `RemoveOrderedItemsFromCart` takes out just what was ordered; extra
  quantity added meanwhile stays. An unpaid order leaves the cart full, so checking out again makes a second pending order.
- **Paying goes through our own server.** The app sends only the order id and the Google Pay token, with the Firebase login
  token, to the payments server (`features/payments`). The server reads the total from the stored order, charges it and
  marks the order paid; the app never sets `PAID` itself and the order screen just follows the live order. The payments
  HTTP client is separate from the Cloudinary one, which adds the Cloudinary key and secret to every request. Debug builds
  reach the server on this computer with `adb reverse tcp:3000 tcp:3000` and may use plain http to `localhost`; release
  builds stay https only.
- **Feature-first packages** keep related code together and make it cheap to delete or extract a feature.
- **Repository interfaces in `domain`** let ViewModels be tested with mocks and keep the UI independent of
  Firebase.
- **Per-user data under `users/{uid}`** lets one owner-only rule protect carts and wishlists.
- **Known gaps:** the Cloudinary API secret is compiled into the app (development only, see the README),
  the release APK is debug-signed, and payments run in Google's test mode against a server with a fake gateway. Orders are written straight to Firebase by the app, which is for development only: a backend must take over placing orders, pricing and payment before real customers use the app.
