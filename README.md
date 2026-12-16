<div align="center">

# Nafusite 💎

**A jewellery and accessories store app for the Kenyan market, built with Kotlin and Jetpack Compose.**

[![CI](https://github.com/Bornmajor/NafusiteMobileApp/actions/workflows/ci.yml/badge.svg)](https://github.com/Bornmajor/NafusiteMobileApp/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-24-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-green)

<img src="docs/screenshots/home.jpg" width="240" alt="Home screen" />

</div>

## 🎯 What this project is

Nafusite is a shop in your pocket for necklaces, bracelets, earrings, watches and bags. A customer can browse the
catalog, save favourites, build a cart, enter a delivery address in Kenya, place an order, **pay for it with Google Pay**
and follow it until it arrives, with the app showing every change live.

**The goal** is a complete, production-minded shopping app for Kenyan customers, built the way a real product is built:
clear architecture, offline-friendly behaviour, a small server that owns money and prices, and tests around the logic
that matters. It is also a learning project, so the code is commented and the decisions are written down in
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

**Where it stands today:** everything from browsing to a paid order works. Payments run in **Google Pay's test
mode** against a **fake payment gateway**, so no real money moves. Going live needs a chosen payment gateway, a deployed
server and a Google business profile (see [Roadmap](#-roadmap)).

## ✨ Features at a glance

| Area | What the customer can do |
| --- | --- |
| **Onboarding and account** | Welcome screen, multi-step registration with validation, product preferences, email and password sign-in with Firebase |
| **Browse and search** | Home grouped by category, all-categories grid, products by category, live search, product detail with a quantity stepper |
| **Wishlist** | Tap the heart anywhere to save a product, synced live per user |
| **Cart** | Quantity controls, remove, running total in KES, a badge in the top bar |
| **Delivery addresses** | Save, edit, delete and set a default; county (all 47) and area, Kenyan phone validation |
| **Checkout** | Two steps: choose a delivery location, then review the order with the delivery fee for the county |
| **Payments** | Pay a pending order with **Google Pay** from the order screen; the order flips to Paid by itself |
| **Orders** | History, live status, a progress timeline, cancel while unpaid, delete a finished order (swipe or button) |
| **Notifications** | An inbox with an unread count; tapping a message opens its order. "Payment received" arrives after paying |
| **Profile and settings** | Edit details, profile picture, light / dark / system theme, Help, Terms, Privacy and About |
| **Offline** | Addresses, cart and the catalog work from the phone's copy; edits queue and sync later; a strip shows connection state |
| **Design** | Material 3, light and dark themes, custom icon and splash, edge-to-edge layout |

### Screenshots

| Splash | Welcome | Register | Preferences |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/splash.jpg" width="170" /> | <img src="docs/screenshots/welcome.jpg" width="170" /> | <img src="docs/screenshots/register.jpg" width="170" /> | <img src="docs/screenshots/preferences.jpg" width="170" /> |

| Home | Search | Cart | Settings |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home.jpg" width="170" /> | <img src="docs/screenshots/search.jpg" width="170" /> | <img src="docs/screenshots/cart.jpg" width="170" /> | <img src="docs/screenshots/settings.jpg" width="170" /> |

| Delivery addresses | Checkout | Review order | Orders |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/addresses.jpg" width="170" /> | <img src="docs/screenshots/checkout.jpg" width="170" /> | <img src="docs/screenshots/review.jpg" width="170" /> | <img src="docs/screenshots/orders.jpg" width="170" /> |

| Order progress |
| :---: |
| <img src="docs/screenshots/order-detail.jpg" width="170" /> |

## 🧰 Tech stack and tools

### The Android app

| Area | Choice |
| --- | --- |
| Language and UI | [Kotlin](https://kotlinlang.org/), [Jetpack Compose](https://developer.android.com/jetpack/compose), Material 3 |
| Architecture | MVVM, unidirectional data flow, `StateFlow`, a channel for one-time effects |
| Dependency injection | [Hilt](https://dagger.dev/hilt/) |
| Data | [Firebase](https://firebase.google.com/) Authentication and Realtime Database (with offline persistence) |
| Payments | [Google Pay](https://developers.google.com/pay/api/android/overview) (`play-services-wallet` and the Google Pay button), our own payments server |
| Networking | Retrofit, OkHttp and Gson (Cloudinary uploads and the payments server) |
| Images and media | [Coil](https://coil-kt.github.io/coil/) for display, [Cloudinary](https://cloudinary.com/) for profile uploads, Media3 ExoPlayer |
| Navigation | Type-safe Navigation Compose |
| Settings | Jetpack DataStore |
| Logging | Timber |
| Testing | JUnit 4, MockK, Turbine, coroutines-test, Compose UI testing |
| Quality and build | Detekt, Gradle with a version catalog, GitHub Actions |

### The payments server (separate repository)

[**nafusite-google-pay-server**](https://github.com/Bornmajor/nafusite-google-pay-server) is a small Node.js service
that owns everything about money. The app never charges a card and never sets an order to Paid.

| Area | Choice |
| --- | --- |
| Runtime | Node.js 24, ES modules |
| Web framework | Express 5 |
| Firebase access | `firebase-admin` (verifies login tokens, reads orders, marks them paid) |
| Payment gateway | A **fake gateway** for now; the real one plugs in behind the same two functions, `charge` and `refund` |
| Tests | Node's built-in test runner with in-memory fakes |

## 🧭 How the pieces fit

```text
 ┌────────────────────┐      live data       ┌────────────────────────┐
 │  Android app       │◀────────────────────▶│  Firebase              │
 │  Compose + MVVM    │  Auth, Realtime DB   │  Auth + Realtime DB    │
 └──────┬─────────────┘                      └───────────▲────────────┘
        │ 1. Google Pay sheet gives a token              │ 4. mark order PAID,
        │ 2. {orderId, token} + login token              │    write inbox message
        ▼                                                │
 ┌────────────────────┐   3. charge the stored total  ┌──┴─────────────┐
 │  Payments server   │──────────────────────────────▶│  Gateway       │
 │  Node + Express    │                               │  (fake for now)│
 └────────────────────┘                               └────────────────┘
```

The rules that keep it safe:

- The phone sends only the **order id and the Google Pay token**. The price comes from the order stored in the database,
  never from the phone.
- Only the server can mark an order Paid; the database rules forbid the app from doing it.
- Gateway secrets live on the server and never in the APK.
- After paying, the app does nothing special: its live listener on the order sees `PAID` and the screen updates.

## 🚀 Run it

You need the app, Firebase, and (to test payments) the payments server.

### Prerequisites
- Android Studio (a recent stable version) and **JDK 17**
- Android SDK 24+ (Android 7.0+); a phone or emulator
- Node.js 24+ (only for the payments server)
- A Google account and a Firebase project

### 1. The Android app

1. Clone the repository.
2. Create a **Firebase project**, enable **Email/Password** sign-in and **Realtime Database**, add an Android app with
   the package name `com.majasociet.nafusitemobileapp`, and put the downloaded `google-services.json` in the `app/`
   folder. This file is git-ignored.
3. Publish the security rules from [docs/FIREBASE_RULES.md](docs/FIREBASE_RULES.md) in the Realtime Database **Rules**
   tab. Without them, orders, notifications and archiving do not work.
4. Add products to the database. The catalog (`categories` and `products`) and the delivery fees (`config/delivery`) are
   entered by hand in the Firebase console for now; the shape of each is in
   [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#firebase-data-model).
5. Add your Cloudinary details to `local.properties` (git-ignored) for profile pictures:
   ```properties
   CLOUDINARY_API_KEY=your_api_key
   CLOUDINARY_API_SECRET=your_api_secret
   ```
   > **Development only:** this secret is compiled into the app, so anyone with the APK can extract it. Before
   > release, move uploads to an unsigned preset or a signing backend. Browsing, ordering and paying do not need it.
6. Sync Gradle and run on a device or emulator.

### 2. The payments server (to test Google Pay)

Skip this and everything works except the Pay button's final step.

1. Clone [nafusite-google-pay-server](https://github.com/Bornmajor/nafusite-google-pay-server) and run
   `npm install`.
2. In the Firebase console go to **Project settings → Service accounts → Generate new private key**. Save the file as
   `secrets/firebase-service-account.json` inside the server folder. This key is a **master secret**: it is git-ignored,
   so never commit it, paste it anywhere or share it.
3. Copy `.env.example` to `.env` and set `FIREBASE_DATABASE_URL`, usually
   `https://<your-project-id>-default-rtdb.firebaseio.com`. Keep `GATEWAY=fake`.
4. Check the connection with `npm run check:firebase`, then start the server with `npm run dev`.
5. Let the phone reach the server on your computer through the USB cable:
   ```bash
   adb reverse tcp:3000 tcp:3000
   ```
   Run it again whenever you unplug the phone, restart adb or reinstall the app. Debug builds call
   `http://localhost:3000/`; release builds will need a deployed `https` address (`PAYMENTS_BASE_URL` in
   `app/build.gradle.kts`).

### 3. Try a payment

1. Sign in, add a product to the cart and check out; this creates a pending order.
2. Open the order and tap the **Google Pay** button. Google's **test environment** opens the sheet; pick a test card.
3. The server approves it with the fake gateway, the order turns **Paid** (shown in green) and a "Payment received"
   message arrives in the inbox. No real money moves at any point.

## 🏗 Architecture and code organisation

MVVM with unidirectional data flow, organised **by feature**, with Hilt for dependency injection.

```text
Firebase / server  ->  Repository (data)  ->  ViewModel  ->  Compose screen
                         Result<T> / Flow       StateFlow      collectAsStateWithLifecycle
```

```text
com.majasociet.nafusitemobileapp
├── features
│   ├── auth           # registration, login, preferences
│   ├── products       # catalog, categories, product detail
│   ├── search         # search screen
│   ├── wishlist       # saved products
│   ├── cart           # shopping cart
│   ├── addresses      # saved delivery addresses
│   ├── orders         # checkout, order history, detail, progress
│   ├── payments       # Google Pay request, call to the payments server
│   ├── notifications  # inbox of messages from the shop
│   ├── profile        # profile and image uploads
│   ├── settings       # theme and other settings
│   ├── legal          # terms, privacy, about
│   ├── support        # help and support
│   └── home           # home tab
├── shared             # reusable components, errors, connectivity, Firebase and auth helpers
├── navigation         # type-safe routes and navigation graphs
├── di                 # Hilt modules
└── ui.theme           # Material 3 theme, colours, typography, spacing
```

Each feature is split into `presentation` (screens, view models), `domain` (plain Kotlin models, repository interfaces,
use cases) and `data` (Firebase and server code that implements the interfaces). Dependencies point inwards, so the
domain code has no Android or Firebase imports and is easy to test.

A few ideas worth knowing:

- **State in, events out.** Screens render a `StateFlow` and call view model functions. One-time things (a toast,
  opening the Google Pay sheet) are sent as effects, delivered exactly once.
- **Friendly errors.** Repositories turn every failure into a message safe to show the customer.
- **Offline first.** Firebase keeps a copy on the phone; writes queue and sync later; placing and paying orders need a connection.
- **Money lives on the server.** See [How the pieces fit](#-how-the-pieces-fit).

The full write-up, with the Firebase data model, offline behaviour and the reasons behind each decision, is in
**[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**.

## 🧪 Testing and CI

- **Unit tests** (JUnit 4, MockK, Turbine) cover view models, repositories, use cases, search and Google Pay request building.
- **UI tests** (Compose, instrumented) cover the registration flow.
- **Continuous integration** ([`ci.yml`](.github/workflows/ci.yml)): every pull request to `main` runs the unit tests
  and builds the debug APK on GitHub Actions.
- **Releases** ([`release.yml`](.github/workflows/release.yml)): pushing a tag such as `v1.0.0` builds the APK and
  publishes a GitHub Release. Release APKs are debug-signed for now, so they are for testing only.

```bash
./gradlew testDebugUnitTest            # unit tests
./gradlew connectedDebugAndroidTest    # UI tests, needs a device or emulator
./gradlew detekt                       # static analysis
```

## 🗺 Roadmap

| Status | Item |
| --- | --- |
| Done | Auth, catalog, wishlist, cart, addresses, checkout, orders and live progress, notifications, offline support, themes, Google Pay (test mode) |
| Next | Pick a real payment gateway with Google Pay support in Kenya, and replace the fake one in the server |
| Next | **M-PESA** (STK Push) through the same server; most Kenyan shoppers pay this way |
| Later | Deploy the server behind `https`, webhooks and refunds |
| Later | Production Google Pay (business profile, Google review), a real release signing key |
| Later | Kiswahili, profile photo upload without the Cloudinary secret, repriced-product handling in the cart |

The detailed list, with the reasons, is in [docs/TODO.md](docs/TODO.md).

## 🤝 Contributing

Contributions are welcome. The short version: open an issue, branch from `main`, keep the change small, add tests, and
open a pull request. Read **[CONTRIBUTING.md](CONTRIBUTING.md)** for the branch and commit style, the checklist and how to
run the checks.

## 📄 License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.

---
*Created with ❤️ by Maja Societ*
