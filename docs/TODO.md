# TODO

Ideas and removed features to bring back later. Items are roughly in the order we plan to tackle them.

## Done

- **Friendly errors in repositories.** `safeCall` and `mapErrors` turn failures into a `UserFacingException`.
- **State and one-time effects on every ViewModel.** Effects use `EffectChannel`.
- **Consistent naming and folders.** See `docs/ARCHITECTURE.md`.
- **Shared live catalog.** `ProductsRepository.observeCatalog()` is one Firebase listener shared by the whole
  app (`shareIn` on an app-wide scope). Home, Search, Categories, Category products, Wishlist and Cart all
  derive from it, so they agree and update live. This replaced the old Mutex cache (the catalog is no longer
  downloaded per screen) and the "catalog as a Flow" idea.
- **Saved-ids join in one place.** `ObserveWishlistItems` and `ObserveCartLines` use cases.
- **Form state in ViewModels.** Login, registration (one shared `RegistrationViewModel`, no navigation
  arguments) and edit-profile keep values, messages and validation in the ViewModel, with unit tests.
- **Session from Firebase.** `SessionProvider.session` (`Loading`, `SignedOut`, `SignedIn`) replaces the in-memory
  `isLogin` flag. Firebase saves the signed-in user on the device, so the app opens signed in after a restart,
  and an expired or deleted account sends the user back to login by itself. `ProfileViewModel` loads the profile
  of whoever is signed in and clears it on sign out.
- **Order foundation and delivery addresses.** Order domain models, status rules and Kenyan phone validation, then saved
  delivery addresses (add, edit, delete, default) under `users/{uid}/addresses`, reached from Profile.

## Roadmap: one feature per branch

1. Delivery addresses (done)
2. Checkout and orders (done): checkout screen, `OrderRepository`, Orders tab with history, detail, live status and cancel
   a. Delivery location with county and area (done, `feat/delivery-location`)
   b. Two-step checkout with a review screen and a delivery fee per county (done, `feat/checkout-review`)
   c. Order progress tracker on the order detail and list screens (done, `feat/order-progress`)
3. Cart: removed products show as unavailable and block checkout (done, `feat/cart-unavailable-items`); repriced products later
4. Profile items, one branch each:
   - Theme setting: System, Light, Dark, saved with DataStore (done, `feat/settings-theme`)
   - Help and support, Terms, Privacy and About screens with placeholder text, and initials on the profile avatar (done,
     `feat/legal-screens`). The legal text is sample wording and must be replaced with reviewed text before release
   - Offline addresses, cart and delivery settings with Firebase disk persistence and `keepSynced`; orders cannot be placed or cancelled offline (done, `feat/offline-addresses`)
   - Notifications inbox at `notifications/{uid}` (done, `feat/notifications-inbox`). No server for now, so entries are
     added by hand in the console until the backend can write them and send push
   - Profile photo upload: use an unsigned Cloudinary preset, remove the API key and secret from the app, and save the
     profile even when the photo fails (postponed)
   - Language (Kiswahili) postponed until texts move to `strings.xml`
5. Delete order for customers: swipe a finished order card or use Delete on the detail screen; it archives the order
   with `archivedAt` and keeps the record (done, `feat/archive-orders`)
6. Google Pay in test mode: pay for a pending order from the order screen (done on the app side, `feat/google-pay-app`; the
   server is the separate nafusite-google-pay-server project, still on a fake gateway)

Backend (separate Node.js project, later): server-side price checks and charging, stock, admin product and order
management, Cloudinary upload signing. Until then orders use temporary Firebase-direct code that must not ship to
real customers.

## 1. Catalog refinements
- Product detail still reads `products/{id}` once. It could read from the shared catalog, but a single read
  is cheaper when the user opens a product from a link before the catalog is loaded.
- The shared listener keeps running 5 seconds after the last screen leaves (`WhileSubscribed`). Tune this if
  data use matters.

## 2. Payments: Google Pay (test environment only for now)

**Scope:** the Google Pay integration is for testing only. There is no business profile yet, so there is no
production access. Do not ship it to users until the production items below are done.

**Status:** the app side is built: Pay button on the order screen, Google Pay sheet in the test environment, and a
call to the payments server (`PaymentRepository`). The server runs a fake gateway. Still to do: choose a gateway and
replace `GooglePayRequests.GATEWAY` and `GATEWAY_MERCHANT_ID` (they are the "example" test values), deploy the server
behind https and set `PAYMENTS_BASE_URL` for release in `app/build.gradle.kts`.

**What testing needs**
- A payment gateway that supports Google Pay and has a sandbox. Pick it first, it decides the integration.
- Google's test environment (`WalletConstants.ENVIRONMENT_TEST`) and the gateway's test keys.
- A real phone with a Google account and a test card (Google's test card suite) in Google Wallet.
- The Google Pay (Wallet) library, an "is Google Pay ready?" check and the Google Pay button, following
  Google's brand guidelines.

**Before it can be tested end to end**
- A backend that takes the Google Pay token and charges it with the gateway secret. The secret must never
  be in the APK. The backend also checks the amount against real prices, records the order, and handles
  webhooks and refunds. The same backend is needed for M-PESA.

**Before production (blocked until there is a business)**
- Google Pay & Wallet Console account with an approved Business Profile (country Kenya, matching the
  Google Payments Profile), and the Merchant ID.
- Submit the integration to Google for approval (screenshots, and a supported gateway or a PCI DSS
  compliant environment). Switch the environment to `ENVIRONMENT_PRODUCTION`.
- A real release signing key and a Play Store listing, and fix the release build crash from the
  `feat/release-obfuscation` branch.
- Privacy policy, terms, refund and delivery policy. Check Kenyan data-protection rules.
- Most Kenyan shoppers pay with M-PESA, so plan it alongside or before cards.

## 3. State shape
Replace separate `isLoading`, `error` and data fields with a sealed `Loading / Success / Error` state so
impossible combinations cannot happen.

## 4. Messages in `strings.xml`
Move user-facing text out of Kotlin constants so the Language setting can translate it.

## 5. Timeouts and retry policy
Add timeouts and retry rules for Firebase calls.
