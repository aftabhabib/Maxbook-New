# NEXBOOK — Complete Android Application Master Prompt & Engineering Specification

> **Document Role:** Authoritative, implementation-ready master prompt and architectural specification for the **NEXBOOK** native Android business accounting, Point of Sale (POS), inventory, ledger, and multi-company ERP application.  
> **Target Consumers:** Google AI Studio Build, Senior Android Engineers, QA/Test Engineers, Security Reviewers, and Release Managers.  
> **Commercial & AI Policy:** 100% free utility with **no Google Play Billing**, subscriptions, paywalls, or trial gates; **no AI/LLM runtime chatbot** unless explicitly activated in future Tier C work.

---

## 1. Document Control & Verified Project Identity

| Attribute | Verified Value in Repository | Governance & Notes |
|---|---|---|
| **Launcher / Project Name** | `NEXBOOK` (`settings.gradle.kts`, `res/values/strings.xml`) | AI Studio workspace metadata sets `"NEXBOOK PRO"` (`metadata.json`). Keep `app_name` and `rootProject.name` synced if intentionally renamed. |
| **Brand Tagline** | `Next-generation business software.` | Displayed across Auth, Onboarding, About, and every PDF report footer (`NEXBOOK • Next-generation business software`). |
| **Application ID** | `com.nexbook.business.gdvfvw` (`app/build.gradle.kts`) | Keep immutable across future builds/updates. Backup metadata payload records `"com.nexbook.business"`. |
| **Android Namespace** | `com.example` (`app/build.gradle.kts`) | `MainActivity`, `NexbookApp`, and generated `R`/`BuildConfig` live in `com.example`; all business/data/UI modules live under `com.nexbook.business.*`. |
| **Build Toolchain** | AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14` | Defined in `gradle/libs.versions.toml`; Java 11 source/target compatibility. |
| **SDK Targets** | `compileSdk = 36` (minor 1), `targetSdk = 36`, `minSdk = 24` | `testOptions.unitTests.isIncludeAndroidResources = true`; Play signing configs (`release` + `debugConfig`) immutable. |
| **UI Stack** | Jetpack Compose BOM `2024.09.00`, Material 3, Navigation Compose `2.8.9` | Type-safe `@Serializable` routes (`kotlinx-serialization-json 1.8.1`). |
| **Local Persistence** | Room `2.7.0` (`nexbook_business.db`, **version 2**, 18 tables) + DataStore `1.1.7` | Offline-first source of truth with `MIGRATION_1_2` preserving v1 installs. |
| **Cloud Backend** | Firebase BOM `35.1.0` (`firebase-auth`, `firebase-firestore`) | Named Firestore DB: `ai-studio-android-nexbook-5ab59caf-4199-4951-b9eb-e4670c008f1e` (`res/values/firebase_applet_config.xml`). |
| **Authentication** | Jetpack Credential Manager `1.5.0` + `googleid 1.1.1` | Google Sign-In only (`GetGoogleIdOption` / `GetSignInWithGoogleOption`); anonymous auth strictly prohibited. |
| **Hardware & Media** | CameraX `1.5.0` + ML Kit Barcode Scanning `17.3.0`, Biometric `1.1.0`, Coil `2.7.0` | On-device barcode/QR checkout scanning; Photo Picker (`PickVisualMedia`) for logos/item photos. |
| **Background & Telecom** | WorkManager `2.10.0`, Google `libphonenumber 8.13.52` | Periodic + on-demand sync and low-stock notifications; E.164 phone parsing defaulting to `PK` (`+92`) & `PKR`. |

---

## 2. Executive Product Vision & Tiered Capability Scope

**NEXBOOK** is an offline-first, multi-company, double-entry accounting, Point of Sale (POS), and warehouse inventory ERP application built for SMEs, wholesalers, retail counters, distributors, and service businesses. While tuned out of the box for Pakistan (`PK`, `+92`, `PKR`, `Asia/Karachi`, July–June fiscal year), it supports multi-currency books (`PKR`, `USD`, `AED`, `GBP`, `EUR`, `SAR`, `JPY`, etc.) and international E.164 phone validation.

| Tier | Scope | Status |
|---|---|---|
| **Tier A (Core Accounting, POS, Templates & PDF Engine)** | Google Sign-In, App Lock (PIN + Biometric), Multi-Company book isolation, 10-account COA seeding, Double-Entry `AccountingEngine` (12 voucher types + reversals), Full POS Terminal (multi-register, shift open/close/expected cash reconciliation, cash drawer in/out, CameraX + ML Kit barcode scanner, split/partial/credit checkout, POS returns/refunds, held/suspended carts, A4 + 80mm + 58mm thermal receipts, reprint counter), Party CRM & WhatsApp Statements, 21 Real-Time Financial/Party/Sales/Stock Reports, Customizable WhatsApp Report Templates for all 21 reports, Unified Branded PDF Generator (auto A4 portrait/landscape, compact margins, multi-page headers/footers, `%PDF-` validation, `Downloads/NEXBOOK` MediaStore export, Share, Print, External Viewer), CSV Import/Export, SHA-256 JSON Backup v2 (v1 compatible), 6-role × 19-permission RBAC + Audit Trail, Offline-First Room v2 + Firestore Sync + WorkManager. | **Implemented** |
| **Tier B (Planned Advanced ERP Modules)** | Live Moving Weighted-Average & FIFO Cost Layers, Batch/Lot & Expiry UI Enforcement, Atomic Sequential Voucher Numbering, Quotation One-Tap Conversion to Sales Invoice, Strict Posted-Voucher Immutability & Cancellation Action, Bill-by-Bill Invoice Payment Allocation & Ageing (`0-30/31-60/61-90/90+`), Multi-Rate Tax Masters & Input/Output GST Registers, Cheque/PDC & Bank Reconciliation, Recurring Invoices & Sales/Purchase Orders, Cost Centres / Projects, Credit-Limit Enforcement & Automated Due Reminders, True Multi-UID Cloud Collaboration (cross-UID Firestore team ACLs), Period Closing / Year-End Rollover, Full String-Resource Localization & Urdu RTL Support. | **Planned / Roadmap** |
| **Tier C (Optional Future Cloud/AI Extensions)** | Firebase AI Logic (`Firebase.ai`) receipt/invoice scanning & financial Q&A, WhatsApp Cloud API automated payment reminders, Regional E-Invoicing / Tax Authority integrations. *(Keep unused AI, Retrofit, OkHttp, Moshi, and Location libraries commented out in `app/build.gradle.kts` until explicitly activated.)* | **Optional / Deferred** |

---

## 3. Verified Codebase & Resource Inventory

```text
/
├── NEXBOOK_APPLICATION_PROMPT.md          # Authoritative master specification (this document)
├── build.gradle.kts                       # Root Gradle build configuration
├── settings.gradle.kts                    # rootProject.name = "NEXBOOK", include(":app")
├── gradle/libs.versions.toml              # Centralized version catalog
├── firebase.json / firebase-blueprint.json / firestore.rules / firestore.test.js
├── metadata.json                          # AI Studio metadata ("NEXBOOK PRO", server-side Gemini capability preserved)
├── .env.example                           # Secrets template
└── app/
    ├── build.gradle.kts                   # App config, immutable signingConfigs, dependencies
    ├── google-services.json               # Firebase project configuration
    ├── proguard-rules.pro                 # R8/ProGuard keep rules
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml        # Permissions, WhatsApp <queries>, FileProvider
        │   ├── java/com/example/
        │   │   ├── MainActivity.kt        # Edge-to-edge FragmentActivity, Auth + Biometrics + VM host
        │   │   ├── NexbookApp.kt          # Application singleton graph & WorkManager init
        │   │   └── ui/theme/*             # Unused template theme files (cleanup candidate)
        │   ├── java/com/nexbook/business/
        │   │   ├── domain/model/
        │   │   │   ├── DomainEnums.kt             # 6 Roles, 19 Permissions, Voucher/Report/POS/Theme enums
        │   │   │   ├── DomainModels.kt            # Immutable domain models (Company..WhatsAppReportTemplate)
        │   │   │   ├── Money.kt                   # BigDecimal currency/qty math & formatting
        │   │   │   ├── PhoneNumberHelper.kt       # Offline libphonenumber E.164 validation & country picker
        │   │   │   ├── AccountingEngine.kt        # 10 default accounts, buildPosting (incl. POS splits), buildReversal
        │   │   │   ├── ReportCalculator.kt        # Live aggregations across 21 reports, dashboards, ledgers
        │   │   │   └── WhatsAppTemplateRegistry.kt# 21 report template defaults, placeholder tokens & rendering
        │   │   ├── data/
        │   │   │   ├── local/{RoomEntities,NexbookDaos,NexbookDatabase}.kt   # 18 entities, v2, MIGRATION_1_2
        │   │   │   ├── prefs/AppPreferencesStore.kt
        │   │   │   ├── remote/{FirestoreErrorHandler,FirestoreModels,FirestoreSyncManager}.kt
        │   │   │   ├── repository/NexbookRepository.kt
        │   │   │   ├── tools/{PdfDocumentGenerator,BackupRestoreManager,CsvImportExportManager,WhatsAppStatementHelper}.kt
        │   │   │   └── work/SyncWorker.kt
        │   │   └── ui/
        │   │       ├── auth/{AuthScreen,CredentialManagerHelper}.kt
        │   │       ├── onboarding/CompanySetupScreen.kt
        │   │       ├── navigation/{NexbookRoutes,NexbookAppShell}.kt
        │   │       ├── state/NexbookViewModel.kt
        │   │       ├── theme/{Color,Theme,Type}.kt
        │   │       ├── components/{NexbookComponents,PdfPreviewDialog}.kt
        │   │       └── screens/
        │   │           ├── HomeDashboardScreen.kt
        │   │           ├── VouchersScreen.kt / VoucherEditorScreen.kt / VoucherDetailScreen.kt
        │   │           ├── ReportsScreen.kt / HubScreen.kt / MoreScreen.kt
        │   │           ├── PartiesScreen.kt / InventoryScreen.kt / AccountsScreen.kt
        │   │           ├── PosScreens.kt / PosBarcodeScannerSheet.kt
        │   │           ├── WhatsAppTemplatesScreen.kt
        │   │           └── ManagementScreens.kt
        │   └── res/
        │       ├── drawable/{ic_launcher_background,ic_launcher_foreground,splash_icon_inset,splash_screen_layer}.xml
        │       ├── drawable/{nexbook_icon_mark,nexbook_logo_full}.png   # Alpha-transparent brand PNGs
        │       ├── font/{inter,jetbrains_mono,plus_jakarta_sans}.ttf
        │       ├── mipmap-*/ic_launcher*.{xml,png}
        │       ├── values/{colors,strings,themes,firebase_applet_config}.xml
        │       ├── values-v31/themes.xml
        │       └── xml/{backup_rules,data_extraction_rules,file_paths}.xml
        └── test/java/
            ├── com/example/{ExampleUnitTest,ExampleRobolectricTest}.kt
            └── com/nexbook/business/{AccountingAndReportUnitTest,NexbookDatabaseRobolectricTest,NexbookUiSmokeTest,PosAndTemplatesTest,PosAndTemplatesUiTest,PdfValidationAndUiTest}.kt
```

---

## 4. Architecture & Kotlin Implementation Standards

### 4.1 Clean Layered Offline-First MVVM Architecture
- **Presentation Layer (`ui/`)**: Stateless Jetpack Compose screens consuming a unified `StateFlow<NexbookUiState>` via `collectAsStateWithLifecycle()`. UI screens emit typed callbacks/intents to `NexbookViewModel` and never execute database or network I/O directly (heavy PDF/CSV exports inside UI callbacks run strictly on `Dispatchers.IO` with loading indicators and duplicate-tap guards).
- **ViewModel & Reactive Pipeline (`NexbookViewModel`)**: Combines user-scoped `companiesFlow`, `prefsFlow`, `activeCompanyFlow` (`flatMapLatest`), `mastersFlow`, `ledgerFlow`, `posFlow` (registers, shifts, cash movements, held carts), `templatesFlow`, `adminFlow`, `repository.syncState`, `_dateFilter`, and `_statusBanner` into a single `StateFlow<NexbookUiState>` (`SharingStarted.WhileSubscribed(5000L)`).
- **Domain Layer (`domain/model/`)**: 100% pure Kotlin (`Money`, `AccountingEngine`, `ReportCalculator`, `PhoneNumberHelper`, `RolePermissions`, `WhatsAppTemplateRegistry`) with zero Android framework dependencies, guaranteeing fast deterministic JVM testing.
- **Data Layer (`data/`)**:
  - `NexbookRepository` acts as the transactional authority: enforces `RolePermissions.requirePermission(...)`, executes multi-table Room writes + `SyncOperationEntity` enqueues + `AuditEventEntity` creation inside `database.withTransaction { ... }`, and schedules `SyncWorker.enqueueImmediate()`.
  - `FirestoreSyncManager` manages `Mutex`-serialized push syncs and live Firestore snapshot listeners scoped to `/users/{uid}/...` across 17 subcollections.

### 4.2 Mandatory Coding Standards
1. **Monetary & Quantity Integrity**: Never use `Float` or `Double` for currency, tax, discount, or stock. Use `BigDecimal` via `Money` (`MONEY_SCALE = 2`, `QUANTITY_SCALE = 3`, `RoundingMode.HALF_UP`), persisted as canonical strings across Room, Firestore, and JSON backups.
2. **Structured Concurrency**: Use `viewModelScope` / `SupervisorJob` (`NonCancellable` for cleanup on sign-out); always rethrow `CancellationException`. Run `PdfDocument` rendering, `PdfRenderer` bitmaps, `MediaStore` writes, and file I/O on `Dispatchers.IO`.
3. **Constructor Injection**: Provide singletons lazily from `NexbookApp` and inject into `NexbookViewModel` via `viewModelFactory` (no unnecessary DI framework bloat). Keep unused dependencies commented out in `app/build.gradle.kts`.
4. **Error & State Modeling**: Wrap async mutations and document/sync operations in `Result<T>`, surfacing clear messages via `SnackbarHost` or inline validation banners.

---

## 5. UI/UX Design System, Branding & Responsive Standards

### 5.1 Color System (`com.nexbook.business.ui.theme`)
- **Executive FinTech Brand Identity**: `BrandRed` (`#D91E2A`), `BrightRed` (`#EF323D`), `DeepMaroon` (`#5A0C14`), `DarkMaroon` (`#2D060A`), `BrandOrange` (`#F48116`), `WarmOrange` (`#FFA73B`).
- **Light Mode Surface Hierarchy**: `SoftWarmWhite` (`#FAF8F8`) background, `PureWhite` (`#FFFFFF`) elevated cards, `SubtleSurface` (`#F3EFF0`), `PaleRose` (`#FCECEE`), `DarkText` (`#1A1315`), `MutedText` (`#6B6064`), hairline `OutlineToken` (`#E3DADD`).
- **Dark Mode Obsidian Surfaces**: `DarkBackground` (`#110B0C`), `DarkSurface` (`#1B1214`), `DarkSurfaceVariant` (`#261A1D`), `DarkSurfaceHigh` (`#332327`), `DarkTextPrimary` (`#F7ECEE`), `DarkTextSecondary` (`#C7B7BC`), `DarkPrimary` (`#FF5E66`), `DarkOutline` (`#473439`).
- **Semantic Tokens (`LocalNexbookColors`)**: Exposes `success`/`successContainer`/`onSuccessContainer`, `warning`/`warningContainer`/`onWarningContainer`, `error`/`errorContainer`/`onErrorContainer`, `info`/`infoContainer`/`onInfoContainer`, `heroStart`/`heroEnd`/`heroAccent`, `tableHeaderBg`, `cardBorder`, `chartIncome`, `chartExpense`, and `surfaceSubtle` across `SYSTEM`, `LIGHT`, and `DARK` modes.

### 5.2 Typography (`Type.kt`)
Bundled local `.ttf` font assets under `res/font/` (never Google Downloadable Fonts):
- **Headings / Display**: `PlusJakartaFamily` (`plus_jakarta_sans.ttf`) — tightened negative tracking on `displaySmall` (`30.sp`), `headlineMedium` (`24.sp`), and `headlineSmall` (`20.sp`).
- **UI Body & Labels**: `InterFamily` (`inter.ttf`) — clean legibility for tables, menus, forms, and badges.
- **Financial Figures & Identifiers**: `JetBrainsMonoFamily` (`jetbrains_mono.ttf`) paired with `fontFeatureSettings = "tnum"` on KPI/ledger amounts for strict vertical decimal alignment.

### 5.3 Visual Polish, Charts & Branding Integrity
- **Genuine Alpha Transparency**: `nexbook_icon_mark.png` and `nexbook_logo_full.png` must maintain true 8-bit PNG alpha transparency (verified by unit tests checking corner `alpha == 0` and center `alpha > 200`), free of opaque white backgrounds or artificial boxes on light/dark/maroon surfaces.
- **Custom Adaptive Icon & Splash**: `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `mipmap-anydpi-v26/ic_launcher*.xml`, and `values-v31/themes.xml` (`splash_icon_inset.xml`).
- **Shared Visual Components (`NexbookComponents.kt`)**:
  - `NexbookTabHeader`: Unified top-of-tab title/subtitle + optional company/sync chip.
  - `MetricSummaryCard`: 3.dp top accent strip, 10.dp rounded icon badge, `tnum` monetary value via `FittedMoneyText`, hairline border.
  - `FinancialComparisonChart`: Custom Compose `Canvas` grouped bar chart with horizontal 25%/50%/75% reference gridlines and baseline comparing Cash Flow, Income vs Expenses, and Sales vs Purchases.
  - `CompanyLogoAvatar`: Uses `ContentScale.Fit` on transparent surfaces, gracefully falling back to initial badge when no logo is configured.
  - `FittedMoneyText`: Auto-scales currency strings down (`16.sp` → `10.5.sp`) and wraps before truncating any financial figure.

### 5.4 Edge-to-Edge, Window Size Classes & Accessibility
- **Edge-to-Edge Insets**: `MainActivity` enables `enableEdgeToEdge()`. `NexbookAppShell` applies `WindowInsets.systemBars.union(WindowInsets.displayCutout)` on top-level tabs and `WindowInsets(0)` on secondary routes (which each declare `WindowInsets.safeDrawing` on their own `Scaffold`) plus `.consumeWindowInsets(innerPadding)`, preventing bottom navigation bars from overlapping scrollable content.
- **Responsive Breakpoints (`BoxWithConstraints`)**:
  - Viewport width `< 600.dp`: Bottom `NavigationBar` with hairline divider.
  - Viewport width `>= 600.dp`: Side `NavigationRail` with `NexbookCompactBrandBadge` header, `VerticalDivider`, and `widthIn(max = 1080.dp)` centered content pane.
  - `PosTerminalScreen`: Adapts between split-pane desktop/tablet layout (searchable item catalog left, active cart + checkout right) and compact single-pane catalog + persistent bottom cart bar & `ModalBottomSheet` on phones.
  - `HomeDashboardScreen`, `DateRangeFilterBar`, and `PdfPreviewDialog` adapt column counts and action button rows dynamically based on `maxWidth` and `fontScale`.
- **Accessibility & QA**: Minimum `48.dp` touch targets (`NexbookDimens.MinTouchTarget`), meaningful `contentDescription` on all interactive icons/images, and `Modifier.testTag(...)` on all primary triggers, inputs, and scrollable containers.

---

## 6. Navigation Architecture & Screen Specifications

### 6.1 Startup & Security Gates (`MainActivity` + `NexbookAppShell`)
1. **Authentication Gate**: Unauthenticated users see `AuthScreen` (DeepMaroon hero gradient, `NexbookFullBrandLogo`, `BUSINESS ACCOUNTING • POS • LEDGERS` badge, grouped capability card, auto One-Tap via `GetGoogleIdOption`, and `Continue with Google` CTA via `GetSignInWithGoogleOption` + Firebase Auth).
2. **App Lock Gate**: When `appLockEnabled == true` and not unlocked for the current session, `AppLockOverlay` enforces PIN (`verifyPin`) or `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).
3. **Onboarding Gate**: Signed-in users with zero non-archived companies enter `CompanySetupScreen(isFirstCompany = true)` to configure business name, profile, logo, currency, E.164 phone, and financial year, automatically seeding the 10 system accounts, Main Warehouse, default POS Register (`REG-01`), and all 21 WhatsApp templates.

### 6.2 Complete Type-Safe Navigation Graph (`NexbookRoute` — 25 Destinations)
- **5 Primary Tabs**:
  1. `Home` (`HomeDashboardScreen`): Financial Snapshot hero card (company switcher sheet, sync status badge, Cash & Bank + Net Profit chips), `DateRangeFilterBar`, 4 Quick Entry tiles (`Sale`, `Purchase`, `Receipt`, `Payment`), 6 KPI cards, `FinancialComparisonChart`, Low-Stock & Draft alert banners, and Recent Vouchers.
  2. `Vouchers` (`VouchersScreen`): Tab header, live summary strip, search input, category chips (`All`, `Sales`, `Purchases`, `Cash & Bank`, `Journal & Adj`, `Inventory`), status chips (`All`, `Draft`, `Posted`, `Cancelled`, `Reversed`), voucher list, and grouped FAB sheet for all 12 `VoucherType`s.
  3. `Reports` (`ReportsHubScreen`): Financial Snapshot summary card, `DateRangeFilterBar`, quick card to `WhatsAppTemplates`, and searchable/filterable directory of all **21 `ReportType`s**.
  4. `Hub` (`HubScreen`): Active book card, **Point of Sale** highlight card (`POS Terminal`, `POS Registers & Shifts`), Master Records launchers (`Parties & CRM Ledgers`, `Inventory & Warehouses`, `Chart of Accounts`), 6 operational quick vouchers (`Bank Transfer`, `Cash Transfer`, `Stock Adjustment`, `Stock Transfer`, `Journal Voucher`, `Quotation`), and Low-Stock alert banner.
  5. `More` (`MoreScreen`): Company profile/sync card, 4 structured sections — **Business** (`Companies & Books`, `POS Registers & Shifts`, `Team & Roles`), **Data & Control** (`WhatsApp Templates`, `CSV Import & Export`, `Backup & Restore`, `Audit Trail`), **Security & Preferences** (`App Lock & Biometrics`, `Appearance & Sync`), **Support** (`Help & About`, `Product Tour`) — plus Sign Out confirmation.
- **20 Secondary Routes**:
  - `CompanySetup(companyId?)`, `CompaniesList`
  - `VoucherEditor(voucherId?, initialType)`, `VoucherDetail(voucherId)`
  - `ReportDetail(reportType)`
  - `PartiesList`, `PartyDetail(partyId)`
  - `InventoryHome` (4 tabs: `Items`, `Warehouses`, `Movements`, `Low Stock` + A4 PDF Stock/Reorder export)
  - `AccountsList` (filterable COA + per-account ledger sheet + COA & Account Ledger PDF export)
  - `PosTerminal`, `PosRegisters`
  - `WhatsAppTemplates`
  - `TeamAndRoles`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`
  - `SecuritySettings`, `PreferencesSettings`, `HelpAndAbout`, `ProductTour`

---

## 7. Domain Logic, Accounting, POS & Reporting Specifications

### 7.1 Role-Based Access Control (6 Roles × 19 Permissions)
Enforced via `RolePermissions` (`DomainEnums.kt`) inside `NexbookRepository`:

| Role | Granted Permissions |
|---|---|
| `OWNER` | All 19 permissions (`VIEW_REPORTS`, `CREATE_VOUCHER`, `EDIT_VOUCHER`, `REVERSE_VOUCHER`, `DELETE_VOUCHER`, `MANAGE_PARTIES`, `MANAGE_INVENTORY`, `MANAGE_ACCOUNTS`, `EXPORT_DOCUMENTS`, `BACKUP_RESTORE`, `MANAGE_COMPANY`, `MANAGE_USERS`, `USE_POS`, `POS_DISCOUNT`, `POS_PRICE_OVERRIDE`, `POS_PARTIAL_PAYMENT`, `POS_REFUND`, `MANAGE_REGISTERS`, `MANAGE_WHATSAPP_TEMPLATES`). |
| `ADMIN` | All except `MANAGE_COMPANY`. |
| `ACCOUNTANT` | Accounting, Voucher CRUD/Reverse, Parties, Accounts, Reports, Exports, POS (`USE_POS`, `POS_REFUND`, `POS_PARTIAL_PAYMENT`), and `MANAGE_WHATSAPP_TEMPLATES`. |
| `SALES` | Reports, Create/Edit Vouchers, Parties, Exports, POS (`USE_POS`, `POS_DISCOUNT`, `POS_PARTIAL_PAYMENT`, `POS_REFUND`). |
| `INVENTORY` | Reports, Create Voucher, `MANAGE_INVENTORY`, `EXPORT_DOCUMENTS`. |
| `VIEWER` | `VIEW_REPORTS`, `EXPORT_DOCUMENTS` (strict read-only). |

### 7.2 Seeded Chart of Accounts (`AccountingEngine.defaultAccounts`)
Each new company seeds 10 protected system accounts (`systemAccount = true`):
- `1010` Cash in Hand (`ASSET`/`CASH`) · `1020` Main Bank Account (`ASSET`/`BANK`) · `1100` Accounts Receivable (`ASSET`/`RECEIVABLE`) · `1200` Inventory Stock (`ASSET`/`INVENTORY`)
- `2010` Accounts Payable (`LIABILITY`/`PAYABLE`) · `2100` Sales Tax / GST Payable (`LIABILITY`/`TAX`)
- `3010` Owner's Capital (`EQUITY`/`GENERAL`) · `4010` Sales Revenue (`INCOME`/`SALES`)
- `5010` Cost of Goods Sold (`EXPENSE`/`PURCHASE`) · `5100` Operating Expenses (`EXPENSE`/`GENERAL`)

### 7.3 Double-Entry Posting & Reversal Engine (`AccountingEngine`)
Every posted voucher enforces `totalDebit.compareTo(totalCredit) == 0`:
- **`SALES_INVOICE` (`SINV`) & POS Sales**: Debits split settlement accounts (`CASH`/`BANK`/`CARD`) + `Accounts Receivable` (for `CREDIT` splits or unpaid partial balance) + `COGS` (`sum(qty * item.costPrice)`); Credits `Sales Revenue` (`netBeforeTax`) + `Sales Tax / GST Payable` + `Inventory Stock` (`COGS`); emits `OUT` `StockMovement`s.
- **`SALES_RETURN` (`SRTN`) & POS Refunds**: Debits `Sales Revenue` + `Tax` + `Inventory Stock`; Credits cash/bank/card/AR refund accounts + `COGS`; emits `IN` `StockMovement`s.
- **`QUOTATION` (`QUOT`)**: Non-posting estimate (zero journal or stock impact).
- **`PURCHASE_INVOICE` (`PINV`) / `PURCHASE_RETURN` (`PRTN`)**: Debits/Credits `Inventory Stock` (or `Operating Expenses` for non-item bills) + `Tax` vs `Accounts Payable`/Cash/Bank; emits `IN`/`OUT` stock movements.
- **`RECEIPT` (`RCPT`) / `PAYMENT` (`PYMT`)**: Debits/Credits Cash or Bank account vs Counter Party (`AR`/`AP`) or Counter Account.
- **`CASH_TRANSFER` (`CTRF`) / `BANK_TRANSFER` (`BTRF`)**: Debits `targetAccountId`, Credits `accountId` (requiring distinct accounts).
- **`JOURNAL` (`JRNL`)**: Multi-line manual `DR`/`CR` entry validated for strict `Sum DR == Sum CR > 0`.
- **`STOCK_ADJUSTMENT` (`STKA`) / `STOCK_TRANSFER` (`STKT`)**: Adjusts `Inventory Stock` vs `Operating Expenses` on adjustment; transfers `OUT` source warehouse and `IN` destination warehouse on `STOCK_TRANSFER`.
- **`buildReversal`**: Posts compensating journal flipping all `debit <-> credit`, marks original journal `reversed = true`, negates all `StockMovement.quantityDelta` rows, locks voucher status to `REVERSED`, and logs an immutable `AuditEvent`.

### 7.4 Point of Sale (POS) Workflows (`PosScreens.kt`, `PosBarcodeScannerSheet.kt`, `NexbookRepository`)
1. **Register & Shift Lifecycle**: Multi-register configuration (`PosRegister`: warehouse, cash account, bank account, custom receipt header/footer); Shift open with opening float, live sales tender breakdown (`cashSalesTotal`, `bankSalesTotal`, `cardSalesTotal`, `creditSalesTotal`, `cashRefundsTotal`), drawer `CASH_IN` / `CASH_OUT` (`RegisterCashMovement`), and shift closing calculating `expectedCash` vs `actualCashCounted` and `cashVariance`.
2. **Checkout & Barcode Scanning**: Live catalog search + category filtering, item image/stock badges, CameraX + ML Kit `BarcodeScanning` (`PosBarcodeScannerDialog`) with torch toggle and manual barcode/SKU fallback, line qty/discount/price override, invoice-level discount, split-payment tender dialog (`CASH`, `BANK`, `CARD`, `CREDIT`), tendered & change calculation, and hold/resume cart (`SuspendedPosCart`).
3. **POS Returns & Reprint Audit**: Searchable POS receipt history, partial/full item return quantities (`completePosReturn`), and `reprintCount` increment tracked on receipts (`REPRINT COPY #N`).

### 7.5 Live Reporting & WhatsApp Templates (`ReportCalculator`, `WhatsAppTemplateRegistry`)
- **21 Reports across 4 Categories**:
  - *Financial (8)*: `TRIAL_BALANCE`, `PROFIT_AND_LOSS`, `BALANCE_SHEET` (injects live Net Profit into Liabilities & Equity), `CASH_FLOW`, `GENERAL_LEDGER`, `DAY_BOOK`, `CASH_BOOK`, `BANK_BOOK`.
  - *Party (4)*: `CUSTOMER_LEDGER`, `SUPPLIER_LEDGER`, `RECEIVABLES`, `PAYABLES`.
  - *Sales & Purchase (4)*: `SALES_REGISTER`, `PURCHASE_REGISTER`, `ITEM_SALES`, `ITEM_PURCHASES`.
  - *Inventory (5)*: `STOCK_SUMMARY`, `WAREHOUSE_STOCK`, `STOCK_LEDGER`, `LOW_STOCK`, `INVENTORY_VALUATION`.
- **Dynamic WhatsApp Templates**: Built-in templates + custom editor (`WhatsAppTemplatesScreen`) with 11 common tokens (`{company_name}`, `{report_title}`, `{start_date}`, `{end_date}`, `{report_date}`, `{generated_date}`, `{currency}`, `{selected_entity}`, `{row_count}`, `{footer_summary}`, `{top_rows}`) and report-specific financial tokens, persisted per company and resettable individually or globally.

---

## 8. PDF Generation, Branding & Document Export Specifications

Implemented in `PdfDocumentGenerator.kt` and `PdfPreviewDialog.kt`:
1. **A4 & Thermal Page Geometry**:
   - Compact margins (`marginH = 28f`, `marginTop = 24f`, `footerReserved = 32f`), zero unused whitespace.
   - `PdfOrientation.AUTO` selects A4 Landscape (`842x595` pt) for `>= 6` column tables (e.g., Party Statement, Stock Summary, Chart of Accounts) or wide text tables, and A4 Portrait (`595x842` pt) for vouchers and narrow reports.
   - POS Receipts support A4 Invoice (`595pt`), 80mm Thermal (`227pt`), and 58mm Thermal (`164pt`).
2. **Company Branding & Hierarchy**:
   - First page header draws the company's uploaded `logoBase64` aspect-preserved via `computeFitRect` (falling back cleanly to transparent `nexbook_icon_mark`), company name, phone/email/website, address/city, Tax ID/Reg #, document title, doc/period reference, and currency/filter metadata.
   - Continuation pages (`page >= 2`) use a compact 1-line `drawContHeader` (`< 50%` of first-page header height) and repeat column headers whenever rows continue.
   - `rebalanceSlicesWithSummary` prevents lonely totals-only overflow pages when feasible, and `drawAmountOnlyVoucherSummaryBox` formats non-line vouchers (`RECEIPT`, `PAYMENT`, `CASH_TRANSFER`, `BANK_TRANSFER`).
   - Footer stamps `nexbook_icon_mark`, `"NEXBOOK • Next-generation business software"`, generation timestamp, and `"Page X of Y"`.
   - `isNumericHeader` uses exact/token matching (`dr`, `cr`, `qty`, `disc`, `debit`, `credit`, `balance`, etc.) so text columns like `"Description"` stay left-aligned while numeric columns right-align.
3. **Export Integrity & Delivery**:
   - Atomic `%PDF-` header & byte-length validation (`writeValidatedPdf`, `isValidPdfFile`).
   - Background `Dispatchers.IO` generation with `LinearProgressIndicator` and duplicate-tap guards across Reports, Voucher Detail, Party Detail, Inventory & Low Stock, Chart of Accounts, Account Ledger sheet, and POS Receipts.
   - One-tap **Download** to `Downloads/NEXBOOK` via `MediaStore.Downloads` (zero storage permissions on API 29+), **Save As** (`CreateDocument`), **Share** (`FileProvider`), **WhatsApp** (`com.whatsapp` / `com.whatsapp.w4b` + PDF attachment), **Print** (`PrintManager`), and **Open External Viewer** (`ACTION_VIEW`).

---

## 9. Database Design, Sync Architecture & Security Rules

### 9.1 Room Local Database (`NexbookDatabase`, **version 2**, `nexbook_business.db`)
18 entities with `MIGRATION_1_2` upgrading v1 schemas safely without destructive fallback; every business entity is indexed by `(userId, companyId)`:
1. `companies` (`CompanyEntity` — includes `website`, `logoBase64`)
2. `accounts` (`AccountEntity`)
3. `parties` (`PartyEntity`)
4. `warehouses` (`WarehouseEntity`)
5. `items` (`ItemEntity` — includes `imageBase64`)
6. `vouchers` (`VoucherEntity` — includes `isPosTransaction`, `registerId`, `shiftId`, `cashierName`, `paymentBreakdownJson`, `paidAmount`, `changeAmount`, `invoiceDiscountAmount`, `returnSourceVoucherId`, `reprintCount`)
7. `voucher_lines` (`VoucherLineEntity`)
8. `journal_entries` (`JournalEntryEntity`)
9. `journal_lines` (`JournalLineEntity`)
10. `stock_movements` (`StockMovementEntity`)
11. `team_members` (`TeamMemberEntity`)
12. `audit_events` (`AuditEventEntity`)
13. `sync_operations` (`SyncOperationEntity` — FIFO sync outbox with retry status & error tracking)
14. `pos_registers` (`PosRegisterEntity`)
15. `pos_shifts` (`PosShiftEntity`)
16. `register_cash_movements` (`RegisterCashMovementEntity`)
17. `suspended_carts` (`SuspendedCartEntity`)
18. `whatsapp_templates` (`WhatsAppTemplateEntity`)

### 9.2 DataStore & WorkManager
- `AppPreferencesStore` (`nexbook_prefs`): stores `theme_mode`, `language_code`, `app_lock_enabled`, `biometric_enabled`, `pin_hash` (`SHA-256`), `low_stock_alerts`, `tour_completed`, `last_sync_epoch_ms`, and per-UID `active_company_${uid}`.
- `SyncWorker`: Runs every 15 minutes (`NetworkType.CONNECTED`) and immediately after repository mutations; flushes `sync_operations` and posts low-stock alerts (`POST_NOTIFICATIONS` checked at runtime on API 33+).

### 9.3 Firestore Blueprint & Zero-Trust Rules (`firestore.rules` + `firebase-blueprint.json`)
- **Paths**: `/users/{userId}` and 17 subcollections (`companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucherLines`, `journalEntries`, `journalLines`, `stockMovements`, `teamMembers`, `auditLogs`, `posRegisters`, `posShifts`, `registerCashMovements`, `suspendedCarts`, `whatsappTemplates`).
- **Rule Enforcement**: Global deny-all default; strict `request.auth != null && request.auth.uid == userId`; regex ID validation (`^[a-zA-Z0-9_\-]+$`); `hasAll`/`hasOnly`/`affectedKeys().hasOnly(...)` schema validation; `ts <= request.time` server timestamps; immutable `userId`, `companyId`, `createdAt`; protected system accounts (`systemAccount == false` for delete); locked `REVERSED` vouchers (only `reprintCount` & `updatedAt` updatable); immutable `journalLines`, `stockMovements`, `registerCashMovements`, and append-only `auditLogs`; locked closed `posShifts`.

### 9.4 Play Policy & Permissions
- Only declares `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (runtime-checked API 33+), `USE_BIOMETRIC`, and `CAMERA` (`android.hardware.camera required="false"`, requested at runtime only inside `PosBarcodeScannerDialog` with manual input fallback).
- Zero storage permissions: uses `ActivityResultContracts.PickVisualMedia`, `OpenDocument`/`CreateDocument`, and `MediaStore.Downloads` (`IS_PENDING`).
- Declares `<queries>` for `com.whatsapp` and `com.whatsapp.w4b`.

---

## 10. Engineering Audit: Verified Gaps, Inconsistencies & Improvement Roadmap

Inspected directly from the live repository — preserve all existing working features while resolving these verified gaps in subsequent milestones:

### 10.1 Build, Identity & Dead Code Inconsistencies
1. **Package & Naming Split**: `app/build.gradle.kts` mixes `namespace = "com.example"` (`MainActivity`/`NexbookApp` in `com.example`) with `applicationId = "com.nexbook.business.gdvfvw"`, `com.nexbook.business.*` packages, `BackupRestoreManager.appId = "com.nexbook.business"`, and `metadata.json` `"NEXBOOK PRO"` vs `app_name = "NEXBOOK"`. Keep `applicationId` locked for continuity; consolidate unused template files cleanly.
2. **Unused Template Assets**: `app/src/main/java/com/example/ui/theme/{Color.kt,Theme.kt,Type.kt}` (`MyApplicationTheme`) and legacy `purple_*`/`teal_*` tokens in `res/values/colors.xml` are dead code.
3. **`google-services.json` Extra Clients**: Contains unrelated legacy client package entries alongside `com.nexbook.business.gdvfvw`; strip unused OAuth clients before Store submission.
4. **Release R8/Proguard Disabled**: `release` build sets `isMinifyEnabled = false`; before enabling R8 (`isMinifyEnabled = true`, `isShrinkResources = true`), add explicit keep rules in `proguard-rules.pro` for `kotlinx.serialization`, `@Keep` Firestore DTOs, Room, and Credential Manager.

### 10.2 Database, Sync & Security Gaps
5. **Room Schema Export & Foreign Keys**: `NexbookDatabase` sets `exportSchema = false` (v2 tables include foreign keys via `MIGRATION_1_2`, but `RoomEntities.kt` still lacks declared `@ForeignKey` annotations on v1 core entities like `VoucherLineEntity`/`JournalLineEntity` and lacks exported `schemas/` JSON files for `MigrationTestHelper`).
6. **Firestore Sync Edge Cases (`FirestoreSyncManager`)**:
   - Snapshot listeners upsert `snap.toObjects(...)` (`if (list.isNotEmpty())`) without inspecting `DocumentChange.Type.REMOVED`, so remote deletions or deleting the last item remotely are not purged from Room.
   - `BackupRestoreManager.restoreBackupAtomic` replaces Room rows directly without queuing `SyncOperationEntity` operations, leaving Firestore stale after a local restore.
   - `teamMembers` & `firestore.rules` remain single-UID (`request.auth.uid == userId`), meaning multi-user team collaboration across separate Google accounts requires migrating company access to shared `/companies/{companyId}/members/{uid}` ACLs.
7. **Auto Backup & PIN Salt Hardening**:
   - `AndroidManifest.xml` has `android:allowBackup="true"` with empty placeholder `backup_rules.xml` and `data_extraction_rules.xml`; exclude `nexbook_prefs` (`pin_hash`) and sensitive unencrypted stores explicitly.
   - `AppPreferencesStore` hashes lock PINs with a static `"nexbook:$pin"` salt instead of a per-install CSPRNG salt + Android Keystore `PBKDF2`/`SecretKey`.

### 10.3 Accounting, Inventory & Voucher Logic Gaps
8. **Dynamic Costing & Batch/Expiry UI**: `Item.valuationMethod` (`WEIGHTED_AVG`, `FIFO`) and `trackBatch`/`batchCode`/`expiryIso` exist in domain/Room/Firestore, yet `AccountingEngine` computes COGS strictly from static `item.costPrice` (`qty * item.costPrice`) without moving weighted-average updates on purchase or FIFO cost-layer tracking, and `VoucherEditorScreen`/`ItemEditorDialog` do not expose `trackBatch` or line batch/expiry inputs.
9. **Quotation Conversion, Posted Immutability & Cancellation**:
   - `VoucherEditorScreen` disables the primary action button (`voucherType != VoucherType.QUOTATION`) instead of labeling it `Save Quotation`, and `VoucherDetailScreen` has no one-tap **"Convert to Sales Invoice"** action.
   - `POSTED` vouchers should be locked from silent in-place edits (requiring Reversal + New Voucher), and `VoucherStatus.CANCELLED` has no user-facing transition action.
10. **Sequential Voucher Numbering & FY Period Locking**:
    - `VoucherEditorScreen` generates random suffixes (`"${initialType.prefix}-${(1001..9999).random()}"`), risking collisions instead of atomic per-company/per-type sequential counters.
    - `reverseVoucher` does not check whether the reversal date falls inside the active Financial Year, and there is no formal Period Close / Year-End Opening Balance Carry-Forward wizard.
11. **Source Warehouse Picker, Bill-by-Bill Allocation & Multi-Tax Masters**:
    - `VoucherEditorScreen` supports destination warehouse on `STOCK_TRANSFER` but lacks an explicit source warehouse selector per line/voucher.
    - No bill-by-bill invoice settlement status (`Unpaid`/`Partial`/`Paid`), AR/AP ageing buckets (`0-30/31-60/61-90/90+`), or Input vs. Output GST tax account split.

### 10.4 Master CRUD, Date Pickers & Localization Gaps
12. **Master Screen CRUD Completeness**:
    - `InventoryScreen`: Lacks warehouse edit/archive dialogs and `trackBatch` toggle.
    - `AccountsScreen`: Lacks custom account edit/archive flows and explicit `AccountSubType` selector (auto-infers subtype from `AccountType`).
    - `TeamAndRolesScreen`: Can add team members and preview roles, but cannot edit, deactivate, or delete existing `TeamMember` rows.
13. **Manual Date Strings**: `CompanySetupScreen` and `VoucherEditorScreen` rely on plain `"YYYY-MM-DD"` text fields instead of Material 3 `DatePickerDialog`.
14. **Localization (`i18n` & RTL)**: `PreferencesSettingsScreen` toggles `en` vs `ur` (`Urdu (Roman / Business)`), yet Compose screens hardcode English literals instead of `stringResource(...)` backed by `values-ur/strings.xml` and RTL mirroring.

---

## 11. Testing, Verification & Production Release Standards

### 11.1 Verified Automated Test Suite (`./gradlew :app:testDebugUnitTest` + `firestore.test.js`)
| Test File | Verified Coverage |
|---|---|
| `AccountingAndReportUnitTest` | `Money` `BigDecimal` `HALF_UP` rounding, `PhoneNumberHelper` `PK`/`+92` E.164 normalization, balanced Sales/Purchase postings, P&L & stock summaries, voucher reversals, `RolePermissions` RBAC matrix. |
| `PosAndTemplatesTest` | Split/partial/credit POS accounting, POS sales return & refund postings, shift expected-cash & variance math, held cart lifecycle, WhatsApp template placeholder substitution & reset across all 21 `ReportType`s. |
| `NexbookDatabaseRobolectricTest` | Room multi-company isolation, SHA-256 backup v2/v1 round-trip & atomic restore, CSV import duplicate detection & export, WhatsApp statement summary generation. |
| `PosAndTemplatesUiTest` | Compose UI verification for `PosTerminalScreen` (shift open, cart & checkout, held carts, barcode modal), `PosRegistersScreen`, and `WhatsAppTemplatesScreen`. |
| `PdfValidationAndUiTest` | All 6 PDF scenario validations (empty reports, 1-record reports, 140-row/95-line multi-page pagination & compact continuation headers, long descriptions/names & column width prioritization, 6 currencies + 80mm/58mm thermal + token-safe `isNumericHeader`, missing optional business info fallback + auto Landscape/Portrait + `%PDF-` integrity + filenames) and 360dp Compose export button tests (`InventoryScreen`, `AccountsScreen`, `PartyDetailScreen`, `ReportDetailScreen`, `PdfPreviewDialog`). |
| `NexbookUiSmokeTest` & `Example*Test` | Light/Dark `NexbookTheme`, PNG alpha-transparency verification, `w360dp` non-overlapping `NavigationBar` & dashboard scroll checks, `w840dp` Dark tablet layout, `AuthScreen`, `VouchersScreen`, `ReportsHubScreen`, `MoreScreen`, and `ExampleRobolectricTest`. |
| `firestore.test.js` | Node test suite against Firestore emulator verifying deny-by-default, cross-UID isolation, schema field allowlists, immutable `createdAt`/`auditLogs`, `systemAccount` delete protection, `REVERSED` voucher lock, and POS/WhatsApp collections. |

### 11.2 Pre-Release Expansion & Play Store Gates
1. **Expand Tests**: Add `NexbookRepository` integration tests (RBAC denials, posted immutability, backup-to-sync queue reconciliation), Room `MigrationTestHelper` (with `exportSchema = true`), `WorkManager` `TestListenableWorkerBuilder` tests, and `VoucherEditorScreen` multi-line tax/discount UI tests.
2. **Release Build & Signing**: Configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` via environment/Secrets, enable R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) with verified keep rules, and verify `:app:bundleRelease` + `:app:assembleRelease`.
3. **Firebase & Play Console Readiness**: Strip unused clients from `google-services.json`, add release SHA-1/SHA-256 to Firebase Console, deploy `firestore.rules` (`firebase deploy --only firestore:rules`), complete Play Data Safety form (Google account auth, encrypted transit, user deletion capability), and verify adaptive layouts across `360dp`, foldables, `840dp+` tablets, `fontScale = 1.3f`, and TalkBack.
