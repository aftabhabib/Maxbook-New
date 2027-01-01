# Technical Architecture & Build Specification — MAXBOOK Dual-App Suite

> **Source of truth:** `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `admin/build.gradle.kts`, `NexbookApp.kt`, `AdminApp.kt`, and verified repository inventory.

---

## 1. High-Level System Architecture

MAXBOOK is a **dual-application, single-repository Android Gradle project** built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room SQLite**, **DataStore**, **WorkManager**, and **Firebase**.

```mermaid
flowchart TB
    subgraph REPO["MAXBOOK Root Gradle Project (AGP 9.1.1 / Kotlin 2.4.21)"]
        APP[":app — MAXBOOK Business\ncom.nexbook.business.gaxnon (ns: com.example)\n79 .kt files | 39,421 lines | 150 @Composable"]
        ADMIN[":admin — MAXBOOK Console\ncom.nexbook.admin.hubxzk (ns: com.nexbook.admin)\n44 .kt files | 16,639 lines | 60 @Composable"]
    end

    subgraph LAYERS["Identical Clean / MVVM Layering (Each Module)"]
        UI["UI Layer\nCompose Screens, Dialogs, NavHost, Theme, i18n"]
        VM["Presentation Layer\nSingle ViewModel + StateFlow (collectAsStateWithLifecycle)"]
        DOM["Domain Layer\nModels, Calculators (Double-Entry, Reports, SKU, Plans)"]
        DATA["Data Layer\nRepositories, Room DB (v7 / v4), DataStore, WorkManager"]
        REM["Remote & Device Layer\nFirestore, Auth, Storage, CameraX/ML Kit, PDF, WhatsApp"]
    end

    APP --> LAYERS
    ADMIN --> LAYERS
    UI --> VM --> REPO_L["Repositories"]
    REPO_L --> DOM
    REPO_L --> DATA
    DATA --> REM
    REM <--> FB[("Firebase Project\nNamed Firestore DB + Auth + Storage")]
```

### Architectural Pattern
- **Pattern:** Pragmatic **MVVM + Repository** (Clean Architecture separation between `domain/`, `data/`, and `ui/`).
- **Dependency Injection:** **Manual lazy DI Container** inside `Application` subclasses (`NexbookApp`, `AdminApp`). No Hilt/Dagger runtime overhead or annotation-processor coupling.
- **State Management:** Unidirectional Data Flow (UDF) using `MutableStateFlow` / `StateFlow` exposed from `NexbookViewModel` (`1,274` lines) and `AdminViewModel` (`648` lines), consumed via `collectAsStateWithLifecycle()` in Compose.
- **Navigation:** **Jetpack Navigation Compose** (`2.8.9`) with **`@Serializable` type-safe route keys** (`33` routes in `:app`, `12` routes in `:admin`).
- **Concurrency:** Kotlin Coroutines (`1.10.2`), `Flow`, `Mutex` (`verifyMutex`, `syncMutex`), `withTimeout`/`withTimeoutOrNull`, and `CoroutineWorker` for background work.
- **Localization & RTL:** Multi-language resource strings (`en`, `ur`, `ar`, etc.) + `android:supportsRtl="true"`.

---

## 2. Module & Codebase Metrics

| Metric | `:app` (MAXBOOK) | `:admin` (MAXBOOK CONSOLE) | Total |
| --- | --- | --- | --- |
| Gradle Module | `:app` | `:admin` | 2 modules |
| `namespace` | `com.example` | `com.nexbook.admin` | — |
| `applicationId` (Original) | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` | — |
| `applicationId` (Clone) | `com.maxbook.clone.business` | `com.maxbook.clone.admin` | — |
| `versionCode` / `versionName` | `2` / `"2.0"` (verify in build file) | `2` / `"2.0"` (verify in build file) | — |
| Main Kotlin files | `79` | `44` | **`123`** |
| Main Kotlin lines | `39,421` | `16,639` | **`56,060`** |
| `@Composable` functions | `150` | `60` | **`210`** |
| Screen composables | `34` | `13` | **`47`** |
| Dialog / Sheet composables | `46` | `18` | **`64`** |
| `@Serializable` routes | `33` | `12` | **`45`** |
| Room DB version | `v7` (isolated demo DB too) | `v4` | — |
| Room entities / DAOs | `34` / `15` | `18` / `14` | `52` / `29` |
| Unit / Robolectric test files | `15` (`77` `@Test`) | `8` (`23` `@Test`) | `23` (`100` `@Test`) |
| Instrumented test files | `1` (`1` `@Test`) | `0` | `1` (`1` `@Test`) |

### Package Tree Structure
- **`:app`:**
  - `app/src/main/java/com/example/` — `MainActivity.kt`, `NexbookApp.kt`
  - `app/src/main/java/com/nexbook/business/domain/model/` — domain data classes, enums, `Money`, `ReportCalculator`, `BusinessPlanModels`, `PasswordSecurity`, SKU generator, validation rules
  - `app/src/main/java/com/nexbook/business/data/local/` — `NexbookDatabase`, `RoomEntities.kt` (`1,429`L), DAOs, migrations `1→7`, `schemas/2,4,6,7.json`
  - `app/src/main/java/com/nexbook/business/data/prefs/` — `AppPreferencesStore` (DataStore)
  - `app/src/main/java/com/nexbook/business/data/remote/` — `BusinessAuthManager`, `FirestoreSyncManager`, `FirestoreSupportSync`, `FirestoreModels`, `FirestoreErrorHandler`
  - `app/src/main/java/com/nexbook/business/data/repository/` — `NexbookRepository` (`1,709`L), `SupportRepository` (`401`L)
  - `app/src/main/java/com/nexbook/business/data/tools/` — `ConnectivityObserver`, `PdfDocumentGenerator` (`1,093`L), `BackupRestoreManager`, `SupportAttachmentManager`, CSV/Excel exporters, WhatsApp helper
  - `app/src/main/java/com/nexbook/business/data/work/` — `SyncWorker` (`141`L)
  - `app/src/main/java/com/nexbook/business/ui/` — `theme/`, `navigation/`, `viewmodel/` (`NexbookViewModel` `1,274`L), `components/` (`NexbookComponents` `1,105`L), `screens/` (34 screens incl. `HomeDashboardScreen`, `VoucherEditorScreen`, `PosScreens`, `BusinessHubEditors`, `ProductTourScreen`)
- **`:admin`:**
  - `admin/src/main/java/com/nexbook/admin/` — `AdminApp.kt`, `AdminMainActivity.kt`
  - `admin/src/main/java/com/nexbook/admin/domain/` — admin models, plan/quota rules, admin accounting calculators
  - `admin/src/main/java/com/nexbook/admin/data/local/` — `AdminDatabase` (v4), entities, DAOs, migrations `1→4`, `schemas/1,2,4.json`
  - `admin/src/main/java/com/nexbook/admin/data/prefs/` — `AdminPreferencesStore`
  - `admin/src/main/java/com/nexbook/admin/data/remote/` — `AdminFirestoreManager` (`1,132`L), `AdminSupportRemoteManager`
  - `admin/src/main/java/com/nexbook/admin/data/repository/` — `AdminRepository` (`989`L), `AdminSupportRepository` (`351`L)
  - `admin/src/main/java/com/nexbook/admin/data/tools/` — `AdminConnectivityObserver`, `AdminSupportAttachmentManager`, PDF/CSV tools
  - `admin/src/main/java/com/nexbook/admin/data/work/` — `AdminSyncWorker` (`48`L)
  - `admin/src/main/java/com/nexbook/admin/ui/` — `theme/`, `navigation/`, `viewmodel/` (`AdminViewModel` `648`L), `screens/` (`13` screens incl. `AdminSupportScreens` `1,291`L)

---

## 3. Gradle Build Configuration & Flags

| Setting | Value | File |
| --- | --- | --- |
| `rootProject.name` | `"MAXBOOK"` | `settings.gradle.kts` |
| Modules | `include(":app", ":admin")` | `settings.gradle.kts` |
| `compileSdk` | `36` (`minorApiLevel = 1`) | `app/build.gradle.kts`, `admin/build.gradle.kts` |
| `targetSdk` | `36` | Both |
| `minSdk` | `24` (Android 7.0) | Both |
| Java / JVM Target | `JavaVersion.VERSION_11` | Both |
| `isMinifyEnabled` (release) | `false` *(enable before Play Store launch)* | Both |
| JVM Heap | `-Xmx4g` | `gradle.properties` |
| Parallel Build | `org.gradle.parallel=true` | `gradle.properties` |
| Build Cache | `org.gradle.caching=true` | `gradle.properties` |
| Configuration Cache | `org.gradle.configuration-cache=true` | `gradle.properties` |
| Max Workers | `org.gradle.workers.max=4` | `gradle.properties` |
| Non-transitive R Class | `android.nonTransitiveRClass=true` | `gradle.properties` |
| Kotlin Compiler Strategy | `in-process` | `gradle.properties` |
| Missing Google Services | `googleServices.missing.passthrough=true` | `gradle.properties` |

---

## 4. Complete Pinned Dependency Catalog (`gradle/libs.versions.toml`)

### 4.1 Plugins & Toolchain
| Plugin / Tool | Version |
| --- | --- |
| Android Gradle Plugin (`agp`) | `9.1.1` |
| Kotlin (`kotlin`) | `2.4.21` |
| Compose Compiler Plugin | `2.4.21` |
| Kotlinx Serialization Plugin | `2.4.21` |
| KSP (`googleDevtoolsKsp`) | `2.3.14` |
| Google Services (`googleServices`) | `4.5.0` |
| Secrets Gradle Plugin (`secretsGradlePlugin`) | `2.0.1` |

### 4.2 Core AndroidX, UI & Architecture Libraries
| Library | Artifact / Key | Version | Status |
| --- | --- | --- | --- |
| Core KTX | `androidx.core:core-ktx` | `1.18.0` | Active |
| Activity Compose | `androidx.activity:activity-compose` | `1.10.1` | Active |
| Lifecycle Runtime / VM / Compose | `androidx.lifecycle:*` | `2.8.7` | Active |
| Compose BoM | `androidx.compose:compose-bom` | `2024.09.00` | Active |
| Material 3 + Icons Core/Extended | `androidx.compose.material3` / `material-icons-*` | Via BoM | Active |
| Navigation Compose | `androidx.navigation:navigation-compose` | `2.8.9` | Active |
| Room Runtime / KTX / Compiler | `androidx.room:*` | `2.7.0` | Active |
| DataStore Preferences | `androidx.datastore:datastore-preferences` | `1.1.7` | Active |
| WorkManager KTX | `androidx.work:work-runtime-ktx` | `2.10.0` | Active |
| Biometric | `androidx.biometric:biometric` | `1.1.0` | Active |
| Coil Compose | `io.coil-kt:coil-compose` | `2.7.0` | Active |
| Coroutines Core / Android / Play Services | `org.jetbrains.kotlinx:kotlinx-coroutines-*` | `1.10.2` | Active |
| Kotlinx Serialization JSON | `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.8.1` | Active |

### 4.3 Firebase, Identity & Hardware Libraries
| Library | Artifact / Key | Version | Status |
| --- | --- | --- | --- |
| Firebase BoM | `com.google.firebase:firebase-bom` | `35.1.0` | Active |
| Firebase Firestore | `firebase-firestore` | Via BoM | Active |
| Firebase Auth | `firebase-auth` | Via BoM | Active |
| Firebase Storage | `firebase-storage` | Via BoM | Active |
| Credential Manager | `androidx.credentials:credentials` (+ `-play-services-auth`) | `1.5.0` | Active |
| Google Identity (`googleid`) | `com.google.android.libraries.identity.googleid:googleid` | `1.1.1` | Active |
| CameraX (`core`, `camera2`, `lifecycle`, `view`) | `androidx.camera:*` | `1.5.0` | Active (`:app`) |
| ML Kit Barcode Scanning | `com.google.mlkit:barcode-scanning` | `17.3.0` | Active (`:app`) |
| libphonenumber | `com.googlecode.libphonenumber:libphonenumber` | `8.13.52` | Active (`:app`) |
| Accompanist Permissions | `com.google.accompanist:accompanist-permissions` | `0.37.3` | Available |
| Play Services Location | `com.google.android.gms:play-services-location` | `21.3.0` | Available (audit unused) |
| Firebase AI / App Check | `firebase-ai`, `firebase-appcheck-*` | Via BoM | **Declared, not initialized** |
| Retrofit / OkHttp / Moshi | `retrofit2`, `okhttp3`, `moshi` | `2.12.0` / `4.10.0` / `1.15.2` | **Declared, unused in active flows** |

### 4.4 Testing Libraries
| Library | Version |
| --- | --- |
| JUnit 4 | `4.13.2` |
| Robolectric | `4.16.1` |
| Coroutines Test | `1.10.2` |
| AndroidX Test Core / Runner | `1.6.1` / `1.6.2` |
| AndroidX JUnit Ext / Espresso | `1.3.0` / `3.7.0` |

---

## 5. Large Source Files & Maintainability Hotspots

Files exceeding `1,000` lines (candidates for modular splitting **only** in a future refactor after exact parity reconstruction):

| File | Approx. Lines | Responsibility |
| --- | --- | --- |
| `NexbookRepository.kt` | `1,709` | Core business repository (accounting, vouchers, POS, ERP, sync queueing) |
| `RoomEntities.kt` | `1,429` | All `34` Room entity definitions for `:app` |
| `AdminSupportScreens.kt` | `1,291` | Admin helpdesk ticket list, thread, internal notes, filters |
| `NexbookViewModel.kt` | `1,274` | Unified UI state & command handlers for `:app` |
| `BusinessHubEditors.kt` | `1,168` | Editor forms for companies, accounts, parties, items, warehouses |
| `AdminFirestoreManager.kt` | `1,132` | Admin Auth, 11 snapshot listeners, outbox sync |
| `HomeDashboardComponents.kt` | `1,129` | KPI cards, charts, quick actions, dashboard widgets |
| `HomeDashboardScreen.kt` | `1,107` | Main dashboard screen |
| `NexbookComponents.kt` | `1,105` | Shared design-system cards, sheets, pickers, badges |
| `PosScreens.kt` | `1,105` | POS terminal, cart, checkout, held carts, shifts |
| `PdfDocumentGenerator.kt` | `1,093` | Native `PdfDocument` invoice, receipt, and financial report renderer |
| `VoucherEditorScreen.kt` | `1,045` | Multi-line voucher creation/editing with taxes & discounts |
| `ProductTourScreen.kt` | `1,007` | Multi-slide interactive onboarding/product tour |

---

## 6. Error Handling & Logging Strategy

- **Domain validation:** Returns typed sealed results / localized validation messages before committing to Room (balanced debit/credit check, positive line qty, plan quota limits, support attachment size/type checks).
- **Database safety:** Room explicit migrations (`1→7` in `:app`, `1→4` in `:admin`) with exported JSON schemas to prevent silent destructive wipes during app upgrades.
- **Network/Firestore safety:** `FirestoreErrorHandler.kt` centralizes `FirebaseFirestoreException` translation; `runCatching` wraps non-critical startup operations (such as periodic `WorkManager` scheduling).
- **UI Resilience:** Loading, Empty, Offline, and Error states exist across dashboards, lists, and auth screens; Compose screens avoid crashing on missing optional hardware (camera, biometric sensor, WhatsApp).

---

## 7. Independent Build & Extraction Notes

- The project is **100% independent of Google AI Studio** at runtime.
- Required external files to run in Android Studio with a fresh Firebase project:
  1. `app/google-services.json` matching `:app` `applicationId` + SHA-1/SHA-256.
  2. `admin/google-services.json` matching `:admin` `applicationId` + SHA-1/SHA-256.
  3. `app/src/main/res/values/firebase_applet_config.xml` and `admin/src/main/res/values/firebase_applet_config.xml` specifying `firestore_database_id` (and `default_web_client_id`).
  4. Deployed `firestore.rules` and `storage.rules` (hardened per `SECURITY_SPECIFICATION.md`).
- **Offline/No-Firebase Demo Run:** Thanks to `googleServices.missing.passthrough=true` and isolated `nexbook_demo.db`, the `:app` Demo Mode can run locally without cloud credentials once the resource placeholders are present.
