# Reconstruction Development Plan — MAXBOOK Dual-App Suite

> **Objective:** Step-by-step, dependency-ordered engineering roadmap to reconstruct both `:app` (**MAXBOOK**) and `:admin` (**MAXBOOK CONSOLE**) with exact functional, visual, database, and behavioral parity—plus mandatory production security hardening.

---

## 1. Phase Overview

| Phase | Milestone | Primary Output | Est. Effort (Senior Engineer) |
| --- | --- | --- | --- |
| **Phase 0** | Project & Toolchain Setup | Dual-module Gradle project, `libs.versions.toml`, Firebase config templates, launcher icons, fonts | 0.5–1 day |
| **Phase 1** | Database Schemas & Domain Core | Room `v7` (`:app`) & `v4` (`:admin`), migrations, `Money`, double-entry & report calculators, `PasswordSecurity`, SKU generator | 3–4 days |
| **Phase 2** | Design System, i18n/RTL & App Shell | Exact HEX palettes, `Plus Jakarta Sans`/`Inter`/`JetBrains Mono`, shapes, Light/Dark/System themes, `@Serializable` navigation | 2–3 days |
| **Phase 3** | Auth, Offline Sync & WorkManager | `BusinessAuthManager`, `AdminFirestoreManager`, Credential Manager, outbox queues, `SyncWorker`/`AdminSyncWorker`, `ConnectivityObserver` | 3–4 days |
| **Phase 4** | Core Business Workflows (`:app`) | Dashboard, Companies, CoA, Parties, Warehouses, Items, Vouchers, Journal Entries, POS Terminal/Shifts/Carts | 6–8 days |
| **Phase 5** | ERP, Reports, Exports, Support & Hardware (`:app`) | ERP modules, PDF/CSV/Excel/Backup, WhatsApp intents, CameraX/ML Kit barcode scanner, Helpdesk & Storage attachments | 5–6 days |
| **Phase 6** | Platform Console (`:admin`) | Admin Dashboard, Plans (`LITE`/`PRO`/`MAX`), Business Users, Co-Admins, SaaS Accounting/Invoices/Payments, Helpdesk & Internal Notes | 5–6 days |
| **Phase 7** | Security Hardening & Automated QA | Remediate `SEC-01`..`SEC-10`, migrate rules to Firebase Auth-bound UIDs, run `100` unit/Robolectric tests + emulator rules tests + physical QA | 3–5 days |
| **Phase 8** | Release Build & Play Store Prep | Upload keystore, R8 `isMinifyEnabled = true`, Play Integrity App Check, AAB signing, store metadata & privacy declarations | 1–2 days |

*Total estimated reconstruction effort for 1 senior Android engineer: **~29–39 engineering days** (faster if reusing verified files from `MAXBOOK-Clone/`).*

---

## 2. Detailed Phase Execution Guide

### Phase 0 — Project & Toolchain Setup
1. Initialize Gradle project (`rootProject.name = "MAXBOOK"`, `include(":app", ":admin")`).
2. Pin versions in `gradle/libs.versions.toml`: AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`, Compose BoM `2024.09.00`, Navigation `2.8.9`, Room `2.7.0`, DataStore `1.1.7`, WorkManager `2.10.0`, Firebase BoM `35.1.0`, Credential Manager `1.5.0`, Google ID `1.1.1`, CameraX `1.5.0`, ML Kit Barcode `17.3.0`, Biometric `1.1.0`, Coil `2.7.0`, `libphonenumber` `8.13.52`.
3. Configure `compileSdk = 36` (`minorApiLevel = 1`), `targetSdk = 36`, `minSdk = 24`, `JavaVersion.VERSION_11`.
4. Choose unique production `applicationId`s while preserving namespaces (`com.example` / `com.nexbook.admin` if matching existing assets, or clean package names if starting fresh).
5. Copy bundled `.ttf` fonts (`plus_jakarta_sans.ttf`, `inter.ttf`, `jetbrains_mono.ttf`) into `res/font/` for both modules, plus adaptive launcher icons and branding drawables.
6. Set up **clean, dedicated Firebase project** with Firestore (named DB or default, matching `firestore_database_id`), Firebase Auth (Google Sign-In), and Firebase Storage. Add `google-services.json` locally (never commit real credentials to public repos).
7. **Exit gate:** Both modules sync and compile empty `MainActivity`/`AdminMainActivity` shells cleanly.

### Phase 1 — Database Schemas & Domain Core
1. **`:app` Domain:** Implement enums, data models, `Money` arithmetic (decimal-safe), `ReportCalculator` (Trial Balance, P&L, Balance Sheet, aging, cash flow, stock valuation), `BusinessPlanModels` (plan limits & `DemoConstants.DEMO_USERNAME = "nexbook_demo"`), `PasswordSecurity` (`PBKDF2WithHmacSHA256`), and SKU generator.
2. **`:app` Room `v7`:** Implement `34` entities (`RoomEntities.kt`), `15` DAOs, `NexbookDatabase` (dual factories: `nexbook_business.db` + isolated `nexbook_demo.db`), explicit migrations `MIGRATION_1_2`..`MIGRATION_6_7`, and export schemas `2/4/6/7.json`.
3. **`:admin` Domain & Room `v4`:** Implement admin plan/entitlement/accounting models, `18` entities, `14` DAOs, `AdminDatabase`, migrations `MIGRATION_1_2`..`MIGRATION_3_4`, and schemas `1/2/4.json`.
4. **DataStore:** Implement `AppPreferencesStore` (`nexbook_prefs.preferences_pb`) and `AdminPreferencesStore` (`nexbook_admin_prefs.preferences_pb`).
5. **Exit gate:** `NexbookDatabaseRobolectricTest`, `AdminDatabaseRobolectricTest`, `AccountingAndReportUnitTest`, `ErpDomainAndAnalyticsUnitTest`, `BusinessAuthAndPlanTest`, and `SkuLanguageAndWidgetsUnitTest` all pass.

### Phase 2 — Design System, i18n/RTL & App Shell
1. Replicate exact color tokens (`#D91E2A`, `#5A0C14`, `#FAF8F8`, `#130B0C`, `#FF525D`, semantic status tokens, plan badges `LITE`/`PRO`/`MAX`).
2. Replicate `NexbookTypography` / `AdminTypography` (with `tnum` `MonoFinancialStyle` for currency/numbers) and `NexbookShapes` (`6/10/14/20/26.dp`).
3. Build `NexbookTheme` / `AdminTheme` supporting `LIGHT`, `DARK`, `SYSTEM` without dynamic color overrides.
4. Add string resources and `ProvideAppLocale` / `ProvideAdminLocale` for RTL (`UR`, `AR`).
5. Configure `enableEdgeToEdge()`, `Scaffold` `WindowInsets`, floating bottom nav (`Compact`) / adaptive layout (`Medium`/`Expanded`), and all `@Serializable` routes (`33` in `:app`, `12` in `:admin`).
6. Build `NexbookApp` / `AdminApp` lazy DI containers.
7. **Exit gate:** Both apps launch cleanly with exact brand palette, typography, RTL switching, and back-stack navigation.

### Phase 3 — Auth, Offline Sync & WorkManager
1. Implement `FirestoreCollections` / `AdminFirestoreCollections`, `FirestoreMapper` (`serverTimestamp()`), and `FirestoreErrorHandler`.
2. Implement `ConnectivityObserver` / `AdminConnectivityObserver` (`NetworkCallback`).
3. Implement `FirestoreSyncManager`, `FirestoreSupportSync`, `AdminFirestoreManager`, and `AdminSupportRemoteManager` with `verifyMutex`, `syncMutex`, bounded `withTimeout`, and offline Room fallback.
4. Implement `BusinessAuthManager` (PBKDF2 login + email SHA-256 index + Credential Manager Google Sign-In + `nexbook_demo` offline bypass) and admin Google Sign-In verification.
5. Implement `SyncWorker` (15-min periodic, immediate connected sync, low-stock notification channel `nexbook_alerts`) and `AdminSyncWorker`.
6. **Exit gate:** `GoogleAuthResilienceTest` and `AdminAuthVerificationTest` pass; offline-to-online outbox draining works without duplicates.

### Phase 4 — Core Business Workflows (`:app`)
1. Implement `NexbookRepository` and `NexbookViewModel` (`StateFlow`).
2. Build onboarding (`ProductTourScreen`), Login, App Lock (PIN + `BiometricPrompt`), and `HomeDashboardScreen` + `HomeDashboardComponents`.
3. Build editors (`BusinessHubEditors`) for Companies, Chart of Accounts, Parties, Warehouses, Items, Team Members, Business Masters.
4. Build `VoucherEditorScreen` (multi-line sales/purchase/receipt/payment/credit/debit notes with atomic Room tx posting to `journal_entries`, `journal_lines`, and `stock_movements`).
5. Build `PosScreens` (register selection, shift open/close/variance, cash-in/cash-out, cart, discounts, taxes, suspended carts, checkout).
6. **Exit gate:** `PosAndTemplatesTest` and core `NexbookUiSmokeTest` cases pass.

### Phase 5 — ERP, Reports, Exports, Support & Hardware (`:app`)
1. Build ERP module screens backed by polymorphic `erpRecords`.
2. Build all financial & inventory reports backed by `ReportCalculator`.
3. Build `PdfDocumentGenerator` (native `PdfDocument`), CSV/Excel exporters, and `BackupRestoreManager` (JSON export/import + sync queueing).
4. Wire WhatsApp sharing (`com.whatsapp`, `com.whatsapp.w4b`) with customizable `whatsappTemplates` and `FileProvider` share fallback.
5. Wire CameraX + ML Kit barcode scanner (`CAMERA` runtime permission, `required="false"`).
6. Build Helpdesk Support screens (`SupportRepository`, `SupportAttachmentManager`, `<= 2 MB` validation, MIME allowlist, Storage upload).
7. **Exit gate:** `PdfValidationAndAssetTest`, `SupportAttachmentValidatorTest`, `SupportDatabaseAndRepositoryTest`, and `SupportUiAndTopBarTest` pass.

### Phase 6 — Platform Console (`:admin`)
1. Implement `AdminRepository`, `AdminSupportRepository`, and `AdminViewModel`.
2. Build Admin Dashboard, Subscription Plans editor (`LITE`/`PRO`/`MAX` protected from delete), Business Users provisioning/suspension/expiry/password reset, Co-Admins & Invites, Subscription History (immutable).
3. Build SaaS Accounting modules (Accounts, Journal Entries, Tax Rates, Counterparties, Invoices, Payments, Audit Logs).
4. Build `AdminSupportScreens` (ticket queue, filters, status transitions, replies, private `internalNotes`, attachments, notification badges).
5. **Exit gate:** All `23` `:admin` unit/Robolectric tests pass.

### Phase 7 — Security Hardening & Full QA
1. Remediate all findings in `SECURITY_SPECIFICATION.md`:
   - **SEC-01 / SEC-02 / SEC-03:** Move business username/password verification server-side (Cloud Function minting Firebase Custom Auth Tokens, or Firebase Auth Email/Password) so **every** Firestore & Storage read/write requires verified `request.auth.uid == tenantUid || isAdmin()`.
   - **SEC-04:** Replace hardcoded admin email with Firebase Auth custom claims.
   - **SEC-05:** Clean `google-services.json` entries (only production `:app` and `:admin`).
   - **SEC-06:** Exclude Room databases from Auto Backup (or set `android:allowBackup="false"`).
   - **SEC-07:** Enable R8 `isMinifyEnabled = true` and `isShrinkResources = true` on release builds.
   - **SEC-08 / SEC-09 / SEC-10:** Upgrade PBKDF2 iterations, enable Play Integrity App Check, narrow `file_paths.xml` to `exports/` and `attachments/`.
2. Remove unused template dependencies (`retrofit`, `okhttp`, `moshi`, `firebase-ai`, etc.) to shrink APK size.
3. Run full test suites (`./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest`) + Firebase Emulator rules tests + all `40` manual QA checks from `TESTING_AND_QA_SPECIFICATION.md` on real Android devices (including RTL Urdu/Arabic, tablet layout, offline sync, CameraX, biometrics, WhatsApp).

### Phase 8 — Release Build & Play Store Deployment
1. Generate production **Upload Keystore** (store outside repo, enable Play App Signing).
2. Add release SHA-1 and SHA-256 fingerprints to Firebase Console.
3. Build signed App Bundles: `./gradlew :app:bundleRelease :admin:bundleRelease`.
4. Smoke-test release APKs derived via `bundletool` on physical devices.
5. Complete Play Console Data Safety form, privacy policy, and store listing metadata (title `<= 30` chars, no emojis/buzzwords).
6. Stage rollout via Internal Testing → Closed Testing → Production.

---

## 3. Recommended Fast-Track Alternative

Because `MAXBOOK-Clone/` (`MAXBOOK-Clone.zip`) already replicates `232/236` files byte-for-byte with `4` intentional isolation edits and sanitized Firebase templates, teams wanting to launch quickly should **start from `MAXBOOK-Clone/`** at **Phase 7** (attach clean Firebase credentials, run local Gradle builds/tests, remediate `SEC-01`..`SEC-10`, execute physical-device QA, then proceed to Phase 8) rather than re-typing all `56,060` lines from scratch.
