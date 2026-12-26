# MAXBOOK v2.0 — Android Studio Standalone Project (Business ERP & Console)

**MAXBOOK** is a dual-application, multi-module native Android project built with **Kotlin 2.4.21**, **Jetpack Compose**, **Material 3**, **Room 2.7.0**, **DataStore 1.1.7**, **WorkManager 2.10.0**, **CameraX 1.5.0**, **ML Kit Barcode Scanning**, **Jetpack Credential Manager**, and **Firebase** (`auth`, `firestore`, `storage` via BoM `35.1.0`).

It contains two independent Android application modules in one Gradle workspace:

1. **MAXBOOK (`:app`)** — Offline-first multi-company business accounting, double-entry ledger, 12 voucher types, retail POS terminal with shifts/cash drawers/barcode scanning/thermal printing, multi-warehouse inventory (`FIFO` / `WEIGHTED_AVG`), automatic SKU generation, 10 master data modules, 21 reports, customizable dashboard widgets, WhatsApp templates, bidirectional Support Desk, isolated **Demo Sandbox (`nexbook_demo.db`)**, and the **MAXBOOK 2.0 Modular ERP Suite**.
2. **MAXBOOK CONSOLE (`:admin`)** — Multi-admin SaaS governance console with verified Google Sign-In, Primary Admin + Co-Admin invite RBAC (`/platformAdminInvites` -> `/platformAdmins`), tenant provisioning (`biz_<16-hex>`), custom subscription plan designer, internal double-entry SaaS accounting & billing, PDF/CSV/Excel exports, customizable dashboard widgets, and Support Desk triage with admin-only internal notes.

> **Status Notice (Not Yet Production-Ready):** Both modules are structured to open and build independently in Android Studio without the Google AI Studio preview runtime, and the named Cloud Firestore database (`ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` on `gen-lang-client-0082926323`) is live with `firestore.rules` deployed. However, **do not ship to production until** you migrate to your own clean Firebase project (removing unrelated legacy client entries from `google-services.json`), deploy `storage.rules`, review the security checklist in [`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`](ANDROID_APPLICATION_MASTER_SPECIFICATION.md) / [`SUPPORT_SETUP_AND_SECURITY.md`](SUPPORT_SETUP_AND_SECURITY.md), configure a real release upload keystore, and run full device/QA verification on physical Android devices.

---

## 1. Dual-Module Overview

| Property | MAXBOOK (`:app`) | MAXBOOK CONSOLE (`:admin`) |
|---|---|---|
| **App Name (`strings.xml`)** | `MAXBOOK` (localized: `ar`, `bn`, `hi`, `ur`, `zh`) | `MAXBOOK CONSOLE` (localized: `ar`, `bn`, `hi`, `ur`, `zh`) |
| **Application ID** | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` |
| **Namespace** | `com.example` (`NexbookApp`, `MainActivity`); features in `com.nexbook.business.*` | `com.nexbook.admin` (`AdminApp`, `AdminMainActivity`) |
| **Version** | `versionCode = 2`, `versionName = "2.0"` | `versionCode = 2`, `versionName = "2.0"` |
| **SDK Levels** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36` (minor 1) | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36` (minor 1) |
| **Java Compatibility** | `sourceCompatibility / targetCompatibility = Java 11` | `sourceCompatibility / targetCompatibility = Java 11` |
| **Main Kotlin Files** | 79 source files | 44 source files |
| **Unit/Robolectric Tests** | 15 test files | 8 test files |
| **Navigation Routes (`@Serializable`)** | 33 routes (Navigation Compose) | 12 routes (Navigation Compose) |
| **Room Databases** | `nexbook_business.db` & `nexbook_demo.db` (**v7**, 34 entities, exported schemas `2/4/6/7.json`) | `nexbook_admin.db` (**v4**, 18 entities, exported schemas `1/2/4.json`) |
| **In-App Languages** | 12 languages (`EN`, `UR`, `AR`, `HI`, `ES`, `FR`, `PT`, `DE`, `TR`, `ID`, `BN`, `ZH`) with RTL (`ur`, `ar`) | 12 languages (`EN`, `UR`, `AR`, `HI`, `ES`, `FR`, `PT`, `DE`, `TR`, `ID`, `BN`, `ZH`) with RTL (`ur`, `ar`) |
| **Bundled Fonts** | `inter.ttf`, `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf` | `inter.ttf`, `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf` |
| **FileProvider Authority** | `${applicationId}.fileprovider` (`@xml/file_paths`) | `${applicationId}.fileprovider` (`@xml/admin_file_paths`) |
| **Authentication** | Username/Email + PBKDF2 password, Google Sign-In (`CredentialManager`), or offline Demo Sandbox | Verified Google Sign-In (`CredentialManager`) + Primary/Co-Admin verification |

---

## 2. Project Structure

```text
.
├── app/                                      # MAXBOOK Business ERP & POS module (:app)
│   ├── build.gradle.kts                      # Module config, signingConfigs, dependencies
│   ├── google-services.json                  # Replace with your Firebase project config
│   ├── proguard-rules.pro                    # R8/ProGuard keep rules (Room, Firestore, Serialization, ML Kit)
│   ├── schemas/                              # Exported Room v7 schema JSON history
│   └── src/
│       ├── main/AndroidManifest.xml          # Permissions, FileProvider, WhatsApp/PDF queries, MainActivity
│       ├── main/java/com/example/            # NexbookApp, MainActivity
│       ├── main/java/com/nexbook/business/   # Data, domain, remote sync, prefs, workers, Compose UI, i18n
│       ├── main/res/                         # Adaptive icons, splash layers, local TTF fonts, XML, values-*
│       ├── test/java/                        # JVM & Robolectric unit/UI tests (15 files)
│       └── androidTest/java/                 # Instrumented sample test
├── admin/                                    # MAXBOOK CONSOLE module (:admin)
│   ├── build.gradle.kts                      # Module config, signingConfigs, dependencies
│   ├── google-services.json                  # Replace with your Firebase project config
│   ├── proguard-rules.pro                    # R8/ProGuard keep rules
│   ├── schemas/                              # Exported Room v4 schema JSON history
│   └── src/
│       ├── main/AndroidManifest.xml          # Permissions, FileProvider, AdminMainActivity
│       ├── main/java/com/nexbook/admin/      # AdminApp, AdminMainActivity, data, domain, remote, UI, i18n
│       ├── main/res/                         # Adaptive icons, splash layers, local TTF fonts, XML, values-*
│       └── test/java/                        # JVM & Robolectric unit/UI tests (8 files)
├── gradle/
│   ├── libs.versions.toml                    # Centralized dependency version catalog
│   └── wrapper/                              # gradle-wrapper.jar & gradle-wrapper.properties (Gradle 9.3.1)
├── gradlew / gradlew.bat                     # Cross-platform Gradle Wrapper scripts
├── settings.gradle.kts                       # rootProject.name = "MAXBOOK", include(":app", ":admin")
├── build.gradle.kts                          # Root plugin declarations (apply false)
├── gradle.properties                         # JVM heap, parallel, caching, config cache, passthrough flag
├── .env.example                              # Template for optional Secrets Gradle Plugin keys (commented out)
├── .gitignore                                # Excludes local.properties, .env, *.jks, *.keystore, build outputs
├── firebase.json                             # Firestore named database & Storage rules config
├── firebase-blueprint.json                   # Firestore schema blueprint
├── firestore.rules                           # Cloud Firestore security rules (1,052 lines)
├── storage.rules                             # Firebase Storage security rules (41 lines)
└── firestore.test.js                         # Local Firestore emulator security rules tests
```

---

## 3. Prerequisites

Install the following before opening the project in Android Studio:

- **Android Studio:** Latest stable release supporting **AGP 9.1.1** and **Gradle 9.3.1** (Android Studio Narwhal / Meerkat+ channel or newer).
- **JDK:** **OpenJDK 21 LTS** (verified in this workspace with Temurin `21.0.13.1`). Configure Android Studio under *Settings -> Build, Execution, Deployment -> Build Tools -> Gradle -> Gradle JDK*.
- **Android SDK:**
  - Android SDK Platform **36** (minor API level 1 / API 36.1)
  - Android SDK Build-Tools compatible with AGP `9.1.1`
  - Minimum supported device/emulator: **API 24 (Android 7.0)**
- **Optional (for Firebase rules testing/deployment):** Node.js 18+ and Firebase CLI (`npm install -g firebase-tools`).

---

## 4. Opening Independently in Android Studio

1. Extract/clone this repository to a local directory.
2. Open **Android Studio** -> **Open** -> select the repository root folder (containing `settings.gradle.kts`).
3. Let Android Studio generate your local `local.properties` automatically (pointing to your `sdk.dir`). **Do not commit `local.properties`.**
4. Allow Gradle Sync to complete (Gradle `9.3.1` is configured in `gradle/wrapper/gradle-wrapper.properties`).
5. Choose either run configuration in the toolbar:
   - **`app`** -> MAXBOOK Business (`com.nexbook.business.gaxnon`)
   - **`admin`** -> MAXBOOK CONSOLE (`com.nexbook.admin.hubxzk`)

### Zero AI Studio Runtime Dependencies

- Source code in `app/src/main` and `admin/src/main` contains **no** AI Studio preview URLs, **no** `GEMINI_API_KEY` calls, and **no** hardcoded third-party API keys.
- `metadata.json` is only used by the Google AI Studio sidebar and is ignored by Android/Gradle.
- `googleServices.missing.passthrough=true` is enabled in `gradle.properties` so the project compiles even before you swap in your own `google-services.json`. (However, Google Sign-In and Cloud Firestore require valid `google-services.json` files and a live Firestore database at runtime.)
- In `MAXBOOK (:app)`, **Explore Interactive Demo** runs entirely offline inside an isolated Room database (`nexbook_demo.db`).

---

## 5. Permissions & Android Components

### `:app` (`app/src/main/AndroidManifest.xml`)
- `INTERNET`, `ACCESS_NETWORK_STATE` — Firebase Auth, Firestore sync, Cloud Storage attachments.
- `POST_NOTIFICATIONS` — Requested at runtime on Android 13+ for support and sync notifications (`ManagementScreens.kt`).
- `USE_BIOMETRIC` — Optional app lock via `androidx.biometric.BiometricPrompt` (`MainActivity.kt`).
- `CAMERA` (`android.hardware.camera` `required="false"`) — Requested at runtime when opening the CameraX + ML Kit POS barcode scanner (`PosBarcodeScannerSheet.kt`).
- `<queries>` — WhatsApp (`com.whatsapp`, `com.whatsapp.w4b`) and PDF/image/text `VIEW`/`SEND` intents.
- `FileProvider` — `${applicationId}.fileprovider` (`exported="false"`, `grantUriPermissions="true"`).

### `:admin` (`admin/src/main/AndroidManifest.xml`)
- `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (runtime request in `AdminSettingsScreen.kt`), `USE_BIOMETRIC`.
- `<queries>` — PDF/image/text `VIEW` intents.
- `FileProvider` — `${applicationId}.fileprovider` (`exported="false"`, `grantUriPermissions="true"`).

Both manifests set `android:supportsRtl="true"` for Urdu (`ur`) and Arabic (`ar`) RTL rendering.

---

## 6. Key Dependencies (`gradle/libs.versions.toml`)

- **Build & Tooling:** AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`, Secrets Gradle Plugin `2.0.1`, Google Services Plugin `4.5.0`.
- **UI & Architecture:** Jetpack Compose BoM `2024.09.00`, Material 3, Material Icons Core/Extended, Activity Compose `1.10.1`, Lifecycle `2.8.7`, Navigation Compose `2.8.9`, Coil Compose `2.7.0`.
- **Persistence & Background:** Room `2.7.0` (`runtime`, `ktx`, `compiler` via KSP), DataStore Preferences `1.1.7`, WorkManager `2.10.0`.
- **Auth & Cloud:** Firebase BoM `35.1.0` (`firebase-auth`, `firebase-firestore`, `firebase-storage`), Jetpack Credential Manager `1.5.0`, `credentials-play-services-auth` `1.5.0`, `googleid` `1.1.1`.
- **POS & Utilities:** CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0`, Biometric `1.1.0`, `libphonenumber` `8.13.52`, Kotlinx Serialization `1.8.1`, Coroutines `1.10.2`.
- **Testing:** JUnit `4.13.2`, Robolectric `4.16.1`, AndroidX Test Core `1.6.1`, Runner `1.6.2`, Compose UI Test JUnit4, Coroutines Test `1.10.2`.

Unused template dependencies (Retrofit, OkHttp, Moshi, Firebase AI, App Check, Play Services Location, Accompanist Permissions) remain commented out in `build.gradle.kts` to minimize APK size.

---

## 7. Backend & Firebase Configuration (Required Before Live Use)

### Current Workspace Firebase Status
- Both `app/google-services.json` and `admin/google-services.json` currently reference Firebase project `gen-lang-client-0082926323`.
- Both `app/src/main/res/values/firebase_applet_config.xml`, `admin/src/main/res/values/firebase_applet_config.xml`, and `firebase.json` target named Firestore database:
  ```text
  ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa
  ```
- Live verification on `2026-12-24` confirmed that **`ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` IS live on `gen-lang-client-0082926323`**: `firestore.rules` has been deployed, `GET subscriptionPlans/{LITE,PRO,MAX}` returns `HTTP 200`, `POST subscriptionPlans:runQuery` returns `HTTP 200`, and `GET businessUsers/demo_check` evaluates rules properly (`HTTP 404 Document not found`). `(default)` does not exist on that project, which is expected because both apps connect exclusively to the named database via `R.string.firestore_database_id`. (Note: the unauthenticated REST `GET /documents/subscriptionPlans` list endpoint returns `HTTP 403` while `runQuery` and document `GET` return `HTTP 200`.)
- Both `app/google-services.json` and `admin/google-services.json` contain the matching `debug.keystore` SHA-1 (`abbd838ede0d45d56aa58aa00a376403c772dd8b`) for `com.nexbook.business.gaxnon` and `com.nexbook.admin.hubxzk`, along with older unused client package entries that should be cleaned up in a dedicated production Firebase project.

### How to Connect Your Own Production Firebase Project
1. Create a Firebase project at [https://console.firebase.google.com/](https://console.firebase.google.com/).
2. Register **both** Android apps in the same Firebase project:
   - `com.nexbook.business.gaxnon` (MAXBOOK Business)
   - `com.nexbook.admin.hubxzk` (MAXBOOK CONSOLE)
3. Add **both** your **debug** and **release** SHA-1 and SHA-256 certificate fingerprints to both Android apps in Firebase Console (required for Google Sign-In via Credential Manager).
   ```bash
   # Debug keystore fingerprint (never use debug.keystore for production)
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   # Release upload keystore fingerprint
   keytool -list -v -keystore /path/to/my-upload-key.jks -alias upload
   ```
4. Download the updated `google-services.json` from Firebase Console and place it in **both**:
   - `app/google-services.json`
   - `admin/google-services.json`
5. In **Firebase Authentication**, enable the **Google** sign-in provider.
6. In **Cloud Firestore**, create your database (either a named database or `(default)`), and update the exact database ID in all **three** files:
   - `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`)
   - `admin/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`)
   - `firebase.json` (`"firestore": [{ "database": "<YOUR_DB_ID>", "rules": "firestore.rules" }]`)
7. Update `PRIMARY_ADMIN_EMAIL` in `admin/src/main/java/com/nexbook/admin/data/remote/AdminFirestoreManager.kt` and `isPrimaryAdmin()` in `firestore.rules` to match your own verified Google administrator account (keep both in sync).
8. Enable **Firebase Storage** (used for Support Desk attachments under `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}`).
9. Test and deploy rules:
   ```bash
   firebase emulators:exec --only firestore "node --test firestore.test.js"
   firebase deploy --only firestore:rules,storage
   ```

> **Database Initialization Invariant:** Both `NexbookApp` and `AdminApp` intentionally call `FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))` rather than parameterless `FirebaseFirestore.getInstance()`. Never let `firestore_database_id` diverge from the actual database ID in Firebase.

---

## 8. Secrets, Credentials & Signing

- **No hardcoded secrets:** No API keys, OAuth client secrets, or signing passwords exist in `app/src/main` or `admin/src/main`. (Unit tests in `src/test/` contain only non-functional placeholder strings for offline Robolectric initialization.)
- **Environment variables (`.env` / `.env.example`):** The Secrets Gradle Plugin reads `.env` if you add custom third-party keys later. `.env` is ignored by `.gitignore`. Currently `GEMINI_API_KEY` is commented out and unused.
- **Debug keystore:** `debug.keystore.base64` / `debug.keystore` is strictly for local debug and AI Studio preview signing — **never** use it for Play Store distribution.
- **Release signing:** Both `app/build.gradle.kts` and `admin/build.gradle.kts` read release credentials exclusively from environment variables:
  ```bash
  export KEYSTORE_PATH="/secure/path/to/my-upload-key.jks"
  export STORE_PASSWORD="your-store-password"
  export KEY_PASSWORD="your-key-password"
  ```
  `*.jks`, `*.keystore`, and `my-upload-key.jks` are ignored in `.gitignore`.
- **Android Backup Rules:** `backup_rules.xml`, `data_extraction_rules.xml`, `admin_backup_rules.xml`, and `admin_data_extraction_rules.xml` exclude DataStore preferences. Before production release, evaluate whether Room databases (`nexbook_business.db`, `nexbook_admin.db`) should also be excluded from cloud backup/device transfer.

---

## 9. Room Database Schemas & Migrations

All existing schemas and migrations are preserved intact with `exportSchema = true`:

- **`:app` (`NexbookDatabase`, v7):** `nexbook_business.db` and `nexbook_demo.db` (34 entities, 15 DAOs, `MIGRATION_1_2` through `MIGRATION_6_7`). Exported schema snapshots live in `app/schemas/com.nexbook.business.data.local.NexbookDatabase/` (`2.json`, `4.json`, `6.json`, `7.json`).
- **`:admin` (`AdminDatabase`, v4):** `nexbook_admin.db` (18 entities, 14 DAOs, `MIGRATION_1_2` through `MIGRATION_3_4`). Exported schema snapshots live in `admin/schemas/com.nexbook.admin.data.local.AdminDatabase/` (`1.json`, `2.json`, `4.json`).

---

## 10. Building & Testing Commands

Use `./gradlew` on macOS/Linux or `gradlew.bat` on Windows:

```bash
# Run all unit & Robolectric tests (both modules)
./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest

# Compile Kotlin only (fast verification)
./gradlew :app:compileDebugKotlin :admin:compileDebugKotlin

# Build debug APKs (signed with debug.keystore)
./gradlew :app:assembleDebug :admin:assembleDebug
# Outputs:
#   app/build/outputs/apk/debug/app-debug.apk
#   admin/build/outputs/apk/debug/admin-debug.apk

# Build signed release App Bundles (AAB) for Google Play
export KEYSTORE_PATH="/secure/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"
./gradlew :app:bundleRelease :admin:bundleRelease
# Outputs:
#   app/build/outputs/bundle/release/app-release.aab
#   admin/build/outputs/bundle/release/admin-release.aab

# Build signed release APKs
./gradlew :app:assembleRelease :admin:assembleRelease
```

---

## 11. Google Play Deployment Checklist

Before publishing either app to Google Play:

1. Provision a live Firebase project, Firestore database, Authentication (Google provider), and Storage bucket; replace both `google-services.json` files and `firebase_applet_config.xml` files.
2. Deploy and verify `firestore.rules` and `storage.rules` against the Firebase emulator (`firestore.test.js`) and review all security notes in [`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`](ANDROID_APPLICATION_MASTER_SPECIFICATION.md) and [`SUPPORT_SETUP_AND_SECURITY.md`](SUPPORT_SETUP_AND_SECURITY.md).
3. Register release & Play App Signing SHA-1/SHA-256 certificates in Firebase Console.
4. Generate a dedicated upload keystore (outside the repo), set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`, and consider enabling R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) after verifying `proguard-rules.pro` on a physical device.
5. Verify Google Sign-In, Firestore real-time sync, offline recovery, Support Desk uploads, CameraX barcode scanning, Biometric unlock, PDF/CSV/Excel exports, WhatsApp sharing, and RTL layouts (Urdu/Arabic) on physical Android devices (API 24–36).
6. Build and upload signed `.aab` bundles via Google Play Console.

---

## 12. Related Documentation

- [`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`](ANDROID_APPLICATION_MASTER_SPECIFICATION.md) — Full architecture & specification
- [`APPLICATION_SPECIFICATION.md`](APPLICATION_SPECIFICATION.md) — Module, RBAC & screen summary
- [`DATABASE_DOCUMENTATION.md`](DATABASE_DOCUMENTATION.md) — Room schemas, migrations & ER overview
- [`API_DOCUMENTATION.md`](API_DOCUMENTATION.md) — Firestore, Storage, Auth & sync contracts
- [`TESTING_DOCUMENTATION.md`](TESTING_DOCUMENTATION.md) — Test suites & coverage overview
- [`SUPPORT_SETUP_AND_SECURITY.md`](SUPPORT_SETUP_AND_SECURITY.md) — Support Desk setup & security guide
- [`VERIFICATION_REPORT.md`](VERIFICATION_REPORT.md) — Verification findings & notes
- [`CHANGELOG.md`](CHANGELOG.md) — Version history
