# MAXBOOK v2.0 — Project Key Points

A concise summary of the **MAXBOOK** dual-module Android project prepared for standalone extraction and independent development in **Android Studio**.

---

## 1. Project Overview
- **Dual-App Multi-Module Project:** One Gradle workspace (`settings.gradle.kts` -> `rootProject.name = "MAXBOOK"`, `include(":app", ":admin")`) containing two independent native Android applications.
- **Standalone Ready:** Includes `gradlew`, `gradlew.bat`, `gradle/wrapper/` (Gradle `9.3.1`), `gradle/libs.versions.toml`, all Kotlin source files, Jetpack Compose UI, resources, bundled TTF fonts, exported Room schemas, and `README.md`.
- **No AI Studio Runtime Dependency:** Zero AI Studio preview URLs, zero `GEMINI_API_KEY` calls, and zero hardcoded API keys in `app/src/main` or `admin/src/main`.

---

## 2. Modules & Identity

| Item | MAXBOOK (`:app`) | MAXBOOK CONSOLE (`:admin`) |
|---|---|---|
| **Purpose** | Offline-first business ERP, accounting, POS & inventory | Multi-admin SaaS governance, tenants, plans & billing |
| **Application ID** | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` |
| **Namespace** | `com.example` (`com.nexbook.business.*`) | `com.nexbook.admin` |
| **Version** | `versionCode = 2`, `versionName = "2.0"` | `versionCode = 2`, `versionName = "2.0"` |
| **SDK Levels** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36` (minor 1) | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36` (minor 1) |
| **Kotlin Source Files** | 79 main `.kt` files | 44 main `.kt` files |
| **Unit/Robolectric Tests** | 15 test files (**77 tests passed**) | 8 test files (**23 tests passed**) |
| **Navigation Routes** | 33 `@Serializable` routes | 12 `@Serializable` routes |
| **Room Database** | `nexbook_business.db` & `nexbook_demo.db` (**v7**, 34 entities) | `nexbook_admin.db` (**v4**, 18 entities) |
| **FileProvider** | `com.nexbook.business.gaxnon.fileprovider` | `com.nexbook.admin.hubxzk.fileprovider` |

---

## 3. Core Features
### MAXBOOK (`:app`)
- Multi-company accounting with double-entry ledger and 12 voucher types
- Retail POS terminal with registers, shifts, cash movements, CameraX + ML Kit barcode scanning, and thermal printing support
- Multi-warehouse inventory (`FIFO` / `WEIGHTED_AVG`) and automatic SKU generation
- 10 master data modules and 21 financial/operational reports
- Customizable/reorderable dashboard widgets
- WhatsApp template messaging and PDF/CSV export sharing
- Bidirectional Support Desk with attachment validation and upload progress
- Isolated offline **Demo Sandbox** (`nexbook_demo.db`)
- **MAXBOOK 2.0 Modular ERP Suite** (finance, sales/procurement, operations, automation/BI)

### MAXBOOK CONSOLE (`:admin`)
- Verified Google Sign-In (`CredentialManager`) with Primary Admin + Co-Admin invite RBAC (`/platformAdminInvites` -> `/platformAdmins`)
- Tenant provisioning (`biz_<16-hex>`), status control, password resets, and subscription history
- Unlimited custom subscription plan designer (quotas, billing cycles, currencies, trials, feature/ERP toggles)
- Internal SaaS double-entry accounting, invoicing, payments, and PDF/CSV/Excel exports
- Customizable dashboard widgets and Support Desk triage with admin-only internal notes

---

## 4. Localization & Assets
- **12 In-App Languages:** English (`EN`), Urdu (`UR`, RTL), Arabic (`AR`, RTL), Hindi (`HI`), Spanish (`ES`), French (`FR`), Portuguese (`PT`), German (`DE`), Turkish (`TR`), Indonesian (`ID`), Bengali (`BN`), and Chinese (`ZH`).
- **Android Locale Resources:** `values`, `values-ar`, `values-bn`, `values-hi`, `values-ur`, `values-zh` (`android:supportsRtl="true"` enabled in both manifests).
- **Local Bundled Fonts:** `inter.ttf`, `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf` in both modules.
- **Icons & Splash:** Custom adaptive launcher icons (`mipmap-anydpi-v26`) and splash screen layers in both modules.

---

## 5. Tech Stack & Key Versions
- **Gradle / AGP / Kotlin / KSP:** Gradle `9.3.1`, AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`
- **JDK:** OpenJDK `21` LTS (Java `11` bytecode compatibility)
- **UI:** Jetpack Compose BoM `2024.09.00`, Material 3, Navigation Compose `2.8.9`, Coil `2.7.0`
- **Local Persistence & Jobs:** Room `2.7.0` (`exportSchema = true`), DataStore Preferences `1.1.7`, WorkManager `2.10.0`
- **Cloud & Auth:** Firebase BoM `35.1.0` (`firebase-auth`, `firebase-firestore`, `firebase-storage`), Jetpack Credential Manager `1.5.0`, Google ID `1.1.1`
- **Hardware & Utils:** CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0`, Biometric `1.1.0`, `libphonenumber` `8.13.52`, Kotlinx Serialization `1.8.1`, Coroutines `1.10.2`

---

## 6. Permissions & Security Safeguards
- **Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (runtime prompt), `USE_BIOMETRIC`, and optional `CAMERA` (`required="false"`, runtime prompt in `:app` POS scanner only).
- **Hardened Component Exposure:** `FileProvider` uses `android:exported="false"` and `grantUriPermissions="true"`.
- **Auth & Firestore Hygiene:** Uses `GetSignInWithGoogleOption` via Credential Manager, explicit named Firestore DB (`getString(R.string.firestore_database_id)`), bounded timeouts, structured error logging, and offline Room fallback for cached users/admins. No `signInAnonymously()` or `signInWithEmailAndPassword()` calls.
- **Secrets & Keystores:** Release signing reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from environment variables. `.gitignore` excludes `local.properties`, `.env`, `debug.keystore`, `*.jks`, `*.keystore`, `my-upload-key.jks`, and `*-debug.log`.

---

## 7. Build & Test Verification Status
- **Debug Builds (`gradle :app:assembleDebug :admin:assembleDebug`):** **BUILD SUCCESSFUL**
  - `app/build/outputs/apk/debug/app-debug.apk` (**52M**, debug-signed; copied to `./MAXBOOK-Business.apk`)
  - `admin/build/outputs/apk/debug/admin-debug.apk` (**28M**, debug-signed; copied to `./MAXBOOK-Console.apk`)
- **Unit & Robolectric Tests:**
  - `:app:testDebugUnitTest`: **77 passed, 0 failed, 0 errors, 0 skipped**
  - `:admin:testDebugUnitTest`: **23 passed, 0 failed, 0 errors, 0 skipped**

---

## 8. Action Items Before Production Release (Important)
This project is **buildable locally in Android Studio** but **not yet production-ready** until you complete:

1. **Verify / Migrate Firebase Project for Production:**
   - The configured named database `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` on `gen-lang-client-0082926323` is **live** (`firestore.rules` deployed, `subscriptionPlans/LITE,PRO,MAX` return `HTTP 200` on `get` and `runQuery`). `(default)` does not exist; both apps intentionally connect to the named DB via `R.string.firestore_database_id`.
   - For production Play Store release, create/use a clean dedicated Firebase project with only `com.nexbook.business.gaxnon` and `com.nexbook.admin.hubxzk` (plus release SHA-1/SHA-256 fingerprints), replace both `google-services.json` files, enable Google Sign-In & Storage, and update `firestore_database_id` in both `firebase_applet_config.xml` files and `firebase.json`.
2. **Sync Primary Admin Email & Deploy Security Rules:**
   - Match `PRIMARY_ADMIN_EMAIL` in `AdminFirestoreManager.kt` and `isPrimaryAdmin()` in `firestore.rules`.
   - Test with `firebase emulators:exec --only firestore "node --test firestore.test.js"` and deploy `firestore.rules` + `storage.rules`.
3. **Configure Production Signing & Hardening:**
   - Sign release `.aab` bundles with a dedicated upload keystore (never `debug.keystore`).
   - Review backup rules (Room DB exclusion) and security notes in `ANDROID_APPLICATION_MASTER_SPECIFICATION.md` and `SUPPORT_SETUP_AND_SECURITY.md`.
   - Run full physical-device QA (Google Sign-In, cloud sync, barcode scanner, biometrics, exports, and Urdu/Arabic RTL layouts) before Play Store upload.

---

## 9. Quick Commands (Android Studio Terminal)
```bash
# macOS / Linux (use gradlew.bat on Windows)
./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest
./gradlew :app:assembleDebug :admin:assembleDebug

# Release bundles (requires release keystore env vars)
export KEYSTORE_PATH="/secure/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"
./gradlew :app:bundleRelease :admin:bundleRelease
```

---

## 10. Key Documentation Files in Root
- `README.md` — Full Android Studio setup, Firebase, signing, build, and deployment guide
- `ANDROID_APPLICATION_MASTER_SPECIFICATION.md` — Complete architecture & specification
- `DATABASE_DOCUMENTATION.md` — Room v7 / v4 schemas and migrations
- `API_DOCUMENTATION.md` — Firestore, Storage, Auth & sync contracts
- `SUPPORT_SETUP_AND_SECURITY.md` — Support Desk setup & security hardening
- `TESTING_DOCUMENTATION.md` — Test suite overview
- `CHANGELOG.md` — Version history
