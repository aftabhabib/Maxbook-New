# 1. PROJECT_OVERVIEW.md — MAXBOOK v2.0 Complete Specification

## 1.1 Executive Summary
**MAXBOOK v2.0** is a dual-application, multi-module native Android suite written exclusively in **Kotlin 2.4.21** and **Jetpack Compose** (Material Design 3), orchestrated inside a single Gradle workspace (`settings.gradle.kts` -> `rootProject.name = "MAXBOOK"`, `include(":app", ":admin")`).

It delivers two tightly coupled applications sharing a single Cloud Firestore backend schema:
1. **MAXBOOK (`:app`)** — Offline-first multi-company business accounting, double-entry general ledger, 12-type voucher engine, retail Point of Sale (POS) terminal with shifts/cash movements/CameraX+ML Kit barcode scanning/thermal printing, multi-warehouse inventory (`FIFO` / `WEIGHTED_AVG`), automatic SKU generation, 10 master data modules, 21 financial & operational reports, customizable dashboard widgets, WhatsApp statement templates, PDF/CSV exports, bidirectional Support Desk, isolated offline **Demo Sandbox** (`nexbook_demo.db`), and the **MAXBOOK 2.0 Modular ERP Suite**.
2. **MAXBOOK CONSOLE (`:admin`)** — Multi-admin SaaS governance console featuring verified Google Sign-In (`CredentialManager`), Primary Admin + invited Co-Admin RBAC, tenant provisioning (`biz_<16-hex>`), unlimited custom subscription plan designer, internal double-entry SaaS accounting/invoicing/payments, PDF/CSV/Excel exports, customizable dashboard widgets, platform audit logs, and Support Desk triage with admin-only internal notes.

## 1.2 Application Identity & Metadata

| Property | MAXBOOK (`:app`) | MAXBOOK CONSOLE (`:admin`) |
|---|---|---|
| **Display Name (`app_name`)** | `MAXBOOK` | `MAXBOOK CONSOLE` |
| **Localized `app_name` Packs** | `values`, `values-ar`, `values-bn`, `values-hi`, `values-ur`, `values-zh` | `values`, `values-ar`, `values-bn`, `values-hi`, `values-ur`, `values-zh` |
| **Application ID** | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` |
| **Namespace** | `com.example` (features in `com.nexbook.business.*`) | `com.nexbook.admin` |
| **Application Class** | `com.example.NexbookApp` | `com.nexbook.admin.AdminApp` |
| **Main Activity** | `com.example.MainActivity` | `com.nexbook.admin.AdminMainActivity` |
| **Version** | `versionCode = 2`, `versionName = "2.0"` | `versionCode = 2`, `versionName = "2.0"` |
| **SDK Levels** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1` | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1` |
| **FileProvider Authority** | `${applicationId}.fileprovider` (`@xml/file_paths`) | `${applicationId}.fileprovider` (`@xml/admin_file_paths`) |
| **RTL Support** | `android:supportsRtl="true"` | `android:supportsRtl="true"` |
| **In-App Languages** | 12 (`EN`, `UR`, `AR`, `HI`, `ES`, `FR`, `PT`, `DE`, `TR`, `ID`, `BN`, `ZH`) | 12 (`EN`, `UR`, `AR`, `HI`, `ES`, `FR`, `PT`, `DE`, `TR`, `ID`, `BN`, `ZH`) |

## 1.3 Brand Assets & Locations (Original Files — Preserve Verbatim)

| Asset Type | `:app` Path (`app/src/main/res/`) | `:admin` Path (`admin/src/main/res/`) |
|---|---|---|
| **Adaptive Icon XML** | `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` | `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` |
| **Raster Icons / Brand Images** | 14 files (`.png`/`.jpg`) in `drawable*` & `mipmap*` | 14 files (`.png`/`.jpg`) in `drawable*` & `mipmap*` |
| **Bundled Fonts (`.ttf`)** | `font/inter.ttf`, `font/jetbrains_mono.ttf`, `font/plus_jakarta_sans.ttf` | `font/inter.ttf`, `font/jetbrains_mono.ttf`, `font/plus_jakarta_sans.ttf` |
| **XML Configs** | `xml/file_paths.xml`, `xml/backup_rules.xml`, `xml/data_extraction_rules.xml` | `xml/admin_file_paths.xml`, `xml/admin_backup_rules.xml`, `xml/admin_data_extraction_rules.xml` |
| **Animated Splash Overlay** | `BusinessAnimatedSplashOverlay` in `MainActivity.kt` | `AdminAnimatedSplashOverlay` in `AdminMainActivity.kt` |

## 1.4 Codebase Scale Summary (Source-Verified)

| Metric | `:app` | `:admin` | Total |
|---|---|---|---|
| Main Kotlin files | `79` | `44` | `123` |
| Main Kotlin lines | `39,421` | `16,639` | `56,060` |
| `@Composable` functions | `150` | `60` | `210` |
| Screen composables | `34` | `13` | `47` |
| Dialog / Bottom-Sheet composables | `46` | `18` | `64` |
| `@Serializable` navigation routes | `33` | `12` | `45` |
| ViewModels | `1` (`NexbookViewModel`) | `1` (`AdminViewModel`) | `2` |
| Repositories | `2` | `2` | `4` |
| WorkManager Workers | `1` (`SyncWorker`) | `1` (`AdminSyncWorker`) | `2` |
| Room DB version / entities / DAOs | `v7` / `34` / `15` | `v4` / `18` / `14` | `52` entities / `29` DAOs |
| Unit/Robolectric test files / `@Test` | `15` / `77` | `8` / `23` | `23` files / `100` tests |
| Instrumented test files | `1` (`ExampleInstrumentedTest.kt`) | `0` | `1` |

## 1.5 Scope & Audit Limitations
- All source files in `app/src/main/`, `admin/src/main/`, `gradle/`, `firestore.rules`, `storage.rules`, `firebase.json`, and `src/test/` were inspected directly.
- **No production credentials, API keys, or signing keystores are reproduced in this specification.**
- **External emulator/device verification limitation:** This environment has no Android emulator or ADB access, so runtime visual verification, CameraX barcode scanning, BiometricPrompt, thermal printing, WhatsApp intents, and Play Store `.aab` signing require local physical-device QA.
