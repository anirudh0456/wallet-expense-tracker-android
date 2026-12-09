# Wallet

An offline-first expense tracker for Android. Kotlin, Jetpack Compose and Room. All money is stored as integer paise, so totals never drift.

No account, no bank linking, no analytics. The app has no `INTERNET` permission.

## Features

- Add, edit and delete income and expenses with a category, date, note and payment method (UPI or Cash)
- Home dashboard: net balance, income, expenses, monthly budget progress and recent entries
- Activity list with search, month switching and type/method filters, grouped by day
- Per-category budgets, scoped to one month each (`UNIQUE(categoryId, year, month)`)
- Insights: six-month trend, income vs expenses, top categories, all from stored rows
- Light, dark and system themes
- JSON backup with a version field, validated restore, CSV export, and reset with confirmation
- Data never leaves the device unless you export it

## Build

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).

```bash
gradle assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

CI in `.github/workflows/android-build.yml` runs the unit tests and uploads the APK as the `wallet-debug-apk` artifact on every push to `main`.

## Install

The debug APK is signed with the Android debug key, so it sideloads after you allow "install unknown apps". For distribution you need your own release keystore and a `signingConfig`.

## Design

The visual system, screens and prototype live in a separate design document (tokens, components, 15 light screens, 3 dark screens). Tokens: background `#F6F5F2`, primary `#0E6B54`, income `#0B7A5B`, expense `#A64B33`.

## Not included on purpose

Bank connections, UPI payment processing, SMS parsing, multiple accounts, cloud sync and automatic exchange rates. Every figure in the app is the sum of entries you recorded.
