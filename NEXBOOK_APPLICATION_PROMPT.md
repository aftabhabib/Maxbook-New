# NEXBOOK Platform — Master Engineering & Application Specification Prompt

> **Document Purpose:** Complete, implementation-ready engineering specification for the **NEXBOOK** dual-application Android platform, extracted directly from the repository source code, Gradle configurations, Room schemas, domain engines, UI components, Firebase security rules, and automated test suites.
> **Audience:** Senior Android Engineers, UI/UX Architects, Full-Stack Firebase Engineers, QA Automation Engineers, and Google AI Studio Build agents maintaining or extending the platform.
> **Scope:** Covers both independent Android application modules in one Android Studio project (`:app` — **NEXBOOK Business** and `:admin` — **NEXBOOK CONSOLE**), plus shared root Firebase rules, documentation, and dual-APK deliverables.

---

## 1. Platform Overview & Dual-Application Architecture

**NEXBOOK** (*"Next-generation business software"*) is an enterprise multi-tenant SaaS accounting, inventory, Point-of-Sale (POS), and business-management suite packaged as **two completely independent Android applications** built from a single multi-module Gradle repository (`rootProject.name = "NEXBOOK"`):

1. **`:app` — NEXBOOK Business:** The offline-first ERP, double-entry accounting, multi-warehouse inventory, invoicing, WhatsApp CRM, 21-report analytics, and POS terminal used by business owners and authorized staff. Tenants authenticate primarily using administrator-provisioned **username/email + PBKDF2 password** (without a mandatory Google Sign-In screen), with optional linked Google Sign-In and a full **Interactive Demo Sandbox** (`NEXBOOK DEMO`).
2. **`:admin` — NEXBOOK CONSOLE:** The dedicated platform administration and internal accounting console used by authorized NEXBOOK platform administrators and co-admins (via Google Identity / Credential Manager). Administrators create and manage tenant business credentials, design unlimited custom subscription plans (`LITE`, `PRO`, `MAX`, plus custom plan keys), track subscription lifecycles, operate an internal double-entry Admin Billing & Accounting ledger, generate branded PDFs and `.xlsx`/`.csv` spreadsheets, and authorize co-admins by verified email.

### 1.1 Module Isolation Matrix (Mandatory Simultaneous Co-Installation)

Both applications **must** install, run, sync, and store files simultaneously on the same Android device without package, authority, preference, database, or WorkManager collisions:

| Dimension | `:app` (**NEXBOOK Business**) | `:admin` (**NEXBOOK CONSOLE**) |
| :--- | :--- | :--- |
| **Application ID** | `com.nexbook.business.cofxui` | `com.nexbook.admin.hubxzk` |
| **Namespace (`R` class)** | `com.example` | `com.nexbook.admin` |
| **Source Root Package** | `com.nexbook.business.*` (+ `com.example.MainActivity`, `com.example.NexbookApp`) | `com.nexbook.admin.*` (+ `AdminMainActivity`, `AdminApp`) |
| **Launcher Name (`app_name`)** | `NEXBOOK Business` | `NEXBOOK CONSOLE` |
| **Theme Style** | `Theme.Nexbook` | `Theme.NexbookAdmin` |
| **Room Database(s)** | `nexbook_business.db` + `nexbook_demo.db` (**Schema v5**, 29 entities, 13 DAOs) | `nexbook_admin.db` (**Schema v2**, 13 entities, 13 DAOs) |
| **Preferences DataStore** | `nexbook_prefs` (`AppPreferencesStore`) | `nexbook_admin_prefs` (`AdminPreferencesStore`) |
| **FileProvider Authority** | `${applicationId}.fileprovider` (`@xml/file_paths`) | `${applicationId}.fileprovider` (`@xml/admin_file_paths`) |
| **WorkManager Unique Work** | `nexbook_periodic_sync`, `nexbook_immediate_sync` (`SyncWorker`) | `nexbook_admin_periodic_sync`, `nexbook_admin_immediate_sync` (`AdminSyncWorker`) |
| **Notification Channel** | `nexbook_alerts` (Low-Stock Alerts) | None declared (`POST_NOTIFICATIONS` omitted) |
| **Hardware Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `CAMERA` (`required="false"`) | `INTERNET`, `ACCESS_NETWORK_STATE`, `USE_BIOMETRIC` |
| **Authentication Model** | Username/Email + PBKDF2 Password + Linked Google Sign-In + Interactive Demo | Google Identity (`GetGoogleIdOption` / `GetSignInWithGoogleOption`) verified against Primary Admin + `platformAdmins` / `platformAdminInvites` |
| **Prebuilt Root APK** | `./NEXBOOK-Business.apk` | `./NEXBOOK-Admin.apk` |

---

## 2. Build Toolchain, Dependencies & Repository Structure

### 2.1 Gradle Version Catalog (`gradle/libs.versions.toml`)

All versions are locked as a tested compatibility group. **Do not modify core toolchain versions (`agp`, `kotlin`, `googleDevtoolsKsp`, `compileSdk`, `targetSdk`, `minSdk`) unless explicitly required:**

- **AGP:** `9.1.1` (`com.android.application`)
- **Kotlin:** `2.4.21` (`kotlin-compose`, `kotlin-serialization`)
- **KSP:** `2.3.14` (`com.google.devtools.ksp`)
- **SDK Targets:** `compileSdk = 36` (minor API level 1), `targetSdk = 36`, `minSdk = 24`, JVM `VERSION_11`
- **Compose BOM:** `2024.09.00` (Material 3, UI, Graphics, Material Icons Core & Extended, UI Tooling & JUnit4 Test)
- **Navigation Compose:** `2.8.9` (`@Serializable` type-safe routes)
- **Lifecycle:** `2.8.7` (`lifecycle-runtime-ktx`, `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose`)
- **Activity Compose:** `1.10.1`
- **Room:** `2.7.0` (`room-runtime`, `room-ktx`, `room-compiler` via KSP; `room.schemaLocation` configured in both modules)
- **DataStore Preferences:** `1.1.7`
- **WorkManager:** `2.10.0` (`work-runtime-ktx`)
- **Firebase BOM:** `35.1.0` (`firebase-firestore`, `firebase-auth`; `firebase-ai`, `firebase-appcheck-*` remain commented out in `:app`)
- **Google Play Services / Auth:** `androidx.credentials:1.5.0`, `credentials-play-services-auth:1.5.0`, `googleid:1.1.1`
- **Coroutines:** `1.10.2` (`kotlinx-coroutines-android`, `core`, `play-services`, `test`)
- **Serialization:** `kotlinx-serialization-json:1.8.1`
- **Phone Formatting & Validation:** `com.googlecode.libphonenumber:libphonenumber:8.13.52`
- **Barcode & Camera (`:app` only):** `androidx.camera.*:1.5.0` (`camera2`, `core`, `lifecycle`, `view`), `com.google.mlkit:barcode-scanning:17.3.0`
- **Biometrics & Image Loading:** `androidx.biometric:1.1.0`, `io.coil-kt:coil-compose:2.7.0`
- **Testing:** `junit:4.13.2`, `androidx.test.ext:junit:1.3.0`, `androidx.test:core:1.6.1`, `androidx.test:runner:1.6.2`, `robolectric:4.16.1`, `espresso-core:3.7.0`
- **Plugins:** `secrets-gradle-plugin:2.0.1` (reading `.env` / `.env.example`), `google-services:4.5.0` (`MissingGoogleServicesStrategy.WARN`)
- **APK Optimization Rule:** Unused Tier C networking/AI dependencies (`retrofit`, `okhttp`, `moshi`, `play-services-location`, `firebase-ai`, `firebase-appcheck-*`, `accompanist-permissions`) remain commented out in `:app/build.gradle.kts` and omitted from `:admin/build.gradle.kts`.

### 2.2 Signing, Secrets & Root Repository Layout

- **Signing Configs (`app/build.gradle.kts` & `admin/build.gradle.kts`):** Preserve existing `signingConfigs` (`release` reading `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` / alias `upload`; `debugConfig` reading `${rootDir}/debug.keystore`) and `dependenciesInfo` (`includeInApk = false`, `includeInBundle = true`). Never hardcode keys in source; use `.env` / `.env.example` via Secrets Gradle Plugin (`BuildConfig`).
- **Root Deliverables & Firebase Artifacts:**
  - `settings.gradle.kts` (`rootProject.name = "NEXBOOK"`, `include(":app", ":admin")`)
  - `firebase.json` (Firestore named database `"ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa"`, emulator port `8085`, `rules: "firestore.rules"`)
  - `firestore.rules` (854 lines covering Admin, Co-Admin invites, Tenant directory, Email hash index, Subscription plans/history, Accounting, and isolated tenant data spaces)
  - `firestore.test.js` (1,091-line Mocha/Firebase Emulator security test suite)
  - `firebase-blueprint.json` (Firestore blueprint metadata)
  - `README.md`, `NEXBOOK_APPLICATION_PROMPT.md`, `NEXBOOK-Business.apk`, `NEXBOOK-Admin.apk`

---

## 3. Executive Product Scope & Tiered Feature Matrix

### 3.1 Tier A — Production Implemented Core Features (Both Applications)

#### A1. `:app` — NEXBOOK Business ERP
1. **Authentication, Demo Mode & Security Gates:**
   - **Username / Email + Password Login (`AuthScreen`):** Authenticates against Cloud Firestore `/businessUsers/{usernameKey}` and `/businessEmailIndex/{sha256EmailLower}`, or offline against encrypted/hashed `CachedBusinessUserEntity` (`PBKDF2WithHmacSHA256` 10,000 iterations with `sha256$` legacy fallback).
   - **Linked Google Sign-In:** Optional Credential Manager Google Sign-In resolves matching business account by verified email.
   - **Self-Service Account Recovery:** `AccountRecoveryDialog` logs a recovery ticket into `/recoveryRequests/{requestId}`.
   - **Interactive Demo Sandbox (`NEXBOOK DEMO`):** One-tap `Explore Interactive Demo` launches an isolated Room database (`nexbook_demo.db`) pre-seeded by `DemoDataSeeder` (`tenantUid = "demo_nexbook_showcase"`, zero Firestore writes, one-tap Reset Demo Data).
   - **Subscription Gate (`BlockedBusinessGate`):** Enforces real-time `SUSPENDED` status and `expiresAtEpochMs` expiration, showing clear plan/expiry details and sign-out/switch actions.
   - **Device Security:** Salted 5,000-round SHA-256 4–8 digit PIN (`AppPreferencesStore`) + `BiometricPrompt` lock gate (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).
2. **Guided Onboarding & Product Tour:**
   - **Interactive Glassmorphic Tour (`ProductTourScreen`):** 4 swipeable showcase slides (`HorizontalPager`) persisted via `tourCompleted`.
   - **Company Onboarding Wizard (`CompanySetupScreen`):** Legal/trade name, ISO currency + symbol, fiscal year start/end date pickers, searchable 45-country E.164 phone code selector (`CountryPhoneField`), optional tax registration & address, plus automatic seeding of **17 default double-entry COA accounts**, default **Main Store** warehouse, default **Sales Register** POS terminal, **6 payment modes**, **6 voucher series**, **4 tax codes**, **4 WhatsApp templates**, and **Owner** team member.
3. **Executive Home Dashboard (`HomeDashboardScreen`):**
   - Multi-company switcher, real-time subscription plan & expiry card, sync status pill (`Synced` / `Syncing` / `Pending (N)` / `Retry (N)`), **Cash + Bank KPI**, **Net Receivables**, **Net Payables**, **This Month Net Profit** & revenue/expense tiles, **Monthly Income vs Expense Canvas Bar Chart**, quick action grid (New Sale, Purchase, Receipt, Payment, POS, Scan SKU), **Recent Vouchers**, and **Low Stock Alerts**.
4. **Full Double-Entry Accounting & 12 Voucher Types (`VouchersScreen`, `VoucherEditorScreen`, `AccountingEngine`):**
   - **Sales & AR (4):** `SALES_INVOICE`, `QUOTATION` (non-posting until converted to `SALES_INVOICE`), `DELIVERY_NOTE` (non-posting until billed), `CREDIT_NOTE` (Sales Return).
   - **Purchases & AP (3):** `PURCHASE_BILL`, `PURCHASE_ORDER` (non-posting), `DEBIT_NOTE` (Purchase Return).
   - **Cash, Bank & GL (5):** `RECEIPT` (cash/bank inflow), `PAYMENT` (cash/bank outflow), `EXPENSE`, `CONTRA` (Cash ↔ Bank transfers), `JOURNAL` (manual multi-line Dr/Cr entries requiring `BigDecimal` debit == credit balance).
   - **Lifecycle Controls:** `DRAFT`, `POSTED`, `CANCELLED` (and `REVERSED` badge), voucher locking, auto-numbering (`VoucherSeries`), automatic balanced `JournalLineEntity` posting (`totalDebit == totalCredit` verified to 2dp `HALF_UP`), warehouse inventory +/- updates, COGS & inventory asset postings on goods invoices/credit notes, invoice settlement recalculation (`SETTLED`/`PARTIAL`), and non-destructive voucher reversal (`createReversalVoucher`).
5. **Multi-Warehouse Inventory & Barcode Engine (`InventoryScreen`, `BarcodeScannerDialog`):**
   - Product/Service (`GOODS`/`SERVICE`) CRUD, SKU/barcode/HSN/brand/category, cost & sales price, tax selection, reorder levels, serial/IMEI tracking toggle, `WarehouseStockEntity` per warehouse, **Direct Stock Adjustment** (`StockMovementEntity`), and live CameraX + ML Kit barcode scanner supporting **UPC/EAN/Code128/QR** (with `CAMERA` runtime permission flow & gallery/manual fallback).
6. **Point of Sale (POS) Terminal (`PosScreen`):**
   - Register selection (`PosRegisterEntity`) & Cash Drawer Shift tracking (`PosShiftEntity` — open with float, expected cash calculation, close with cash count & variance note).
   - Live item search + barcode scan + category chips, cart quantity/discount controls, walk-in or ledger customer selection, **Split Tender** checkout (`Cash` + `Card`/`Transfer`/`QR` via `PaymentModeEntity`), instant `SALES_INVOICE` + POS shift rollup, **A4 PDF** & **80mm/58mm Thermal Receipt** PDF preview/print/share, and direct WhatsApp receipt dispatch.
7. **21 Live Financial, Party, Sales/Purchase & Inventory Reports (`ReportsScreen`, `ReportCalculator`):**
   - **Financial (8):** `TRIAL_BALANCE`, `PROFIT_AND_LOSS`, `BALANCE_SHEET`, `CASH_FLOW`, `GENERAL_LEDGER`, `DAY_BOOK`, `CASH_BOOK`, `BANK_BOOK`.
   - **Party (4):** `CUSTOMER_LEDGER`, `SUPPLIER_LEDGER`, `RECEIVABLES`, `PAYABLES`.
   - **Sales & Purchase (4):** `SALES_REGISTER`, `PURCHASE_REGISTER`, `ITEM_SALES`, `ITEM_PURCHASES`.
   - **Inventory (5):** `STOCK_SUMMARY`, `WAREHOUSE_STOCK`, `STOCK_LEDGER`, `LOW_STOCK`, `INVENTORY_VALUATION`.
   - Custom `FROM`–`TO` date range filter, instant client recalculation, and **A4 Branded PDF** export (`PdfDocumentGenerator`).
8. **Business Hub (`MoreScreen`, `BusinessHubScreens`, `BusinessHubEditors`, `ManagementScreens`):**
   - **10 Master & Config Modules:** Parties (Customers/Suppliers/Both w/ E.164 WhatsApp & GST/NTN), Items, Chart of Accounts, Warehouses, Price Lists, Payment Modes, Taxes, Voucher Series, Recurring Templates, WhatsApp Templates.
   - **Management Screens (8):** Multi-Company Switcher (`CompaniesList`), Team & 6-Role RBAC Matrix (`TeamAndRoles`), CSV Import & Export (`DocumentsAndImportExport`), SHA-256 JSON Backup & Restore (`BackupAndRestore`), Audit Trail (`AuditHistory`), PIN & Biometrics (`SecuritySettings`), Theme & Notifications (`PreferencesSettings`), Help & About (`HelpAndAbout`).
9. **WhatsApp CRM Integration (`WhatsAppHelper`, `WhatsAppTemplateRegistry`):**
   - Tokenized templates (`{companyName}`, `{partyName}`, `{voucherNumber}`, `{date}`, `{amount}`, `{currency}`, `{balanceDue}`, `{paymentDetails}`) with 4 seeded presets, E.164 phone normalization (`libphonenumber`), targeted launch into WhatsApp (`com.whatsapp`) or WhatsApp Business (`com.whatsapp.w4b`), plus `ACTION_SEND` PDF share sheet.

#### A2. `:admin` — NEXBOOK CONSOLE
1. **Admin Identity & Animated Brand Entry:**
   - 950ms animated brand splash (`AdminAnimatedSplashOverlay`), Google Credential Manager sign-in (`AdminAuthScreen` / `AdminAuthHelper`), Primary Super Admin recognition (`aftabhabib.pk@gmail.com`), active co-admin authorization via `/platformAdmins/{uid}`, and **passwordless email-invite activation** (`/platformAdminInvites/{emailLower}` resolved automatically on Google sign-in without manual UID input).
2. **Platform Executive Overview (`AdminOverviewScreen`):**
   - Branded crimson-obsidian hero header displaying live MRR across active subscriptions, Active vs Suspended vs Expiring tenant metrics, custom plans count, subscription tier breakdown bars, and real-time recent admin audit events.
3. **Tenant & Credential Lifecycle Management (`BusinessUsersScreen`, `PasswordSecurity`):**
   - Provision new business accounts (`biz_<16hex>` tenant UID generation, 10k-iter PBKDF2 password hashing, strong random password generator, searchable 45-country E.164 phone picker, optional email for dual username/email sign-in, plan assignment, `No Expiry` / `30` / `90` / `365` days or custom expiry).
   - Edit tenant details, suspend/reactivate accounts immediately, reset business owner passwords, view per-tenant subscription change history, delete tenants cleanly (removing `businessUsers`, `businessEmailIndex`, and `tenantDirectory`), and export tenant directory to `.csv` or `.xlsx`.
4. **Unlimited Custom Subscription Plans Designer (`PlansDesignerScreen`, `AdminModels`):**
   - Built-in system plans (`LITE`, `PRO`, `MAX`) plus unlimited custom plan creation (`^[A-Z0-9_]{2,32}$`).
   - Edit, duplicate, activate/deactivate, delete custom plans, live card preview (`PlanLivePreviewDialog`), currency selection (`PKR`, `USD`, `SAR`, `AED`, `GBP`, `EUR`), billing cycles (`MONTHLY`, `QUARTERLY`, `YEARLY`, `CUSTOM`), duration/trial days, highlight badges, feature bullets, **7 numeric quotas** (`maxCompanies`, `maxBranches`, `maxWarehouses`, `maxItems`, `maxMonthlyVouchers`, `maxPosRegisters`, `maxStaffUsers`), and **5 feature flags** (`posEnabled`, `customWhatsappTemplates`, `csvImportExport`, `backupRestoreEnabled`, `auditTrailEnabled`, `multiBranchSync`).
5. **Internal Admin Billing & Counterparties (`AdminBillingScreen`):**
   - 4 sub-tabs (**Invoices**, **Payments**, **Parties**, **Taxes**): create subscription invoices/customer invoices/vendor bills/renewal notices with automatic double-entry AR/AP & Tax posting; record customer receipts or vendor payments settling open invoices; manage Customers/Suppliers/Both w/ E.164 phones; configure Tax Rates (`ZERO`, `GST18`, `VAT15`, custom). Native A4 PDF Invoice, Payment Receipt, and Party Statement preview/share/print.
6. **Internal Admin Double-Entry Accounting (`AdminAccountingScreen`, `AdminAccountingEngine`):**
   - 3 sub-tabs (**COA**, **Journals**, **General Ledger**): 10 seeded accounts (`1010..5100`), custom account creation, balanced manual multi-line journal entry creator (`BigDecimal` `HALF_UP` equality check), and running balance per account.
7. **Admin Financial Analytics & Multi-Format Exports (`AdminReportsScreen`, `AdminDocumentGenerator`, `AdminSpreadsheetExporter`):**
   - 5 live reports (**Trial Balance**, **Profit & Loss**, **Balance Sheet**, **Cash Flow**, **Business Revenue Report**) across **6 periods** (Today, This Month, Last Month, This Quarter, Year to Date, All Time).
   - Export any report as **Branded A4 PDF** (auto-paginated landscape/portrait), **RFC-4180 UTF-8 BOM `.csv`**, or **valid multi-sheet OpenXML `.xlsx`** workbook via system `FileProvider` share/print.
8. **Console Settings, Co-Admin Authorization & Sync (`AdminSettingsScreen`):**
   - Theme mode switcher (`LIGHT`/`DARK`/`SYSTEM`), Manual Firestore Outbox Sync + Sync Status banner, Export Business Directory (`.csv`/`.xlsx`), Co-Admin Invite by Google Email (removing manual Firebase UID requirement), active team/pending invite management, revoke access, and full Admin Audit Log access.

### 3.2 Tier B — Planned & Recommended Enhancements

1. **Cryptographic Session Binding (P0 Security Upgrade):** Issue Firebase Custom Auth Tokens via Cloud Functions upon `businessUsers` credential verification so Firestore rules require `request.auth != null && request.auth.token.tenantUid == userId` rather than unauthenticated `tenantDirectory` existence checks.
2. **True Costing Valuation & Multi-Currency FX:** Upgrade static `Item.costPrice` to true `FIFO` and `WEIGHTED_AVG` inventory valuation layers in `AccountingEngine`/`ReportCalculator`, plus transactional FX exchange rates for multi-currency vouchers.
3. **Complete POS & Register Parity:** Wire `PosScreen` to user-selected `PriceListEntity` (automatic tier pricing), non-default `VoucherSeriesEntity` prefixes, customer **Credit Limit** enforcement from `Party.creditLimit`, and per-line **Serial/IMEI** selection + deduction on sale.
4. **Accounting Safeguards:** Implement **Fiscal Lock Date** checks (`Company.fiscalLockEpochMs`) blocking backdated postings, `Item.allowNegativeStock` strict checkout guards, tax-inclusive (`taxInclusive`) reverse calculation UI in `VoucherEditorScreen`, and automatic **Voucher Reversal** UI in `:admin` (`AdminAccountingScreen`).
5. **Cloud Sync & Backup Completeness:** Include `SubscriptionPlanEntity` and `admin_*` billing attachments cleanly, implement remote Firestore → Room deletion tombstones, and store a cryptographic backup manifest (`version = 5`, `appId = BuildConfig.APPLICATION_ID`).
6. **Repository-Layer Plan Enforcement:** Mirror UI subscription checks (`csvImportExport`, `auditTrailEnabled`, `multiBranchSync`) directly inside `NexbookRepository` and `CsvImportExportManager` to prevent programmatic or deep-link bypasses.

### 3.3 Tier C — Optional Future Extensions

- Cloud AI financial insights / anomaly detection via **Firebase AI Logic** (`Firebase.ai` — currently commented out in `app/build.gradle.kts`) with zero client API keys.
- Direct Bluetooth ESC/POS thermal printer socket streaming (complementing existing 80mm/58mm PDF receipts).
- ZATCA / FBR QR e-Invoicing TLV signature block on sales invoice PDFs.
- Push notifications (FCM) for expiring subscriptions, due invoices, and admin recovery tickets.
- Multi-branch real-time stock transfer vouchers with in-transit warehouse state.

---

## 4. Architecture & Engineering Standards

### 4.1 Layered Clean MVVM + Offline-First Sync

Both `:app` and `:admin` strictly implement an offline-first unidirectional data architecture:

```
Jetpack Compose UI (@Composable Screens + NexbookFormDialog / AdminFormDialog)
        │  collectAsStateWithLifecycle() + typed callbacks
        ▼
ViewModel / Stateful Shell Coordinators (NexbookViewModel / AdminViewModel)
        │  StateFlow / combine() / Coroutines (Dispatchers.IO)
        ▼
Repository & Domain Engines (BigDecimal AccountingEngine / ReportCalculator / PasswordSecurity)
   ├── Local Source of Truth: Room SQLite (DAOs returning Flow<List<Entity>>)
   ├── Preferences & Session: Preferences DataStore
   └── Sync Outbox Queue: OutboxEntity / AdminOutboxEntity (Mutex-serialized push + Firestore Snapshot Listeners)
```

### 4.2 Manual Dependency Injection Container

- **No Hilt/Koin overhead:** Application classes (`NexbookApp` and `AdminApp`) instantiate and own lightweight singleton graphs:
  - `NexbookApp`: maintains **dual Room databases** (`NexbookDatabase.getInstance(this)` + `NexbookDatabase.getDemoInstance(this)`), shared `AppPreferencesStore`, `FirebaseFirestore`, dual `FirestoreSyncManager`s (`isDemo = false` vs `isDemo = true`), `BusinessAuthManager`, and dual `NexbookRepository` instances (`repository` + `demoRepository`), selecting dynamically based on `BusinessSession.isDemo`.
  - `AdminApp`: maintains `AdminDatabase`, `AdminPreferencesStore`, `FirebaseFirestore`, `AdminFirestoreManager`, and `AdminRepository`.
- **Periodic Background Sync:** Enqueued on `Application.onCreate()` via WorkManager (`ExistingPeriodicWorkPolicy.KEEP`, `NetworkType.CONNECTED`, 6-hour interval in Business, 12-hour interval in Admin). **Demo mode never schedules or uploads to Firestore.**

### 4.3 Mandatory Kotlin Precision, Concurrency & Safety Rules

1. **Exact Financial Arithmetic (`BigDecimal`):**
   - `Money` (`:app`) and `AdminMoney` (`:admin`) wrap `java.math.BigDecimal` at `RoundingMode.HALF_UP`, scale `2` for ledger amounts and scale `4` (`QTY_SCALE`) for quantities/unit prices.
   - **Forbidden:** Never use `Double` or `Float` for ledger totals, tax math, trial balance verification, or invoice settlement checks. All Room entities store canonical monetary strings (e.g., `"1250.00"`), converted cleanly via `Money.parse()` / `AdminMoney.parse()`.
   - Double-entry invariant enforced pre-commit: `totalDebit.compareTo(totalCredit) == 0`.
2. **Thread-Safe Sync & Transactions:**
   - Outbox flushes are serialized using Kotlin `kotlinx.coroutines.sync.Mutex` (`syncMutex` in both `FirestoreSyncManager` and `AdminFirestoreManager`).
   - Multi-table Room writes (e.g., voucher + lines + journal lines + stock adjustments + outbox) execute atomically inside `database.withTransaction { ... }`.
3. **Immutable UI State & Sealed Routing:**
   - Avoid `Any` and `unsafeCast`. Use sealed interfaces/classes for `@Serializable` navigation keys (`NexbookRoute`), auth results (`AuthResult`, `AdminAuthResult`), and structured domain enums.
   - Use `remember` and `derivedStateOf` inside heavy Composable tables/lists; keep screen files modular (< ~600–800 lines, split into `*Screens.kt` + `*Editors.kt`).

---

## 5. Unified NEXBOOK Branding & Material 3 Design System

### 5.1 Brand Palette & Color Tokens

Both applications share the official **NEXBOOK Red, White, Charcoal Black, and Warm Neutral** visual language defined in `Color.kt` + `Theme.kt` (`:app`) and `AdminTheme.kt` (`:admin`):

| Semantic Token | Light Mode Hex | Dark Mode Hex (Obsidian) | Purpose |
| :--- | :--- | :--- | :--- |
| **Primary Brand Red** | `#D91E2A` (`BrandRed` / `NexbookRed`) | `#FF525D` (`DarkPrimary` / `NexbookRedBright`) | Primary CTAs, active tabs, brand highlights |
| **Secondary / Accent** | `#F48116` (`BrandOrange`) / `#14090B` (`NexbookCharcoal` in Admin) | `#FFA73B` (`WarmOrange`) / `#E4DCDD` (Admin) | Highlights, badges, secondary actions |
| **Deep Brand Maroon** | `#5A0C14` (`DeepMaroon`) / `#2D060A` (`DarkMaroon`) | `#4E171D` (`primaryContainer`) | Hero headers, PDF table headers, splashes |
| **Background Canvas** | `#FAF8F8` (`SoftWarmWhite`) | `#130B0C` (`:app`) / `#120B0C` (`:admin`) | Scaffold backgrounds |
| **Elevated Card Surface** | `#FFFFFF` (`PureWhite`) | `#211516` (`:app`) / `#1E1315` (`:admin`) | Cards, sheets, form containers |
| **Card Border / Outline** | `#E3DADD` (`OutlineToken`) | `#49383B` (`:app`) / `#48363A` (`:admin`) | Crisp 1.dp Material 3 card outlines |
| **Primary Text** | `#1A1315` (`DarkText`) | `#FFFFFF` (`DarkTextPrimary`) | High-contrast legibility |
| **Muted / Secondary Text** | `#6B6064` (`:app`) / `#65595D` (`:admin`) | `#BDB3B5` (`:app`) / `#C2B7B9` (`:admin`) | Subtitles, metadata labels |
| **Semantic Status** | Success `#15803D`, Warn `#B45309`, Error `#B91C1C`, Info `#1D4ED8` | Success `#4ADE80`, Warn `#FBBF24` / `#FFA73B`, Error `#F87171`, Info `#60A5FA` | Financial gain/loss, sync status, tier badges |
| **Plan Tier Colors (Admin)** | Lite `#1D4ED8`, Pro `#D91E2A`, Max `#D97706` | Lite `#60A5FA`, Pro `#FF525D`, Max `#FFB74D` | Subscription cards & badges |

- **Glassmorphic Auth & Product Tour Palette (`ProductTourPalette`):** Deep obsidian-maroon gradient (`#170407` → `#44080F` → `#200509`) with translucent surface cards (`#FFFFFF` at 10% alpha) and crisp rim strokes for Auth & Onboarding Tour screens.

### 5.2 Bundled Local Typography (`res/font/*.ttf`)

Never use Downloadable Fonts (`ui-text-google-fonts`). Both modules ship local `.ttf` font files:
- **`PlusJakartaFamily` (`plus_jakarta_sans.ttf`):** `headlineLarge`/`Medium`/`Small`, `titleLarge`/`Medium` (bold geometric headings).
- **`InterFamily` (`inter.ttf`):** `titleSmall`, `bodyLarge`/`Medium`/`Small`, `labelLarge`/`Medium` (tabular readability in dense forms and ERP lists).
- **`JetBrainsMonoFamily` (`jetbrains_mono.ttf`):** `labelSmall` and `FittedMoneyText` financial amounts, SKU codes, invoice numbers, and trial balance columns.

### 5.3 Edge-to-Edge, Safe WindowInsets & Dialog System (Critical Engineering Standard)

Historical 3-button Android navigation bar overlap inside tall modal forms **must** remain permanently solved by using the shared safe dialog wrappers across both apps (`NexbookFormDialog` in `NexbookComponents.kt`, and `AdminSafeDialog` / `AdminFormDialog` in `AdminFormDialog.kt`):

1. **Activity Edge-to-Edge:** Call `enableEdgeToEdge()` in `MainActivity` and `AdminMainActivity`, combined with `android:windowSoftInputMode="adjustResize"` in both manifests and `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)` on all screens.
2. **Dialog Window Inset Compliance:**
   - All complex forms use `DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)`.
   - Inside the Dialog content, apply `SideEffect { (dialogView.parent as? DialogWindowProvider)?.window?.let { WindowCompat.setDecorFitsSystemWindows(it, false) } }`.
   - Measure `maxOf(dialogSafePadding, hostSafePadding)` across `WindowInsets.safeDrawing` + `WindowInsets.ime.bottom` inside a `BoxWithConstraints` container.
   - Structure every form dialog with a **Sticky Header** (title + subtitle + 48.dp close `IconButton`), a **`verticalScroll` Form Body (`Modifier.weight(1f, fill = false)`)**, an inline validation error banner, and a **Sticky Action Footer** (`Secondary/Destructive`, `Cancel`, `Save` at `minHeight = 48.dp`).

### 5.4 Adaptive Breakpoints, Icons & Accessibility

- **Adaptive Navigation:**
  - `:app` switches from `NavigationBar` (5 tabs) to `NavigationRail` at `maxWidth >= 600.dp`, with `AdaptiveTwoColumnRow` switching side-by-side forms cleanly (`NavContentWidth` constrained up to `840.dp`).
  - `:admin` switches from `NavigationBar` (5 tabs) to `NavigationRail` at `maxWidth >= 700.dp` with content constrained to `widthIn(max = 900.dp)`.
- **Adaptive Launcher Icons:** Both apps provide custom vector adaptive icons (`ic_launcher.xml` + `ic_launcher_round.xml` + `mipmap-*` + `nexbook_icon_mark` / `nexbook_logo_full` / splash drawables).
- **Accessibility & Testing Contract:** Every interactive element reserves >= `48.dp` touch targets, meaningful non-null `contentDescription` on actionable icons, and deterministic `Modifier.testTag("snake_case_name")` hooks on primary actions/tabs/buttons.

---

## 6. Startup Gates, Navigation & Screen Specifications

### 6.1 Startup & Session Gate State Machine

#### `:app` (`MainActivity` + `NexbookViewModel`)
1. **Unauthenticated (`session == null`)** → Renders `AuthScreen` (Username/Email + Password, Account Recovery, Google Sign-In, Explore Demo).
2. **App Lock Active (`appLockEnabled && hasPinConfigured && !unlocked`)** → Renders PIN Pad + automatic `BiometricPrompt` (when enabled).
3. **Blocked / Expired Subscription (`session.isBlockedOrExpired`)** → Renders `BlockedBusinessGate` (displays suspension reason or expiration date; sign-out / refresh / switch to Demo).
4. **Product Tour (`!preferences.tourCompleted && !session.isDemo`)** → Renders `ProductTourScreen` (4 swipeable slides).
5. **No Company Configured (`companies.isEmpty()`)** → Renders `CompanySetupScreen` (first-run wizard seeding COA, Warehouse, Register, Payment Modes, Taxes, Series, and WhatsApp Templates).
6. **Active ERP (`NexbookAppShell`)** → Renders persistent `DemoModeBanner` (when `session.isDemo == true`) + 5-tab bottom bar / rail + type-safe `NavHost`.

#### `:admin` (`AdminMainActivity` + `AdminViewModel`)
1. **Animated Brand Intro** → 950ms `AdminAnimatedSplashOverlay` (`#B60201` rounded badge + `nexbook_icon_mark` + `"NEXBOOK CONSOLE"` wordmark).
2. **Unauthenticated / Unauthorized** → `AdminAuthScreen` (Google Identity sign-in; auto-verifies Primary Admin `aftabhabib.pk@gmail.com`, existing `platformAdmins/{uid}`, or consumes pending `/platformAdminInvites/{emailLower}`).
3. **Active Console (`AdminAppShell`)** → Renders 5-tab bottom bar / rail + `NavHost` across 9 Console workspaces.

### 6.2 Complete Navigation Maps

- **`:app` (`NexbookRoute` `@Serializable` keys — 25 Routes):**
  - *5 Primary Tabs:* `Home`, `Vouchers`, `Pos`, `Reports`, `More`
  - *20 Secondary Routes:* `VoucherEditor(voucherId?, presetType?)`, `VoucherDetail(voucherId)`, `ReportDetail(reportType)`, `PartiesList`, `ItemsList`, `AccountsList`, `WarehousesList`, `PriceListsScreen`, `PaymentModesScreen`, `TaxesScreen`, `VoucherSeriesScreen`, `RecurringTemplatesScreen`, `WhatsAppTemplatesScreen`, `CompaniesList`, `TeamAndRoles`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`, `SecuritySettings`, `PreferencesSettings`, `HelpAndAbout` (every sub-screen wires top-bar Back + `BackHandler`).
- **`:admin` (`AdminRoute` — 9 Workspaces):**
  - *5 Primary Tabs:* `Overview`, `Tenants`, `Billing`, `Accounts`, `Console`
  - *4 Sub-Screens:* `PlansDesigner`, `AdminReports`, `SubscriptionHistory`, `AdminSettings` (each supports Back navigation).

---

## 7. Domain Engines & Core Business Logic

### 7.1 `:app` Accounting Engine (`AccountingEngine.kt`)

- **Auto-Seeded Chart of Accounts (17 Accounts across 5 Types):**
  - *Asset (5):* `1010 Cash in Hand`, `1020 Bank Account`, `1100 Accounts Receivable`, `1200 Inventory Asset`, `1300 Input Tax / GST Paid`
  - *Liability (3):* `2010 Accounts Payable`, `2100 Output Tax / Sales Tax`, `2200 Accrued Expenses`
  - *Equity (2):* `3010 Owner Capital`, `3100 Retained Earnings`
  - *Income (3):* `4010 Sales Revenue`, `4020 Service Revenue`, `4030 Other Income`
  - *Expense (4):* `5010 Cost of Goods Sold (COGS)`, `5020 Purchase Expense`, `5030 Operating Expenses`, `5040 Discount Allowed`
- **Posting Matrix:**
  - `SALES_INVOICE`: Dr Receivable (or Cash/Bank if immediate) / Cr Revenue + Output Tax; plus Dr COGS / Cr Inventory Asset for `GOODS` line items and decrement warehouse stock.
  - `CREDIT_NOTE`: Mirror reversal of `SALES_INVOICE` (Dr Revenue + Output Tax / Cr Receivable + Inventory stock restoration).
  - `PURCHASE_BILL`: Dr Inventory Asset (`GOODS`) / Purchase Expense (`SERVICE`) + Input Tax / Cr Accounts Payable; increments warehouse stock.
  - `DEBIT_NOTE`: Mirror reversal of `PURCHASE_BILL` + decrements warehouse stock.
  - `RECEIPT` / `PAYMENT` / `EXPENSE` / `CONTRA`: Dual-leg Cash/Bank ↔ Party/Expense/Cash-Bank postings + automatic `settledAmount` updates on linked open invoices/bills.
  - `JOURNAL`: Validated multi-line manual Dr/Cr rows (`totalDebit == totalCredit` strict equality).
  - `QUOTATION`, `PURCHASE_ORDER`, `DELIVERY_NOTE`: Non-posting operational documents convertible cleanly into posted vouchers.
  - `createReversalVoucher`: Creates a countering `JOURNAL` entry swapping every debit/credit leg and marks original `status = REVERSED`.

### 7.2 `:app` Report Calculator (`ReportCalculator.kt`)

Computes all **21 reports** dynamically from posted `JournalLineEntity` records, `VoucherEntity` headers, `PartyEntity`, `ItemEntity`, and `StockMovementEntity` within any `[fromEpochMs, toEpochMs]` range:
- **Financial (8):** `TRIAL_BALANCE` (Debit/Credit column totals verified equal), `PROFIT_AND_LOSS`, `BALANCE_SHEET` (Assets = Liabilities + Equity + Net Profit), `CASH_FLOW`, `GENERAL_LEDGER`, `DAY_BOOK`, `CASH_BOOK`, `BANK_BOOK`.
- **Party (4):** `CUSTOMER_LEDGER`, `SUPPLIER_LEDGER`, `RECEIVABLES`, `PAYABLES`.
- **Sales & Purchase (4):** `SALES_REGISTER`, `PURCHASE_REGISTER`, `ITEM_SALES`, `ITEM_PURCHASES`.
- **Inventory (5):** `STOCK_SUMMARY`, `WAREHOUSE_STOCK`, `STOCK_LEDGER`, `LOW_STOCK`, `INVENTORY_VALUATION`.

### 7.3 `:app` Role-Based Access Control (`RolePermissions.kt`)

**6 Roles (`OWNER`, `ADMIN`, `ACCOUNTANT`, `CASHIER`, `INVENTORY`, `VIEWER`) × 19 `AppPermission` flags** controlling dashboard financials, voucher CRUD, approvals/reversals, POS terminal & shift open/close, master edits, report views, CSV/Backup/Team/Company administration, and WhatsApp sharing.

### 7.4 `:admin` Accounting Engine (`AdminAccountingEngine.kt`)

Independent platform financial ledger for **NEXBOOK CONSOLE**:
- **10 Default Accounts:** `1010 Platform Cash`, `1020 Platform Bank`, `1100 Subscription Receivables`, `2010 Vendor Payables`, `2100 Tax Payable`, `3010 Platform Capital`, `4010 Subscription Revenue`, `4020 Service & Setup Revenue`, `5010 Cloud & Server Costs`, `5020 Operating Expenses`.
- **Documents & Auto-Postings:** `SUBSCRIPTION_INVOICE`, `CUSTOMER_INVOICE`, `VENDOR_BILL`, `RENEWAL_NOTICE` (`RENEWAL_NOTICE` stays non-posting; invoices & bills post AR/AP + Tax + Revenue/Expense automatically; `AdminPayment` settles invoices & posts Cash/Bank clearing).
- **5 Admin Reports across 6 `AdminReportPeriod`s:** Trial Balance, Profit & Loss, Balance Sheet, Cash Flow, and Business Revenue Report.

### 7.5 Security, Phone Validation, PDF, Spreadsheet & CRM Engines

- **Credential Hashing (`PasswordSecurity` in `:admin` & `BusinessAuthManager` in `:app`):** `PBKDF2WithHmacSHA256` with 10,000 iterations, CSPRNG 16-byte Base64 salt (`pbkdf2$10000$<saltB64>$<hashB64>`), constant-time verification (`MessageDigest.isEqual`), plus legacy `sha256$` fallback. Secure random generator excludes ambiguous characters.
- **International Phone Normalization (`PhoneNumberHelper` / `AdminPhoneHelper`):** Both modules embed **45 searchable countries** (incl. `+966`, `+92`, `+971`, `+44`, `+1`, etc.) with country flags, dialing codes, default country detection by currency/region, and Google `libphonenumber` strict E.164 normalization & national parsing.
- **Native PDF Generation (`PdfDocumentGenerator` in `:app`, `AdminDocumentGenerator` in `:admin`):** Android `android.graphics.pdf.PdfDocument` outputting multi-page portrait/landscape A4 financial reports, branded invoices (with company/platform logo, itemized tax breakdown, totals, notes), POS 80mm/58mm thermal receipts, and party statements.
- **Spreadsheet Engine (`AdminSpreadsheetExporter` in `:admin`, `CsvImportExportManager` in `:app`):**
  - UTF-8 BOM RFC-4180 CSV importer/exporter for Parties, Items, Vouchers, COA, Tenant Directory, and Financial Reports.
  - Hand-crafted valid **OpenXML `.xlsx`** ZIP archive generator in `:admin` supporting multi-sheet workbooks (`[Content_Types].xml`, `_rels/.rels`, `xl/workbook.xml`, `xl/styles.xml`, `xl/worksheets/sheetN.xml`) shared seamlessly via `FileProvider`.
- **Backup & Restore (`BackupRestoreManager` in `:app`):** Exports all companies, ledgers, POS shifts, and WhatsApp templates into a **SHA-256 checksum-verified JSON snapshot** and atomically restores to Room while queuing Firestore outbox sync.

---

## 8. Local Persistence & Subscription Engine Design

### 8.1 Subscription Plans & Quota Enforcement (`SubscriptionPlanEntity` & `PlanDefinition`)

Both applications share the same normalized plan schema (`LITE`, `PRO`, `MAX`, and unlimited Admin-created custom plans matching `^[A-Z0-9_]{2,32}$`):

| Entitlement Field | LITE Default | PRO Default | MAX Default |
| :--- | :---: | :---: | :---: |
| **Default Price (PKR/mo)** | `2,500` | `7,900` | `19,500` |
| **Max Companies** | `1` | `3` | `99` (Unlimited-tier) |
| **Max Branches** | `1` | `3` | `25` |
| **Max Warehouses** | `1` | `5` | `50` |
| **Max Items / SKUs** | `200` | `2,500` | `100,000` |
| **Max Monthly Vouchers** | `250` | `5,000` | `100,000` |
| **Max POS Registers** | `0` (POS disabled) | `3` | `25` |
| **Max Staff Users** | `2` | `10` | `100` |
| **Feature Flags** | All `false` (`posEnabled=false`, etc.) | `posEnabled`, `customWhatsappTemplates`, `csvImportExport`, `backupRestoreEnabled`, `auditTrailEnabled` (`multiBranchSync=false`) | All `true` (`posEnabled`..`multiBranchSync`) |

Supported plan currencies: **`PKR`, `USD`, `SAR`, `AED`, `GBP`, `EUR`**. Billing cycles: **`MONTHLY`, `QUARTERLY`, `YEARLY`, `CUSTOM`**.

### 8.2 Room Database Schemas

- **`:app` — `NexbookDatabase` (Version `5`, 29 Entities, 13 DAOs):**
  - *Core Masters (10):* `CompanyEntity`, `AccountEntity`, `PartyEntity`, `WarehouseEntity`, `ItemEntity`, `WarehouseStockEntity`, `TaxRateEntity`, `PriceListEntity`, `PaymentModeEntity`, `VoucherSeriesEntity`
  - *Transactions & Inventory (6):* `VoucherEntity`, `VoucherLineEntity`, `JournalLineEntity`, `VoucherSettlementEntity`, `StockMovementEntity`, `RecurringTemplateEntity`
  - *POS & CRM (4):* `PosRegisterEntity`, `PosShiftEntity`, `WhatsAppTemplateEntity`, `TeamMemberEntity`
  - *System, Sync & Subscription (9):* `OutboxEntity`, `AuditEventEntity`, `SubscriptionPlanEntity` (v4), `CachedBusinessUserEntity` (v4/v5), plus full relational indexes & foreign keys.
  - *Migrations:* Explicit `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5` (`app/schemas/2.json`, `4.json`, `5.json` stored on disk).
- **`:admin` — `AdminDatabase` (Version `2`, 13 Entities, 13 DAOs):**
  - `BusinessUserEntity`, `SubscriptionPlanEntity`, `SubscriptionHistoryEntity`, `PlatformAdminEntity`, `PlatformAdminInviteEntity` (v2), `AdminAuditLogEntity`, `AdminAccountEntity`, `AdminJournalEntryEntity`, `AdminTaxRateEntity`, `AdminCounterpartyEntity`, `AdminInvoiceEntity`, `AdminPaymentEntity`, `AdminOutboxEntity`.
  - *Migrations:* Explicit `MIGRATION_1_2` (`admin/schemas/1.json`, `2.json` stored on disk).

---

## 9. Cloud Firestore Architecture, Security Rules & Play Policy

### 9.1 Top-Level Collections (`firestore.rules` & `firebase.json`)

Named Firestore instance: **`ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa`**.

| Collection | Purpose | Read / Write Access (Verified Rules) |
| :--- | :--- | :--- |
| `/businessUsers/{usernameKey}` | Provisioned tenant login profile, PBKDF2 hash, plan, status, `tenantUid`, expiry | Public single `get` (non-list) for login; `list` & `write` require Active Platform Admin |
| `/businessEmailIndex/{emailHash}` | SHA-256(emailLower) → `usernameKey` lookup index | Public single `get`; `write` requires Active Platform Admin |
| `/tenantDirectory/{tenantUid}` | Authoritative tenant status (`ACTIVE`/`SUSPENDED`), `planId`, `expiresAtEpochMs` | Public `get`; `write` requires Active Platform Admin |
| `/subscriptionPlans/{planId}` | Global live subscription tier definitions & feature flags | Public `get` + `list` (so logged-in Business clients receive live tier changes); `write` requires Active Platform Admin |
| `/subscriptionHistory/{recordId}` | Audit trail of tenant plan assignments & expiries | Active Platform Admin read/write only |
| `/platformAdmins/{uid}` | Authorized Console admin profiles & roles (`SUPER_ADMIN`, `PLATFORM_ADMIN`, `SUPPORT`) | Self-read (`auth.uid == uid`), Primary Super Admin (`aftabhabib.pk@gmail.com`), or Active Admin |
| `/platformAdminInvites/{emailLower}` | Email-based co-admin invite grants (activated without manual UID input) | Invited verified Google email can `get`/mark consumed; Active Admin full CRUD |
| `/recoveryRequests/{requestId}` | Business user password/account recovery tickets | Public create (validated ticket schema); Active Admin read/update/delete |
| `/adminAuditLogs/{logId}` | Console activity audit stream | Active Platform Admin read/create; **immutable (`update`/`delete` denied)** |
| `/adminAccounts`, `/adminJournalEntries`, `/adminTaxRates`, `/adminCounterparties`, `/adminInvoices`, `/adminPayments` | Admin Console internal ERP & billing ledgers | Active Platform Admin read/write only (with balanced Journal Entry checks) |
| `/users/{userId}/{subcollection}/{docId}` | Tenant Business ERP workspace (`companies`, `accounts`, `parties`, `items`, `vouchers`, `voucherLines`, `journalLines`, `posRegisters`, `posShifts`, `auditEvents`, etc.) | Primary Firebase Auth UID match **OR** active `biz_<16hex>` tenant check (`isBusinessTenantOwner`) |

### 9.2 Google Play Policy Compliance

- Never request broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`); all file/backup/CSV imports and PDF/XLSX exports run strictly through Android's Storage Access Framework (`ActivityResultContracts.OpenDocument` / `CreateDocument`) and `FileProvider`.
- Camera permission (`CAMERA`) is marked `required="false"` and requested strictly at runtime inside `BarcodeScannerDialog` (`RequestPermission`).
- No Dynamic Code Loading (`.dex`, `.jar`, `.so`). Concise compliant app titles (`NEXBOOK Business`, `NEXBOOK CONSOLE`).

---

## 10. Automated Testing & Production Release Verification

### 10.1 Existing Automated Test Suites

- **`:app/src/test/` (JVM + Robolectric):**
  - `AccountingAndReportUnitTest`: Double-entry journal balancing, `Money` BigDecimal rounding, `ReportCalculator` Trial Balance/P&L/BS consistency.
  - `PosAndTemplatesTest`: POS split tender math, shift cash variance, WhatsApp template token substitution, `RolePermissions` 6×19 RBAC matrix.
  - `BusinessAuthAndPlanTest`: PBKDF2 / SHA-256 verification, 45-country `PhoneNumberHelper` E.164 normalization, plan expiry & quota boundaries.
  - `NexbookDatabaseRobolectricTest`: Room v5 database initialization, `MIGRATION_2_3`, `DemoDataSeeder` completeness, `AppPreferencesStore` PIN hashing & session flow.
  - `PdfValidationAndAssetTest` + `TestShadowPdfDocument`: Validated A4 & 80mm thermal PDF layout rendering and asset loading.
  - `NexbookUiSmokeTest`: Compose UI render smoke test verifying core screens and tags.
- **`:admin/src/test/` (JVM + Robolectric):**
  - `AdminSecurityAndPlanUnitTest`: PBKDF2 10k-iteration password hashing & salt randomness, `biz_<16hex>` generation, custom plan ID regex (`^[A-Z0-9_]{2,32}$`), `AdminPhoneHelper` 45-country E.164 formatting, double-entry `AdminAccountingEngine` reports.
  - `AdminDatabaseRobolectricTest`: Room v2 persistence, `MIGRATION_1_2`, `AdminOutboxEntity`, `AdminPreferencesStore`.
  - `AdminUiSmokeTest`: Compose render check (`AdminOverviewScreen` at `360dp` compact width).
- **Root Firebase Security Suite (`firestore.test.js`):**
  - 7 Mocha test groups executed via Firebase Emulator Suite (`port 8085`) validating multi-tenant isolation, active/suspended/expired gating, primary admin & email-invite activation, immutable audit logs, balanced journal validation, and custom subscription plan rules.

### 10.2 Build & Release Commands

```bash
# 1. Verify Debug Compilation & Unit/Robolectric Tests (Both Modules)
./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest

# 2. Verify Firebase Firestore Rules Against Local Emulator
firebase emulators:exec --only firestore "npx mocha firestore.test.js"

# 3. Build Release / Installable APKs & Stage to Project Root
./gradlew :app:assembleRelease :admin:assembleRelease
# (Or :app:assembleDebug :admin:assembleDebug for debug-keystore testing)
# Output staging: ./NEXBOOK-Business.apk and ./NEXBOOK-Admin.apk
```

---

## 11. Senior Engineering Audit: Verified Gaps, Inconsistencies & Improvement Roadmap

Direct inspection of the complete repository revealed the following concrete security trade-offs, technical gaps, and inconsistencies to prioritize in subsequent releases:

### P0 — Critical Security & Architectural Priorities

1. **Unauthenticated `biz_<16hex>` Tenant Firestore Access (`firestore.rules`):**
   - *Finding:* Because `:app` authenticates business owners via username/password against `/businessUsers/{usernameKey}` without creating a Firebase Auth user (`FirebaseAuth.currentUser == null`), `firestore.rules` authorizes `/users/{userId}/...` via `exists(/tenantDirectory/{userId})` (`status == 'ACTIVE'`) without requiring `request.auth != null`. Worse, `canListUserSpace(userId)` (line 55) checks only `isValidTenantUid(userId)` (`^biz_[a-f0-9]{16}$`) **without checking `status == 'ACTIVE'` or `expiresAtEpochMs`**.
   - *Remediation:* Deploy a lightweight HTTPS Callable Cloud Function (`loginBusinessUser`) that verifies PBKDF2 credentials server-side and returns a **Firebase Custom Auth Token** carrying `{ tenantUid, planId }`, then update `firestore.rules` to strictly enforce `request.auth != null && request.auth.token.tenantUid == userId` on both `get` and `list`.
2. **Android Auto-Backup Exposes SQLite Room Databases (`backup_rules.xml` & `admin_backup_rules.xml`):**
   - *Finding:* Both manifests enable `android:allowBackup="true"`. While `nexbook_prefs.preferences_pb` and `nexbook_admin_prefs.preferences_pb` are excluded, neither `backup_rules.xml` nor `admin_backup_rules.xml` excludes the SQLite databases (`nexbook_business.db`, `nexbook_demo.db`, `nexbook_admin.db`), which contain cached business credentials (`CachedBusinessUserEntity` / `BusinessUserEntity`), customer PII, and financial ledgers.
   - *Remediation:* Explicitly exclude `database` domains (`nexbook_business.db*`, `nexbook_demo.db*`, `nexbook_admin.db*`) or set `android:allowBackup="false"`, relying on Cloud Firestore + encrypted JSON snapshots instead.
3. **Client-Side & Rules-Side Hardcoded Super Admin Email:**
   - *Finding:* `aftabhabib.pk@gmail.com` is hardcoded in `AdminMainActivity`, `AdminAuthHelper`, `AdminSettingsScreen`, and `firestore.rules`. Additionally, both `app/google-services.json` and `admin/google-services.json` contain unused client entries from unrelated package IDs (`ai.desimeals.pk`).
   - *Remediation:* Migrate super-admin privilege to Firebase Auth Custom Claims (`role: "SUPER_ADMIN"`) and clean legacy package blocks out of `google-services.json` via Firebase Console regeneration.

### P1 — Functional Parity, Persistence & Plan Enforcement Gaps

4. **Repository-Layer Plan Enforcement Bypass Risk:**
   - *Finding:* `NexbookRepository` strictly enforces `maxCompanies`, `maxWarehouses`, `maxItems`, `maxMonthlyVouchers`, `maxPosRegisters`, `maxStaffUsers`, `posEnabled`, `customWhatsappTemplates`, and `backupRestoreEnabled`, **but** `csvImportExport`, `auditTrailEnabled`, and `multiBranchSync` are gated primarily in UI menus (`MoreScreen` / `HomeDashboardScreen`) rather than inside `CsvImportExportManager` or repository write paths.
   - *Remediation:* Enforce `PlanEntitlement` capability checks inside `NexbookRepository` and `CsvImportExportManager` alongside UI locks.
5. **Admin Ledger Hardcoded Account Fallback IDs & Missing Reversal Flow:**
   - *Finding:* `AdminBillingScreen` / `AdminAccountingEngine` fall back to fixed account IDs (`"acc_ar"`, `"acc_ap"`, `"acc_tax"`, `"acc_sub_rev"`) when creating invoices/payments, which could mispost if an admin deletes/renames default accounts; `AdminJournalEntryEntity` tracks a `reversed` flag, yet `AdminAccountingScreen` lacks a "Reverse Entry" action button.
   - *Remediation:* Guard default system COA accounts against deletion and add non-destructive one-tap Journal Reversal UI in `AdminAccountingScreen`.
6. **Inventory Costing & Pos Checkout Validation (`:app`):**
   - *Finding:* `ItemEntity` supports `ValuationMethod` (`WEIGHTED_AVG`, `FIFO`, `SPECIFIC`) and `allowNegativeStock` / `trackSerials`, and `PartyEntity` defines `creditLimit`, while `VoucherLineEntity` holds `taxInclusive`; however, runtime postings still rely largely on static `Item.costPrice` without true FIFO lot consumption, UI-level tax-inclusive reverse calculation, strict serial/IMEI deduction, or POS credit-limit warnings.
   - *Remediation:* Implement FIFO/Weighted-Average stock layer tracking in `AccountingEngine`, serial picker dialog at POS/Invoice dispatch, and real-time `Party.creditLimit` checks.
7. **Cloud Sync Deletion Tombstones & Firestore Blueprint Drift:**
   - *Finding:* `firebase-blueprint.json` documents an older subset of collections (omitting `platformAdminInvites`, `businessEmailIndex`, `subscriptionHistory`, and all 6 `admin*` accounting collections). Outbox deletion sync also needs consistent tombstone propagation across multi-device sessions so deleted masters do not reappear from stale snapshots.
   - *Remediation:* Update `firebase-blueprint.json` to match `firestore.rules` 1:1 and propagate soft-delete `isDeleted = true` tombstones before purging local records.

### P2 — Code Quality, Copy Accuracy & Build Optimization

8. **Stale UI Copy & Backup Schema Version Strings (`:app`):**
   - *Finding:* `ManagementScreens.kt` displays `"Schema v3"`, `"Room v3"`, and `"100% Free Business Accounting..."` (lines 461, 808, 816) despite Room having upgraded to **v5** and subscription gating being active. Similarly, `BackupRestoreManager.kt` tags snapshots with `schemaVersion = 3` and hardcoded `appId = "com.nexbook.business"` instead of `BuildConfig.APPLICATION_ID` (`com.nexbook.business.cofxui`), and omits `SubscriptionPlanEntity`.
9. **Missing Historical Room Schema Files (`:app`):**
   - *Finding:* `app/schemas/` contains `2.json`, `4.json`, and `5.json`, missing `1.json` and `3.json`. Preserve complete migration snapshots (`1..5`) for deterministic Room schema verification tests.
10. **Release ProGuard / R8 Optimization:**
    - *Finding:* Both `app/build.gradle.kts` and `admin/build.gradle.kts` ship `release` builds with `isMinifyEnabled = false`, leaving `NEXBOOK-Business.apk` (`53.3 MB`) and `NEXBOOK-Admin.apk` (`30.5 MB`) unshrunk and unobfuscated.
    - *Remediation:* Enable `isMinifyEnabled = true` and `isShrinkResources = true` in both modules after verifying Kotlin Serialization, Room, Firestore, and Credential Manager keep rules in `proguard-rules.pro`.
