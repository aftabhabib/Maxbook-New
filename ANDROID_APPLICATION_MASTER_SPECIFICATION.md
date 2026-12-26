# ANDROID APPLICATION MASTER SPECIFICATION — MAXBOOK v2.0

> **Primary Deliverable:** `/ANDROID_APPLICATION_MASTER_SPECIFICATION.md`  
> **Document Date:** `2026-12-22`  
> **Workspace Project:** `MAXBOOK` (`settings.gradle.kts`, multi-module `:app` + `:admin`, `versionCode = 2`, `versionName = "2.0"`)  
> **Source Template Basis:** Consolidated from the user-supplied 20-section specification template (`ANDROID_APPLICATION_MASTER_SPECIFICATION_ebc14ea6.md`) and direct static inspection of the workspace codebase.  
> **Modification Scope:** Documentation-only deliverable. Zero source code, Gradle scripts, manifests, security rules, XML configs, resources, or APK files were modified.

---

## Table of Contents
1. [Role, Scope & Verification Standards](#1-role-scope--verification-standards)
2. [Primary Objective & Reference Application Notice](#2-primary-objective--reference-application-notice)
3. [Reference Application & Package Structure Analysis](#3-reference-application--package-structure-analysis)
4. [Project Overview, Roles & RBAC Matrix](#4-project-overview-roles--rbac-matrix)
5. [Brand Identity & Design System](#5-brand-identity--design-system)
6. [Complete Application Feature Specification](#6-complete-application-feature-specification)
7. [Complete Screens, Navigation & Form Specifications](#7-complete-screens-navigation--form-specifications)
8. [UI/UX Design & Experience Requirements](#8-uiux-design--experience-requirements)
9. [Technical Architecture](#9-technical-architecture)
10. [Database, Cloud & Security Rules Architecture](#10-database-cloud--security-rules-architecture)
11. [Functional Implementation Requirements & Status](#11-functional-implementation-requirements--status)
12. [Reports, Documents, Exports & WhatsApp Token Registry](#12-reports-documents-exports--whatsapp-token-registry)
13. [Security & Permissions](#13-security--permissions)
14. [Testing & Quality Assurance](#14-testing--quality-assurance)
15. [Performance & Optimization](#15-performance--optimization)
16. [Gradle Configuration & Project Build](#16-gradle-configuration--project-build)
17. [Production Build & Deployment](#17-production-build--deployment)
18. [Project Documentation Inventory](#18-project-documentation-inventory)
19. [Final Deliverables & Requirements Traceability](#19-final-deliverables--requirements-traceability)
20. [Strict Development Standards & Prioritized Gap Register](#20-strict-development-standards--prioritized-gap-register)

---

## 1. Role, Scope & Verification Standards

This master engineering specification consolidates the complete functional, architectural, UX, database, cloud-security, QA, and release requirements of the **MAXBOOK v2.0** Android ecosystem from the perspective of a Senior Android Application Engineer, Software Architect, Reverse Engineering Specialist, UI/UX Designer, Database Architect, and QA Engineer.

### Epistemic Accuracy Labels (Strictly Applied)
- **Verified (On Disk):** Facts directly inspected in Kotlin source files, `AndroidManifest.xml`, `build.gradle.kts`, `gradle/libs.versions.toml`, Room `@Entity` / `Migration` definitions, `firestore.rules`, `storage.rules`, XML configs, and workspace artifacts.
- **Unverified (Not Present / Not Executed):** External binaries not supplied in this workspace (**any Vyapar APK/APKS/XAPK package**) and runtime checks not executed during this documentation-only pass.
- **Proposed Enhancement:** Recommended engineering, security, UX, or feature improvements beyond the current repository implementation.

### Redaction & Privacy Note
- Hardcoded operator email literals discovered during static inspection of `AdminFirestoreManager.kt` and `firestore.rules` are referenced generically throughout this specification as `PRIMARY_ADMIN_EMAIL`.

---

## 2. Primary Objective & Reference Application Notice

> **Important Reference Binary Notice:** The supplied template references **Vyapar** as a reference APK/APKS application. **No Vyapar APK, APKS, or XAPK binary exists anywhere in this workspace** (verified recursively across `.` on `2026-12-22`). Accordingly, this specification does **not** fabricate Vyapar package internals, APK splits, manifest components, or proprietary backend protocols.
> 1. All **verified package, manifest, UI, route, RBAC, Room schema, Firestore/Storage rules, report, and build specifications** are grounded directly in the existing **MAXBOOK** multi-module Android project (`:app` Business ERP + POS and `:admin` SaaS Console), which targets the same SME accounting, billing, inventory, POS, and reporting domain.
> 2. Any **Vyapar-class capability** not present or not directly verifiable in this repository is explicitly marked **Unverified / Proposed Enhancement**.

### Core Objectives
1. Document the complete verified functional and technical footprint of **MAXBOOK (`:app`)** and **MAXBOOK CONSOLE (`:admin`)**.
2. Provide exhaustive screen-by-screen (`33` `:app` + `12` `:admin` routes) and field-by-field form specifications.
3. Document column-level Room schemas (`34` `:app` + `18` `:admin` tables), migration chains (`1→7`, `1→4`), Firestore/Storage rule matrices, and ER/sequence diagrams.
4. Preserve all double-entry accounting, inventory, POS, reporting, modular ERP 2.0, Support Desk, and SaaS governance invariants.
5. Surface every verified gap, inconsistency, and missing external integration with concrete remediation guidance.

---

## 3. Reference Application & Package Structure Analysis

### 3.1 External Reference APK Status (`Vyapar`)
| Check | Result | Notes |
|---|---|---|
| **Vyapar `.apk` / `.apks` / `.xapk` supplied?** | **No (Unverified)** | Recursive scan found only `./MAXBOOK-Console.apk` at root and `.build-outputs/app-debug.apk`. |
| **Vyapar `AndroidManifest.xml`, splits, layouts, libs** | **Unverified** | Cannot be inspected without the actual APK/APKS package. |

### 3.2 Verified Workspace Package & Artifact Analysis (`MAXBOOK`)
| Attribute | `:app` (**MAXBOOK** Business) | `:admin` (**MAXBOOK CONSOLE**) |
|---|---|---|
| **Application ID** | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` |
| **Android Namespace** | `com.example` (`MainActivity`, `NexbookApp`, `R`); features under `com.nexbook.business.*` | `com.nexbook.admin` (`AdminMainActivity`, `AdminApp`, `R`, all features) |
| **Launcher Label (`strings.xml`)** | `MAXBOOK` | `MAXBOOK CONSOLE` |
| **`metadata.json` Name** | `MAXBOOK ERP` | Shared root project (`MAXBOOK`) |
| **Version** | `versionCode = 2`, `versionName = "2.0"` | `versionCode = 2`, `versionName = "2.0"` |
| **SDK Levels** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36 (minor 1)` | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36 (minor 1)` |
| **Application Class** | `com.example.NexbookApp` | `com.nexbook.admin.AdminApp` |
| **Exported Launcher Activity** | `com.example.MainActivity` (`adjustResize`) | `com.nexbook.admin.AdminMainActivity` (`adjustResize`) |
| **Declared Services / Receivers** | None (WorkManager merges library defaults) | None (WorkManager merges library defaults) |
| **Content Provider** | `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`, `exported="false"`, `grantUriPermissions="true"`) | `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`, `exported="false"`, `grantUriPermissions="true"`) |
| **`FileProvider` XML Paths** | `@xml/file_paths` (`cache-path "/"`, `files-path "/"`) — **see `SEC-05`** | `@xml/admin_file_paths` (`cache-path "/"`, `files-path "/"`) — **see `SEC-05`** |
| **Manifest Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `CAMERA` (`hardware.camera required="false"`) | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC` |
| **Package `<queries>`** | `com.whatsapp`, `com.whatsapp.w4b`, `SEND`/`VIEW` PDF, `VIEW` `image/*`, `VIEW` `text/plain` | `VIEW` PDF, `VIEW` `image/*`, `VIEW` `text/plain` |
| **Auto-Backup Config** | `allowBackup="true"`, `@xml/backup_rules`, `@xml/data_extraction_rules` (excludes DataStore only; **DBs not excluded — `SEC-02`**) | `allowBackup="true"`, `@xml/admin_backup_rules`, `@xml/admin_data_extraction_rules` (excludes DataStore only; **DBs not excluded — `SEC-02`**) |
| **RTL & Theme** | `supportsRtl="true"`, `@style/Theme.Nexbook` | `supportsRtl="true"`, `@style/Theme.NexbookAdmin` |
| **Root APK Status (`2026-12-22`)** | `MAXBOOK-Business.apk` **absent from root**; `.build-outputs/app-debug.apk` present (`52M`) | `./MAXBOOK-Console.apk` present (`29,151,033` bytes; SHA-256 `3abff4241a5faf818a0380b65eefcd79d47ef260b1fac325305bf5472891e2b1`) |

### 3.3 Identifiable Embedded Resources & Module Inventory
- **Bundled Fonts (`res/font/` in both modules):** `plus_jakarta_sans.ttf`, `inter.ttf`, `jetbrains_mono.ttf` (zero network font downloads).
- **Brand & Splash Assets:** Adaptive launcher icons (`mipmap-anydpi-v26` + `mdpi`–`xxxhdpi`), splash layers (`values-v31/themes.xml`, `splash_screen.png`, `maxbook_icon_mark.png`).
- **Firebase Named Database:** `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` (`app/src/main/res/values/firebase_applet_config.xml`).
- **Verified Screen & Route Counts:**
  - `:app`: `22` files in `ui/screens/` + `7` files in `ui/screens/erp/` + navigation/auth shells = **`33` `@Serializable` routes** (`NexbookRoutes.kt`).
  - `:admin`: `9` files in `ui/screens/` + navigation/auth shells = **`12` `@Serializable` routes** (`AdminAppShell.kt`).

### 3.4 Static Compiled APK Reverse Engineering Forensics (`aapt2` / `apksigner` / ZIP)
Performed `2026-12-22` using Android Build-Tools `36.0.0` (`aapt2 dump badging`, `aapt2 dump xmltree`, `apksigner verify --print-certs`) and Python `zipfile` inspection on the two compiled APKs present in the workspace (**no external Vyapar APK/APKS present**).

| Binary Metric | `./MAXBOOK-Console.apk` (`:admin`) | `./.build-outputs/app-debug.apk` (`:app`) |
|---|---|---|
| **Package / Version** | `com.nexbook.admin.hubxzk` (`v2.0`, `versionCode=2`) | `com.nexbook.business.gaxnon` (`v2.0`, `versionCode=2`) |
| **SDKs (`min`/`target`/`compile`)** | `24` / `36` / `36` (Android 16) | `24` / `36` / `36` (Android 16) |
| **File Size & SHA-256** | `29,151,033` bytes (`28M`) • `3abff4241a5faf818a0380b65eefcd79d47ef260b1fac325305bf5472891e2b1` | `54,405,984` bytes (`52M`) • `7e7bb0f9516d127b66fba1acf0a5c65dc02a0adb311aeb0538ff4d66b47a27a3` |
| **ZIP Entries / DEX Count** | `1,213` entries • **`17` unminified DEX** (`classes.dex`–`classes17.dex`) | `1,244` entries • **`17` unminified DEX** (`classes.dex`–`classes17.dex`) |
| **Signing Certificate** | `CN=Android Debug, O=Android, C=US` (SHA-256 `64fe6e8c…c9e65d`; **APK Sig v2/v3 only**, no legacy `META-INF/*.RSA`) | Same `Android Debug` certificate (SHA-256 `64fe6e8c…c9e65d`) |
| **`android:debuggable` / `allowBackup`** | **`debuggable=true`** • `allowBackup=true` • `supportsRtl=true` (**`GAP-BLD-02`**) | **`debuggable=true`** • `allowBackup=true` • `supportsRtl=true` |
| **Native Libraries (`.so`) & ABIs** | `8` `.so` files across **4 ABIs** (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`): `libandroidx.graphics.path.so`, `libdatastore_shared_counter.so` | `20` `.so` files across **4 ABIs**: adds `libbarhopper_v3.so` (ML Kit Barcode), `libimage_processing_util_jni.so`, `libsurface_util_jni.so` (CameraX) |
| **Embedded `assets/`** | `0` files | **`3` ML Kit TFLite models:** `barcode_ssd_mobilenet_v1_dmp25_quant.tflite`, `oned_auto_regressor_mobile.tflite`, `oned_feature_extractor_mobile.tflite` |
| **Bundled Fonts / Layouts / Raw** | `3` `.ttf` fonts (`inter`, `jetbrains_mono`, `plus_jakarta_sans`), `47` merged lib XML layouts, `1` raw | `3` `.ttf` fonts, `47` merged lib XML layouts, `1` raw |
| **Merged Permissions (Beyond Manifest)** | Adds `USE_FINGERPRINT`, `READ_GSERVICES`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Same merged permissions + manifest `CAMERA` |
| **Merged `.version`/`.properties` Files** | `104` metadata entries | `121` metadata entries |

**Verified Merged `exported="true"` Components (Both APKs — `aapt2 dump xmltree`):**
- Launcher Activity: `com.nexbook.admin.AdminMainActivity` (`:admin`) / `com.example.MainActivity` (`:app`)
- Firebase Auth OAuth/reCAPTCHA: `com.google.firebase.auth.internal.GenericIdpActivity`, `com.google.firebase.auth.internal.RecaptchaActivity`
- Google Auth Service: `com.google.android.gms.auth.api.signin.RevocationBoundService`
- WorkManager / ProfileInstaller: `androidx.work.impl.background.systemjob.SystemJobService`, `androidx.work.impl.diagnostics.DiagnosticsReceiver`, `androidx.profileinstaller.ProfileInstallReceiver`
- **Debug-Only Artifacts Exposed (`GAP-BLD-02`):** `androidx.activity.ComponentActivity` (`exported=true`) and `androidx.compose.ui.tooling.PreviewActivity` (`exported=true`) — must be excluded by building proper `release` variants.
- **Verified Embedded Library Versions (from APK `META-INF/*.version` & `*.properties`):** `compose.material3 1.3.0`, `compose.ui 1.7.2`, `core-ktx 1.18.0`, `activity-compose 1.10.1`, `lifecycle 2.8.7`, `navigation-compose 2.8.9`, `room 2.7.0`, `sqlite 2.5.0`, `work 2.10.0`, `datastore 1.1.7`, `credentials 1.5.0`, `biometric 1.1.0`, `camera 1.5.0`, `firebase-auth 25.0.0`, `play-services-auth 21.1.1`, `play-services-mlkit-barcode-scanning 18.3.1`, `coroutines 1.10.2`. Firebase App Check registrars (`FirebaseAppCheckRegistrar`, `FirebaseAppCheckKtxRegistrar`) are bundled inside the merged manifest.

### 3.5 Dynamic Runtime Screenshot Evidence (`/public/assets/aistudio/`)
Inspected all **6 real device screenshots** bundled in `/public/assets/aistudio/`. *(Note: `:app` screenshots show an earlier `applicationId` `com.nexbook.business.cofxui`, since updated to `com.nexbook.business.gaxnon`; `:admin` screenshots show `com.nexbook.admin.hubxzk`.)*

| Screenshot File | Screen Observed | Verified Runtime Findings & Defects |
|---|---|---|
| `Screenshot_2026-12-14-15-21-58-018_...cofxui` | `:app` Home Dashboard (Dark) | Legacy **`NEXBOOK`** header logo/title; `Retry (1)` sync chip; `"FY 2026-07-01 → 2027-06..."` truncated; **live error toast:** `"Sync retry needed: PERMISSION_DENIED: Missing or insufficient permissions."` (`GAP-SEC-06`). |
| `Screenshot_2026-12-14-12-22-43-101_...cofxui` | `:app` Trial Balance PDF Preview (Dark) | Crisp branded PDF (`A A Trading`, COA `1010`–`5100`, `AUTO` orientation chip, `Page 1 of 1`); legacy `"NEXBOOK • Next-generation business software"` PDF footer; bottom button bar (`Download` / `Save As`) has **second action row clipped behind Android 3-button nav bar** (`GAP-UX-02`). |
| `Screenshot_2026-12-16-12-15-40-025_...cofxui` | `:app` New Party Modal (Dark) | Full form fields visible (State/Province, Country, Billing/Shipping Address, Credit Limit, Terms Days, Opening Balance, Receivable toggle, Notes); **red bottom CTA peeks clipped behind 3-button nav bar** (`GAP-UX-02`). |
| `Screenshot_2026-12-14-15-55-22-671_...cofxui` | `:app` Edit Party Modal (Dark) | Populated values (`Sindh`, `Pakistan`, `Credit Limit 25000.00`, `Active Party` switch); **same 3-button nav bar bottom button clipping** (`GAP-UX-02`). |
| `Screenshot_2026-12-17-12-15-17-027_...hubxzk` | `:admin` Sign-In Screen (Dark) | Rebranded `MAXBOOK CONSOLE` badge, 3 feature bullets, `"Continue with Google"` button, working `"Sign-in cancelled."` feedback banner. |
| `Screenshot_2026-12-16-12-16-14-157_...hubxzk` | `:admin` Provision Tenant Modal (Dark) | Shows `+92` country phone picker, password generator sparkle + visibility toggle, plan chips (`Lite PKR 2500/mo`, `Pro PKR 7900/mo`, `Max PKR 19500/mo`); **`"30..."` expiry pill chip horizontally clipped at right edge** + **red bottom CTA clipped behind 3-button nav bar** (`GAP-UX-02`). |

### 3.6 5-Tier Feature Classification Summary (Template §2.4)
| Classification | Verified Scope |
|---|---|
| **Verified Existing Feature** | Multi-company accounting (`10` COA, `12` vouchers, `Dr==Cr`, reversals), `21` reports, FIFO/Weighted Avg inventory, `9` business masters, POS + CameraX/ML Kit barcode + shifts + thermal PDFs, WhatsApp templates, Support Desk + attachment validator, `12` ERP 2.0 modules / `16` profiles / `20` record kinds, `:admin` provisioning / plans designer / internal billing & accounting / OOXML `.xlsx` exporter. |
| **Partially Implemented Feature** | POS checkout (missing credit-limit & negative-stock hard guards — `GAP-POS-01`); Support Desk (`PENDING_SERVER_SCAN` awaits Cloud Functions v2 ClamAV + FCM — `GAP-SUP-01`); Tenant RBAC (client-only enforcement — `GAP-SEC-05`); Multi-device offline sync (missing incremental watermark queries & collision-safe numbering — `GAP-DATA-01`). |
| **Inferred Feature** | External **Vyapar** APK/APKS internal architecture, split structure, and proprietary sync API (no Vyapar binary supplied). |
| **Missing or Incomplete Feature** | Production signed release APK/AAB (`my-upload-key.jks` absent; root `MAXBOOK-Console.apk` is debuggable; `MAXBOOK-Business.apk` absent from root), Cloud Functions v2 backend (Custom Token minting, ClamAV, FCM pushes), missing Room schema JSONs (`1,3,5` / `3`), live payment gateways, bank feeds, e-invoicing portals (FBR/ZATCA/GST), raw Bluetooth ESC/POS driver. |
| **Recommended Enhancement** | Fix `SEC-01`–`SEC-05` + `GAP-UX-02` modal insets/chip wrapping, enable R8 shrinking & ABI splits (`GAP-BLD-01`/`02`), bucket MRR per currency (`GAP-FIN-01`), split >500-line `ViewModel`/`Repository` classes, move hardcoded strings to `strings.xml`, add `MigrationTestHelper` replay tests. |

---

## 4. Project Overview, Roles & RBAC Matrix

### 4.1 Purpose & Business Ecosystem
**MAXBOOK** is an offline-first, multi-company SME accounting, inventory, retail POS, and modular ERP Android application paired with **MAXBOOK CONSOLE**, a companion multi-admin SaaS governance, dynamic plan designer, internal billing/accounting, and support-desk platform.

### 4.2 Operating Mode & Supported Devices
- **Offline-First:** Room SQLite persistence + transactional outbox (`sync_operations` / `admin_sync_outbox`) + WorkManager background sync allow full business operations offline after initial sign-in.
- **Supported Devices:** Phones (`< 600.dp` `:app`, `< 700.dp` `:admin`), foldables, tablets, and ChromeOS/desktop windows (`NavigationRail` adaptive layouts); API 24–36.
- **Explicit Non-Scope (Not Implemented / External Only):** Cloud LLM chatbots, live payment gateways (Stripe/JazzCash/EasyPaisa webhooks), server-side Cloud Functions v2 (ClamAV scanning & killed-app FCM pushes), raw Bluetooth ESC/POS byte drivers, live bank feeds, and certified e-invoicing portals (FBR/ZATCA/GST).

### 4.3 Verified `:app` Role × Permission Matrix (`DomainEnums.kt`)
Verified verbatim from `object RolePermissions` (`app/src/main/java/com/nexbook/business/domain/model/DomainEnums.kt`, lines 44–95). **19 permissions × 6 roles** (plus unauthenticated local Demo Evaluator running inside isolated `nexbook_demo.db`).

| # | `Permission` Enum | Label | `OWNER` (19) | `ADMIN` (18) | `ACCOUNTANT` (12) | `SALES` (9) | `INVENTORY` (4) | `VIEWER` (2) |
|---|---|---|:---:|:---:|:---:|:---:|:---:|:---:|
| 1 | `VIEW_REPORTS` | View Reports | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| 2 | `CREATE_VOUCHER` | Create Vouchers | ✅ | ✅ | ✅ | ✅ | ✅ | — |
| 3 | `EDIT_VOUCHER` | Edit Vouchers | ✅ | ✅ | ✅ | ✅ | — | — |
| 4 | `REVERSE_VOUCHER` | Reverse Vouchers | ✅ | ✅ | ✅ | — | — | — |
| 5 | `DELETE_VOUCHER` | Delete Vouchers | ✅ | ✅ | ✅ | — | — | — |
| 6 | `MANAGE_PARTIES` | Manage Parties | ✅ | ✅ | ✅ | ✅ | — | — |
| 7 | `MANAGE_INVENTORY` | Manage Inventory | ✅ | ✅ | — | — | ✅ | — |
| 8 | `MANAGE_ACCOUNTS` | Manage Accounts | ✅ | ✅ | ✅ | — | — | — |
| 9 | `EXPORT_DOCUMENTS` | Export PDF & CSV | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| 10 | `BACKUP_RESTORE` | Backup & Restore | ✅ | ✅ | — | — | — | — |
| 11 | `MANAGE_COMPANY` | Manage Company | ✅ | — | — | — | — | — |
| 12 | `MANAGE_USERS` | Manage Team & Roles | ✅ | ✅ | — | — | — | — |
| 13 | `USE_POS` | Use POS Terminal | ✅ | ✅ | ✅ | ✅ | — | — |
| 14 | `POS_DISCOUNT` | Apply POS Discounts | ✅ | ✅ | — | ✅ | — | — |
| 15 | `POS_PRICE_OVERRIDE` | Override POS Prices | ✅ | ✅ | — | — | — | — |
| 16 | `POS_PARTIAL_PAYMENT` | POS Partial / Credit Payment | ✅ | ✅ | ✅ | ✅ | — | — |
| 17 | `POS_REFUND` | Process POS Refunds | ✅ | ✅ | ✅ | ✅ | — | — |
| 18 | `MANAGE_REGISTERS` | Manage POS Registers & Shifts | ✅ | ✅ | — | — | — | — |
| 19 | `MANAGE_WHATSAPP_TEMPLATES` | Manage WhatsApp Templates | ✅ | ✅ | ✅ | — | — | — |

> **Security Enforcement Caveat (`SEC-05`):** Currently `RolePermissions` is enforced client-side inside the UI/ViewModel; when a signed-in tenant identity does not match a `TeamMemberEntity` row, role resolution defaults to `OWNER`. Server-side Firebase Auth UID binding is required before staff roles can be considered tamper-resistant.

### 4.4 Verified `:admin` Operator Governance Matrix (`firestore.rules` & `AdminFirestoreManager.kt`)
| Capability / Collection | Primary Admin (`PRIMARY_ADMIN_EMAIL`, `email_verified == true`) | Invited Co-Admin (`platformAdmins/{uid}.active == true`) | Pending Invitee (`platformAdminInvites/{emailLower}.active == true`) | Unauthenticated / Tenant |
|---|:---:|:---:|:---:|:---:|
| Self-claim `platformAdmins/{uid}` on Google Sign-In | Pre-authorized | Already active | ✅ (`active == true`, email match) | ❌ |
| Manage `platformAdminInvites` / `platformAdmins` | ✅ | ✅ | Read own invite only | ❌ |
| Delete Primary Admin record | Protected in rules | Protected in rules | ❌ | ❌ |
| Provision / update / suspend / delete `businessUsers` | ✅ | ✅ | ❌ | `get` only on `businessUsers` (`SEC-01`) |
| Create / edit `subscriptionPlans` (`LITE`/`PRO`/`MAX` non-deletable) | ✅ | ✅ | ❌ | Read-only (`get, list`) |
| Internal SaaS billing & accounting (`adminAccounts`, `adminInvoices`, `adminPayments`, `adminJournalEntries`) | ✅ | ✅ | ❌ | ❌ |
| `subscriptionHistory` & `adminAuditLogs` | Read + Append | Read + Append | ❌ | ❌ |
| Support Tickets public thread & status/assignment | ✅ | ✅ | ❌ | Tenant owns own ticket |
| Support Ticket `internalNotes` | Read + Create | Read + Create | ❌ | ❌ (`isAdmin()` only) |

---

## 5. Brand Identity & Design System

### 5.1 Branding
- **Business App Name:** `MAXBOOK` (`metadata.json`: `MAXBOOK ERP`).
- **Admin Console Name:** `MAXBOOK CONSOLE`.
- **Assets:** Adaptive crimson/obsidian monogram icon, pre-launch dark splash (`splash_screen.png` + Android 12+ SplashScreen API), full wordmark (`NexbookFullBrandLogo`).
- **Legacy Drift Note:** Internal packages (`com.nexbook.*`), Room files (`nexbook_*.db`), XML themes (`Theme.Nexbook` / `Theme.NexbookAdmin`), and ProGuard comments still retain `NEXBOOK`.

### 5.2 Color Palette (Verified HEX Tokens)
Verified from `app/.../ui/theme/Color.kt`, `Theme.kt`, and `admin/.../ui/theme/AdminTheme.kt`.

| Token Role | Light Mode HEX | Dark Mode HEX | Usage Notes |
|---|---|---|---|
| **Primary** | `#D91E2A` (`BrandRed`) | `#FF525D` (`DarkPrimary`) | Brand accent, primary CTAs, active tabs |
| **Primary Container** | `#FCECEE` (`PaleRose`) | `#4E171D` | Tinted pills, badges, highlights |
| **On Primary Container** | `#5A0C14` (`DeepMaroon`) | `#FFDADF` | High-contrast label text |
| **Secondary** | `#F48116` (`BrandOrange`) | `#FFA73B` (`WarmOrange`) | `:admin` uses Charcoal `#14090B` / `#E4DCDD` |
| **Tertiary** | `#5A0C14` (`DeepMaroon`) | `#EF323D` (`BrightRed`) | `:admin` uses Amber `#F48116` / `#FFA73B` |
| **Background** | `#FAF8F8` (`SoftWarmWhite`) | `#130B0C` (`:app`) / `#120B0C` (`:admin`) | Screen canvas |
| **Surface / Card** | `#FFFFFF` (`PureWhite`) | `#211516` (`:app`) / `#1E1315` (`:admin`) | Card & dialog surfaces |
| **Surface Variant** | `#F3EFF0` (`SubtleSurface`) | `#2A1B1D` (`:app`) / `#291A1C` (`:admin`) | Inputs, chips, subtle containers |
| **Outline / Border** | `#E3DADD` (`OutlineToken`) | `#49383B` (`:app`) / `#48363A` (`:admin`) | Dividers & card borders |
| **Text Primary** | `#1A1315` | `#FFFFFF` | Titles & body copy |
| **Text Secondary** | `#6B6064` (`:app`) / `#65595D` (`:admin`) | `#BDB3B5` (`:app`) / `#C2B7B9` (`:admin`) | Metadata & captions |
| **Success** | `#15803D` (bg `#E8F7EE`) | `#4ADE80` (bg `#123522`) | Inflows, synced, balanced, paid |
| **Warning** | `#B45309` (bg `#FEF3C7`) | `#FFA73B` / `#FBBF24` (bg `#3E2712`) | Pending sync, low stock, expiring |
| **Error / Danger** | `#B91C1C` (bg `#FEE2E2`) | `#F87171` / `#FF525D` (bg `#45161B`) | Outflows, overdue, suspended, errors |
| **Info** | `#1D4ED8` (bg `#DBEAFE`) | `#60A5FA` (bg `#17274D`) | Informational badges & plan tiers |
| **Hero Header Gradient** | `#2B060A` → `#5A0C14` → `#A6121E` | `#1D0609` → `#4A0A12` → `#8C101C` | Obsidian header `#160709` |

### 5.3 Typography (Bundled Local `.ttf`)
- **Display & Headings (`displaySmall` 30sp, `headlineMedium` 24sp, `headlineSmall` 20sp, `titleLarge` 18sp):** `Plus Jakarta Sans`
- **Body & Labels (`titleMedium` 16sp, `titleSmall` 14sp, `bodyLarge` 15sp, `bodyMedium` 14sp, `bodySmall` 12sp, `labelLarge`–`labelSmall` 13–11sp):** `Inter`
- **Financial / Numeric Values (`MonoFinancialStyle`):** `JetBrains Mono` with tabular numerals (`fontFeatureSettings = "tnum"`)

### 5.4 Iconography & Shapes
- **Icons:** Material Symbols / Material Icons (`filled` for primary tabs/actions; `outlined` for unselected/secondary actions; `Icons.AutoMirrored.*` for directional arrows, send, and receipts).
- **Shapes (`NexbookShapes` / `AdminShapes`):** `extraSmall = 6.dp`, `small = 10.dp`, `medium = 14.dp`, `large = 20.dp`, `extraLarge = 26.dp`.

---

## 6. Complete Application Feature Specification

### 6.1 `:app` (`MAXBOOK` Business) Modules
| Module | Status | Core Capabilities & Business Rules |
|---|---|---|
| **Auth, Demo & App Lock** | Implemented (`SEC-01`) | Username/Email + PBKDF2 password login, Google Sign-In (`CredentialManager`), offline cached re-login (`cached_business_users`), email-hash recovery lookup, isolated `nexbook_demo.db` sandbox, live suspension/expiry watchers, optional 4–8 digit PIN + `BiometricPrompt` gate. |
| **Multi-Company Onboarding** | Implemented | Create/switch/edit multiple companies, currency (`PKR`/`USD`/`AED`/etc.), FY start/end dates, tax ID, logo (`logoBase64`), `plan.maxCompanies` quota check. Atomic Room `@Transaction` seeds 10 system accounts + default warehouse + default POS register. |
| **Double-Entry Accounting & Vouchers** | Implemented | 10 default COA codes (`1010`–`5100`), 12 `VoucherType`s (`SALES_INVOICE` `SINV`, `SALES_RETURN` `SRTN`, `QUOTATION` `QUOT` *(non-posting)*, `PURCHASE_INVOICE` `PINV`, `PURCHASE_RETURN` `PRTN`, `RECEIPT` `RCPT`, `PAYMENT` `PYMT`, `CASH_TRANSFER` `CTRF`, `BANK_TRANSFER` `BTRF`, `JOURNAL` `JRNL`, `STOCK_ADJUSTMENT` `STKA`, `STOCK_TRANSFER` `STKT`), `BigDecimal` math (`SCALE = 4`, `DISPLAY_SCALE = 2`, `HALF_UP`), strict `Dr == Cr`, immutable posted entries, compensating reversals, fiscal period lock enforcement. |
| **Inventory & Multi-Warehouse** | Implemented | `GOODS`/`SERVICE` types, `WEIGHTED_AVG` & `FIFO` valuation, immutable `stock_movements` (`IN`/`OUT`/`ADJUSTMENT`/`TRANSFER`), batch & expiry tracking, serial/IMEI flags, reorder alerts, item images (`imageBase64`). |
| **Business Masters Hub (10 Sections)** | Implemented | `PARTY_GROUPS`, `ITEM_CATEGORIES`, `UNITS`, `BRANDS`, `TAX_RATES`, `PRICE_LISTS`, `WAREHOUSES` (core table), `PAYMENT_MODES`, `VOUCHER_SERIES`, `REGIONAL_LOCATIONS`. Nine master tables synced to Firestore `businessMasters`. |
| **Retail POS & Shifts** | Implemented (`GAP-POS-01`) | CameraX + ML Kit barcode scan, split tenders (`CASH`/`BANK`/`CARD`/`CREDIT`), discounts (`POS_DISCOUNT`), Hold/Resume `suspended_carts`, multi-register shifts (`openingFloat`, `CASH_IN`/`CASH_OUT`, `expectedCash`, Z-report variance), 58mm/80mm thermal PDFs, `reprintCount`. |
| **Parties & WhatsApp Templates** | Implemented | `CUSTOMER`/`SUPPLIER`/`BOTH` directory, `libphonenumber` E.164 normalization (45+ countries), credit limit & payment terms days, sub-ledger drilldown, 21 default report templates + 3 party statement presets + custom `{variable}` templates via `wa.me` / `ACTION_SEND`. |
| **21 Reports & Data Portability** | Implemented | 8 Financial, 4 Party, 4 Sales/Purchase, 5 Inventory reports; branded A4/thermal PDF preview & share; RFC-4180 UTF-8 BOM CSV import/export (incl. ERP records CSV) via SAF; SHA-256 JSON Backup & Restore (`schemaVersion = 4`, includes `erpRecords`). |
| **Team RBAC & Audit Trail** | Implemented (`SEC-05`) | 6 roles × 19 `Permission`s, `plan.maxStaffUsers` enforcement, immutable `audit_events` (`auditLogs`). |
| **Bidirectional Support Desk** | Implemented (`GAP-SUP-01`) | 6 ticket categories, 4 priorities, real-time threaded chat, delivery/read timestamps, close/reopen lifecycle, `SupportAttachmentValidator` (max 5 files, `<= 2MB`, MIME + magic-byte check, SHA-256), unread top-bar badge, local `NotificationCompat`. |
| **MAXBOOK 2.0 ERP Suite** | Implemented | **12 `ErpModuleId`s**, **16 `IndustryProfileId`s**, **20 `ErpRecordKind`s** gated by `ErpEntitlementEvaluator` (Company Toggle → Plan Flag → Role Permission → Module Dependencies). |

### 6.2 Verified MAXBOOK 2.0 Modules (`ErpModulesAndProfiles.kt`)
| `ErpModuleId` | Core? | Plan Flag | Required Permission | Dependencies | Record Kinds Managed |
|---|:---:|---|---|---|---|
| `CORE_ACCOUNTING` | ✅ | *(always)* | `VIEW_REPORTS` | — | *(core ledger tables)* |
| `INVENTORY_WAREHOUSE` | ✅ | *(always)* | `MANAGE_INVENTORY` | — | *(core item/stock tables)* |
| `POS_RETAIL` | — | `posEnabled` | `USE_POS` | `CORE_ACCOUNTING`, `INVENTORY_WAREHOUSE` | *(POS tables)* |
| `ADVANCED_FINANCE` | — | `advancedFinanceEnabled` | `VIEW_REPORTS` | `CORE_ACCOUNTING` | `BRANCH`, `COST_CENTER`, `BUDGET`, `FIXED_ASSET`, `RECURRING_RULE`, `LOAN`, `COMPANY_CONFIG` (period lock) |
| `MULTI_CURRENCY` | — | `advancedFinanceEnabled` | `MANAGE_ACCOUNTS` | `CORE_ACCOUNTING` | `EXCHANGE_RATE` |
| `CRM_PIPELINE` | — | `crmEnabled` | `MANAGE_PARTIES` | `CORE_ACCOUNTING` | `CRM_LEAD` |
| `PROCUREMENT_RFQ` | — | `procurementEnabled` | `CREATE_VOUCHER` | `CORE_ACCOUNTING`, `INVENTORY_WAREHOUSE` | `PURCHASE_REQUISITION`, `RFQ_QUOTE` |
| `MANUFACTURING_BOM` | — | `manufacturingEnabled` | `MANAGE_INVENTORY` | `INVENTORY_WAREHOUSE` | `BOM`, `PRODUCTION_ORDER` |
| `PROJECTS_SERVICES` | — | `projectsEnabled` | `VIEW_REPORTS` | `CORE_ACCOUNTING` | `PROJECT`, `TIMESHEET` |
| `HR_PAYROLL` | — | `hrPayrollEnabled` | `MANAGE_USERS` | `CORE_ACCOUNTING` | `EMPLOYEE`, `LEAVE_REQUEST`, `PAYROLL_RUN` |
| `AUTOMATION_APPROVALS` | — | `automationEnabled` | `MANAGE_COMPANY` | `CORE_ACCOUNTING` | `WORKFLOW_RULE`, `APPROVAL_REQUEST` |
| `BI_INSIGHTS` | — | `biAnalyticsEnabled` | `VIEW_REPORTS` | `CORE_ACCOUNTING` | *(computed analytics & deterministic local Q&A)* |

**Verified 16 `IndustryProfileId` Presets:** `GENERAL_TRADING`, `RETAIL_STORE`, `WHOLESALE_FMCG`, `MANUFACTURING`, `RESTAURANT_CAFE`, `PHARMACY_MEDICAL`, `ELECTRONICS_MOBILE`, `APPAREL_TEXTILE`, `HARDWARE_BUILDING`, `AUTO_PARTS_WORKSHOP`, `IT_AGENCY_SERVICES`, `CONSTRUCTION_CONTRACTING`, `LOGISTICS_FREIGHT`, `AGRICULTURE_COMMODITIES`, `ECOMMERCE_OMNICHANNEL`, `MULTI_BRANCH_ENTERPRISE`.

### 6.3 Default Chart of Accounts (Verified Verbatim)
| Code | `:app` (`AccountingEngine.kt`) | `:admin` (`AdminAccountingModels.kt`) |
|---|---|---|
| `1010` | Cash in Hand | Cash in Hand |
| `1020` | Main Bank Account | Platform Operating Bank |
| `1100` | Accounts Receivable | Subscription & Customer Receivables |
| `1200` | Inventory Stock | *(not used in `:admin`)* |
| `2010` | Accounts Payable | Vendor Accounts Payable |
| `2100` | Sales Tax / GST Payable | Tax / VAT Payable |
| `3010` | Owner's Capital | Owner Equity & Retained Capital |
| `4010` | Sales Revenue | Subscription Revenue |
| `4020` | *(not seeded in `:app`)* | Onboarding & Custom Services |
| `5010` | Cost of Goods Sold | Infrastructure & Cloud Hosting |
| `5100` | Operating Expenses | Operating & Support Expense |

### 6.4 `:admin` (`MAXBOOK CONSOLE`) Modules
| Module | Status | Core Capabilities |
|---|---|---|
| **Operator Auth & Co-Admins** | Implemented (`SEC-03`) | Google Sign-In (`CredentialManager`), verified email check, Primary Admin + `platformAdminInvites` → `platformAdmins` claiming. |
| **Tenant Provisioning & Lifecycle** | Implemented | Create/edit tenants, deterministic `biz_<16-hex>` UID, `PBKDF2WithHmacSHA256` (`10,000` iter, 16-byte salt), `AdminCountryPhoneField`, plan assignment, renewals, suspend/reactivate, password reset, immutable `subscriptionHistory`. |
| **Custom Plans Designer** | Implemented (`GAP-ADM-01`) | Non-deletable `LITE`/`PRO`/`MAX` + custom `CUSTOM_*` plans, billing cycles (`MONTHLY`/`QUARTERLY`/`YEARLY`/`CUSTOM`), `durationDays`, currency/price, trial days, 6+1 quotas (`-1` = Unlimited), 7 core flags + 8 ERP 2.0 toggles, `PlanLivePreviewDialog`. |
| **Platform Ops & Readiness Matrix** | Implemented | Live tenant metrics, sync outbox queue + retry trigger, ERP 2.0 entitlement matrix across plans, honest *Not Connected* badges for unconfigured webhooks/gateways/FCM servers. |
| **Internal SaaS Billing & Accounting** | Implemented | Counterparties (`TENANT_CUSTOMER`, `VENDOR_SUPPLIER`, `BOTH`), Tax Rates, Invoices (`SUBSCRIPTION_INVOICE` `SUB`, `CUSTOMER_INVOICE` `INV`, `VENDOR_BILL` `BILL`, `RENEWAL_NOTICE` `REN`; statuses `DRAFT`/`ISSUED`/`PARTIAL`/`PAID`/`OVERDUE`/`CANCELLED`; auto-post Dr `1100` / Cr `4010`/`4020` + Cr `2100`), Payments (`RECEIPT_IN`/`PAYMENT_OUT`), Platform COA, manual balanced journals, running ledger. |
| **Executive Reports & Exports** | Implemented (`GAP-FIN-01`) | Period filters, Trial Balance, P&L, Balance Sheet (dynamic Net Income roll-up), Cash Flow, Tenant Revenue; PDF, CSV, and hand-crafted OOXML `.xlsx` (`AdminSpreadsheetExporter`). |
| **Support Triage & Internal Notes** | Implemented | Queue filters (status/priority), operator assignment, public threaded replies + validated attachments, history timeline, **admin-only internal notes** (`isAdmin()`), `AdminLocalNotifier`. |

> **Verified `PlanDefinition` Defaults (`AdminModels.kt`):** `maxBranches = -1`, `crmEnabled = true`, `procurementEnabled = true`, `manufacturingEnabled = false`, `hrPayrollEnabled = false`, `projectsEnabled = false`, `advancedFinanceEnabled = true`, `biAnalyticsEnabled = true`, `automationEnabled = false`. **`LITE` baseline:** `maxCompanies=1`, `maxStaffUsers=1`, `maxItems=100`, `maxMonthlyVouchers=200`, `maxWarehouses=1`, `maxPosRegisters=0`, `monthlyPricePkr=2500`, `monthlyPriceUsd=9`, `trialDays=7`, `maxBranches=1`.

---

## 7. Complete Screens, Navigation & Form Specifications

### 7.1 Pre-Shell Gates (`:app` & `:admin`)
- **`:app` Gate Chain:** `Launch` → `AuthScreen` (Username/Email + Password, Google Sign-In, Recovery dialog, Demo button) → Suspended / Expired Account Lock Screen → `AppLockOverlay` (PIN/Biometric if enabled) → `CompanySetupScreen` (mandatory if 0 active companies) → `NexbookAppShell`.
- **`:admin` Gate Chain:** `Launch` → `AdminAuthScreen` (Google Sign-In + invite claim check / unauthorized notice) → `AdminAppShell`.
- **Deep Links:** `deepLinkTicketId` opens `SupportTicketDetail(ticketId)` (`:app`) or `AdminSupportTicketDetailRoute(ticketId)` (`:admin`) once unlocked.

### 7.2 `:app` Complete Screen-by-Screen Specification (`33` `@Serializable` Routes — `NexbookRoutes.kt`)

#### A. Primary Navigation Tabs (5)
| # | Route | Screen / Entry | Header & Actions | Main Content Sections | Primary Controls & Destinations | Validation / States |
|---|---|---|---|---|---|---|
| 1 | `Home` | Dashboard tab | Brand/Company switcher chip, Sync indicator, Support unread bell, Branch/Date indicator | Hero KPI summary (Sales, Cash/Bank, Receivables, Payables), quick-action launcher grid, recent vouchers feed, low-stock & approval alert banners | Create Voucher, Open POS, Add Party, Add Item, Open ERP Hub, View All Vouchers → `VoucherEditor`, `PosTerminal`, `PartiesList`, `InventoryHome`, `ErpModulesHub`, `SupportTickets` | Shows empty-data onboarding prompts when no transactions exist; offline/sync-pending chip |
| 2 | `Vouchers` | Voucher Register tab | Search bar, Category filter chips (`SALES`, `PURCHASES`, `CASH_AND_BANK`, `JOURNAL`, `INVENTORY`), Status filter (`DRAFT`/`POSTED`/`REVERSED`/`CANCELLED`), Date range chip | Grouped/sorted voucher list cards (number, type badge, date, party, total, status badge, POS indicator) | `+` FAB (Voucher Type picker sheet) → `VoucherEditor(initialType)`; tap row → `VoucherDetail(voucherId)` | Empty state with quick-create CTA; RBAC hides create if lacking `CREATE_VOUCHER` |
| 3 | `Reports` | Reports Hub tab | Search filter, Date range preset selector, Category tabs (`FINANCIAL`, `PARTY`, `SALES_AND_PURCHASE`, `INVENTORY`) | 21 report cards grouped by 4 categories with icon, title, subtitle, quick WhatsApp/PDF badge | Tap report card → `ReportDetail(reportType)`; link → `WhatsAppTemplates` | Filters instantly client-side; respects `VIEW_REPORTS` |
| 4 | `Hub` | Business Hub tab | Company context chip, 4 segmented `HubMainTab` tabs (`PARTIES`, `ITEMS`, `ACCOUNTS`, `MASTERS`) | Parties list + balance summary; Items list + stock/barcode; Accounts COA tree/groups; 10 `MasterSection` tiles | Add/edit dialogs per tab; Party row → `PartyDetail(partyId)`; quick links → `PartiesList`, `InventoryHome`, `AccountsList`, `ErpModulesHub` | Empty states per tab; plan quota warning banner (`maxItems`, etc.); search & filter chips |
| 5 | `More` | More & Tools tab | Active user/plan badge, sync status tile | Grouped cards: **POS & Retail**, **ERP 2.0 Suite**, **Organization & Team**, **Data & Exports**, **Support & System** | Navigates to `PosTerminal`, `PosRegisters`, `ErpModulesHub`, `CompanyProfileConfig`, `CompaniesList`, `TeamAndRoles`, `WhatsAppTemplates`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`, `SecuritySettings`, `PreferencesSettings`, `SupportTickets`, `HelpAndAbout`, `ProductTour`, Sign Out | Hides/badges plan-locked or role-locked modules with clear lock rationale |

#### B. Secondary Destinations (22)
| # | Route | Purpose & Entry | Header & Main Sections | Inputs / Actions / Dialogs | Validation / States / Exits |
|---|---|---|---|---|---|
| 6 | `CompanySetup(companyId?)` | Create or edit company (from gate or `CompaniesList`) | Back arrow, title (`New Company`/`Edit Company`); identity, FY, tax, logo picker (`PickVisualMedia`) | Name, Legal Name, Type, Currency, FY Start/End, Phone (`CountryPhoneField`), Email, Website, Tax ID, Reg No, Address/City/Country, Timezone, Logo; Save button | Enforces `plan.maxCompanies` on create; seeds 10 COA + default Warehouse + POS Register inside `@Transaction` → `Home` or back |
| 7 | `CompaniesList` | Multi-company switcher (from `Home`/`More`) | Back arrow, `+` FAB; list of active/archived companies showing active badge, currency, FY | Tap to switch active company; Edit icon → `CompanySetup(id)`; Archive toggle dialog | Blocks exceeding `maxCompanies`; warns when switching unsaved state |
| 8 | `VoucherEditor(voucherId?, initialType)` | Create/edit voucher (from `Home`, `Vouchers`, `PartyDetail`) | Back arrow, Voucher Type selector, Draft/Post status pill; Header card, Line Items card, Totals card, Notes card | Date/Due Date pickers, Party picker, Source/Target Account, Source/Target Warehouse, Payment Mode, Price List, Line editor modal (Item/Account, Qty, Rate, Discount, Tax%, Batch/Expiry), Reference, Notes, **Save Draft**, **Post** | Blocks date `<= lockedThroughDateIso`; asserts `Dr == Cr` for posted journals; triggers `HIGH_VALUE_VOUCHER` approval rule if configured; back confirmation if dirty |
| 9 | `VoucherDetail(voucherId)` | Read-only voucher view & lifecycle actions | Back arrow, Overflow (Print A4/80mm/58mm, Duplicate, Edit Draft, Reverse, Delete Draft, Share PDF/WhatsApp) | Header summary, line breakdown, tax/discount totals, split payment breakdown, linked Journal Entry (`Dr`/`Cr`), linked Stock Movements, `reprintCount` badge | Reversal creates compensating JE & marks `REVERSED` (requires `REVERSE_VOUCHER`); delete restricted to `DRAFT` (`DELETE_VOUCHER`); `PdfPreviewDialog` |
| 10 | `ReportDetail(reportType)` | Live report viewer & exporter (from `Reports`) | Back arrow, PDF, CSV, WhatsApp share icons; DateRangeFilter chip bar; entity filter (Account/Party/Warehouse/Item) | Summary KPI chips, horizontally scrollable tabular `ReportTable` (`JetBrains Mono`), footer totals | Loading spinner during background `Dispatchers.Default` compute; empty state; `PdfPreviewDialog` (`PORTRAIT`/`LANDSCAPE`/`AUTO`) |
| 11 | `PartiesList` | Standalone Customers/Suppliers directory | Back arrow, Search, filter chips (`ALL`/`CUSTOMER`/`SUPPLIER`/`BOTH`), `+` FAB | Party cards with balance pill (Receivable/Payable/Settled), phone, group badge; Add/Edit modal dialog | E.164 `libphonenumber` check; unique/non-empty name; tap row → `PartyDetail(partyId)` |
| 12 | `PartyDetail(partyId)` | Party profile & sub-ledger | Back arrow, Edit, WhatsApp Statement button, `+` New Voucher | Balance summary hero card, credit limit progress bar, contact/tax info card, filtered vouchers/ledger list | WhatsApp Statement sheet (`PartyStatementPreset`: Ledger / Payment Reminder / Balance Confirmation) + `PdfPreviewDialog` |
| 13 | `InventoryHome` | Inventory & Warehouse workspace | Back arrow, tabs (`Items`, `Warehouses`, `Movements`), Barcode filter button, `+` FAB | Item cards (thumbnail, SKU/barcode, stock on-hand, cost/sale price, low-stock badge); Warehouse cards; immutable movement ledger | Add/Edit Item dialog (with photo picker, `GOODS`/`SERVICE`, batch/serial flags, `FIFO`/`WEIGHTED_AVG`); Stock Adjust/Transfer shortcut → `VoucherEditor` |
| 14 | `AccountsList` | Chart of Accounts manager | Back arrow, `AccountGroup` filter chips, `+` FAB | Grouped account cards (code, name, type/sub-type, system lock icon, live balance) | Prevents deleting `systemAccount == true`; Add/Edit modal (code, name, type, sub-type, group, parent account, opening balance) |
| 15 | `PosTerminal` | Retail POS checkout counter | Back arrow, Active Register & Shift pill, Barcode Scan icon (CameraX + ML Kit), Held Carts badge | Product search/category grid, live cart sheet/pane (qty steppers, line/bill discount, price override, customer picker), **Hold Cart**, **Checkout** | Split-tender checkout dialog (`CASH`/`BANK`/`CARD`/`CREDIT`, change calculation); generates posted `SALES_INVOICE` + thermal PDF preview (`80mm`/`58mm`); RBAC checks `POS_DISCOUNT`, `POS_PRICE_OVERRIDE`, `POS_PARTIAL_PAYMENT`; `CAMERA` runtime permission flow |
| 16 | `PosRegisters` | Register & Shift Z-Report console | Back arrow, `+` Add Register FAB | Register cards, Open/Close Shift dialogs, `CASH_IN` / `CASH_OUT` movement dialog, Shift history list with `expectedCash` vs `actualCashCounted` variance | Enforces `plan.maxPosRegisters` & `MANAGE_REGISTERS`; immutable cash movement log; Z-report PDF export |
| 17 | `WhatsAppTemplates` | Template editor & token inserter | Back arrow, report-type list | Editable title & body per `ReportType` (21 reports), clickable `{token}` chips (`COMMON_TOKENS` + extras), live rendered preview, Reset to Default | Gated by `plan.customWhatsappTemplates` & `MANAGE_WHATSAPP_TEMPLATES`; persists to `whatsapp_templates` |
| 18 | `TeamAndRoles` | Staff RBAC manager | Back arrow, `+` Add Member FAB, plan seat counter | Team member list (name, email, role chip, active switch) + collapsible 6-role × 19-permission reference matrix | Enforces `plan.maxStaffUsers` & `MANAGE_USERS`; cannot remove last Owner |
| 19 | `DocumentsAndImportExport` | Bulk CSV & Document center | Back arrow | Export cards (Parties, Items, Accounts, Vouchers, ERP Records CSV); Import cards via SAF (`OpenDocument`) with preview & duplicate-skip summary | Requires `EXPORT_DOCUMENTS` & `plan.csvImportExport`; RFC-4180 UTF-8 BOM |
| 20 | `BackupAndRestore` | Full-company JSON backup | Back arrow | **Create Backup** (`CreateDocument` SAF, SHA-256 checksum preview) & **Restore Backup** (`OpenDocument` SAF, checksum verification & warning confirmation dialog) | Requires `BACKUP_RESTORE` & `plan.backupRestoreEnabled`; `schemaVersion = 4` (27 collections incl. `erpRecords`); atomic restore re-queues outbox |
| 21 | `AuditHistory` | Immutable audit log viewer | Back arrow, search/entity-type filter | Chronological `audit_events` timeline (actor, action badge, entity type/ID, summary, timestamp) | Read-only; gated by `plan.auditTrailEnabled` |
| 22 | `SecuritySettings` | App Lock & Session security | Back arrow | Enable/disable PIN lock toggle, Change PIN dialog (4–8 digits), Biometric unlock switch (`BiometricManager` availability check), Lock timeout, Session info | Gracefully disables biometric toggle if hardware/enrollment absent |
| 23 | `PreferencesSettings` | App preferences & theme | Back arrow | Theme selector (`SYSTEM`/`LIGHT`/`DARK`), default receipt format (`A4`/`80mm`/`58mm`), date/currency display notes, reset tour button | Persisted immediately in DataStore |
| 24 | `SupportTickets` | Tenant Support Desk queue | Back arrow, `+` New Ticket FAB, Status/Category filter chips | Ticket cards (`TKT-XXXXXX`, subject, category, priority, status badge, unread dot, latest message preview, attachment count) | Empty state with Create Ticket CTA; tap → `SupportTicketDetail(ticketId)` |
| 25 | `SupportTicketDetail(ticketId)` | Threaded ticket chat & history | Back arrow, ticket status chip, Close/Reopen menu | Header summary + metadata card, timeline tabs (`Chat`, `History`), attachment picker (`PickVisualMedia`/`OpenDocument`, max 5, `<= 2MB`), message composer + send button | `SupportAttachmentValidator` (MIME + magic bytes + SHA-256); updates `readByBusinessAtEpochMs` & clears unread badge; `RETRY` on failed message delivery |
| 26 | `HelpAndAbout` | Help center & app version | Back arrow | Quick guides, support shortcut → `SupportTickets`, app build/schema info *(stale v1.0 / Room v3 copy tracked in `GAP-UX-01`)* | Read-only informational screen |
| 27 | `ProductTour` | Guided feature walkthrough | Skip/Close button, step pager dots | Multi-slide onboarding tour highlighting Accounting, POS, ERP 2.0, Reports, Sync | Hardcoded `TourPalette` flagged in `GAP-UX-01`; exits cleanly to `Home`/`More` |

#### C. MAXBOOK 2.0 Modular ERP Workspaces (6)
| # | Route | Workspace | Main Tabs / Sections | Records & Actions | Gating |
|---|---|---|---|---|---|
| 28 | `ErpModulesHub` | Central ERP 2.0 launcher | Industry profile banner, 12 module entitlement cards showing Active / Plan-Locked / Role-Locked / Disabled badges, quick nav tiles | Toggle/configure → `CompanyProfileConfig`; open workspaces → `ErpFinance`, `ErpSalesProcurement`, `ErpOperations`, `ErpAutomationBi` | `ErpEntitlementEvaluator` |
| 29 | `CompanyProfileConfig` | Industry profile & module toggles | 16 `IndustryProfileId` selector cards, recommended module preview, 12 module switches (dependencies enforced), accounting basis (`ACCRUAL`/`CASH`), fiscal period lock date picker | Apply Profile button, Save Configuration (`COMPANY_CONFIG` record) | `MANAGE_COMPANY` + plan flags |
| 30 | `ErpFinance` | Finance+ & Multi-Currency | Tabs: `Branches`, `Cost Centers`, `Budgets`, `Fixed Assets`, `Recurring`, `Loans`, `FX Rates`, `Period Lock` | CRUD dialogs for `BRANCH`, `COST_CENTER`, `BUDGET` (vs actuals), `FIXED_ASSET` (Straight-Line / Declining Balance schedule), `RECURRING_RULE`, `LOAN`, `EXCHANGE_RATE` (explicit-only FX) | `ADVANCED_FINANCE` / `MULTI_CURRENCY` |
| 31 | `ErpSalesProcurement` | CRM & Procurement/RFQ | Tabs: `CRM Pipeline`, `Requisitions`, `RFQ Quotes` | Weighted pipeline summary by `CrmStage` (`LEAD`/`QUALIFIED`/`PROPOSAL`/`NEGOTIATION`/`WON`/`LOST`), CRUD for `CRM_LEAD`, `PURCHASE_REQUISITION` (status workflow), `RFQ_QUOTE` (side-by-side comparison & winner select) | `CRM_PIPELINE` / `PROCUREMENT_RFQ` |
| 32 | `ErpOperations` | Manufacturing, Projects & HR | Tabs: `BOMs`, `Production Orders`, `MRP Shortfall`, `Projects`, `Timesheets`, `Employees`, `Leave`, `Payroll Runs` | CRUD for `BOM` (component lines), `PRODUCTION_ORDER` + live stock shortfall calculator, `PROJECT` margin cards, billable `TIMESHEET`, `EMPLOYEE`, `LEAVE_REQUEST`, `PAYROLL_RUN` *(manual worksheet disclaimer)* | `MANUFACTURING_BOM` / `PROJECTS_SERVICES` / `HR_PAYROLL` |
| 33 | `ErpAutomationBi` | Approvals, Rules & BI Q&A | Tabs: `Workflows`, `Approvals`, `Executive BI`, `Local Q&A` | CRUD for `WORKFLOW_RULE` (manual run + runCount), approve/reject `APPROVAL_REQUEST`, financial ratios, AR/AP aging, reorder suggestions, deterministic local factual Q&A prompt chips *(zero LLM calls)* | `AUTOMATION_APPROVALS` / `BI_INSIGHTS` |

### 7.3 `:admin` Complete Screen-by-Screen Specification (`12` `@Serializable` Routes — `AdminAppShell.kt`)

#### A. Primary Navigation Tabs (5)
| # | Route | Header & Content | Key Actions & Destinations |
|---|---|---|---|
| 1 | `AdminOverviewRoute` | Hero KPI cards (Total Tenants, Active, Suspended, Expiring Soon, Mixed-FX MRR note `GAP-FIN-01`, Open Tickets, Unsynced Outbox), recent subscription activity, quick shortcuts | Provision Tenant (`BusinessUsersRoute` + create signal), Open Support (`AdminSupportTicketsRoute`), Open Ops (`PlatformOpsRoute`), Plans (`PlansDesignerRoute`) |
| 2 | `BusinessUsersRoute` | Search, status/plan filter chips, `+` FAB; tenant cards (business name, username, `biz_*` UID, plan badge, status pill, expiry countdown) | Provision Tenant modal, Edit/Assign Plan, Renew (`durationDays`), Suspend/Reactivate, Reset Password, Delete, View History (`SubscriptionHistoryRoute`) |
| 3 | `AdminBillingRoute` | Sub-tabs: `Invoices`, `Payments`, `Counterparties`, `Tax Rates`; `+` FAB | Create/Issue/Cancel Invoice (`SUB`/`INV`/`BILL`/`REN`), Record Payment (`RECEIPT_IN`/`PAYMENT_OUT`), manage Counterparties & Tax Rates, export PDF receipt/invoice |
| 4 | `AdminAccountingRoute` | Sub-tabs: `Chart of Accounts`, `Journal Entries`, `General Ledger`; `+` FAB | Add custom COA account, post manual balanced Journal Entry (`Dr == Cr`), reverse entry, inspect running balance |
| 5 | `AdminMoreHubRoute` | Admin identity banner, Sync status card, navigation cards | `PlansDesignerRoute`, `AdminReportsRoute`, `SubscriptionHistoryRoute`, `AdminSupportTicketsRoute`, `PlatformOpsRoute`, `AdminSettingsRoute`, Sign Out |

#### B. Secondary Destinations (7)
| # | Route | Purpose & Controls |
|---|---|---|
| 6 | `PlansDesignerRoute` | List of system (`LITE`/`PRO`/`MAX`, protected delete) and custom plans; `+` New Plan FAB (`GAP-ADM-01` defaults); Create/Edit form with billing cycle, duration, currency, price, trial days, 6+1 quotas, 7+8 module flags; `PlanLivePreviewDialog` |
| 7 | `AdminReportsRoute` | Period filter chips; 5 executive reports (Trial Balance, P&L, Balance Sheet, Cash Flow, Tenant Revenue); export **PDF** (`AdminDocumentGenerator`), **CSV**, and **OOXML `.xlsx`** (`AdminSpreadsheetExporter`) |
| 8 | `SubscriptionHistoryRoute` | Immutable audit list of tenant creations, renewals, upgrades, downgrades, suspensions, and password resets; filter by tenant/action |
| 9 | `AdminSettingsRoute` | Theme mode (`SYSTEM`/`LIGHT`/`DARK`), Active `platformAdmins` list, `platformAdminInvites` invite/revoke manager, DB/cache diagnostics, Sign Out |
| 10 | `AdminSupportTicketsRoute` | Search, Status/Priority/Unread filters; queue of all tenant tickets with unread badge, SLA/last-activity timestamp → `AdminSupportTicketDetailRoute(ticketId)` |
| 11 | `AdminSupportTicketDetailRoute(ticketId)` | Status & Priority selectors, Assign Operator dropdown, tabs: `Public Chat` (replies + validated attachments via `AdminSupportAttachmentManager`), `Internal Notes` (admin-only), `History` timeline |
| 12 | `PlatformOpsRoute` | Live tenant stats, **Sync Outbox Queue** (status counts, error display, Retry button), **ERP 2.0 Entitlement Matrix** across all plans, external integration readiness list (honest *Not Connected* indicators for webhooks/payment gateways/FCM servers) |

### 7.4 Exhaustive Field-by-Field Form Specifications
| Form | Field | Type / Input | Required | Default | Validation / Constraint / Persistence |
|---|---|---|---|---|---|
| **Tenant Sign-In** (`AuthScreen`) | `identifier` | Text (Email/Username) | ✅ | `""` | Matches `^[a-z0-9_-]{3,40}$` OR valid email regex; SHA-256 email index lookup |
| | `password` | Masked password | ✅ | `""` | `>= 6` chars; verified against `pbkdf2$<salt>$<hash>`; blocks `SUSPENDED` / expired |
| **Company Setup** (`CompanySetupScreen`) | `name`, `legalName` | Text | `name` ✅ | `""` | Non-blank; `maxCompanies` quota on create |
| | `businessType`, `country`, `city`, `timezone` | Text / Picker | Opt | Locale | Free text / selectable |
| | `currencyCode` | Dropdown | ✅ | `"PKR"` | ISO 4217 code (3 chars) |
| | `fyStartDate`, `fyEndDate` | DatePicker (`ISO`) | ✅ | Current FY | `fyEndDate >= fyStartDate` |
| | `phoneE164`, `email`, `website`, `taxId`, `registrationNo`, `address` | Phone/Email/URL/Text | Opt | `""` | `libphonenumber` E.164 normalization |
| | `logoBase64` | Photo Picker | Opt | `""` | Compressed base64; zero storage permission |
| **Voucher Editor** (`VoucherEditorScreen`) | `voucherType` | Selector (12 enums) | ✅ | `SALES_INVOICE` | Determines posting rules & prefix |
| | `dateIso`, `dueDateIso` | DatePicker | ✅ (`date`) | Today | Rejects `dateIso <= lockedThroughDateIso` |
| | `partyId`, `accountId`, `targetAccountId`, `warehouseId`, `targetWarehouseId` | Pickers | Per type | Default WH/Acct | Required for AR/AP, transfers, stock moves |
| | `paymentModeId`, `priceListId`, `referenceNo`, `notes` | Picker / Text | Opt | `""` | Attached to voucher header |
| | Line: `itemId`/`accountId`, `description`, `quantity`, `unitPrice`, `discountAmount`, `taxRatePercent`, `batchCode`, `expiryIso` | Modal line row | `>=1` line | `qty=1` | `BigDecimal` math; `Dr == Cr` for posted entries |
| **POS Checkout & Shift** (`PosScreens`) | `registerId`, `openingFloat`, `actualCashCounted`, `movementType` (`CASH_IN`/`CASH_OUT`), `amount`, `reason` | Picker / Decimal / Text | ✅ per dialog | `0.00` | `expectedCash = openingFloat + cashSales + cashIn - cashOut - cashRefunds` |
| | Cart: `itemId`, `qty`, `unitPrice`, `lineDiscount`, `invoiceDiscount`, `partyId`, `splits[]` (`CASH`/`BANK`/`CARD`/`CREDIT`) | Cart + tender rows | Non-empty cart | 100% Cash | Checks `POS_DISCOUNT`/`POS_PRICE_OVERRIDE`/`POS_PARTIAL_PAYMENT`; *(credit-limit & negative-stock guards noted in `GAP-POS-01`)* |
| **Party Form** (`PartiesList` / `Hub`) | `name`, `type` (`CUSTOMER`/`SUPPLIER`/`BOTH`), `groupId`, `contactPerson`, `phoneE164`, `whatsappE164`, `email`, `taxId`, `address`, `shippingAddress`, `city`, `state`, `country`, `creditLimit`, `paymentTermsDays`, `openingBalance`, `openingBalanceReceivable`, `notes` | Text / Enum / Decimal / Phone | `name` ✅ | `CUSTOMER`, `0.00`, `30` days | E.164 normalization via `libphonenumber` |
| **Item Form** (`InventoryHome` / `Hub`) | `name`, `itemType` (`GOODS`/`SERVICE`), `sku`, `itemCode`, `barcode`, `category`, `subcategory`, `brandId`, `unit`, `salePrice`, `wholesalePrice`, `costPrice`, `taxRatePercent`, `discountPercent`, `openingQty`, `reorderPoint`, `minStockLevel`, `maxStockLevel`, `valuationMethod` (`WEIGHTED_AVG`/`FIFO`), `trackBatch`, `imeiSupported`, `defaultWarehouseId`, `imageBase64`, `description` | Text / Enum / Decimal / Switches / Photo | `name` ✅ | `GOODS`, `WEIGHTED_AVG` | Barcode index `(companyId, barcode)`; zero-perm Photo Picker |
| **Warehouse Form** | `name`, `code`, `address`, `defaultWarehouse`, `active` | Text / Switch | `name` ✅ | `false` | Plan quota `maxWarehouses` checked |
| **Account Form** | `code`, `name`, `type`, `subType`, `accountGroup`, `parentAccountId`, `openingBalance`, `archived` | Text / Enum / Decimal | `code`, `name` ✅ | `ASSETS`, `0.00` | Unique code per company; `systemAccount` locked |
| **Team Member Form** | `displayName`, `email`, `role` (6 `UserRole`s), `active` | Text / Dropdown / Switch | `displayName`, `email` ✅ | `VIEWER`, `true` | Enforces `plan.maxStaffUsers` |
| **Support Ticket Form** (`SupportScreens`) | `category` (6 enums), `priority` (`LOW`/`MEDIUM`/`HIGH`/`URGENT`), `subject`, `description`, `attachments[]` | Dropdowns / Text / Picker | All except files | `MEDIUM` | `subject` 3–200 chars; `description` 5–5000 chars; `<= 5` files, `<= 2MB`, MIME + magic-byte check |
| **Company ERP Profile** (`CompanyProfileConfig`) | `industryProfile` (16), `enabledModules` (12), `accountingBasis` (`ACCRUAL`/`CASH`), `lockedThroughDateIso`, `activeBranchId`, `notes` | Selectors / Switches / Date | Profile ✅ | `GENERAL_TRADING`, `ACCRUAL` | Core modules forced ON; dependency auto-check |
| **Provision Tenant** (`BusinessUsersScreen`) | `username`, `displayName`, `businessName`, `contactEmail`, `contactPhone`, `planId`, `status` (`ACTIVE`/`SUSPENDED`), `expiresAtEpochMs`, `password`, `notes` | Text / Phone / Dropdown / Date | `username`, `displayName`, `businessName`, `planId`, `password` | `ACTIVE`, plan `durationDays` | `^[a-z0-9_-]{3,40}$`; generates `biz_<16-hex>` + PBKDF2 hash; writes 4 Firestore docs |
| **Plan Designer** (`PlansDesignerScreen`) | `id`, `tier`, `name`, `tagline`, `billingCycle`, `durationDays`, `currencyCode`, `priceAmount`, `trialDays`, `monthlyPricePkr`, `monthlyPriceUsd`, 6+1 quotas (`-1`=Unlimited), 7 core flags, 8 ERP 2.0 toggles, `active`, `sortOrder` | Text / Pickers / Ints / Switches | Valid `id` `^[A-Z0-9_]{2,32}$` | `MONTHLY`, `30d`, `PKR` | Non-negative prices; `LITE`/`PRO`/`MAX` cannot be deleted |
| **Admin Invoice** (`AdminBillingRoute`) | `docType` (`SUB`/`INV`/`BILL`/`REN`), `counterpartyId`, `tenantUid`, `planId`, `issueDateIso`, `dueDateIso`, `currencyCode`, `lines[]`, `discountAmount`, `status`, `notes` | Pickers / Lines / Decimal | Counterparty, `>=1` line | `DRAFT` | Auto-posts Dr `1100` / Cr `4010`/`4020` + Cr `2100` on Issue |
| **Admin Payment** (`AdminBillingRoute`) | `direction` (`RECEIPT_IN`/`PAYMENT_OUT`), `counterpartyId`, `invoiceId`, `paymentDateIso`, `methodAccountId`, `currencyCode`, `amount`, `referenceNo`, `notes` | Pickers / Decimal / Text | Amount `> 0`, Method | `RECEIPT_IN` | Auto-posts Dr Cash/Bank / Cr `1100` (or vice versa) & updates `invoice.paidAmount` |
| **Admin Journal** (`AdminAccountingRoute`) | `entryDateIso`, `memo`, `lines[]` (`accountId`, `debit`, `credit`, `memo`) | Date / Text / Rows | `>=2` lines | Balanced | Strict `totalDebit == totalCredit` |
| **Co-Admin Invite** (`AdminSettingsRoute`) | `email`, `displayName`, `roleLabel`, `active` | Text / Switch | Valid `email`, `roleLabel` | `true` | Stored at `platformAdminInvites/{emailLower}` |

### 7.5 Navigation Architecture Diagram
```mermaid
flowchart LR
    subgraph App[":app — MAXBOOK (33 Routes)"]
        A0["Launch"] --> A1["AuthScreen / Demo"] --> A2["Status + AppLock + CompanySetup"]
        A2 --> AS["NexbookAppShell\n(Pill Bar <600dp / Rail >=600dp)"]
        AS --> T1["Home / Vouchers / Reports / Hub / More"]
        T1 --> E1["POS / Inventory / Parties / Accounts / Support / Backups"]
        T1 --> E2["ERP 2.0 (Hub, Profile, Finance+, CRM/RFQ, Ops, BI)"]
    end
    subgraph Admin[":admin — MAXBOOK CONSOLE (12 Routes)"]
        C0["Launch"] --> C1["AdminAuthScreen (Google)"] --> CS["AdminAppShell\n(Bar <700dp / Rail >=700dp)"]
        CS --> CT["Overview / Tenants / Billing / Accounts / More"]
        CT --> CR["Plans / Reports / History / Settings / Support / Ops"]
    end
```

---

## 8. UI/UX Design & Experience Requirements

- **Material 3 + Edge-to-Edge:** Both activities call `enableEdgeToEdge()`, apply `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)`, and use `android:windowSoftInputMode="adjustResize"`.
- **Responsive Canonical Layouts:**
  - `:app` uses floating crimson pill bottom bar (`< 600.dp`) and persistent `NavigationRail` (`>= 600.dp`), centered `widthIn(max = 1080.dp)`.
  - `:admin` uses `NavigationBar` (`< 700.dp`) and `NavigationRail` (`>= 700.dp`), centered `widthIn(max = 900.dp)`.
- **Theme Support:** `SYSTEM`, `LIGHT`, and `DARK` modes persisted in DataStore.
- **Accessibility & Testability:** `>= 48.dp` interactive touch targets (`minimumInteractiveComponentSize()` / `heightIn(min = 48.dp)`), meaningful `contentDescription` on icons/images, `Modifier.testTag("snake_case_id")` on primary controls. *(Known polish items in `GAP-UX-01`: hardcoded `TourPalette` in `ProductTourScreen.kt`, hardcoded English UI strings outside `strings.xml`, stale `ManagementScreens.kt:864,872` text, and sub-48dp targets in `HubDirectoryTabs.kt`/`AdminOverviewScreen.kt`.)*

---

## 9. Technical Architecture

| Layer | Verified Implemented Stack | Notes / Evolution |
|---|---|---|
| **Language & UI** | Kotlin `2.4.21`, Jetpack Compose (BOM `2024.09.00`), Material 3 | 100% Compose UI |
| **Architecture** | 4-layer Offline-First MVVM (`UI → ViewModel → Domain → Repository/Room/Firestore`) | Splitting monolithic `NexbookViewModel`/`NexbookRepository` tracked in `GAP-ARCH-01` |
| **DI** | **Manual Constructor Injection** in `NexbookApp` / `AdminApp` | Zero Hilt overhead |
| **Async & State** | Kotlin Coroutines `1.10.2`, `Flow`, `StateFlow`, `collectAsStateWithLifecycle()` | Full reactive streams |
| **Local DB & Prefs** | Room `2.7.0` (`ksp`), DataStore Preferences `1.1.7` | Exported schemas enabled |
| **Background Work** | WorkManager `2.10.0` (15m periodic + expedited one-time) | Network-constrained sync |
| **Navigation & Serialization** | Navigation Compose `2.8.9` (`@Serializable` keys), Kotlinx Serialization `1.8.1` | Type-safe routing |
| **Cloud / Auth** | Firebase Firestore + Auth + Storage (BOM `35.1.0`), Credential Manager `1.5.0`, GoogleID `1.1.1` | Retrofit/OkHttp/Moshi commented out in `app/build.gradle.kts` |
| **Hardware & Media** | Coil `2.7.0`, CameraX `1.5.0`, ML Kit Barcode `17.3.0`, Biometric `1.1.0`, `libphonenumber 8.13.52` | Zero broad storage permissions |
| **Testing** | JUnit `4.13.2`, Coroutines Test `1.10.2`, Robolectric `4.16.1`, Compose UI Test | Fakes + Robolectric JVM |

---

## 10. Database, Cloud & Security Rules Architecture

### 10.1 `:app` Room Database (`NexbookDatabase`, `version = 7`, **34 Entities**)
- **Files:** `nexbook_business.db` (live) and `nexbook_demo.db` (isolated sandbox).
- **Migrations:** `MIGRATION_1_2` → `2_3` → `3_4` → `4_5` → `5_6` → `6_7` (explicit migrations; no `fallbackToDestructiveMigration()`):
  - `1→2`: Added company logo/website, item image, voucher POS columns + `pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`, `whatsapp_templates`.
  - `2→3`: Added `accountGroup`/`parentAccountId`, party CRM/shipping fields, item type/brand/serial/wholesale fields, voucher paymentMode/priceList + **9 business master tables**.
  - `3→4`: Added `cached_business_users`, `cached_subscription_plans`.
  - `4→5`: Added billing cycle/duration/currency/price/trial/isSystemPlan/isActive to `cached_subscription_plans`.
  - `5→6`: Added `support_tickets`, `support_messages`, `support_history`, `support_notifications`.
  - `6→7`: Added `maxBranches` + 8 ERP 2.0 feature flags to `cached_subscription_plans` + `erp_records`.
- **Archived Schema JSONs (`app/schemas/.../NexbookDatabase/`):** `2.json`, `4.json`, `6.json`, `7.json` (`1.json`, `3.json`, `5.json` missing — `GAP-DB-01`).

#### Complete Column, PK, FK & Index Specification — All 34 `:app` Tables (`RoomEntities.kt`)

| # | Table Name | PK | FK (`ON DELETE`) | Indices | Columns (`name: Type`) |
|---|---|---|---|---|---|
| 1 | `companies` | `id` | — | `(userId)` | `id:TEXT`, `userId:TEXT`, `name:TEXT`, `legalName:TEXT`, `businessType:TEXT`, `taxId:TEXT`, `registrationNo:TEXT`, `phoneE164:TEXT`, `email:TEXT`, `website:TEXT`, `address:TEXT`, `city:TEXT`, `country:TEXT`, `currencyCode:TEXT`, `timezone:TEXT`, `fyStartDate:TEXT`, `fyEndDate:TEXT`, `logoBase64:TEXT`, `archived:BOOL`, `createdAtEpochMs:LONG`, `updatedAtEpochMs:LONG` |
| 2 | `accounts` | `id` | — | `(userId, companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `code:TEXT`, `name:TEXT`, `type:TEXT`, `subType:TEXT`, `openingBalance:TEXT`, `systemAccount:BOOL`, `archived:BOOL`, `updatedAtEpochMs:LONG`, `accountGroup:TEXT`, `parentAccountId:TEXT` |
| 3 | `parties` | `id` | — | `(userId, companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `type:TEXT`, `phoneE164:TEXT`, `email:TEXT`, `address:TEXT`, `city:TEXT`, `taxId:TEXT`, `creditLimit:TEXT`, `paymentTermsDays:INT`, `openingBalance:TEXT`, `openingBalanceReceivable:BOOL`, `notes:TEXT`, `archived:BOOL`, `updatedAtEpochMs:LONG`, `groupId:TEXT`, `contactPerson:TEXT`, `whatsappE164:TEXT`, `shippingAddress:TEXT`, `state:TEXT`, `country:TEXT` |
| 4 | `warehouses` | `id` | — | `(userId, companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `code:TEXT`, `address:TEXT`, `defaultWarehouse:BOOL`, `archived:BOOL`, `updatedAtEpochMs:LONG` |
| 5 | `items` | `id` | — | `(userId, companyId)`, `(companyId, barcode)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `sku:TEXT`, `barcode:TEXT`, `name:TEXT`, `category:TEXT`, `unit:TEXT`, `salePrice:TEXT`, `costPrice:TEXT`, `taxRatePercent:TEXT`, `reorderPoint:TEXT`, `openingQty:TEXT`, `valuationMethod:TEXT`, `trackBatch:BOOL`, `defaultWarehouseId:TEXT`, `imageBase64:TEXT`, `archived:BOOL`, `updatedAtEpochMs:LONG`, `itemType:TEXT`, `itemCode:TEXT`, `subcategory:TEXT`, `brandId:TEXT`, `brandName:TEXT`, `wholesalePrice:TEXT`, `discountPercent:TEXT`, `minStockLevel:TEXT`, `maxStockLevel:TEXT`, `serialNumbersJson:TEXT`, `imeiSupported:BOOL`, `description:TEXT` |
| 6 | `vouchers` | `id` | — | `(userId, companyId)`, `(companyId, dateIso)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `voucherNumber:TEXT`, `voucherType:TEXT`, `status:TEXT`, `dateIso:TEXT`, `dueDateIso:TEXT`, `partyId:TEXT`, `accountId:TEXT`, `targetAccountId:TEXT`, `warehouseId:TEXT`, `targetWarehouseId:TEXT`, `subtotalAmount:TEXT`, `discountAmount:TEXT`, `taxAmount:TEXT`, `totalAmount:TEXT`, `notes:TEXT`, `referenceNo:TEXT`, `posTransaction:BOOL`, `registerId:TEXT`, `shiftId:TEXT`, `cashierName:TEXT`, `paymentBreakdownJson:TEXT`, `paidAmount:TEXT`, `changeAmount:TEXT`, `invoiceDiscountAmount:TEXT`, `returnSourceVoucherId:TEXT`, `reprintCount:INT`, `createdByUid:TEXT`, `createdAtEpochMs:LONG`, `updatedAtEpochMs:LONG`, `paymentModeId:TEXT`, `priceListId:TEXT` |
| 7 | `voucher_lines` | `id` | — | `(userId, companyId)`, `(voucherId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `voucherId:TEXT`, `lineIndex:INT`, `itemId:TEXT`, `accountId:TEXT`, `description:TEXT`, `quantity:TEXT`, `unitPrice:TEXT`, `discountAmount:TEXT`, `taxRatePercent:TEXT`, `taxAmount:TEXT`, `lineTotal:TEXT`, `debitAmount:TEXT`, `creditAmount:TEXT`, `batchCode:TEXT`, `expiryIso:TEXT` |
| 8 | `journal_entries` | `id` | — | `(userId, companyId)`, `(voucherId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `voucherId:TEXT`, `voucherNumber:TEXT`, `voucherType:TEXT`, `dateIso:TEXT`, `description:TEXT`, `reversed:BOOL`, `createdAtEpochMs:LONG` |
| 9 | `journal_lines` | `id` | — | `(userId, companyId)`, `(accountId)`, `(voucherId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `journalEntryId:TEXT`, `voucherId:TEXT`, `accountId:TEXT`, `partyId:TEXT`, `dateIso:TEXT`, `debitAmount:TEXT`, `creditAmount:TEXT`, `memo:TEXT` |
| 10 | `stock_movements` | `id` | — | `(userId, companyId)`, `(itemId)`, `(voucherId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `voucherId:TEXT`, `voucherNumber:TEXT`, `itemId:TEXT`, `warehouseId:TEXT`, `dateIso:TEXT`, `movementType:TEXT`, `quantityDelta:TEXT`, `unitCost:TEXT`, `totalValue:TEXT`, `batchCode:TEXT`, `expiryIso:TEXT`, `createdAtEpochMs:LONG` |
| 11 | `team_members` | `id` | — | `(userId, companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `displayName:TEXT`, `email:TEXT`, `role:TEXT`, `active:BOOL`, `invitedAtEpochMs:LONG` |
| 12 | `audit_events` | `id` | — | `(userId, companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `actorUid:TEXT`, `actorName:TEXT`, `action:TEXT`, `entityType:TEXT`, `entityId:TEXT`, `summary:TEXT`, `createdAtEpochMs:LONG` |
| 13 | `sync_operations` | `id` | — | `(userId, status)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `collectionName:TEXT`, `documentId:TEXT`, `operation:TEXT`, `payloadJson:TEXT`, `status:TEXT`, `retryCount:INT`, `lastError:TEXT`, `createdAtEpochMs:LONG` |
| 14 | `pos_registers` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `code:TEXT`, `warehouseId:TEXT`, `cashAccountId:TEXT`, `bankAccountId:TEXT`, `receiptHeader:TEXT`, `receiptFooter:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 15 | `pos_shifts` | `id` | `registerId → pos_registers.id (CASCADE)` | `(userId, companyId)`, `(registerId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `registerId:TEXT`, `cashierUid:TEXT`, `cashierName:TEXT`, `status:TEXT`, `openedAtEpochMs:LONG`, `closedAtEpochMs:LONG`, `openingFloat:TEXT`, `cashSalesTotal:TEXT`, `bankSalesTotal:TEXT`, `cardSalesTotal:TEXT`, `creditSalesTotal:TEXT`, `cashRefundsTotal:TEXT`, `cashInTotal:TEXT`, `cashOutTotal:TEXT`, `expectedCash:TEXT`, `actualCashCounted:TEXT`, `cashVariance:TEXT`, `notes:TEXT`, `updatedAtEpochMs:LONG` |
| 16 | `register_cash_movements` | `id` | `shiftId → pos_shifts.id (CASCADE)` | `(userId, companyId)`, `(shiftId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `registerId:TEXT`, `shiftId:TEXT`, `movementType:TEXT`, `amount:TEXT`, `reason:TEXT`, `createdByName:TEXT`, `createdAtEpochMs:LONG` |
| 17 | `suspended_carts` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `registerId:TEXT`, `label:TEXT`, `partyId:TEXT`, `itemsJson:TEXT`, `invoiceDiscount:TEXT`, `notes:TEXT`, `createdAtEpochMs:LONG` |
| 18 | `whatsapp_templates` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `reportType:TEXT`, `title:TEXT`, `templateBody:TEXT`, `custom:BOOL`, `updatedAtEpochMs:LONG` |
| 19 | `party_groups` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `description:TEXT`, `defaultDiscountPercent:TEXT`, `defaultCreditLimit:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 20 | `item_categories` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `parentCategoryId:TEXT`, `parentCategoryName:TEXT`, `description:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 21 | `units_of_measure` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `symbol:TEXT`, `baseUnitId:TEXT`, `conversionFactor:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 22 | `brands` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `manufacturer:TEXT`, `description:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 23 | `tax_rates` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `code:TEXT`, `ratePercent:TEXT`, `taxType:TEXT`, `inclusive:BOOL`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 24 | `price_lists` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `code:TEXT`, `currencyCode:TEXT`, `adjustmentType:TEXT`, `percentageAdjustment:TEXT`, `itemOverridesJson:TEXT`, `description:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 25 | `payment_modes` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `name:TEXT`, `modeType:TEXT`, `linkedAccountId:TEXT`, `instructions:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 26 | `voucher_series` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `voucherType:TEXT`, `name:TEXT`, `prefix:TEXT`, `nextNumber:INT`, `paddingLength:INT`, `suffix:TEXT`, `resetPolicy:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 27 | `regional_locations` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `countryName:TEXT`, `countryCode:TEXT`, `stateName:TEXT`, `stateCode:TEXT`, `currencyCode:TEXT`, `taxRegionCode:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 28 | `cached_business_users` | `id` | — | — | `id:TEXT`, `username:TEXT`, `displayName:TEXT`, `businessName:TEXT`, `contactEmail:TEXT`, `tenantUid:TEXT`, `planId:TEXT`, `status:TEXT`, `passwordSalt:TEXT`, `passwordHash:TEXT`, `expiresAtEpochMs:LONG`, `updatedAtEpochMs:LONG` |
| 29 | `cached_subscription_plans` | `id` | — | — | `id:TEXT`, `tier:TEXT`, `name:TEXT`, `tagline:TEXT`, `monthlyPricePkr:INT`, `monthlyPriceUsd:INT`, `maxCompanies:INT`, `maxStaffUsers:INT`, `maxItems:INT`, `maxMonthlyVouchers:INT`, `maxWarehouses:INT`, `maxPosRegisters:INT`, `posEnabled:BOOL`, `thermalPrintingEnabled:BOOL`, `customWhatsappTemplates:BOOL`, `csvImportExport:BOOL`, `backupRestoreEnabled:BOOL`, `auditTrailEnabled:BOOL`, `multiBranchSync:BOOL`, `updatedAtEpochMs:LONG`, `billingCycle:TEXT`, `durationDays:INT`, `currencyCode:TEXT`, `priceAmount:INT`, `trialDays:INT`, `isSystemPlan:BOOL`, `isActive:BOOL`, `maxBranches:INT`, `crmEnabled:BOOL`, `procurementEnabled:BOOL`, `manufacturingEnabled:BOOL`, `hrPayrollEnabled:BOOL`, `projectsEnabled:BOOL`, `advancedFinanceEnabled:BOOL`, `biAnalyticsEnabled:BOOL`, `automationEnabled:BOOL` |
| 30 | `support_tickets` | `id` | — | `(tenantUid)`, `(lastActivityAtEpochMs)` | `id:TEXT`, `ticketNumber:TEXT`, `tenantUid:TEXT`, `businessName:TEXT`, `username:TEXT`, `submitterName:TEXT`, `submitterEmail:TEXT`, `companyId:TEXT`, `companyName:TEXT`, `category:TEXT`, `priority:TEXT`, `status:TEXT`, `subject:TEXT`, `description:TEXT`, `assignedAdminUid:TEXT`, `assignedAdminEmail:TEXT`, `assignedAdminName:TEXT`, `createdAtEpochMs:LONG`, `updatedAtEpochMs:LONG`, `lastActivityAtEpochMs:LONG`, `latestMessagePreview:TEXT`, `latestMessageSenderRole:TEXT`, `unreadByBusinessCount:INT`, `unreadByAdminCount:INT`, `attachmentCount:INT`, `attachmentsJson:TEXT` |
| 31 | `support_messages` | `id` | `ticketId → support_tickets.id (CASCADE)` | `(ticketId, createdAtEpochMs)`, `(tenantUid)` | `id:TEXT`, `ticketId:TEXT`, `tenantUid:TEXT`, `senderUid:TEXT`, `senderName:TEXT`, `senderRole:TEXT`, `body:TEXT`, `attachmentsJson:TEXT`, `createdAtEpochMs:LONG`, `deliveryState:TEXT`, `readByBusinessAtEpochMs:LONG`, `readByAdminAtEpochMs:LONG`, `errorMessage:TEXT` |
| 32 | `support_history` | `id` | `ticketId → support_tickets.id (CASCADE)` | `(ticketId, createdAtEpochMs)`, `(tenantUid)` | `id:TEXT`, `ticketId:TEXT`, `tenantUid:TEXT`, `actorUid:TEXT`, `actorName:TEXT`, `actorRole:TEXT`, `eventType:TEXT`, `fromValue:TEXT`, `toValue:TEXT`, `summary:TEXT`, `createdAtEpochMs:LONG` |
| 33 | `support_notifications` | `id` | — | `(recipientUid, createdAtEpochMs)`, `(ticketId)` | `id:TEXT`, `recipientUid:TEXT`, `ticketId:TEXT`, `ticketNumber:TEXT`, `subject:TEXT`, `eventType:TEXT`, `messagePreview:TEXT`, `ticketStatus:TEXT`, `createdAtEpochMs:LONG`, `isRead:BOOL`, `readAtEpochMs:LONG` |
| 34 | `erp_records` | `id` | `companyId → companies.id (CASCADE)` | `(userId, companyId, recordKind)`, `(companyId)` | `id:TEXT`, `userId:TEXT`, `companyId:TEXT`, `branchId:TEXT`, `recordKind:TEXT`, `title:TEXT`, `code:TEXT`, `status:TEXT`, `payloadJson:TEXT`, `updatedAtEpochMs:LONG` |

> **20 `ErpRecordKind` JSON Payload Schemas (`erp_records.payloadJson`):** `COMPANY_CONFIG` (`industryProfile`, `enabledModules`, `lockedThroughDateIso`, `accountingBasis`, `activeBranchId`), `BRANCH`, `COST_CENTER`, `BUDGET` (`accountId`, `periodLabel`, `startDateIso`, `endDateIso`, `budgetAmount`), `FIXED_ASSET` (`purchaseCost`, `salvageValue`, `usefulLifeMonths`, `method`, `annualDecliningRatePercent`), `RECURRING_RULE`, `LOAN`, `EXCHANGE_RATE` (`fromCurrency`, `toCurrency`, `rate`), `CRM_LEAD` (`stage`, `probabilityPercent`, `estimatedValue`), `PURCHASE_REQUISITION`, `RFQ_QUOTE`, `BOM` (`components[]`), `PRODUCTION_ORDER` (`bomId`, `plannedQty`, `completedQty`), `PROJECT`, `TIMESHEET`, `EMPLOYEE`, `LEAVE_REQUEST`, `PAYROLL_RUN` (`grossTotal`, `deductionsTotal`, `netTotal`, `disclaimer`), `WORKFLOW_RULE`, `APPROVAL_REQUEST`.

### 10.2 `:admin` Room Database (`AdminDatabase`, `version = 4`, **18 Entities**)
- **File:** `nexbook_admin.db`.
- **Migrations:** `MIGRATION_1_2` (plan billing fields + invites, history, internal billing/accounting tables) → `MIGRATION_2_3` (5 support desk tables) → `MIGRATION_3_4` (`maxBranches` + 8 ERP 2.0 flags on `subscription_plans`).
- **Archived Schema JSONs (`admin/schemas/.../AdminDatabase/`):** `1.json`, `2.json`, `4.json` (`3.json` missing — `GAP-DB-01`).

#### Complete Column, PK & Index Specification — All 18 `:admin` Tables (`AdminEntities.kt`)

| # | Table Name | PK | Indices | Columns (`name: Type`) |
|---|---|---|---|---|
| 1 | `subscription_plans` | `id` | — | `id:TEXT`, `tier:TEXT`, `name:TEXT`, `tagline:TEXT`, `monthlyPricePkr:INT`, `monthlyPriceUsd:INT`, `maxCompanies:INT`, `maxStaffUsers:INT`, `maxItems:INT`, `maxMonthlyVouchers:INT`, `maxWarehouses:INT`, `maxPosRegisters:INT`, `posEnabled:BOOL`, `thermalPrintingEnabled:BOOL`, `customWhatsappTemplates:BOOL`, `csvImportExport:BOOL`, `backupRestoreEnabled:BOOL`, `auditTrailEnabled:BOOL`, `multiBranchSync:BOOL`, `active:BOOL`, `updatedAtEpochMs:LONG`, `billingCycle:TEXT`, `durationDays:INT`, `currencyCode:TEXT`, `priceAmount:INT`, `trialDays:INT`, `isSystemPlan:BOOL`, `sortOrder:INT`, `maxBranches:INT`, `crmEnabled:BOOL`, `procurementEnabled:BOOL`, `manufacturingEnabled:BOOL`, `hrPayrollEnabled:BOOL`, `projectsEnabled:BOOL`, `advancedFinanceEnabled:BOOL`, `biAnalyticsEnabled:BOOL`, `automationEnabled:BOOL` |
| 2 | `business_users` | `id` | `(planId)`, `(status)`, `UNIQUE(tenantUid)` | `id:TEXT`, `username:TEXT`, `displayName:TEXT`, `businessName:TEXT`, `contactPhone:TEXT`, `contactEmail:TEXT`, `tenantUid:TEXT`, `planId:TEXT`, `status:TEXT`, `passwordSalt:TEXT`, `passwordHash:TEXT`, `expiresAtEpochMs:LONG`, `notes:TEXT`, `createdByUid:TEXT`, `createdByEmail:TEXT`, `createdAtEpochMs:LONG`, `updatedAtEpochMs:LONG` |
| 3 | `platform_admins` | `uid` | — | `uid:TEXT`, `email:TEXT`, `displayName:TEXT`, `roleLabel:TEXT`, `active:BOOL`, `addedAtEpochMs:LONG` |
| 4 | `platform_admin_invites` | `emailLower` | — | `emailLower:TEXT`, `email:TEXT`, `displayName:TEXT`, `roleLabel:TEXT`, `invitedByUid:TEXT`, `invitedByEmail:TEXT`, `active:BOOL`, `invitedAtEpochMs:LONG` |
| 5 | `subscription_history` | `id` | `(tenantUid)`, `(createdAtEpochMs)` | `id:TEXT`, `tenantUid:TEXT`, `usernameLower:TEXT`, `businessName:TEXT`, `previousPlanId:TEXT`, `newPlanId:TEXT`, `action:TEXT`, `amountCharged:TEXT`, `currencyCode:TEXT`, `notes:TEXT`, `actorUid:TEXT`, `actorEmail:TEXT`, `createdAtEpochMs:LONG` |
| 6 | `admin_accounts` | `id` | `(code)` | `id:TEXT`, `code:TEXT`, `name:TEXT`, `type:TEXT`, `subType:TEXT`, `openingBalance:TEXT`, `systemAccount:BOOL`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 7 | `admin_journal_entries` | `id` | `(entryDateIso)`, `(createdAtEpochMs)` | `id:TEXT`, `entryNumber:TEXT`, `entryDateIso:TEXT`, `sourceType:TEXT`, `sourceId:TEXT`, `memo:TEXT`, `linesJson:TEXT`, `totalDebit:TEXT`, `totalCredit:TEXT`, `reversed:BOOL`, `createdByUid:TEXT`, `createdAtEpochMs:LONG` |
| 8 | `admin_tax_rates` | `id` | — | `id:TEXT`, `name:TEXT`, `code:TEXT`, `ratePercent:TEXT`, `isDefault:BOOL`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 9 | `admin_counterparties` | `id` | `(tenantUid)` | `id:TEXT`, `name:TEXT`, `type:TEXT`, `tenantUid:TEXT`, `phoneE164:TEXT`, `email:TEXT`, `address:TEXT`, `country:TEXT`, `taxId:TEXT`, `openingBalance:TEXT`, `notes:TEXT`, `active:BOOL`, `updatedAtEpochMs:LONG` |
| 10 | `admin_invoices` | `id` | `(issueDateIso)`, `(counterpartyId)`, `(tenantUid)` | `id:TEXT`, `docType:TEXT`, `docNumber:TEXT`, `counterpartyId:TEXT`, `counterpartyName:TEXT`, `counterpartyPhone:TEXT`, `counterpartyEmail:TEXT`, `tenantUid:TEXT`, `planId:TEXT`, `issueDateIso:TEXT`, `dueDateIso:TEXT`, `currencyCode:TEXT`, `linesJson:TEXT`, `subtotal:TEXT`, `taxAmount:TEXT`, `discountAmount:TEXT`, `totalAmount:TEXT`, `paidAmount:TEXT`, `status:TEXT`, `notes:TEXT`, `journalEntryId:TEXT`, `createdAtEpochMs:LONG`, `updatedAtEpochMs:LONG` |
| 11 | `admin_payments` | `id` | `(paymentDateIso)`, `(invoiceId)` | `id:TEXT`, `receiptNumber:TEXT`, `direction:TEXT`, `counterpartyId:TEXT`, `counterpartyName:TEXT`, `invoiceId:TEXT`, `invoiceNumber:TEXT`, `paymentDateIso:TEXT`, `methodAccountId:TEXT`, `methodName:TEXT`, `currencyCode:TEXT`, `amount:TEXT`, `referenceNo:TEXT`, `notes:TEXT`, `journalEntryId:TEXT`, `createdAtEpochMs:LONG` |
| 12 | `admin_audit_logs` | `id` | `(createdAtEpochMs)` | `id:TEXT`, `actorUid:TEXT`, `actorEmail:TEXT`, `action:TEXT`, `targetId:TEXT`, `summary:TEXT`, `createdAtEpochMs:LONG` |
| 13 | `admin_sync_outbox` | `id` | `(status)` | `id:TEXT`, `collectionName:TEXT`, `documentId:TEXT`, `operation:TEXT`, `payloadJson:TEXT`, `status:TEXT`, `retryCount:INT`, `lastError:TEXT`, `createdAtEpochMs:LONG` |
| 14 | `admin_support_tickets` | `id` | `(tenantUid)`, `(status)`, `(lastActivityAtEpochMs)` | *(Same 26 columns as `:app` `support_tickets`)* |
| 15 | `admin_support_messages` | `id` | `(ticketId, createdAtEpochMs)` | *(Same as `:app` `support_messages` minus `tenantUid`)* |
| 16 | `admin_support_internal_notes` | `id` | `(ticketId, createdAtEpochMs)` | `id:TEXT`, `ticketId:TEXT`, `authorUid:TEXT`, `authorEmail:TEXT`, `authorName:TEXT`, `body:TEXT`, `createdAtEpochMs:LONG` |
| 17 | `admin_support_history` | `id` | `(ticketId, createdAtEpochMs)` | *(Same as `:app` `support_history` minus `tenantUid`)* |
| 18 | `admin_support_notifications` | `id` | `(createdAtEpochMs)`, `(ticketId)` | *(Same 11 columns as `:app` `support_notifications`)* |

### 10.3 Core Entity Relationship Diagram (Mermaid)
```mermaid
erDiagram
    COMPANIES ||--o{ POS_REGISTERS : "has"
    POS_REGISTERS ||--o{ POS_SHIFTS : "opens"
    POS_SHIFTS ||--o{ REGISTER_CASH_MOVEMENTS : "logs"
    COMPANIES ||--o{ SUSPENDED_CARTS : "holds"
    COMPANIES ||--o{ WHATSAPP_TEMPLATES : "configures"
    COMPANIES ||--o{ ERP_RECORDS : "stores"
    COMPANIES ||--o{ PARTY_GROUPS : "masters"
    COMPANIES ||--o{ ITEM_CATEGORIES : "masters"
    COMPANIES ||--o{ TAX_RATES : "masters"
    COMPANIES ||--o{ VOUCHER_SERIES : "masters"
    SUPPORT_TICKETS ||--o{ SUPPORT_MESSAGES : "contains"
    SUPPORT_TICKETS ||--o{ SUPPORT_HISTORY : "audits"
    COMPANIES {
        string id PK
        string userId
        string currencyCode
    }
    VOUCHERS {
        string id PK
        string companyId
        string voucherType
        string status
        string totalAmount
    }
    JOURNAL_ENTRIES {
        string id PK
        string voucherId
        bool reversed
    }
    JOURNAL_LINES {
        string id PK
        string journalEntryId
        string accountId
        string debitAmount
        string creditAmount
    }
    STOCK_MOVEMENTS {
        string id PK
        string itemId
        string warehouseId
        string quantityDelta
    }
    VOUCHERS ||--o{ VOUCHER_LINES : "logical"
    VOUCHERS ||--o{ JOURNAL_ENTRIES : "logical"
    JOURNAL_ENTRIES ||--o{ JOURNAL_LINES : "logical"
    VOUCHERS ||--o{ STOCK_MOVEMENTS : "logical"
```

### 10.4 Offline-First Outbox Sync Sequence Diagram (Mermaid)
```mermaid
sequenceDiagram
    participant UI as Compose Screen
    participant VM as ViewModel
    participant DB as Room Database
    participant WM as WorkManager SyncWorker
    participant FS as Cloud Firestore

    UI->>VM: Submit mutation (e.g., Post Voucher)
    VM->>DB: @Transaction write domain rows + sync_operations(PENDING)
    DB-->>VM: Committed (instant UI reactivity via Flow)
    VM->>WM: Enqueue expedited CONNECTED sync job
    WM->>DB: Load PENDING / retryable ERROR ops
    WM->>FS: Write batch / doc upsert with serverTimestamp()
    alt Write Succeeded
        FS-->>WM: ACK
        WM->>DB: Mark SYNCED
    else Network / Transient Error
        FS-->>WM: Error
        WM->>DB: Increment retryCount, save lastError, exponential backoff
    end
    FS-->>VM: Snapshot Listener delta (updatedAtEpochMs LWW)
    VM->>DB: Merge newer remote docs locally
```

### 10.5 Verified Cloud Firestore & Storage Rules Matrix (`firestore.rules` 1,052L, `storage.rules` 41L)
Named Firestore Database: `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` (Global default deny-all fallback).

| Collection Path | `get` | `list` | `create` | `update` | `delete` | Critical Constraints |
|---|---|---|---|---|---|---|
| `/platformAdmins/{uid}` | Self or `isAdmin()` | `isAdmin()` | `isAdmin()` or invited co-admin claiming self (`active==true`) | `isAdmin()` | `isAdmin()` & email != `PRIMARY_ADMIN_EMAIL` | Primary admin cannot be deleted |
| `/platformAdminInvites/{emailLower}` | `isAdmin()` or verified email match | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | Email lowercased |
| `/subscriptionPlans/{planId}` | Public (`true`) | Public (`true`) | `isAdmin()` | `isAdmin()` | `isAdmin()` & not in `LITE`/`PRO`/`MAX` | Regex `^[A-Z0-9_]{2,32}$` |
| `/businessUsers/{usernameKey}` | `isAdmin()` or valid username (**`SEC-01`**) | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | Exposes `passwordHash` on unauth `get` (`SEC-01`) |
| `/businessEmailIndex/{emailHash}` | `isAdmin()` or 64-hex SHA-256 | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | Email privacy hash |
| `/tenantDirectory/{tenantUid}` | `isAdmin()` or valid `biz_*` | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | Drives `isBusinessTenantOwner` |
| `/subscriptionHistory/{recordId}` | `isAdmin()` | `isAdmin()` | `isAdmin()` | ❌ | ❌ | **Append-only** |
| `/adminAccounts`, `adminTaxRates`, `adminCounterparties`, `adminInvoices`, `adminPayments` | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | Valid doc ID |
| `/adminJournalEntries/{entryId}` | `isAdmin()` | `isAdmin()` | `isAdmin()` | `isAdmin()` | ❌ | **No delete** |
| `/adminAuditLogs/{logId}` | `isAdmin()` | `isAdmin()` | `isAdmin()` (`actorUid == auth.uid`) | ❌ | ❌ | **Append-only** |
| `/users/{userId}` | `canAccessUserSpace` | ❌ | `canAccessUserSpace` | `email`/`displayName`/`updatedAt` only | ❌ | Strict schema keys |
| `/users/{userId}/companies/{id}` | `canAccessUserSpace` | `canListUserSpace` (**`SEC-04`**) | `canAccessUserSpace` | `canAccessUserSpace` | ❌ | No delete |
| `/users/{userId}/accounts/{id}` | `canAccessUserSpace` | `canListUserSpace` | `canAccessUserSpace` | `canAccessUserSpace` | If `systemAccount == false` | Protects COA seeds |
| `/users/{userId}/vouchers/{id}` | `canAccessUserSpace` | `canListUserSpace` | `canAccessUserSpace` | `canAccessUserSpace` | If `status == 'DRAFT'` | Protects posted docs |
| `/users/{userId}/journalEntries/{id}`, `posShifts/{id}` | `canAccessUserSpace` | `canListUserSpace` | `canAccessUserSpace` | `canAccessUserSpace` | ❌ | No delete |
| `/users/{userId}/journalLines`, `stockMovements`, `auditLogs`, `registerCashMovements` | `canAccessUserSpace` | `canListUserSpace` | `canAccessUserSpace` | ❌ | ❌ | **Immutable append-only ledgers** |
| `/users/{userId}/parties`, `warehouses`, `items`, `voucherLines`, `teamMembers`, `posRegisters`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords` | `canAccessUserSpace` | `canListUserSpace` | `canAccessUserSpace` | `canAccessUserSpace` | `canAccessUserSpace` | `erpRecords` locks `userId`, `companyId`, `recordKind` on update |
| `/users/{userId}/supportNotifications/{id}` | `isAdmin()` or `canAccessUserSpace` | `isAdmin()` or `canListUserSpace` | `isAdmin()` | Tenant marks `read`/`readAtEpochMs` only | ❌ | Read-receipt scoped |
| `/supportTickets/{ticketId}` | `isAdmin()` or `canAccessUserSpace(tenantUid)` | `isAdmin()` or `canAccessUserSpace` | Tenant (`status == 'OPEN'`) | Admin (same tenant) or Tenant (mark read / valid status change) | ❌ | Ticket ID `^TKT-[A-Z0-9]{6}$` |
| `/supportTickets/{ticketId}/messages/{id}` | Admin or tenant | Admin or tenant | Admin (`ADMIN`) or Tenant (`BUSINESS`) | Admin or Tenant (`readByBusinessAtEpochMs` only) | ❌ | Body `<= 4000`, `attachmentsJson <= 32KB` |
| `/supportTickets/{ticketId}/internalNotes/{id}` | **`isAdmin()` only** | **`isAdmin()` only** | **`isAdmin()` only** | ❌ | ❌ | **Hidden from tenants** |
| `/supportTickets/{ticketId}/history/{id}` | Admin or tenant | Admin or tenant | Admin or tenant (matching role) | ❌ | ❌ | **Append-only** |
| `/adminNotifications/{notifId}` | `isAdmin()` | `isAdmin()` | Admin or owning tenant (`recipientUid == 'admins'`) | `isAdmin()` (`read`/`readAtEpochMs` only) | ❌ | Escalation alerts |
| **Storage:** `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}` | `auth != null` OR `biz_*` (**`SEC-01`**) | — | Write: `<= 2MB`, MIME allowlist (`jpeg`/`png`/`webp`/`pdf`/`plain`/`csv`), blocks executables/archives | Same | — | IDs must match `tkt_*`, `msg_*` |

> **Backup & Restore (`BackupRestoreManager.kt`, `schemaVersion = 4`):** Exports a single SHA-256 checksummed JSON covering all 27 company/master/ERP collections (`erpRecords` included); atomic restore verifies checksum and re-queues outbox operations.

---

## 11. Functional Implementation Requirements & Status

Every interactive control performs real database/domain operations—no dummy buttons, fake telemetry, or fabricated server responses.

| Capability | Status | Evidence / Note |
|---|---|---|
| Core Double-Entry Accounting, 12 Vouchers, Reversals, 21 Reports | **Implemented** | Real `BigDecimal` math & Room `@Transaction` |
| Multi-Warehouse Inventory, FIFO / Weighted Average | **Implemented** | Immutable `stock_movements` ledger |
| POS Terminal, CameraX/ML Kit Barcode, Shifts, Thermal PDFs | **Implemented (Partial guards)** | Missing credit-limit & negative-stock guards (`GAP-POS-01`) |
| 12 ERP 2.0 Modules, 16 Industry Profiles, 20 Record Kinds | **Implemented** | Live in `ui/screens/erp/` & `ErpAnalyticsEngine.kt` |
| Bidirectional Support Desk & Attachment Validation | **Implemented (Server scan pending)** | Awaits Cloud Functions v2 ClamAV + FCM (`GAP-SUP-01`) |
| Console Provisioning, Custom Plans, Billing, `.xlsx`/PDF | **Implemented** | True OOXML `.xlsx` exporter & internal accounting |
| Platform Webhook Relay / Payment Gateway / Push Server | **Not Connected (Honest UI)** | Explicitly labeled *Not Connected* in `PlatformOpsScreen.kt` |

---

## 12. Reports, Documents, Exports & WhatsApp Token Registry

### 12.1 `:app` Complete 21 Reports Catalog (`DomainEnums.kt` & `ReportCalculator.kt`)
| # | `ReportType` Enum | Title | Category | Purpose / Core Output |
|---|---|---|---|---|
| 1 | `TRIAL_BALANCE` | Trial Balance | `FINANCIAL` | Debit & credit balances across all accounts |
| 2 | `PROFIT_AND_LOSS` | Profit & Loss | `FINANCIAL` | Income, COGS, expenses, and net profit |
| 3 | `BALANCE_SHEET` | Balance Sheet | `FINANCIAL` | Assets, liabilities, and equity snapshot |
| 4 | `CASH_FLOW` | Cash Flow Summary | `FINANCIAL` | Operating, cash & bank inflows and outflows |
| 5 | `GENERAL_LEDGER` | General Ledger | `FINANCIAL` | Detailed account-by-account postings |
| 6 | `DAY_BOOK` | Day Book | `FINANCIAL` | Chronological register of posted vouchers |
| 7 | `CASH_BOOK` | Cash Book | `FINANCIAL` | Cash account receipts, payments & running balance |
| 8 | `BANK_BOOK` | Bank Book | `FINANCIAL` | Bank account deposits, withdrawals & balance |
| 9 | `CUSTOMER_LEDGER` | Customer Ledger | `PARTY` | Customer billing, receipts, returns & balance |
| 10 | `SUPPLIER_LEDGER` | Supplier Ledger | `PARTY` | Supplier bills, payments, returns & balance |
| 11 | `RECEIVABLES` | Receivables Summary | `PARTY` | Outstanding customer balances due |
| 12 | `PAYABLES` | Payables Summary | `PARTY` | Outstanding supplier balances owed |
| 13 | `SALES_REGISTER` | Sales Register | `SALES_AND_PURCHASE` | Invoices, returns, tax, and net sales |
| 14 | `PURCHASE_REGISTER` | Purchase Register | `SALES_AND_PURCHASE` | Bills, returns, tax, and net purchases |
| 15 | `ITEM_SALES` | Item-Wise Sales | `SALES_AND_PURCHASE` | Units sold, revenue, and margin by item |
| 16 | `ITEM_PURCHASES` | Item-Wise Purchases | `SALES_AND_PURCHASE` | Units purchased and spend by item |
| 17 | `STOCK_SUMMARY` | Stock Summary | `INVENTORY` | On-hand quantity, cost, and value per item |
| 18 | `WAREHOUSE_STOCK` | Warehouse Stock | `INVENTORY` | Stock breakdown across warehouses |
| 19 | `STOCK_LEDGER` | Stock Ledger | `INVENTORY` | Item movement history (`IN`/`OUT`/`TRANSFER`) |
| 20 | `LOW_STOCK` | Low Stock Report | `INVENTORY` | Items at or below reorder threshold |
| 21 | `INVENTORY_VALUATION` | Inventory Valuation | `INVENTORY` | Asset valuation by item & method (`FIFO`/`WEIGHTED_AVG`) |

### 12.2 `:admin` Executive Reports (5 — `AdminAccountingEngine.kt`)
1. **Trial Balance** — All platform COA debits/credits with out-of-balance check.
2. **Profit & Loss** — Subscription/service revenues (`4010`, `4020`) minus infrastructure/operating expenses (`5010`, `5100`).
3. **Balance Sheet** — Assets = Liabilities + Equity (with dynamic Net Income roll-up).
4. **Cash Flow Summary** — Operating inflows (`RECEIPT_IN`) vs outflows (`PAYMENT_OUT`).
5. **Tenant Revenue Breakdown** — Revenue & outstanding receivables grouped by tenant/plan. *(Mixed-currency MRR warning tracked in `GAP-FIN-01`.)*

### 12.3 Export Formats
- **PDF (`PdfDocumentGenerator.kt` / `AdminDocumentGenerator.kt`):** Branded A4 (`595pt`), `80mm` thermal (`227pt`), `58mm` thermal (`164pt`); in-app `PdfPreviewDialog` (`PdfRenderer`) + `FileProvider` share/print.
- **OOXML Excel `.xlsx` (`AdminSpreadsheetExporter.kt`):** True `.xlsx` zip archive built locally with zero heavy third-party spreadsheet dependencies.
- **CSV (`CsvImportExportManager.kt` & `:admin`):** RFC-4180 UTF-8 BOM CSV exports (Parties, Items, Accounts, Vouchers, ERP Records) + duplicate-safe SAF imports.

### 12.4 Verified WhatsApp Template Token Registry (`WhatsAppTemplateRegistry.kt`)
- **`COMMON_TOKENS` (11):** `{company_name}`, `{report_title}`, `{start_date}`, `{end_date}`, `{report_date}`, `{generated_date}`, `{currency}`, `{selected_entity}`, `{row_count}`, `{footer_summary}`, `{top_rows}` *(plus `extraTokens = {selected_entity}` explicitly highlighted for `CUSTOMER_LEDGER`/`SUPPLIER_LEDGER`)*.
- **`PARTY_STATEMENT_TOKENS` (11):** `{company_name}`, `{party_name}`, `{party_type}`, `{party_balance}`, `{balance_status}`, `{recent_vouchers}`, `{start_date}`, `{end_date}`, `{currency}`, `{generated_date}`, `{footer_summary}`.
- **`PartyStatementPreset` (3):** `LEDGER_STATEMENT`, `PAYMENT_REMINDER`, `BALANCE_CONFIRMATION`.
- **Truncation Caps:** Party statements include up to **8** recent vouchers; report summaries include up to **10** rows before appending `"...and N more rows (see attached PDF)."`.

---

## 13. Security & Permissions

### 13.1 Implemented Controls
- **Password Hashing:** `PBKDF2WithHmacSHA256`, `10,000` iterations, `16`-byte `SecureRandom` salt (`pbkdf2$<salt>$<hash>`).
- **Email Lookup Privacy:** 64-hex SHA-256 keys in `businessEmailIndex/{emailHash}`.
- **Attachment Defense:** `SupportAttachmentValidator` (`:app`) & `AdminSupportAttachmentManager` (`:admin`) + `storage.rules` (`<= 2MB`, max 5 files, MIME allowlist, header magic-byte check, dangerous extension blocklist).
- **Internal Admin Notes:** Strictly `isAdmin()` in `firestore.rules`.
- **Storage Permission Hygiene:** Zero `READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` permissions; uses Android Photo Picker (`PickVisualMedia`) and SAF.
- **Biometric / PIN App Lock (`:app`):** Protects active local sessions.

### 13.2 Critical Security Remediation Register
| ID | Severity | Verified Finding | Required Remediation |
|---|---|---|---|
| **SEC-01** | **Critical** | Username/password login has `request.auth == null`, so `firestore.rules` allows unauth `get` on `businessUsers` (exposing `passwordHash`) and unauth `^biz_[a-f0-9]{16}$` access; `storage.rules` likewise accepts unauth `biz_*` access. | Verify PBKDF2 inside a Cloud Function, mint Firebase Auth **Custom Tokens**, and enforce `request.auth != null && request.auth.uid == userId`. |
| **SEC-02** | **High** | `allowBackup="true"` in both manifests while `backup_rules.xml` / `admin_backup_rules.xml` & `data_extraction_rules` exclude only DataStore, exposing Room SQLite DBs. | Add `<exclude domain="database" path="." />` to all 4 backup/extraction XML files or set `android:allowBackup="false"`. |
| **SEC-03** | **High** | `AdminFirestoreManager.kt` and `firestore.rules:16,497` embed a hardcoded `PRIMARY_ADMIN_EMAIL` literal. | Replace with Firebase Auth Custom Claims (`admin == true`). |
| **SEC-04** | **High** | `canListUserSpace(userId)` (`firestore.rules:54-56`) omits active/expiry verification, permitting list queries against suspended tenants. | Enforce `isBusinessTenantOwner(userId)` inside `canListUserSpace`. |
| **SEC-05** | **Medium** | Tenant staff RBAC is UI-enforced only (defaults to `OWNER` when unmatched), and both `file_paths.xml` / `admin_file_paths.xml` expose `files-path="/"` in addition to `cache-path="/"`. | Bind staff accounts to Firebase Auth UIDs verified in rules; restrict `FileProvider` strictly to export subdirectories (`cache-path path="exports/"`). |

---

## 14. Testing & Quality Assurance

> **Runtime Verification Note:** On the v2.0 baseline prior to this documentation turn, `:app` (`12` suites / `67` tests) and `:admin` (`6` suites / `17` tests) passed with `0` failures. **No Gradle, Robolectric, or emulator commands were executed during this documentation-only pass.**

- **`:app` Suites (`app/src/test/java/` — 12 files):** `AccountingAndReportUnitTest`, `BusinessAuthAndPlanTest`, `ErpDomainAndAnalyticsUnitTest`, `NexbookDatabaseRobolectricTest`, `NexbookUiSmokeTest`, `PdfValidationAndAssetTest` (+ `TestShadowPdfDocument`), `PosAndTemplatesTest`, `SupportAttachmentValidatorTest`, `SupportDatabaseAndRepositoryTest`, `SupportUiAndTopBarTest`, `ExampleUnitTest`, `ExampleRobolectricTest`.
- **`:admin` Suites (`admin/src/test/java/com/nexbook/admin/` — 6 files):** `AdminDatabaseRobolectricTest`, `AdminErpEntitlementsUnitTest`, `AdminSecurityAndPlanUnitTest`, `AdminSupportUiTest`, `AdminSupportValidatorAndFlowTest`, `AdminUiSmokeTest`.
- **Firestore Rules Test:** `/firestore.test.js` (requires Firebase Emulator; add `erpRecords` and suspended-tenant `.list()` cases).
- **Recommended Missing Tests:** Sequential `MigrationTestHelper` replay (after archiving missing schema JSONs), `AdminSpreadsheetExporter` `.xlsx` XML structure test, POS credit-limit/negative-stock guard tests, and per-currency MRR unit tests.

---

## 15. Performance & Optimization

- **Implemented:** Composite Room indices on `(userId, companyId)`, `voucherId`, `journalEntryId`, `itemId`, `dateIso`, `recordKind`; SQLite `Flow` filtering; `Dispatchers.IO`/`Default` offloading; WorkManager `NetworkType.CONNECTED` constraints; unused Retrofit/OkHttp/Moshi libraries commented out in `app/build.gradle.kts`.
- **Identified Bottlenecks:**
  - `ReportCalculator` and `AdminAccountingEngine` aggregate full in-memory lists rather than SQL aggregates or `Paging 3` (`> 20k–50k` journal lines risk memory pressure).
  - Firestore listeners lack incremental `updatedAtEpochMs > lastSyncWatermark` delta queries.
  - Both release buildTypes currently set `isMinifyEnabled = false` and `isCrunchPngs = false`.

---

## 16. Gradle Configuration & Project Build

Verified in `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, and `admin/build.gradle.kts`:
- **Toolchain:** `agp = "9.1.1"` (built-in Kotlin), `kotlin = "2.4.21"`, `ksp = "2.3.14"`, Google Services `4.5.0`, Secrets Plugin `2.0.1`, `JavaVersion.VERSION_11`.
- **Key Library Pins:** `composeBom = "2024.09.00"`, `coreKtx = "1.18.0"`, `lifecycle = "2.8.7"`, `activityCompose = "1.10.1"`, `navigationCompose = "2.8.9"`, `room = "2.7.0"`, `coroutines = "1.10.2"`, `serialization = "1.8.1"`, `firebaseBom = "35.1.0"`, `credentials = "1.5.0"`, `googleid = "1.1.1"`, `workRuntimeKtx = "2.10.0"`, `datastore = "1.1.7"`, `camera = "1.5.0"`, `mlkitBarcode = "17.3.0"`, `biometric = "1.1.0"`, `libphonenumber = "8.13.52"`, `coil = "2.7.0"`, `robolectric = "4.16.1"`, `junitVersion = "1.3.0"`, `runner = "1.6.2"`.
- **Build Features:** `compose = true`, `buildConfig = true`, `ksp("room.schemaLocation", "$projectDir/schemas")`.
- **Signing:** `debugConfig` uses `${rootDir}/debug.keystore`; `release` reads `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, `keyAlias = "upload"`.
- **ProGuard (`proguard-rules.pro`):** Keep rules for `@Keep`, Kotlinx Serialization, `RoomDatabase`, Credential Manager/GoogleID, and ML Kit. **Note:** `isMinifyEnabled = false` in both release buildTypes (`GAP-BLD-01`).

---

## 17. Production Build & Deployment

### Current Artifact Reality (Verified `2026-12-22`)
- **Present in Root:** `./MAXBOOK-Console.apk` (`29,151,033` bytes, `28M Dec 22 09:08`, SHA-256 `3abff4241a5faf818a0380b65eefcd79d47ef260b1fac325305bf5472891e2b1`).
- **Absent in Root:** `MAXBOOK-Business.apk` is **not** in root (`.build-outputs/app-debug.apk` exists at `52M Dec 22 09:15`). Signed `assembleRelease` / `bundleRelease` requires CI/local keystore injection (`my-upload-key.jks` + env vars absent in container).

### Build & Verification Commands
```bash
# Unit & Robolectric Tests
./gradlew :app:testDebugUnitTest
./gradlew :admin:testDebugUnitTest

# Debug APKs (debug.keystore)
./gradlew :app:assembleDebug :admin:assembleDebug

# Signed Release Bundles (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD)
./gradlew :app:bundleRelease :admin:bundleRelease

# Firestore Rules Emulator Test & Deploy
firebase emulators:exec --only firestore "node --test firestore.test.js"
firebase deploy --only firestore:rules,storage
```

### Mandatory Pre-Release Checklist
1. Close `SEC-01` through `SEC-05` (Custom Token auth, DB backup exclusion, Custom Claims admin, active-tenant list check, scoped `FileProvider` paths).
2. Enable `isMinifyEnabled = true` and `isShrinkResources = true` in both `release` buildTypes and smoke-test R8 outputs.
3. Deploy Cloud Functions v2 (Custom Token endpoint, ClamAV attachment scan, killed-app FCM pushes per `SUPPORT_SETUP_AND_SECURITY.md`).
4. Complete Google Play Data Safety disclosures (`:app` public track; `:admin` internal/enterprise track).
5. Smoke-test signed release builds on physical Android 12–16 phones and tablets.

---

## 18. Project Documentation Inventory

| File / Folder | Purpose |
|---|---|
| `/ANDROID_APPLICATION_MASTER_SPECIFICATION.md` | Complete 20-section master engineering specification (this file). |
| `/MAXBOOK_APPLICATION_PROMPT.md` | Rewritten v2.0 engineering master prompt (`430` lines). |
| `/SUPPORT_SETUP_AND_SECURITY.md` | Support Desk Cloud Firestore/Storage/Functions deployment guide. |
| `/README.md` | Repository overview & setup readme. |
| `/docs/audit/` | 16 audit documents (`MAXBOOK_2_0_AUDIT_AND_ROADMAP.md`, `MISSING_FEATURES_AND_GAP_ANALYSIS.md`, etc.). |
| `/NEXBOOK_APPLICATION_PROMPT.md`, `/NEXBOOK_APPLICATION_SPEC.md` | Legacy pre-rebrand historical docs (superseded). |

---

## 19. Final Deliverables & Requirements Traceability

| Deliverable Item | Status |
|---|---|
| Expanded 20-section Master Specification (`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`) | Completed in root (`2026-12-22`) |
| Static APK Binary Reverse Engineering (`MAXBOOK-Console.apk` & `.build-outputs/app-debug.apk`) | Included (Section 3.4: `aapt2`/`apksigner`/DEX/ABI/assets/exported) |
| Dynamic Runtime Screenshot Evidence (`6` device screenshots) | Included (Section 3.5: UI clipping & `PERMISSION_DENIED` findings) |
| Exact 6-role × 19-permission RBAC & `:admin` Governance Matrix | Included (Section 4) |
| Complete Screen-by-Screen (`33` `:app` + `12` `:admin`) & Form Specs | Included (Section 7) |
| Column-level Room DB (`34` + `18` tables), ER & Outbox Sequence Diagrams | Included (Section 10) |
| Firestore (`1,052L`) & Storage (`41L`) Rules Matrix | Included (Section 10.5) |
| All 21 `:app` Reports, 5 `:admin` Reports & WhatsApp `{token}` Registry | Included (Section 12) |
| Vyapar APK/APKS Binary Inspection | **Not Available** — no binary supplied |

---

## 20. Strict Development Standards & Prioritized Gap Register

### Non-Negotiable Engineering Rules
1. Kotlin + Jetpack Compose M3 with centralized `Theme.kt` / `AdminTheme.kt` tokens and bundled `.ttf` fonts.
2. All money/qty/tax calculations in `BigDecimal` (`RoundingMode.HALF_UP`) — never `Double`/`Float`.
3. Every local write + outbox row committed inside one Room `@Transaction`; immutable posted ledgers with compensating reversals.
4. `>= 48.dp` touch targets, `contentDescription` on interactive icons, and `Modifier.testTag("snake_case")` on primary controls.
5. Zero hardcoded API keys, passwords, admin emails, or release keystores; zero fabricated telemetry or unrun test claims.

### Prioritized Gap & Improvement Register
| Gap ID | Severity | Area | Verified Issue | Recommended Fix |
|---|---|---|---|---|
| **GAP-SEC-01** | **Critical** | Auth / Rules | Sessionless PBKDF2 login allows unauth `biz_*` Firestore/Storage access & `passwordHash` reads. | Mint Firebase Auth Custom Tokens via Cloud Function; enforce `request.auth.uid == userId`. |
| **GAP-SEC-02** | **High** | Backups | `allowBackup="true"` lacks `<exclude domain="database" path="." />` in all 4 XML rules files. | Exclude `database` domain or set `android:allowBackup="false"`. |
| **GAP-SEC-03** | **High** | Admin Auth | Hardcoded `PRIMARY_ADMIN_EMAIL` literal in `AdminFirestoreManager.kt` & `firestore.rules`. | Migrate to Firebase Auth Custom Claims (`admin == true`). |
| **GAP-SEC-04** | **High** | Rules | `canListUserSpace(userId)` omits active-status check for suspended tenants. | Enforce `isBusinessTenantOwner(userId)` inside `canListUserSpace`. |
| **GAP-SEC-05** | **Medium** | RBAC / Files | UI-only staff RBAC defaulting to `OWNER` + `files-path="/"` in `FileProvider` XMLs. | Bind staff UIDs in rules; restrict `FileProvider` to `cache-path path="exports/"`. |
| **GAP-BLD-01** | **High** | Release | `isMinifyEnabled = false`, `isCrunchPngs = false`, missing `my-upload-key.jks` & root `MAXBOOK-Business.apk`. | Enable R8 + shrinking, inject CI keystore, rebuild signed APKs/AABs. |
| **GAP-BLD-02** | **High** | APK Artifact | Root `MAXBOOK-Console.apk` is **`debuggable=true`** signed with `Android Debug`, bundling 17 unminified DEX files, 4 ABIs, and exported `PreviewActivity`/`ComponentActivity`. | Replace root binary with properly signed, non-debuggable `release` AAB/APK with R8 shrinking. |
| **GAP-SEC-06** | **High** | Sync / Rules | Runtime screenshot (`15-21-58`) shows live `"Sync retry needed: PERMISSION_DENIED: Missing or insufficient permissions."` on `:app` Home. | Audit failing collection payload vs `firestore.rules` alongside `SEC-01` Custom Token migration. |
| **GAP-UX-02** | **Medium** | Insets / Layout | Runtime screenshots show bottom modal/PDF buttons clipped behind Android 3-button nav bar, `"30..."` pill chip clipped horizontally (`Provision Tenant`), and `"FY 2026-07-01 → 2027-06..."` truncated. | Apply `navigationBarsPadding()`/`imePadding()` on modal/sheet footers, switch chip rows to `FlowRow`, and prevent FY label overflow. |
| **GAP-SUP-01** | **High** | Support Infra | No Cloud Functions v2 code in repo for ClamAV attachment scan or killed-app FCM pushes. | Implement & deploy Cloud Functions v2 pipeline. |
| **GAP-FIN-01** | **Medium** | Admin BI | Mixed-currency MRR totals risk summing PKR and USD together. | Bucket MRR/revenue by `currencyCode` or apply explicit FX rate. |
| **GAP-FIN-02** | **Medium** | Tax Math | Tax-inclusive line UI rounding edge cases on multi-line discounts. | Centralize tax-inclusive breakdown in `AccountingEngine` with unit tests. |
| **GAP-POS-01** | **Medium** | POS Guards | Missing hard credit-limit, negative-stock, and batch/expiry checkout guards. | Add configurable company policy checks before posting POS sales. |
| **GAP-DB-01** | **Medium** | Room Schemas | Missing archived schema JSONs (`1,3,5` in `:app`; `3` in `:admin`). | Recover/generate missing JSONs and add `MigrationTestHelper` tests. |
| **GAP-ADM-01** | **Low** | Plan Designer | New Plan FAB defaults should clearly surface ERP 2.0 toggles & zero-vs-unlimited hints. | Refine default presets & inline validation hints in `PlansDesignerScreen.kt`. |
| **GAP-DATA-01** | **Medium** | Sync / IDs | Sequential voucher numbering can collide offline across devices; listeners lack `updatedAtEpochMs` watermarks. | Add device-prefix series option & incremental watermark sync queries. |
| **GAP-UX-01** | **Low** | UI / Copy | Stale `ManagementScreens.kt:864,872` `"Version 1.0 • 100% Free"` & `"Room v3"` copy; legacy `NEXBOOK` brand in Home/PDF footer screenshots; hardcoded English strings; `TourPalette`; sub-48dp targets. | Move strings to `strings.xml`, read `BuildConfig.VERSION_NAME`, update `NEXBOOK`→`MAXBOOK` copy, theme `ProductTourScreen`, enforce `>= 48.dp`. |
| **GAP-ARCH-01** | **Low** | Architecture | Large >500-line files (`NexbookViewModel`, `NexbookRepository`, `AdminAppShell`), Kotlin warnings, legacy `NEXBOOK_*` docs. | Split by feature domain, clear warnings, archive superseded docs. |
