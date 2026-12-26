# NEXBOOK — Production Android Engineering Specification & Master Build Prompt

> **Document Role:** Rewritten, production-ready Android application prompt and architectural blueprint authored from a Senior Android Engineer perspective.  
> **Target Audience:** Senior Android Engineers, Mobile Architects, UI/UX Systems Designers, QA Automation Engineers, and Release Managers.  
> **Product Identity:** **NEXBOOK** — *"Next-generation business software."* (`applicationId = "com.nexbook.business.gdvfvw"`, `namespace = "com.example"`).  
> **Commercial & AI Governance:** 100% free SME business utility with zero Google Play Billing/paywalls and zero runtime LLM/chatbot dependencies.

---

## 1. Executive Summary & Key Product Objectives

Build **NEXBOOK**, a native, offline-first Android business accounting, Point of Sale (POS), warehouse inventory, and party ledger ERP platform designed for SMEs, retailers, wholesalers, distributors, and service companies. Tuned out of the box for Pakistan (`PK`, `+92`, `PKR`, `Asia/Karachi`, July–June fiscal period) while supporting global multi-currency books (`PKR`, `USD`, `AED`, `GBP`, `EUR`, `SAR`, `JPY`, etc.) and strict international `libphonenumber` E.164 phone parsing.

### Key Engineering Pillars
1. **Offline-First Transactional Reliability:** Every business mutation commits atomically inside Room (`database.withTransaction`) alongside a queued `SyncOperationEntity` outbox entry and an immutable `AuditEventEntity`, ensuring 100% usability offline and eventual consistency with Cloud Firestore.
2. **Strict Double-Entry Accounting Integrity:** No voucher posts unless `totalDebit.compareTo(totalCredit) == 0` using `BigDecimal` (`MONEY_SCALE = 2`, `QUANTITY_SCALE = 3`, `RoundingMode.HALF_UP`) — never `Float` or `Double`.
3. **Zero-Trust Cloud Security & Authentication:** Google Sign-In via Jetpack Credential Manager (`GetGoogleIdOption` / `GetSignInWithGoogleOption` only; anonymous auth forbidden), local App Lock (per-install CSPRNG-salted 5000-round SHA-256 PIN + `BiometricPrompt`), and owner-isolated Firestore security rules (`request.auth.uid == userId`) across `/users/{uid}` and 17 subcollections.
4. **Full-Cycle Retail POS & Document Engine:** Hardware-backed CameraX + ML Kit barcode checkout, split/partial/credit settlements, shift cash reconciliation, held carts, customizable WhatsApp report templates, and pixel-crisp A4 + 80mm/58mm thermal PDF generation.
5. **Adaptive Material Design 3 Polish:** Executive crimson-and-obsidian FinTech visual identity (`NexbookTheme`), local bundled `.ttf` typography (`Plus Jakarta Sans`, `Inter`, tabular `JetBrains Mono`), edge-to-edge WindowInsets, phone-to-tablet responsive layouts, and comprehensive accessibility/testability.

---

## 2. Technical Stack & Environment Baseline

| Layer | Technology & Verified Configuration |
|---|---|
| **Build & Toolchain** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.14`, Gradle Kotlin DSL (`libs.versions.toml`), Java 11 bytecode |
| **Android SDK Targets** | `compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 24` |
| **UI & Navigation** | Jetpack Compose BOM `2024.09.00`, Material 3, Navigation Compose `2.8.9` (`@Serializable` type-safe routes), `kotlinx-serialization-json 1.8.1` |
| **Local Storage** | Room `2.7.0` (`nexbook_business.db`, **version 2**, 18 entities, `exportSchema = true`, `MIGRATION_1_2`) + DataStore Preferences `1.1.7` |
| **Cloud & Auth** | Firebase BOM `35.1.0` (`firebase-auth`, `firebase-firestore` on named DB `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa`), Credential Manager `1.5.0` + `googleid 1.1.1` |
| **Hardware, Media & Telecom** | CameraX `1.5.0` + ML Kit Barcode Scanning `17.3.0`, AndroidX Biometric `1.1.0`, Coil `2.7.0`, Google `libphonenumber 8.13.52` |
| **Background Execution** | WorkManager `2.10.0` (`SyncWorker` periodic 15-min + immediate triggered flush & low-stock notifications) |
| **Quality & Testing** | JUnit 4, Robolectric `4.16.1`, Compose UI Test (`createComposeRule`), Kotlin Coroutines Test, Node Firestore Rules Emulator suite |

---

## 3. Brand Palette, Typography & Design Tokens (`com.nexbook.business.ui.theme`)

### 3.1 Brand & Hero Palette (`Color.kt`)
| Token Name | Hex | Role |
|---|---|---|
| `BrandRed` | `#D91E2A` | Primary brand accent, light-mode primary CTA, chart expense bar |
| `BrightRed` | `#EF323D` | Elevated highlight accent & dark-mode tertiary CTA |
| `DeepMaroon` | `#5A0C14` | Hero gradient end, table header background (Light), `onPrimaryContainer` |
| `DarkMaroon` | `#2D060A` | Hero gradient start, dark-mode `onPrimary` |
| `BrandOrange` | `#F48116` | Secondary action highlight & `heroAccent` in Light mode |
| `WarmOrange` | `#FFA73B` | Secondary CTA & `heroAccent` / warning accent in Dark mode |

### 3.2 Light & Dark Surface Hierarchy
- **Light Mode Surface Hierarchy:**
  - Background: `SoftWarmWhite` (`#FAF8F8`)
  - Card / Surface: `PureWhite` (`#FFFFFF`)
  - Subtle Surface / Variant: `SubtleSurface` (`#F3EFF0`)
  - Primary Tinted Container: `PaleRose` (`#FCECEE`)
  - Primary / Muted Ink: `DarkText` (`#1A1315`) / `MutedText` (`#6B6064`)
  - Borders & Dividers: `OutlineToken` (`#E3DADD`), hairline `outlineVariant` (`#EDE6E8`)
- **Dark Mode Obsidian Surfaces:**
  - Background: `DarkBackground` (`#110B0C`)
  - Card / Surface: `DarkSurface` (`#1B1214`)
  - Variant / Elevated Container: `DarkSurfaceVariant` (`#261A1D`) / `DarkSurfaceHigh` (`#332327`)
  - Primary Accent / Tinted Container: `DarkPrimary` (`#FF5E66`) / `#4A181F`
  - Primary / Secondary Ink: `DarkTextPrimary` (`#F7ECEE`) / `DarkTextSecondary` (`#C7B7BC`)
  - Borders & Dividers: `DarkOutline` (`#473439`)

### 3.3 Semantic Status Palette (`LocalNexbookColors`)
| Semantic Group | Light (`accent` / `container` / `onContainer`) | Dark (`accent` / `container` / `onContainer`) |
|---|---|---|
| **Success (Inflow / Posted / In Stock)** | `#15803D` / `#E8F7EE` / `#0E4F26` | `#4ADE80` / `#123522` / `#8CE0AE` |
| **Warning (Draft / Low Stock / Pending)** | `#B45309` / `#FEF3C7` / `#78350F` | `#FFA73B` / `#3E2712` / `#FCD34D` |
| **Error (Overdue / Reversed / Deficit)** | `#B91C1C` / `#FEE2E2` / `#7F1D1D` | `#FF5E66` / `#45161B` / `#FCA5A5` |
| **Info (Sync / Neutral Transfer / Audit)** | `#1D4ED8` / `#DBEAFE` / `#1E3A8A` | `#60A5FA` / `#17274D` / `#93C5FD` |

### 3.4 Bundled Local Typography & Shapes (`Type.kt`, `Theme.kt`)
*Zero runtime Google Downloadable Fonts — all font files ship locally inside `res/font/`.*
- **Display & Headings (`PlusJakartaFamily` — `plus_jakarta_sans.ttf`):**
  - `displaySmall`: Bold, `30.sp / 36.sp`, letter spacing `-0.5.sp`
  - `headlineMedium`: Bold, `24.sp / 30.sp`, letter spacing `-0.25.sp`
  - `headlineSmall`: SemiBold, `20.sp / 26.sp`, letter spacing `-0.15.sp`
  - `titleLarge`: SemiBold, `18.sp / 24.sp`
- **UI Body & Metadata (`InterFamily` — `inter.ttf`):**
  - `titleMedium` (`16.sp`), `titleSmall` (`14.sp`), `bodyLarge` (`15.sp`), `bodyMedium` (`14.sp`), `bodySmall` (`12.sp`), `labelLarge` (`13.sp`), `labelMedium` (`12.sp`), `labelSmall` (`11.sp`).
- **Financial Numerals (`MonoFinancialStyle` — `jetbrains_mono.ttf`):**
  - SemiBold with `fontFeatureSettings = "tnum"` (tabular numerals) enforced across every KPI card, voucher amount, debit/credit ledger column, and receipt row for strict vertical decimal alignment.
- **Shape Scale (`NexbookShapes`) & Spacing Grid (`NexbookDimens`):**
  - Shapes: `extraSmall = 6.dp`, `small = 10.dp`, `medium = 14.dp`, `large = 20.dp`, `extraLarge = 26.dp`.
  - Dimens: `ScreenPadding = 16.dp`, `CardPadding = 14.dp`, `SectionSpacing = 14.dp`, `MinTouchTarget = 48.dp`.

---

## 4. Required Design & Responsive Capabilities

1. **Edge-to-Edge & Safe WindowInsets:**
   - `MainActivity` invokes `enableEdgeToEdge()`.
   - `NexbookAppShell` applies `WindowInsets.systemBars.union(WindowInsets.displayCutout)` on the 5 top-level tabs and delegates `WindowInsets.safeDrawing` to secondary route `Scaffold`s (with `.consumeWindowInsets(innerPadding)`), eliminating overlap with system bars, camera cutouts, and IME keyboards.
2. **Adaptive Window Size Classes (`BoxWithConstraints`):**
   - **Compact (`< 600.dp`):** Bottom `NavigationBar` with hairline divider.
   - **Medium / Expanded (`>= 600.dp`):** Persistent side `NavigationRail` topped by `NexbookCompactBrandBadge`, `VerticalDivider`, and centered `Modifier.widthIn(max = 1080.dp)` content container.
   - **POS Split-Pane (`>= 720.dp`):** Dual-pane terminal placing searchable product catalog on the left and active cart + split checkout on the right; switches cleanly to catalog + persistent bottom cart bar & `ModalBottomSheet` on compact phones.
   - **Dynamic Grids & Font Scaling:** Dashboard KPI cards, date-range filter chips, and PDF action bars adapt columns dynamically for both multi-window resizes and `fontScale >= 1.3f`.
3. **Custom FinTech Visual Components (`NexbookComponents.kt`):**
   - `NexbookTabHeader`: Unified tab title, contextual subtitle, active company switcher chip, and live sync badge.
   - `MetricSummaryCard`: 3.dp top semantic color strip, 10.dp rounded icon badge, hairline border, and `FittedMoneyText`.
   - `FittedMoneyText`: Auto-scales monetary values from `16.sp` down to `10.5.sp` and wraps cleanly before truncating digits.
   - `FinancialComparisonChart`: Custom Compose `Canvas` grouped bar chart with horizontal 25%/50%/75% gridlines comparing Cash Inflow vs Outflow, Income vs Expense, and Sales vs Purchases.
   - `CompanyLogoAvatar`: Renders transparent company logo bitmaps via `ContentScale.Fit` or clean monogram fallback.
   - `NexbookDatePickerDialog`: Material 3 `DatePickerDialog` integrated into company financial-year setup and voucher date workflows.
4. **Brand Asset Integrity & Iconography:**
   - Custom adaptive launcher icon (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `mipmap-anydpi-v26`) and Android 12+ Splash Screen (`splash_icon_inset.xml`, `values-v31/themes.xml`).
   - True 8-bit PNG alpha transparency on `nexbook_icon_mark.png` and `nexbook_logo_full.png` (`corner alpha == 0`), verified automatically by unit tests.
5. **Accessibility & QA Instrumentation:**
   - All interactive controls meet `>= 48.dp` touch target minimums, provide descriptive TalkBack `contentDescription` labels (excluding purely decorative icons), and expose deterministic `snake_case` `Modifier.testTag(...)` identifiers.

---

## 5. Production Architecture & Module Structure

Follow **Clean Layered Offline-First MVVM** with constructor injection wired lazily from `NexbookApp` into `NexbookViewModel`:

```text
app/src/main/java/
├── com/example/
│   ├── MainActivity.kt                  # FragmentActivity host: edge-to-edge, Auth gate, Biometrics, VM
│   └── NexbookApp.kt                    # Singleton graph (DB, Prefs, SyncManager, Repository, WorkManager)
└── com/nexbook/business/
    ├── domain/model/                    # 100% Pure Kotlin (zero android.* dependencies)
    │   ├── DomainEnums.kt               # 6 UserRoles, 19 Permissions, 12 VoucherTypes, 21 ReportTypes
    │   ├── DomainModels.kt              # Immutable business, voucher, ledger, POS & template models
    │   ├── Money.kt                     # BigDecimal arithmetic (scale 2/3, HALF_UP) & currency formatters
    │   ├── PhoneNumberHelper.kt         # Offline Google libphonenumber E.164 normalization & codes
    │   ├── AccountingEngine.kt          # 10 default COA accounts, double-entry posting & reversal engine
    │   ├── ReportCalculator.kt          # Live aggregations for all 21 financial, party & stock reports
    │   └── WhatsAppTemplateRegistry.kt  # Built-in templates, token resolution & reset logic
    ├── data/
    │   ├── local/                       # Room v2 (18 entities, DAOs, MIGRATION_1_2, exported schemas)
    │   ├── prefs/                       # AppPreferencesStore (DataStore, salted PIN hash, active company)
    │   ├── remote/                      # FirestoreModels, FirestoreErrorHandler, FirestoreSyncManager
    │   ├── repository/                  # NexbookRepository (RBAC enforcement, DB transactions, sync enqueue)
    │   ├── tools/                       # PdfDocumentGenerator, BackupRestoreManager, CsvImportExportManager, WhatsAppStatementHelper
    │   └── work/                        # SyncWorker (WorkManager background sync & stock notifications)
    └── ui/
        ├── auth/                        # AuthScreen, CredentialManagerHelper
        ├── onboarding/                  # CompanySetupScreen (first book + seed automation)
        ├── navigation/                  # NexbookRoutes (25 @Serializable routes), NexbookAppShell
        ├── state/                       # NexbookViewModel & unified StateFlow<NexbookUiState>
        ├── theme/                       # Color.kt, Type.kt, Theme.kt
        ├── components/                  # NexbookComponents.kt, PdfPreviewDialog.kt
        └── screens/                     # 14 modular Compose feature screen files
```

### Key Architectural Invariants
- **Single Reactive Pipeline:** `NexbookViewModel` merges user-scoped `companiesFlow`, `prefsFlow`, `activeCompanyFlow` (`flatMapLatest`), `mastersFlow`, `ledgerFlow`, `posFlow`, `templatesFlow`, `adminFlow`, `syncState`, date filters, and status banners into `StateFlow<NexbookUiState>` (`SharingStarted.WhileSubscribed(5000L)`).
- **Transactional Authority:** UI screens never call DAOs or Firestore directly; `NexbookRepository` executes RBAC validation (`RolePermissions.requirePermission`), multi-table Room writes, sync outbox queuing, and `AuditEvent` insertion inside a single database transaction before calling `SyncWorker.enqueueImmediate()`.
- **Non-Blocking Document & File I/O:** All `PdfDocument` drawing, `PdfRenderer` previews, `MediaStore` writes, JSON backups, and CSV imports execute on `Dispatchers.IO` with active progress indicators and duplicate-tap guards.

---

## 6. Core Functional Requirements

### 6.1 Startup Gates & Multi-Company Isolation
1. **Authentication Gate (`AuthScreen`):** Auto One-Tap via `GetGoogleIdOption` + explicit `Continue with Google` CTA via `GetSignInWithGoogleOption`, wired to Firebase Auth and `FirestoreSyncManager.ensureUserProfile(...)`.
2. **App Lock Gate (`AppLockOverlay`):** Optional PIN (4–8 digits, per-install 16-byte `SecureRandom` salt + 5,000-iteration SHA-256) and `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).
3. **Multi-Company Onboarding (`CompanySetupScreen`):** Every dataset is strictly partitioned by `(userId, companyId)`. Creating a company automatically seeds:
   - 10 protected system accounts (`systemAccount = true`),
   - Default `Main Warehouse`,
   - Default POS Register (`REG-01`),
   - All 21 customizable WhatsApp report templates.

### 6.2 Navigation Architecture (5 Primary Tabs + 20 Secondary Routes)
- **Primary Tabs:** `Home` (KPI hero card, quick entries, comparison chart, alerts, recent activity), `Vouchers` (search, category/status filters, grouped 12-type FAB sheet), `Reports` (searchable directory across 21 reports + template shortcut), `Hub` (POS launchers, Parties/Inventory/Accounts, 6 operational quick entries), `More` (companies, registers, team, templates, CSV/backup/audit, security, preferences, product tour, sign-out).
- **Secondary Destinations:** `CompanySetup`, `CompaniesList`, `VoucherEditor`, `VoucherDetail`, `ReportDetail`, `PartiesList`, `PartyDetail`, `InventoryHome` (Items, Warehouses, Movements, Low Stock), `AccountsList`, `PosTerminal`, `PosRegisters`, `WhatsAppTemplates`, `TeamAndRoles`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`, `SecuritySettings`, `PreferencesSettings`, `HelpAndAbout`, `ProductTour`.

### 6.3 Role-Based Access Control (6 Roles × 19 Permissions)
- **Roles:** `OWNER` (all 19), `ADMIN` (all except `MANAGE_COMPANY`), `ACCOUNTANT` (accounting, vouchers, parties, COA, reports, exports, POS & WhatsApp templates), `SALES` (reports, vouchers, parties, exports, POS discounts/refunds/credit), `INVENTORY` (reports, inventory/warehouses, vouchers, exports), `VIEWER` (strict read-only reports & exports).
- Enforced programmatically at repository mutation boundaries.

### 6.4 Double-Entry Accounting & Voucher Lifecycle
- **10 Seeded System Accounts:** `1010` Cash in Hand, `1020` Main Bank, `1100` Accounts Receivable, `1200` Inventory Stock, `2010` Accounts Payable, `2100` Sales Tax / GST Payable, `3010` Owner's Capital, `4010` Sales Revenue, `5010` Cost of Goods Sold, `5100` Operating Expenses.
- **12 Voucher Types:** `SALES_INVOICE`, `SALES_RETURN`, `QUOTATION` (non-posting with one-tap **Convert to Sales Invoice**), `PURCHASE_INVOICE`, `PURCHASE_RETURN`, `RECEIPT`, `PAYMENT`, `CASH_TRANSFER`, `BANK_TRANSFER`, `JOURNAL`, `STOCK_ADJUSTMENT`, `STOCK_TRANSFER` (source + destination warehouse, optional batch/expiry tracking).
- **Lifecycle Controls:** Support `DRAFT`, `POSTED`, `CANCELLED`, and `REVERSED` (atomic compensating journal entry flipping `DR <-> CR`, negating `StockMovement` quantities, locking the voucher, and writing an immutable audit log).

### 6.5 Full Point of Sale (POS) Terminal & Shift Control
- Multi-register setup (`PosRegister`: warehouse, cash/bank accounts, custom receipt header/footer).
- Shift management (`PosShift`): Opening float, live tender totals (`CASH`, `BANK`, `CARD`, `CREDIT`), drawer `CASH_IN`/`CASH_OUT`, closing reconciliation (`expectedCash` vs `actualCashCounted` & `cashVariance`).
- Terminal UX: CameraX + ML Kit continuous barcode scanner with torch toggle & manual SKU/barcode fallback, line qty/discount/price overrides (RBAC-gated), split tenders & change calculation, suspend/resume held carts (`SuspendedCart`), partial/full POS returns (`completePosReturn`), and receipt reprint tracking (`reprintCount`).

### 6.6 Inventory, Party CRM & WhatsApp Engagement
- **Inventory & Warehouses:** Items with SKU, barcode, unit, cost/sale price, reorder threshold, `trackBatch` toggle, batch/expiry metadata, photo (`PickVisualMedia`), full warehouse CRUD/archive, stock movement history, and low-stock reorder reports.
- **Party CRM:** Customers, Suppliers, and Both with E.164 WhatsApp-ready phone validation (`PhoneNumberHelper`), opening balance, live ledger view, PDF statements, and direct one-tap WhatsApp summary dispatch.
- **WhatsApp Report Templates (`WhatsAppTemplateRegistry`):** Editable & resettable templates for all 21 reports supporting common tokens (`{company_name}`, `{report_title}`, `{start_date}`, `{end_date}`, `{currency}`, `{selected_entity}`, `{row_count}`, `{footer_summary}`, `{top_rows}`, etc.).

### 6.7 Live Reporting & Unified PDF Engine
- **21 Real-Time Reports (`ReportCalculator`):**
  - *Financial (8):* Trial Balance, Profit & Loss, Balance Sheet (injecting live Net Profit), Cash Flow, General Ledger, Day Book, Cash Book, Bank Book.
  - *Party (4):* Customer Ledger, Supplier Ledger, Receivables, Payables.
  - *Sales & Purchase (4):* Sales Register, Purchase Register, Item-Wise Sales, Item-Wise Purchases.
  - *Inventory (5):* Stock Summary, Warehouse Stock, Stock Ledger, Low Stock, Inventory Valuation.
- **Branded PDF Generator (`PdfDocumentGenerator`):**
  - Auto Orientation (`A4 Portrait 595x842pt` vs `A4 Landscape 842x595pt` for `>= 6` columns) + POS Thermal Receipts (`80mm 227pt`, `58mm 164pt`).
  - Aspect-fit company logo header (transparent `nexbook_icon_mark` fallback), compact Page 2+ continuation headers, repeated table column headers, balanced summary slicing, token-exact numeric right-alignment, and `%PDF-` file validation.
  - Direct **Download** (`Downloads/NEXBOOK` via `MediaStore.Downloads` without storage permissions), **Save As**, **Share**, **WhatsApp PDF**, **Print**, and **External Viewer**.

### 6.8 Backup, CSV & Cloud Sync
- **SHA-256 JSON Backup (v2 + v1 backwards-compatible):** Full company snapshot integrity verification, tamper rejection, and atomic restore that re-queues `SyncOperationEntity` items to keep cloud sync consistent.
- **CSV Import/Export:** Bulk import with duplicate detection + spreadsheet export for ledgers, items, and parties.
- **Bidirectional Cloud Sync (`FirestoreSyncManager`):** `Mutex`-serialized FIFO outbox push + live snapshot listeners handling creations, updates, and `DocumentChange.Type.REMOVED` deletions safely.

---

## 7. Data Persistence, Security Rules & Play Policy Compliance

### 7.1 Local Room v2 Schema (`18 Tables`)
`companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucher_lines`, `journal_entries`, `journal_lines`, `stock_movements`, `team_members`, `audit_events`, `sync_operations`, `pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`, `whatsapp_templates` (`exportSchema = true`, non-destructive `MIGRATION_1_2`).

### 7.2 Firestore Zero-Trust Rules (`firestore.rules` + `firebase-blueprint.json`)
- Default global deny; strict ownership check `request.auth != null && request.auth.uid == userId` across `/users/{userId}` and all 17 subcollections.
- Enforces regex ID validation, strict key allowlists (`hasAll`/`hasOnly`/`affectedKeys().hasOnly`), server/non-future timestamp validation, immutable `userId`/`companyId`/`createdAt`, protected `systemAccount` deletion denial, `DRAFT`-only voucher deletion, `REVERSED` voucher lock (only `reprintCount` & `updatedAt`), immutable `journalLines`/`stockMovements`/`registerCashMovements`/append-only `auditLogs`, and closed `posShifts` lock.

### 7.3 Google Play & Privacy Compliance
- **Minimal Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (runtime checked API 33+), `USE_BIOMETRIC`, and optional `CAMERA` (`android.hardware.camera required="false"`, requested only at barcode scan time with manual fallback).
- **Zero Storage Permissions:** Media selection exclusively via `PickVisualMedia`; exports via `MediaStore.Downloads` and `FileProvider`.
- **Backup & Secret Hygiene:** No hardcoded keys; sensitive credentials managed via `.env` / Secrets; `proguard-rules.pro` configured before enabling R8 release minification.

---

## 8. Verification, Testing & Release Readiness Gates

1. **Pure Domain Unit Tests (`AccountingAndReportUnitTest`, `PosAndTemplatesTest`):**
   - `Money` `BigDecimal` precision & rounding, `PhoneNumberHelper` E.164 parsing, 12-type `AccountingEngine` double-entry balance & reversals, `ReportCalculator` across all 21 reports, `RolePermissions` 6×19 matrix, POS split/refund/shift variance, and all 21 WhatsApp templates.
2. **Database, Tooling & Asset Robolectric Tests (`NexbookDatabaseRobolectricTest`, `PdfValidationAndAssetTest`):**
   - Multi-company Room isolation, SHA-256 backup verification & tamper rejection, CSV import/export, 6 comprehensive PDF scenarios (empty, single-row, 140-row pagination, long wrapping, 6 currencies + 80mm/58mm thermal, missing company info), and PNG alpha transparency assertions.
3. **Compose UI Smoke Tests (`NexbookUiSmokeTest`):**
   - Phone (`360dp` Light) and Tablet (`840dp` Dark) checks across Dashboard, Vouchers, Reports Hub, POS Terminal, and WhatsApp Templates verifying zero navigation bar overlap, `testTag` presence, and accessibility contrast.
4. **Cloud Security Verification (`firestore.test.js`):**
   - Automated Firestore Emulator test suite asserting unauthenticated denial, cross-UID isolation, schema integrity, immutable audit/ledger collections, and voucher state locks.
5. **Release Checklist:**
   - Verify signing certificate fingerprints match `google-services.json`, confirm `firestore.rules` deployed, build signed debug/release APKs/AABs (`./gradlew :app:assembleDebug` / `:app:bundleRelease`), and verify signature integrity via `apksigner verify --print-certs`.
