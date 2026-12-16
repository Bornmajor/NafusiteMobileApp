# Contributing to Nafusite

Thank you for helping. This project is built in **small branches, one feature or fix each**, and every change goes
through a pull request. This page tells you how.

## Before you start

1. Read the [README](README.md) for what the app does and how to run it, and
   [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for how the code is organised.
2. Open an issue (or comment on an existing one) to agree on the change before writing a lot of code.
3. Get the app running with your own Firebase project. Never use someone else's `google-services.json`, Cloudinary
   keys or Firebase service-account key.

## Branches

Branch from an up-to-date `main` and give the branch a short name with a prefix:

| Prefix | Use for | Example |
| --- | --- | --- |
| `feat/` | a new feature | `feat/archive-orders` |
| `fix/` | a bug fix | `fix/cart-total` |
| `docs/` | documentation only | `docs/project-readme` |
| `refactor/` | restructuring with no behaviour change | `refactor/orders-state` |
| `ci/` | build and workflow changes | `ci/cache-gradle` |

Keep a branch to one idea. A small pull request is reviewed faster and is easier to undo.

## Commits

Write the first line as `type: what changed`, in plain words and the present tense:

```text
feat: pay a pending order with Google Pay (test mode)
fix: say the payment server cannot be reached instead of blaming the customer's internet
docs: rewrite the README with setup for Firebase and the payments server
```

Use the same types as the branch prefixes. Add a short paragraph after a blank line when the *why* is not obvious.

## Code style

- Follow the folder and naming rules in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): features split into
  `presentation`, `domain` and `data`; `<Name>Screen`, `<Name>ViewModel`, `<Name>State`, `<Name>Repository`.
- **Domain code stays plain Kotlin:** no Android or Firebase imports in `domain`.
- **Screens are stateless where possible:** a stateful wrapper plus a `...Content` composable that only draws a state.
- **Repositories return `Result<T>`** through `safeCall`, with messages written for the customer, never raw exceptions.
- Comment the *why*, and write KDoc for public functions and classes.
- Run `./gradlew detekt` and fix what it reports.

## Money and secrets: the rules that matter most

- **Never put a secret in the app.** No gateway keys, no service-account key, no passwords. The app is public once built.
- **The app never decides a price or marks an order paid.** The payments server reads the total from the stored order.
- **Never log tokens**, payment data or login headers.
- Do not commit `google-services.json`, `local.properties`, `.env` or anything in `secrets/`; they are git-ignored on purpose.

## Tests

Every change to logic needs a test. Use JUnit 4, MockK and Turbine as the existing tests do.

```bash
./gradlew testDebugUnitTest            # unit tests, must pass
./gradlew assembleDebug                # must build
./gradlew detekt                       # static analysis
./gradlew connectedDebugAndroidTest    # UI tests, needs a device or emulator
```

Continuous integration runs the unit tests and builds the debug APK on every pull request to `main`; it must be green
before merging.

## Pull requests

1. Push your branch and open a pull request against `main`.
2. Use a clear title and a description that says **what** changed and **why**. Add screenshots for UI changes.
3. Tick this checklist in the description:
   - [ ] Unit tests added or updated, and they pass
   - [ ] Debug build succeeds
   - [ ] No secrets, tokens or personal data in the code, logs or screenshots
   - [ ] `docs/` updated when behaviour, data shape or setup changed
   - [ ] Firebase rules updated in [docs/FIREBASE_RULES.md](docs/FIREBASE_RULES.md) if the change needs new database access
4. Reply to review comments with new commits; do not force-push over a review in progress.

## Changing the payments server

The server lives in [its own repository](https://github.com/Bornmajor/nafusite-google-pay-server) with its own
README and tests (`npm test`). Changes that alter the request or response of `POST /payments/google-pay` need a matching
change in the app's `features/payments` package; open both pull requests and link them.

## Reporting a security problem

If you find a way to read another customer's data, pay less than the price, or mark an order paid without paying, do not
post it publicly. Contact the maintainer directly so it can be fixed first.
