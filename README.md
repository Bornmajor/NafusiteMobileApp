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

Nafusite lets customers browse a catalog of necklaces, bracelets, earrings, watches and bags, save favourites,
and build a cart. It is under active development: the shopping experience works today up to placing an order (cart,
delivery addresses, checkout and order history), while payments are planned.

## 📱 Screenshots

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

## ✨ Features

**Works today**
- **Onboarding:** welcome screen, multi-step registration with validation, and product preference selection.
- **Authentication:** email and password sign-up and login with Firebase Authentication. Logout fully signs out.
- **Catalog:** categories and products loaded from Firebase Realtime Database.
- **Discovery:** home screen grouped by category, an all-categories grid, products by category, and live search.
- **Product detail:** large image, price, description, quantity stepper and add to cart.
- **Wishlist:** tap the heart anywhere to save a product, per user and synced in real time.
- **Cart:** per-user cart with quantity controls, remove, running total in KES and a badge in the top bar.
- **Notifications:** an inbox with an unread count on the profile screen; tapping a message marks it read and opens its order.
- **Profile:** view and edit details, upload a profile picture through Cloudinary, and a settings screen
  (theme, language, privacy policy and more are placeholders).
- **Design:** Material 3, light and dark themes, custom app icon and splash screen, edge-to-edge layout.

**Planned**
- Checkout and order history.
- M-PESA payments through a backend, and local pickup or delivery (see [Payments in Kenya](#-payments-in-kenya-planned)).
- Working theme and language settings, multi-image galleries and video previews (Media3 is already a dependency).
- Release hardening: code shrinking and obfuscation, and a proper release signing key.

## 🏗 Architecture

MVVM with unidirectional data flow, organised by feature, with Hilt for dependency injection.

```text
Firebase  ->  Repository (data)  ->  ViewModel  ->  Compose screen
                Result<T> / Flow       StateFlow      collectAsStateWithLifecycle
```

- **Feature-first packages**, each split into `presentation`, `domain` and `data`.
- **Repository interfaces in `domain`**, implemented in `data` and bound with Hilt, so ViewModels are tested with mocks.
- **State in, events out:** screens render a `StateFlow` and send events to the ViewModel; one-off events use `SharedFlow`.
- **Type-safe navigation** with `@Serializable` routes.
- **Reactive per-user data:** wishlist and cart follow the signed-in user as a Kotlin `Flow` over Firebase listeners.

Read the full write-up, including the data model and design decisions, in **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**.

## 🧪 Testing and CI

- **Unit tests:** JUnit 4, MockK, Turbine and coroutines-test cover ViewModels, repositories, search logic and utilities.
- **UI tests:** Compose instrumented tests cover the registration flow.
- **Continuous integration** ([`ci.yml`](.github/workflows/ci.yml)): every pull request to `main`, and every push to it,
  runs the unit tests and builds the debug APK on GitHub Actions. Test reports are uploaded when a run fails.
- **Releases** ([`release.yml`](.github/workflows/release.yml)): pushing a tag such as `v1.0.0` runs the tests,
  builds the APK and publishes it as a GitHub Release with generated notes. Release APKs are currently
  debug-signed, so they are for testing only.

```bash
./gradlew testDebugUnitTest      # unit tests
./gradlew connectedDebugAndroidTest   # UI tests, needs a device or emulator
```

## 🛠 Tech stack

| Area | Choice |
| --- | --- |
| Language and UI | [Kotlin](https://kotlinlang.org/), [Jetpack Compose](https://developer.android.com/jetpack/compose), Material 3 |
| Architecture | MVVM, unidirectional data flow, StateFlow and SharedFlow |
| Dependency injection | [Hilt](https://dagger.dev/hilt/) |
| Backend | [Firebase](https://firebase.google.com/) Authentication and Realtime Database |
| Images | [Coil](https://coil-kt.github.io/coil/) for display, [Cloudinary](https://cloudinary.com/) for profile uploads |
| Media | [Media3 ExoPlayer](https://developer.android.com/guide/topics/media/exoplayer) |
| Navigation | Type-safe Navigation Compose |
| Logging | Timber |
| Testing | JUnit 4, MockK, Turbine, Compose UI Testing |
| Build | Gradle with a version catalog, GitHub Actions |

## 🚀 Getting started

### Prerequisites
- Android Studio Iguana or newer
- JDK 17
- Android SDK 24+ (Android 7.0+)

### Setup
1. Clone the repository.
2. Add your Cloudinary credentials to `local.properties`:
   ```properties
   CLOUDINARY_API_KEY=your_api_key
   CLOUDINARY_API_SECRET=your_api_secret
   ```
   > **Development only:** the Cloudinary API secret is compiled into the app through `BuildConfig`, so anyone who has the APK can extract it. Use it for local development only. For production, upload images with an **unsigned upload preset** or through a **backend** that signs uploads, and never ship the API secret in the app.
3. Create a Firebase project, enable Email/Password authentication and Realtime Database, and add
   `google-services.json` to the `app/` folder.
4. Apply the security rules in [docs/FIREBASE_RULES.md](docs/FIREBASE_RULES.md) so each user can only read and
   write their own cart and wishlist.
5. Sync Gradle and run.

## 📁 Project structure

```text
com.majasociet.nafusitemobileapp
├── features
│   ├── auth        # Registration, login, preference selection
│   ├── products    # Catalog, categories, product detail
│   ├── search      # Search screen
│   ├── wishlist    # Saved products
│   ├── cart        # Shopping cart
│   ├── profile     # Profile and settings, image uploads
│   ├── notifications # Inbox of messages from the shop
│   ├── home        # Home tab
│   └── orders      # Order history (planned)
├── shared          # Reusable components, utils, Firebase and auth helpers
├── navigation      # Type-safe routes and navigation graphs
├── di              # Hilt modules
└── ui.theme        # Material 3 theme, typography, spacing
```

## 💳 Payments in Kenya (planned)
The app is being designed for the Kenyan financial ecosystem. **None of the following is implemented yet**; it is all planned:
- **M-PESA integration:** STK Push checkout, handled through a backend so no payment credentials live in the app.
- **Local pickup and delivery:** options for major Kenyan cities (Nairobi, Mombasa, Kisumu and more).

## 🤝 Contributing
Contributions are welcome. Open an issue to discuss a change, branch from `main`, and send a pull request.
CI must pass before merging.

## 📄 License
This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.

---
*Created with ❤️ by Maja Societ*
