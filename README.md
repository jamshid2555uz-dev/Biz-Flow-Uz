# Biz Flow — *"Biznesingiz bir joyda."*

All-in-one offline-first business management Android application built with Kotlin, Jetpack Compose, Material 3, Room, WorkManager, and Firebase.

## Features
1. **Dashboard**: Net profit, income, expenses, active orders, receivables, low-stock alerts, upcoming tasks, and 7-day cashflow chart.
2. **Customers (CRM)**: Customer directory, search, debt balance tracking, and per-customer order history.
3. **Orders**: Order creation with inventory item picker, automatic stock deduction, status tracking (`NEW`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`), and partial/full payments.
4. **Finance**: Income, expenses, net profit, and debt tracking (`DEBT_GIVEN`, `DEBT_RECEIVED`) with one-tap debt settlement.
5. **Inventory**: Product catalog, SKU, cost/sell margin, low-stock warnings, and `+ / -` stock steppers.
6. **Tasks**: Task priorities, deadlines, and local reminder notifications via WorkManager (`POST_NOTIFICATIONS`).
7. **Reports & Documents Vault**: Period analytics (`7D`, `30D`, `ALL`), custom Canvas charts, UTF-8 CSV export, formatted A4 PDF report export/sharing, and document uploads to Firebase Storage.
8. **Settings**: Business profile, currency (`UZS`, `USD`, `RUB`, `EUR`), reactive 3-language support (`O'zbekcha` default, `Русский`, `English`), Light/Dark/System theme, Cloud Sync, JSON Backup & Restore, and Sign-Out.

## Firebase Configuration
1. **Google Services Config**: `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`) configure Firebase Auth (Google Sign-In via Jetpack Credential Manager) and Cloud Firestore.
2. **Firestore Security Rules**: Located at `/firestore.rules` (schema blueprint in `/firebase-blueprint.json`), enforcing per-user ownership isolation under `/users/{userId}/...` and strict payload validation.
3. **Firebase Storage & Cloud Messaging**:
   - Storage rules are defined in `/storage.rules`. Ensure Firebase Storage is enabled in your Firebase Console for the project in `app/google-services.json` to activate cloud file uploads in the Documents Vault.
   - `BizFlowMessagingService` handles FCM push messages and syncs registration tokens to `/users/{userId}`.

## Local Verification & CI
- **Firestore Rules Tests**:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- **Unit Tests & Debug APK Build**:
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```
- **GitHub Actions**: `.github/workflows/android-build.yml` validates `app/google-services.json`, runs `testDebugUnitTest`, and uploads `app/build/outputs/apk/debug/app-debug.apk`.
