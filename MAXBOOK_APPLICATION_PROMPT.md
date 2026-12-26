# MAXBOOK — Authoritative Master Application Prompt & Engineering Specification (v2.0)

> **Purpose:** Complete, implementation-ready master engineering prompt and architectural specification for the **MAXBOOK** multi-module Android ERP & SaaS governance platform (`:app` **MAXBOOK** Business ERP + POS and `:admin` **MAXBOOK CONSOLE** SaaS Governance & Billing), written for Google AI Studio and senior Android engineering teams to understand, maintain, review, extend, and release the entire system.
> **Baseline Verification Date:** `2026-12-19` | **Target Version:** `versionCode = 2`, `versionName = "2.0"`
> **Document File:** `/MAXBOOK_APPLICATION_PROMPT.md`

---

## 1. Document Control & Project Identity

| Attribute | `:app` (**MAXBOOK** Business) | `:admin` (**MAXBOOK CONSOLE**) |
|---|---|---|
| **Root Project Name** | `MAXBOOK` (`settings.gradle.kts`) | `MAXBOOK` (`settings.gradle.kts`) |
| **AI Studio `metadata.json` Name** | `MAXBOOK ERP` (`MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` preserved) | Shared root workspace |
| **Launcher Label (`strings.xml`)** | `MAXBOOK` (`app/src/main/res/values/strings.xml`) | `MAXBOOK CONSOLE` (`admin/src/main/res/values/strings.xml`) |
| **Application ID** | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` |
| **Android Namespace** | `com.example` (`MainActivity`, `NexbookApp`, `R`); features in `com.nexbook.business.*` | `com.nexbook.admin` (`AdminMainActivity`, `AdminApp`, `R`, all features) |
| **Version** | `versionCode = 2`, `versionName = "2.0"` | `versionCode = 2`, `versionName = "2.0"` |
| **Min / Target / Compile SDK** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36 (minor 1)` | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36 (minor 1)` |
| **Local Database** | Room `v7` (`nexbook_business.db` + `nexbook_demo.db`), **34 `@Entity` tables** | Room `v4` (`nexbook_admin.db`), **18 `@Entity` tables** |
| **Navigation Graph** | **33 `@Serializable` routes** (`NexbookRoutes.kt`) | **12 `@Serializable` routes** (`AdminAppShell.kt`) |
| **Named Cloud Firestore DB** | `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` | Shared Firebase project & named Firestore database |
| **Unit & Robolectric Suites** | **12 suites / 67 passing tests** | **6 suites / 17 passing tests** |

---

## 2. Executive Vision, Personas & Explicit Scope Boundaries

### 2.1 Product Vision
Build a reliable, **offline-first mobile-first modular ERP, accounting, inventory, retail POS, and real-time support desk** ecosystem tailored for SMEs and multi-branch enterprises across emerging and multi-currency markets (default currency `PKR`, configurable across `USD`, `AED`, `SAR`, `GBP`, `EUR`, `INR`, etc.), governed by a companion **MAXBOOK CONSOLE** SaaS administration and internal billing app.

### 2.2 Target User Personas
| Module | Persona | Primary Responsibilities | Authentication Gate |
|---|---|---|---|
| **`:app`** | **Business Owner / Partner** | Multi-company governance, industry profile & ERP module activation, financial statements, period locks, team RBAC, backups, approvals, support tickets. | Console-provisioned Username/Email + Password (PBKDF2) or Google Sign-In (`CredentialManager`), plus optional PIN/Biometric App Lock. |
| **`:app`** | **Accountant / Finance Officer** | Double-entry vouchers (12 types), reversals, Chart of Accounts, fixed assets, budgets, loans, FX rates, cost centers, trial balance, P&L, balance sheet, CSV/PDF exports. | Tenant login + `TeamMemberEntity` role `ACCOUNTANT`. |
| **`:app`** | **Retail Cashier / Sales Clerk** | POS register shifts, CameraX/ML Kit barcode scanning, split-tender checkout, held carts, thermal receipts (58mm/80mm), CRM pipeline leads, WhatsApp statements. | Tenant login + `TeamMemberEntity` role `SALES` + open `PosShift`. |
| **`:app`** | **Warehouse / Ops / HR Manager** | FIFO/Weighted Avg stock valuation, multi-warehouse transfers, BOM/MRP & production orders, project timesheets, employee leave & payroll run worksheets. | Tenant login + `INVENTORY` or `ADMIN` role. |
| **`:app`** | **Read-Only Auditor / Viewer** | Inspect reports, statements, and dashboards without mutating books. | Tenant login + `VIEWER` role. |
| **`:app`** | **Evaluator (Demo Sandbox)** | Explore pre-seeded sample company data in completely isolated `nexbook_demo.db` (`DemoDataSeeder`) with zero cloud writes. | One-tap **Try Demo Workspace** button on `AuthScreen`. |
| **`:admin`** | **Primary Platform Admin** | Full SaaS tenant provisioning, plan engineering, co-admin invites/revocations, platform billing & accounting, support triage, platform ops monitoring. | Verified Google Sign-In matching `PRIMARY_ADMIN_EMAIL` & `firestore.rules`. |
| **`:admin`** | **Invited Co-Admin** | Day-to-day tenant onboarding, renewals, plan assignments, billing/payments, support responses, Excel/PDF exports (cannot remove primary admin). | Verified Google Sign-In claiming active `platformAdminInvites/{emailLower}` -> `platformAdmins/{uid}`. |

### 2.3 Explicit Scope Boundaries & Honest Integration Status
MAXBOOK strictly avoids fabricated integrations or simulated network responses:
- **No Cloud LLM / External AI Runtime Calls:** `BI & Business Insights` (`ErpAnalyticsEngine.answerLocalQuestion`) operates **100% locally and deterministically** over authorized company Room records (never fabricates predictions or posts transactions). Keep `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` intact in `metadata.json` per platform rule, while `libs.firebase.ai` remains intentionally commented out in `app/build.gradle.kts` unless an explicit future Gemini feature is requested.
- **No Automated Payment Gateways:** `:admin` records subscription payments (`CASH`, `BANK_TRANSFER`, `CARD`, `JAZZCASH`, `EASYPAISA`, `STRIPE`, `OTHER`) manually as double-entry receipts; no live Stripe/JazzCash/EasyPaisa checkout webhook is connected.
- **No Live Push Server (Cloud Functions) Yet:** Local notifications work on-device while apps are running/synced (`SupportNotificationHelper`, `AdminLocalNotifier`), and attachments tag `PENDING_SERVER_SCAN` cleanly; Cloud Functions v2 for background FCM push (`adminNotifications` / `supportNotifications`) and ClamAV attachment scanning (`SUPPORT_SETUP_AND_SECURITY.md`) are documented deployment add-ons not bundled in the Android repo.
- **No Direct Bluetooth ESC/POS Byte Drivers / Bank Feeds / E-Invoicing APIs:** Thermal receipts generate formatted `58mm`/`80mm` PDFs via Android `PdfDocument` (`PrintManager` / share intent); external webhooks, bank feed reconciliation, and government tax portals (FBR/ZATCA/GST) are explicitly surfaced in `:admin`'s `PlatformOpsScreen` as **Not Connected** rather than faked.

---

## 3. Repository Structure & Technology Stack

### 3.1 Top-Level Workspace (`/app/applet`)
- **`settings.gradle.kts`**: Declares `rootProject.name = "MAXBOOK"` and includes `:app`, `:admin`.
- **`build.gradle.kts`**: Root plugin aliases (`android.application`, `kotlin.compose`, `kotlin.serialization`, `ksp`, `secrets.gradle.plugin`, `google.services`).
- **`gradle/libs.versions.toml`**: Centralized dependency versions:
  - **Build & Language:** AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`, Java `11` target.
  - **Jetpack Compose & M3:** Compose BOM `2024.09.00`, Navigation Compose `2.8.9`, Activity Compose `1.13.0`, Lifecycle `2.10.0`.
  - **Persistence & Sync:** Room `2.7.0` (with KSP `room.schemaLocation`), DataStore Preferences `1.1.7`, WorkManager `2.10.0`, Kotlinx Coroutines `1.10.2`, Kotlinx Serialization JSON `1.8.1`.
  - **Firebase & Identity:** Firebase BOM `35.1.0` (`firebase-firestore`, `firebase-auth`, `firebase-storage`), Credential Manager `1.5.0` + `googleid 1.1.1`, Play Services Auth `21.3.0`.
  - **Hardware & Domain:** CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0`, Android Biometric `1.1.0`, `libphonenumber 8.13.52`, Coil Compose `2.7.0`.
  - **Testing:** JUnit `4.13.2`, Coroutines Test `1.10.2`, Robolectric `4.16.1`, AndroidX Test Core `1.6.1`, Compose UI Test JUnit4.
- **Shared Firebase Infrastructure Files:**
  - `firebase-blueprint.json` (836 lines) — canonical Firestore & Storage collection blueprint.
  - `firestore.rules` (1,052 lines) — schema, status, timestamp, append-only ledger, and support rules.
  - `storage.rules` (41 lines) — support attachment path, size (`<= 2MB`), MIME, and filename hygiene rules.
  - `firestore.test.js` — Node/Firebase Emulator security rules verification suite.
  - `SUPPORT_SETUP_AND_SECURITY.md` — architecture & Cloud Functions deployment blueprint for Support Desk.

---

## 4. System Architecture

Both Android applications implement a **4-layer Offline-First MVVM Architecture** with manual constructor dependency injection in their `Application` classes (`NexbookApp` and `AdminApp`):

1. **UI Layer (Jetpack Compose M3):** Edge-to-edge (`enableEdgeToEdge()`, `WindowInsets.safeDrawing`) screens observing `StateFlow<UiState>` via `collectAsStateWithLifecycle()`. Both `MainActivity` (`:app`) and `AdminMainActivity` (`:admin`) extend `FragmentActivity` (supporting `BiometricPrompt`).
2. **Presentation Layer (`ViewModel`):**
   - `:app`: `NexbookViewModel` exposes unified `NexbookUiState` combining Room `Flow` streams, DataStore preferences, plan resolution, active ERP module gates, sync health, support unread counts, and computed reports.
   - `:admin`: `AdminViewModel` exposes `AdminUiState` combining tenants, custom plans, co-admins, billing invoices/payments, internal accounting, support tickets/internal notes, and financial statements.
3. **Domain Layer (Pure Kotlin Engines):**
   - `:app`: `Money` (`BigDecimal` scale 4/2, `HALF_UP`), `AccountingEngine`, `ReportCalculator`, `PlanCatalog`, `RolePermissions`, `WhatsAppTemplateRegistry`, `PhoneNumberHelper`, `SupportAttachmentValidator`, `ErpEntitlementEvaluator`, `ErpAnalyticsEngine`.
   - `:admin`: `AdminMoney`, `AdminAccountingEngine`, `AdminPhoneHelper`, `PasswordSecurity` (`PBKDF2WithHmacSHA256`), `AdminSupportValidator`.
4. **Data & Sync Layer (`Repository` + `Room` + `Outbox` + `WorkManager` + `Firestore/Storage`):**
   - Mutations commit domain rows + outbox queue entries (`sync_operations` in `:app`; `admin_sync_outbox` in `:admin`) atomically inside Room `@Transaction` blocks, guaranteeing instant offline availability.
   - `SyncWorker` / `AdminSyncWorker` flush pending outbox batches via WorkManager (15-minute periodic + expedited one-time jobs on `NetworkType.CONNECTED`) while realtime snapshot listeners merge remote updates using `updatedAtEpochMs` Last-Write-Wins (LWW).

```mermaid
flowchart TB
    subgraph BusinessApp[":app — MAXBOOK Business (com.nexbook.business.gaxnon)"]
        B_UI["Compose UI (33 Routes, Adaptive Rail >=600dp / Pill Bottom Bar)"]
        B_VM["NexbookViewModel + Active ERP 2.0 Gates"]
        B_DOM["Domain: AccountingEngine, ReportCalculator, ErpAnalyticsEngine, Money, RBAC"]
        B_REPO["NexbookRepository + SupportDesk + Backup/CSV/PDF Tools"]
        B_ROOM[("NexbookDatabase v7 (34 Tables) + Isolated nexbook_demo.db")]
        B_WORK["SyncWorker (15m + Expedited)"]
        B_UI --> B_VM --> B_DOM
        B_VM --> B_REPO
        B_REPO <--> B_ROOM
        B_WORK --> B_REPO
    end

    subgraph Cloud["Firebase Backend (Named DB: ai-studio-android-nexbook-...)"]
        FS_AUTH["Firebase Auth (Google Sign-In)"]
        FS_DB[("Cloud Firestore\n• platformAdmins / Invites\n• subscriptionPlans / history\n• businessUsers / EmailIndex / tenantDirectory\n• supportTickets + messages + notes + history\n• /users/{uid}/* (19 Tenant Subcollections)")]
        FS_STG[("Firebase Storage\nsupport_attachments/{tenantUid}/{ticketId}/{msgId}/*")]
        RULES["firestore.rules (1,052L) & storage.rules (41L)"]
        RULES -.enforces.-> FS_DB
        RULES -.enforces.-> FS_STG
    end

    subgraph AdminApp[":admin — MAXBOOK CONSOLE (com.nexbook.admin.hubxzk)"]
        A_UI["Compose UI (12 Routes, Rail >=700dp / Bottom Bar)"]
        A_VM["AdminViewModel"]
        A_DOM["Domain: AdminAccountingEngine, PasswordSecurity (PBKDF2), AdminMoney"]
        A_REPO["AdminRepository + XLSX/CSV/PDF Exporters + Support Triage"]
        A_ROOM[("AdminDatabase v4 (18 Tables)")]
        A_WORK["AdminSyncWorker (15m + Expedited)"]
        A_UI --> A_VM --> A_DOM
        A_VM --> A_REPO
        A_REPO <--> A_ROOM
        A_WORK --> A_REPO
    end

    B_REPO <-->|"FirestoreSyncManager + SupportRemoteManager"| FS_DB
    B_REPO -->|"Max 2MB Magic-Byte Validated"| FS_STG
    B_VM -->|"CredentialManager / PBKDF2 Check"| FS_AUTH
    A_REPO <-->|"AdminFirestoreManager + AdminSupportRemoteManager"| FS_DB
    A_REPO -->|"Download / Preview"| FS_STG
    A_VM -->|"Verified Google Sign-In + Co-Admin Gate"| FS_AUTH
```

---

## 5. Complete Functional Requirements — `:app` (**MAXBOOK** Business)

### 5.1 Authentication, Demo Isolation & Session Security
- **Dual Production Sign-In (`AuthScreen.kt`, `BusinessAuthManager.kt`):**
  1. **Username/Email + Password:** Normalizes username (`^[a-z0-9_-]{3,40}$`) or SHA-256-hashes email to query `businessEmailIndex/{sha256}` -> `businessUsers/{usernameLower}`, caches record in `cached_business_users`, verifies `PBKDF2WithHmacSHA256` (`10,000` iterations, `pbkdf2$<salt>$<hash>`, with legacy SHA-256 fallback), and enforces `ACTIVE` + unexpired `expiresAtEpochMs`. Offline re-login succeeds against cached Room credentials after initial online login.
  2. **Google Sign-In (`CredentialManager` + `GetSignInWithGoogleOption`):** Authenticates via Firebase Auth, requires verified email, matches `businessEmailIndex`, and hydrates tenant session.
  3. **Account Recovery Lookup (`requestAccountRecovery`):** Looks up account status/plan and instructs tenant on admin-issued temporary password reset or Google Sign-In eligibility.
- **Isolated Demo Mode (`DemoDataSeeder` + `nexbook_demo.db`):** Loads rich pre-populated business records into a completely separate Room database file without writing to Firestore or `nexbook_business.db`. Includes reset-demo action.
- **Live Subscription & Plan Watchers:** Realtime Firestore snapshot listeners detect tenant suspension, expiration, or plan upgrades mid-session, locking access with a dedicated Suspended/Expired recovery screen (`Retry Sync` / `Sign Out`).
- **Biometric & PIN App Lock (`AppLockOverlay`):** Optional 4–8 digit PIN + `BiometricPrompt` gate triggered on app entry when enabled in `SecuritySettings`.
- **Company Onboarding Gate (`CompanySetupScreen`):** First-time login with 0 active companies routes automatically to setup; creates company profile, 10 default system accounts (`1010`..`5100`), default Warehouse, and default POS Register, gated by `plan.maxCompanies`.

### 5.2 Core Double-Entry Accounting & 12 Voucher Workflows
- **10 Default System Accounts (`AccountingEngine.defaultAccounts`):**
  - `1010` Cash in Hand (`ASSET`/`CASH`), `1020` Main Bank Account (`ASSET`/`BANK`), `1100` Accounts Receivable (`ASSET`/`RECEIVABLE`), `1200` Inventory Stock (`ASSET`/`INVENTORY`)
  - `2010` Accounts Payable (`LIABILITY`/`PAYABLE`), `2100` Sales Tax / GST Payable (`LIABILITY`/`TAX`)
  - `3010` Owner's Capital (`EQUITY`/`GENERAL`)
  - `4010` Sales Revenue (`INCOME`/`SALES`), `5010` Cost of Goods Sold (`EXPENSE`/`PURCHASE`), `5100` Operating Expenses (`EXPENSE`/`GENERAL`)
  - System accounts (`systemAccount = true`) cannot be deleted in UI or `firestore.rules`.
- **12 Supported `VoucherType` Workflows (`DomainEnums.kt`):**
  - **Sales:** `SALES_INVOICE` (`SINV`), `SALES_RETURN` (`SRTN`), `QUOTATION` (`QUOT`, `postsToLedger = false`)
  - **Purchases:** `PURCHASE_INVOICE` (`PINV`), `PURCHASE_RETURN` (`PRTN`)
  - **Cash & Bank:** `RECEIPT` (`RCPT`), `PAYMENT` (`PYMT`), `CASH_TRANSFER` (`CTRF`), `BANK_TRANSFER` (`BTRF`)
  - **Journal & Inventory:** `JOURNAL` (`JRNL`), `STOCK_ADJUSTMENT` (`STKA`), `STOCK_TRANSFER` (`STKT`)
- **Accounting Invariants (`Money.kt` + `AccountingEngine.kt`):**
  - All monetary values stored as decimal strings parsed via `java.math.BigDecimal` (`SCALE = 4` internal, `DISPLAY_SCALE = 2`, `RoundingMode.HALF_UP`).
  - `POSTED` ledger vouchers require balanced `sum(debitAmount) == sum(creditAmount)` (`compareTo == 0`) before atomic Room commit.
  - **Immutability & Reversals:** Posted journals/lines and stock movements are immutable (`REVERSED` vouchers create compensating mirror journal entries and reverse stock movements; only `DRAFT` vouchers can be deleted).
  - **Period Lock Enforcement (`ErpAnalyticsEngine.isDateLocked`):** Posting or editing vouchers dated on or before `CompanyErpConfig.lockedThroughDateIso` is blocked.
  - **Auto-Approvals Triggered on Thresholds:** When `AUTOMATION_APPROVALS` is enabled, active `WORKFLOW_RULE` (`HIGH_VALUE_VOUCHER`) records automatically create pending `APPROVAL_REQUEST` audit items when voucher totals breach configured thresholds.

### 5.3 Inventory, Multi-Warehouse Valuation & 9 Business Masters
- **Stock Engine:** Supports `GOODS` and `SERVICE` items, `WEIGHTED_AVG` and `FIFO` cost valuation methods, batch & expiry tracking (`batchCode`, `expiryIso`), serial/IMEI tracking flags, reorder points, min/max stock levels, item photos (`imageBase64`), and multi-warehouse transfers (`StockMovementEntity`: `IN`, `OUT`, `ADJUSTMENT`, `TRANSFER`).
- **Hub Directory & 9 Master Tables (`HubScreen`, `HubMastersTab`, `BusinessHubMasterDialogs`):**
  1. `PARTY_GROUP` (`party_groups`) — customer/supplier default discounts & credit limits
  2. `ITEM_CATEGORY` (`item_categories`) — hierarchical categories
  3. `UNIT` (`units_of_measure`) — symbols & conversion factors
  4. `BRAND` (`brands`) — manufacturer catalog
  5. `TAX_RATE` (`tax_rates`) — configurable inclusive/exclusive tax rates
  6. `PRICE_LIST` (`price_lists`) — percentage/item-override wholesale & tier pricing
  7. `PAYMENT_MODE` (`payment_modes`) — mapped payment channels & linked accounts
  8. `VOUCHER_SERIES` (`voucher_series`) — custom prefix, zero-padding, suffix, reset policies
  9. `REGIONAL_LOCATION` (`regional_locations`) — countries, states, currency & tax region codes
  *(Synced to Firestore `/users/{uid}/businessMasters/{id}` via `MasterRecordPayload`.)*

### 5.4 Retail POS Terminal, Barcode Scanner & Register Shifts
- **Gated by `plan.posEnabled` and `Permission.USE_POS`:**
  - **Multi-Register Shifts (`PosRegisterEntity`, `PosShiftEntity`, `RegisterCashMovementEntity`):** Open shift with `openingFloat`, record `CASH_IN` / `CASH_OUT` drawer movements, compute `expectedCash`, and close shift with `actualCashCounted` variance (`Z-Report`).
  - **POS Checkout (`PosScreens.kt`):** Product grid/search, live CameraX + ML Kit barcode scanning (`PosBarcodeScannerSheet.kt`), quantity steppers, line & invoice discounts (permission-gated), split-tender payments (`CASH`, `BANK`, `CARD`, `CREDIT`), Hold/Resume `SuspendedCartEntity`, reprint tracking (`reprintCount`).
  - **Thermal & Invoice Printing (`PdfDocumentGenerator.kt`):** Renders branded `A4_INVOICE` (`595pt`), `THERMAL_80MM` (`227pt`), and `THERMAL_58MM` (`164pt`) PDFs with live in-app `PdfPreviewDialog` (`PdfRenderer`) and `FileProvider` share/print intents.

### 5.5 Parties, 21 Financial Reports & WhatsApp Integration
- **Parties (`CUSTOMER`, `SUPPLIER`, `BOTH`):** E.164 international phone validation across 45+ countries (`CountryPhoneField` via `libphonenumber`), credit limits, payment terms days, opening balances, shipping addresses, and sub-ledger drilldowns (`PartyDetailRoute`).
- **21 Built-In Reports (`ReportType` across 4 `ReportCategory` groups in `ReportCalculator.kt`):**
  - *Financial (8):* Trial Balance, Profit & Loss, Balance Sheet, Cash Flow Summary, General Ledger, Day Book, Cash Book, Bank Book.
  - *Parties (4):* Customer Ledger, Supplier Ledger, Receivables Summary, Payables Summary.
  - *Sales & Purchase (4):* Sales Register, Purchase Register, Item-Wise Sales, Item-Wise Purchases.
  - *Inventory (5):* Stock Summary, Warehouse Stock, Stock Ledger, Low Stock Report, Inventory Valuation.
- **WhatsApp Interactive Reporting (`WhatsAppTemplatesScreen`, `WhatsAppStatementHelper`):** 11 default templates + custom `{variable}` templates (gated by `plan.customWhatsappTemplates` & `Permission.MANAGE_WHATSAPP_TEMPLATES`) dispatched cleanly via `wa.me` / `ACTION_SEND` intents.

### 5.6 Portability: CSV, JSON Backup v4, & Guided Tour
- **CSV Import/Export (`CsvImportExportManager.kt`, gated by `plan.csvImportExport`):** RFC-4180 UTF-8 BOM CSV exports for Parties, Items, Accounts, Vouchers, **and MAXBOOK 2.0 `ErpRecordEnvelope` records** (`exportErpRecordsCsv`), plus duplicate-safe CSV import for Parties & Items via Android Storage Access Framework (SAF — zero broad storage permissions).
- **SHA-256 JSON Backup & Restore (`BackupRestoreManager.kt`, `schemaVersion = 4`, gated by `plan.backupRestoreEnabled`):** Exports/imports complete company graphs—including all **27 core/master/ERP collections** (`erpRecords` included)—with SHA-256 checksum validation and atomic `@Transaction` restore that automatically resets `sync_operations` outbox for cloud push.
- **Team & Roles (`TeamRolesRoute`, 6 Roles x 19 `Permission`s):** `OWNER`, `ADMIN`, `ACCOUNTANT`, `SALES`, `INVENTORY`, `VIEWER`, enforced against `plan.maxStaffUsers`.
- **Interactive Product Tour (`ProductTourScreen.kt`):** Walkthrough accessible from onboarding/More settings.

### 5.7 Bidirectional Support Desk & Attachment Validation
- **Screens (`SupportScreens.kt`):** `SupportTickets` (searchable, status-filtered list + `New Ticket` dialog across 6 categories `GENERAL_COMPLAINTS`, `TECHNICAL_ISSUES`, `ACCOUNT_ACCESS`, `BILLING_PLAN`, `FEATURE_REQUESTS`, `OTHER_SUPPORT` and 4 priorities `LOW`, `MEDIUM`, `HIGH`, `URGENT`) and `SupportTicketDetail` (real-time threaded chat, delivery/read indicators, status reopen/close controls, attachment gallery).
- **Security & Attachment Pipeline (`SupportAttachmentValidator.kt`):**
  - Enforces **max 5 files per batch**, **2 MB max per file**, allowed MIME types (`image/jpeg`, `image/png`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`, `application/csv`), and **header magic-byte inspection** matching declared extensions (blocking executables/scripts/archives).
  - Computes SHA-256 checksum, uploads to Firebase Storage `support_attachments/{tenantUid}/{ticketId}/{messageId}/{attachmentId}_{fileName}`, and marks `scanStatus = PENDING_SERVER_SCAN`.
- **Notifications (`SupportNotificationHelper`):** Unread badge on Home top bar (`supportUnreadCount`), persistent inbox sheet, and local `NotificationCompat` alerts (`POST_NOTIFICATIONS` requested safely on Android 13+ when toggled).

### 5.8 MAXBOOK 2.0 Modular ERP Expansion (12 Modules, 16 Industry Profiles, 20 Record Kinds)
Stored in `erp_records` (`ErpRecordEntity`) and synced via `/users/{uid}/erpRecords/{recordId}`, strictly gated by `ErpEntitlementEvaluator` (**3-layer check:** Company Module Toggle -> `PlanEntitlement` Flag -> `UserRole` Permission -> Module Dependency):

| # | `ErpModuleId` | Workspace Screen / Route | `ErpRecordKind` Types Covered | Plan Gate Key |
|---|---|---|---|---|
| 1 | `CORE_ACCOUNTING` (Core) | `Vouchers`, `AccountsList`, `Reports` | Core Vouchers & Journals | Always Enabled |
| 2 | `INVENTORY_WAREHOUSE` (Core) | `InventoryHome` | Items, Warehouses, Stock Movements | Always Enabled |
| 3 | `POS_RETAIL` | `PosTerminal`, `PosRegisters` | Registers, Shifts, Held Carts | `posEnabled` |
| 4 | `ADVANCED_FINANCE` | `ErpFinance` (`ErpFinanceWorkspaceScreen`) | `BRANCH`, `COST_CENTER`, `BUDGET` (vs actual), `FIXED_ASSET` (straight-line depreciation), `RECURRING_RULE`, `LOAN`, plus **Fiscal Period Lock** (`lockedThroughDateIso`) | `advancedFinanceEnabled` |
| 5 | `MULTI_CURRENCY` | `ErpFinance` (FX tab) | `EXCHANGE_RATE` (`ErpAnalyticsEngine.convertExplicit` — never sums mixed currencies silently) | `advancedFinanceEnabled` |
| 6 | `CRM_PIPELINE` | `ErpSalesProcurement` (`ErpSalesProcurementScreen`) | `CRM_LEAD` (weighted deal stages `NEW`..`WON`/`LOST`) | `crmEnabled` |
| 7 | `PROCUREMENT_RFQ` | `ErpSalesProcurement` | `PURCHASE_REQUISITION`, `RFQ_QUOTE` comparison | `procurementEnabled` |
| 8 | `MANUFACTURING_BOM` | `ErpOperations` (`ErpOperationsScreen`) | `BOM` (ingredients & cost rollup), `PRODUCTION_ORDER` (live MRP stock shortfall preview via `ErpAnalyticsEngine`) | `manufacturingEnabled` |
| 9 | `PROJECTS_SERVICES` | `ErpOperations` | `PROJECT` (budget vs logged cost/margin), `TIMESHEET` (billable hours) | `projectsEnabled` |
| 10 | `HR_PAYROLL` | `ErpOperations` | `EMPLOYEE`, `LEAVE_REQUEST`, `PAYROLL_RUN` (explicit gross/deduction/net calculation worksheets) | `hrPayrollEnabled` |
| 11 | `AUTOMATION_APPROVALS` | `ErpAutomationBi` (`ErpAutomationBiScreen`) | `WORKFLOW_RULE` (4 triggers: `LOW_STOCK_ALERT`, `OVERDUE_RECEIVABLE`, `EXPIRING_BATCH`, `HIGH_VALUE_VOUCHER`), `APPROVAL_REQUEST` (pending -> approved/rejected) | `automationEnabled` |
| 12 | `BI_INSIGHTS` | `ErpAutomationBi` | Executive ratios (`Working Capital`, `Current Ratio`, `Net Margin%`), AR/AP Aging buckets (0-30/31-60/61-90/90+), reorder suggestions, deterministic local Q&A (`answerLocalQuestion`) | `biAnalyticsEnabled` |

- **16 Industry Profiles (`IndustryProfileId` in `ErpModulesAndProfiles.kt`):** `GENERAL_TRADING`, `RETAIL_STORE`, `WHOLESALE_FMCG`, `MANUFACTURING`, `RESTAURANT_CAFE`, `PHARMACY_MEDICAL`, `ELECTRONICS_MOBILE`, `APPAREL_TEXTILE`, `HARDWARE_BUILDING`, `AUTO_PARTS_WORKSHOP`, `IT_AGENCY_SERVICES`, `CONSTRUCTION_CONTRACTING`, `LOGISTICS_FREIGHT`, `AGRICULTURE_COMMODITIES`, `ECOMMERCE_OMNICHANNEL`, `MULTI_BRANCH_ENTERPRISE`.
- **Company Profile & Module Configuration (`CompanyProfileConfigRoute`):** Lets `OWNER` / `MANAGE_COMPANY` users pick an Industry Profile (applying recommended modules without locking out manual toggles), set fiscal period lock date, accounting basis (`ACCRUAL`/`CASH`), and inspect `PlanEntitlement` limits (`maxBranches`, etc.).

---

## 6. Complete Functional Requirements — `:admin` (**MAXBOOK CONSOLE**)

### 6.1 Authorized Operator Auth & Co-Admin Governance
- **Google Sign-In Only (`AdminAuthHelper` + `AdminAuthScreen`):** Requires `CredentialManager` Google ID token -> Firebase Auth verified email -> authorization against `PRIMARY_ADMIN_EMAIL` or active `platformAdmins/{uid}` (or auto-claims matching active `platformAdminInvites/{emailLower}`). Uninvited Google emails are signed out and blocked cleanly.
- **Co-Admin Lifecycle (`AdminSettingsScreen`):** Primary Admin & active Co-Admins can invite new Google emails (`platformAdminInvites`), toggle active status, or remove co-admins; the primary admin record cannot be deleted or deactivated (`firestore.rules:497`).

### 6.2 Tenant Provisioning, Lifecycle & Credential Security
- **Tenants Screen (`BusinessUsersScreen.kt`):** Filterable (`All`, `Active`, `Suspended`, `Expiring Soon`), searchable directory.
- **Provision & Manage Tenants:** Validates lowercase username (`^[a-z0-9_-]{3,40}$`), generates deterministic `tenantUid = "biz_" + sha256(usernameLower).take(16)`, hashes password via `PasswordSecurity.hashPassword()` (`PBKDF2WithHmacSHA256`, 10,000 iterations, 16-byte `SecureRandom` salt), formats phone numbers via `AdminCountryPhoneField`, assigns any active Plan (system or custom), sets expiry dates/renewals, suspends/reactivates, or resets passwords.
- **Atomic Firestore Synchronization:** Writes `businessUsers/{usernameLower}`, `businessEmailIndex/{emailSha256}`, `tenantDirectory/{tenantUid}`, and immutable `subscriptionHistory/{id}` + `adminAuditLogs/{id}`.

### 6.3 Custom Subscription Plans Designer (Base + ERP 2.0 Matrix)
- **Plans Designer (`PlansDesignerScreen.kt`):**
  - Preserves 3 non-deletable system plans (`LITE`, `PRO`, `MAX`) and supports unlimited `CUSTOM_*` plans + duplication + Reset to Defaults.
  - **9 ERP 2.0 Plan Controls (`PlanDefinition`):** `maxBranches` (`-1` = Unlimited), plus toggles for `crmEnabled`, `procurementEnabled`, `manufacturingEnabled`, `hrPayrollEnabled`, `projectsEnabled`, `advancedFinanceEnabled`, `biAnalyticsEnabled`, and `automationEnabled`—alongside the 7 core toggles (`posEnabled`, `thermalPrintingEnabled`, `customWhatsappTemplates`, `csvImportExport`, `backupRestoreEnabled`, `auditTrailEnabled`, `multiBranchSync`) and 6 core quotas (`maxCompanies`, `maxStaffUsers`, `maxItems`, `maxMonthlyVouchers`, `maxWarehouses`, `maxPosRegisters`).
  - **Live Card Preview (`PlanLivePreviewDialog`) & Flexible Pricing:** Supports `MONTHLY`, `QUARTERLY`, `YEARLY`, `CUSTOM` cycles, custom `durationDays` (1–36,500), primary `currencyCode` + `priceAmount`, legacy PKR/USD fallback values, and `trialDays`.

### 6.4 Platform Ops, Internal SaaS Billing, Accounting & Exports
- **Platform Ops Dashboard (`PlatformOpsRoute` -> `PlatformOpsScreen.kt`):** Live Active/Suspended/Expired tenant counts, Sync Outbox Queue diagnostics + manual Sync retry, **ERP 2.0 Module Entitlement Matrix** showing active tenants & enabled modules per plan, and transparent **Integration Readiness Status Cards** (explicitly marking Webhook Relay, Payment Gateway Sync, and Push Notification Server as *Not Connected* when external infra is absent).
- **Internal SaaS Billing (`AdminBillingRoute`, 4 Sub-tabs):** Counterparties (`CUSTOMER`/`VENDOR`), Tax Rates, Invoices (multi-line, tax computation, status `OPEN`/`PARTIAL`/`PAID`/`VOID`, auto-posts Dr `1100` / Cr `4010`/`4020` + Cr `2100`), and Payment Receipts (`AdminPayment`, auto-posts Dr Cash/Bank / Cr `1100`).
- **Internal Platform Accounting (`AdminAccountingRoute`, 3 Sub-tabs):** Seeded 10+ account platform COA (`1010`..`5100`), manual balanced Journal Entry creator (`debit == credit`, >= 2 lines), and Account Running Ledger.
- **Executive Reports & Multi-Format Exports (`AdminReportsRoute`):** Period filters (`ALL_TIME`, `DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`, `CUSTOM`), **Trial Balance**, **Profit & Loss**, **Balance Sheet** (auto-rolls Net Income into Equity), **Cash Flow**, **Tenant Revenue Breakdown**, plus 1-tap **Branded PDF** (`AdminDocumentGenerator`), **CSV**, and hand-crafted **OOXML Excel `.xlsx`** (`AdminSpreadsheetExporter`) shared via `FileProvider`.

### 6.5 Console Support Triage & Internal Notes
- **Support Desk (`AdminSupportTicketsRoute`, `AdminSupportTicketDetailRoute`):** Filterable ticket queue by status (`OPEN`, `IN_PROGRESS`, `AWAITING_RESPONSE`, `RESOLVED`, `CLOSED`) and priority; assign ticket to signed-in operator, change status/priority, reply publicly to tenant with validated attachments (reuses `2MB` / magic-byte validator), view chronological `history` audit trail, and add **Internal Admin-Only Notes** (`supportTickets/{ticketId}/internalNotes` — strictly `allow get, list: if isAdmin()` in `firestore.rules` so business tenants never see internal notes).
- **Admin Alerts:** Top bar unread ticket counter + `AdminSupportNotificationsSheet` + `AdminLocalNotifier` (`NotificationCompat`).

---

## 7. Navigation Specifications

### 7.1 `:app` Navigation Graph (`33` `@Serializable` Routes in `NexbookRoutes.kt`)
- **Pre-Shell Gates:** `AuthScreen` -> Suspended/Expired Lock -> `AppLockOverlay` (PIN/Biometric) -> `CompanySetupScreen` (if 0 active companies) -> `NexbookAppShell`.
- **Responsive Chrome:** `BoxWithConstraints` renders floating crimson-accented `FloatingPillBottomBar` on widths `< 600.dp` and persistent `NavigationRail` on `>= 600.dp` (centered `widthIn(max = 1080.dp)`). Deep links (`deepLinkTicketId` from notification taps) auto-navigate to `SupportTicketDetail(ticketId)` once unlocked.
- **5 Top-Level Tabs:** `Home`, `Vouchers`, `Reports`, `Hub`, `More`.
- **22 Standard Secondary Routes:** `CompanySetup(companyId?)`, `CompaniesList`, `VoucherEditor(voucherId?, initialType)`, `VoucherDetail(voucherId)`, `ReportDetail(reportType)`, `PartiesList`, `PartyDetail(partyId)`, `InventoryHome`, `AccountsList`, `PosTerminal`, `PosRegisters`, `WhatsAppTemplates`, `TeamAndRoles`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`, `SecuritySettings`, `PreferencesSettings`, `SupportTickets`, `SupportTicketDetail(ticketId)`, `HelpAndAbout`, `ProductTour`.
- **6 MAXBOOK 2.0 ERP Routes:** `ErpModulesHub`, `CompanyProfileConfig`, `ErpFinance`, `ErpSalesProcurement`, `ErpOperations`, `ErpAutomationBi`.

### 7.2 `:admin` Navigation Graph (`12` `@Serializable` Routes in `AdminAppShell.kt`)
- **Pre-Shell Gate:** `AdminAuthScreen` (Google Sign-In + Co-Admin Gate).
- **Responsive Chrome:** Bottom `NavigationBar` on widths `< 700.dp`, `NavigationRail` on `>= 700.dp` (content max `900.dp`), plus notification inbox badge in top bar and deep-link routing (`AdminSupportTicketDetailRoute(ticketId)`).
- **5 Top-Level Tabs:** `AdminOverviewRoute`, `BusinessUsersRoute`, `AdminBillingRoute`, `AdminAccountingRoute`, `AdminMoreHubRoute`.
- **7 Secondary Routes:** `PlansDesignerRoute`, `AdminReportsRoute`, `SubscriptionHistoryRoute`, `AdminSettingsRoute`, `AdminSupportTicketsRoute`, `AdminSupportTicketDetailRoute(ticketId)`, `PlatformOpsRoute`.

---

## 8. Database & Cloud Schema Design

### 8.1 `:app` Room Database (`NexbookDatabase` `version = 7`, `34` Entities)
- **Databases:** `nexbook_business.db` (production) and `nexbook_demo.db` (demo sandbox).
- **Migrations (`MIGRATION_1_2` .. `MIGRATION_6_7`):**
  - `1->2`: Company/Item media, POS fields on vouchers, `pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`.
  - `2->3`: `whatsapp_templates`, voucher `reprintCount`.
  - `3->4`: 9 Hub business master tables + voucher/party/item/account extensions + composite indices.
  - `4->5`: `cached_business_users`, `cached_subscription_plans`, billing cycle/duration/trial columns.
  - `5->6`: `support_tickets`, `support_messages`, `support_history`, `support_notifications`.
  - `6->7`: Adds 9 ERP 2.0 plan columns (`maxBranches`, `crmEnabled`, ..., `automationEnabled`) to `cached_subscription_plans` and creates `erp_records` (`FOREIGN KEY companyId CASCADE`, indexed by `(userId, companyId, recordKind)`).
- **Complete 34-Table Inventory:**
  - *Core ERP & Ledger (12):* `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucher_lines`, `journal_entries`, `journal_lines`, `stock_movements`, `team_members`, `audit_events`.
  - *POS & Comms (5):* `pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`, `whatsapp_templates`.
  - *Hub Business Masters (9):* `party_groups`, `item_categories`, `units_of_measure`, `brands`, `tax_rates`, `price_lists`, `payment_modes`, `voucher_series`, `regional_locations`.
  - *Sync & Auth Cache (3):* `sync_operations`, `cached_business_users`, `cached_subscription_plans`.
  - *Support Desk (4):* `support_tickets`, `support_messages`, `support_history`, `support_notifications`.
  - *ERP 2.0 Modular Store (1):* `erp_records`.

### 8.2 `:admin` Room Database (`AdminDatabase` `version = 4`, `18` Entities)
- **Migrations (`MIGRATION_1_2` .. `MIGRATION_3_4`):**
  - `1->2`: Plan cycle/duration/trial/currency columns, `platform_admin_invites`, `admin_tax_rates`, `admin_counterparties`, `admin_invoices`, `admin_payments`.
  - `2->3`: `admin_support_tickets`, `admin_support_messages`, `admin_support_internal_notes`, `admin_support_history`, `admin_support_notifications`.
  - `3->4`: Adds 9 ERP 2.0 entitlement columns (`maxBranches`, `crmEnabled`, `procurementEnabled`, `manufacturingEnabled`, `hrPayrollEnabled`, `projectsEnabled`, `advancedFinanceEnabled`, `biAnalyticsEnabled`, `automationEnabled`) to `subscription_plans`.
- **Complete 18-Table Inventory:** `subscription_plans`, `business_users`, `platform_admins`, `platform_admin_invites`, `subscription_history`, `admin_accounts`, `admin_journal_entries`, `admin_tax_rates`, `admin_counterparties`, `admin_invoices`, `admin_payments`, `admin_audit_logs`, `admin_sync_outbox`, `admin_support_tickets`, `admin_support_messages`, `admin_support_internal_notes`, `admin_support_history`, `admin_support_notifications`.

### 8.3 Cloud Firestore & Firebase Storage Schema (`firestore.rules`, `storage.rules`, `firebase-blueprint.json`)
- **Top-Level Platform & Auth Collections:**
  - `platformAdmins/{uid}`, `platformAdminInvites/{emailLower}`
  - `subscriptionPlans/{planId}` (publicly readable; admin-only write; `LITE`/`PRO`/`MAX` protected from delete)
  - `businessUsers/{usernameKey}`, `businessEmailIndex/{emailSha256}`, `tenantDirectory/{tenantUid}`
  - `subscriptionHistory/{recordId}`, `adminAuditLogs/{logId}` (create-only append)
  - `adminAccounts/{id}`, `adminJournalEntries/{id}` (no delete), `adminTaxRates/{id}`, `adminCounterparties/{id}`, `adminInvoices/{id}`, `adminPayments/{id}`
  - `adminNotifications/{notifId}`
- **Support Desk Collections:**
  - `supportTickets/{ticketId}` -> subcollections `messages/{messageId}`, `internalNotes/{noteId}` (**admin-only read/create**), `history/{eventId}` (append-only).
- **Tenant Workspace (`/users/{userId}` — 19 Subcollections):**
  - `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucherLines`, `journalEntries`, `journalLines`, `stockMovements`, `teamMembers`, `auditLogs`, `posRegisters`, `posShifts`, `registerCashMovements`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords`, plus `supportNotifications` (under `/users/{userId}`).
- **Firebase Storage (`storage.rules`):**
  - `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}` (`<= 2MB`, MIME allowlist, executable blocklist).

---

## 9. UI/UX & Design System

- **Brand Palette (`Color.kt`, `Theme.kt`, `AdminTheme.kt`):**
  - **MAXBOOK Crimson & Obsidian Identity:** Primary `BrandRed` (`#D91E2A`), `BrightRed` (`#EF323D`), `DarkPrimary` (`#FF525D`), `DeepMaroon` (`#5A0C14`), `DarkMaroon` (`#2B060A`), `ObsidianHeader` (`#160709`), `BrandOrange` (`#F48116`).
  - **Light Surfaces:** `SoftWarmWhite` (`#FAF8F8`), `PureWhite` (`#FFFFFF`), `SubtleSurface` (`#F3EFF0`), `OutlineToken` (`#E3DADD`).
  - **Dark Surfaces:** `DarkBackground` (`#130B0C`), `DarkSurface` (`#211516`), `DarkSurfaceVariant` (`#2A1B1D`), `DarkOutline` (`#49383B`).
  - **Semantic CompositionLocals:** `LocalNexbookColors` (`:app`) & `LocalAdminColors` (`:admin`) providing theme-aware `success`, `warning`, `error`, `info`, `heroStart`..`heroEnd`, `glassSurface`, `cardBorder`.
- **Bundled Local Typography (`Type.kt` / `AdminTheme.kt` — `res/font/*.ttf`):**
  - Headings & Display: `Plus Jakarta Sans` (`plus_jakarta_sans.ttf`)
  - Body & Controls: `Inter` (`inter.ttf`)
  - Financial Figures & Codes: `JetBrains Mono` (`jetbrains_mono.ttf`, `fontFeatureSettings = "tnum"`)
- **Adaptive Icon & Splash Assets:** Custom MAXBOOK adaptive launcher icons (`mipmap-anydpi-v26` + `mdpi`–`xxxhdpi`), splash layers (`values-v31/themes.xml` + `splash_screen.png`), and brand marks (`maxbook_icon_mark.png`).
- **Accessibility & Testability Rules:**
  - All primary buttons, cards, switches, and inputs must carry `Modifier.testTag("snake_case_id")`.
  - Minimum `48.dp` interactive touch targets (`Modifier.heightIn(min = 48.dp)` or `minimumInteractiveComponentSize()`) and non-null `contentDescription` on actionable icons.

---

## 10. Security, Privacy & Compliance Requirements

1. **Implemented Protections:**
   - **PBKDF2 Password Hashing:** `PBKDF2WithHmacSHA256`, `10,000` iterations, `16`-byte `SecureRandom` salt; email lookup index uses SHA-256 hashes rather than raw emails as doc IDs.
   - **Attachment Hardening (`SupportAttachmentValidator` + `storage.rules`):** Rejects files `> 2MB`, validates MIME + magic bytes (JPEG, PNG, WEBP, PDF, CSV/TXT), blocks dangerous extensions (`.apk`, `.exe`, `.dex`, `.so`, `.zip`, etc.).
   - **Internal Admin Note Isolation:** `supportTickets/*/internalNotes` locked strictly to `isAdmin()` in `firestore.rules`.
   - **FileProvider Sandboxing:** Both manifests set `android:exported="false"` on `FileProvider`, scoped strictly to `cache-path` (`file_paths.xml`, `admin_file_paths.xml`).
   - **Google Play Storage Compliance:** Zero broad media/storage permissions; imports/exports and media selection use Android Photo Picker (`PickVisualMedia`) and SAF (`OpenDocument`/`CreateDocument`).
2. **Critical Open Security Findings (Must Fix Before Public Production Launch):**
   - **`SEC-01` [CRITICAL] Unauthenticated Tenant Firestore/Storage Access:** Because username/password login verifies PBKDF2 locally without minting a Firebase Auth custom token (`request.auth == null`), `firestore.rules` permits unauthenticated `get` on `businessUsers/{usernameKey}` (exposing `passwordHash`/`passwordSalt`) and unauthenticated `canAccessUserSpace`/`storage.rules` access for any caller supplying a valid `^biz_[a-f0-9]{16}$` UID. **Required Fix:** Mint a Firebase Auth Custom Token via Cloud Function after server-side credential verification and require `request.auth != null && request.auth.uid == tenantUid` in both `firestore.rules` and `storage.rules`.
   - **`SEC-02` [HIGH] Android Auto-Backup Exposes Room SQLite DBs:** Both manifests specify `android:allowBackup="true"` while `backup_rules.xml` & `admin_backup_rules.xml` only exclude DataStore `.preferences_pb`, leaving `.db` files (ledgers, PII, cached password hashes) exposed to ADB/cloud backups. **Required Fix:** Exclude `domain="database"` in backup & data-extraction rules or set `android:allowBackup="false"`.
   - **`SEC-03` [HIGH] Hardcoded Primary Admin Email Literal:** `AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL` (`admin`) and `firestore.rules` embed a literal personal Gmail address. **Required Fix:** Migrate root admin authorization to Firebase Auth Custom Claims (`admin == true`).
   - **`SEC-04` [HIGH] Missing `android:allowBackup` & Client-Side Only Staff RBAC:** Tenant staff roles (`OWNER`/`ACCOUNTANT`/`SALES`/`VIEWER`) are resolved client-side and default to `OWNER` on username/password login when no `TeamMember` matches, while `firestore.rules` does not enforce per-role permissions.

---

## 11. Performance, Offline Reliability & Implementation Standards

- **Kotlin Standards:** Kotlin exclusively; coroutines (`Dispatchers.IO` for Room/IO/PDF/PBKDF2, `Dispatchers.Default` for heavy calculations); never run blocking I/O on Main thread; avoid `Any` and unsafe casts.
- **Money & Quantity Precision:** Always use `BigDecimal` (`Money` / `AdminMoney`), never `Double`/`Float`.
- **Modularity Guideline Violations to Refactor:** Several monolithic files exceed the 500-line target (`NexbookRepository.kt`, `NexbookViewModel.kt` ~1,265 lines, `RoomEntities.kt` 1,429 lines, `ManagementScreens.kt` 881 lines, `AdminFirestoreManager.kt` 989 lines, `AdminSupportScreens.kt`). Decompose by bounded domain feature (`:core-domain` / feature repositories) on upcoming refactors.
- **Performance Scaling Targets:** Currently `ReportCalculator`, `AdminAccountingEngine`, and `VouchersScreen` aggregate full in-memory lists from Room without `Paging 3` or Firestore `updatedAtEpochMs` delta query cursors (`GAP-PERF-01`, `GAP-SYNC-01`). Introduce SQL aggregate queries, `Paging 3`, and collection sync watermarks for tenants > 20,000 vouchers.
- **No Secrets in Source:** Keep API keys/signing credentials in Secrets Panel / environment variables / `BuildConfig`; never check in `.jks` release keystores or `.env`.

---

## 12. Testing & Quality Assurance Inventory

All unit and Robolectric tests were verified passing on the `v2.0` build prior to this documentation update:

### 12.1 `:app` Test Suites (`12 suites / 67 tests`)
Located in `app/src/test/java/`:
1. `AccountingAndReportUnitTest.kt` — Double-entry rules, tax math, voucher reversals, FIFO/Weighted Avg valuation, 21 reports.
2. `BusinessAuthAndPlanTest.kt` — Auth normalization, PBKDF2 hashing, `PlanCatalog` quota enforcement, `PhoneNumberHelper`.
3. `ErpDomainAndAnalyticsUnitTest.kt` — All 12 `ErpModuleId` gates, 16 `IndustryProfileId` presets, period locks, explicit FX conversion, fixed asset depreciation, budget variance, MRP shortfalls, local BI Q&A.
4. `NexbookDatabaseRobolectricTest.kt` — Room v7 schema, migrations `1->7`, DAO queries, transactions, outbox queueing.
5. `NexbookUiSmokeTest.kt` — Auth screen, shell tabs, POS/voucher/ERP Compose rendering smoke tests.
6. `PdfValidationAndAssetTest.kt` (+ `TestShadowPdfDocument.kt`) — A4 & 58/80mm thermal PDF generation under Robolectric shadow.
7. `PosAndTemplatesTest.kt` — Shift variance math, suspended cart JSON, WhatsApp `{variable}` interpolation.
8. `SupportAttachmentValidatorTest.kt` — Size limit (`2MB`), max batch (`5`), MIME & magic-byte header validation, spoofing rejection.
9. `SupportDatabaseAndRepositoryTest.kt` — Ticket creation, reply delivery states, read counters, Room v6->v7 support tables.
10. `SupportUiAndTopBarTest.kt` — Support list/detail Compose UI, unread badge rendering.
11. `ExampleUnitTest.kt` (`com.example`) — Template unit test.
12. `ExampleRobolectricTest.kt` (`com.example`) — Template Robolectric test.

### 12.2 `:admin` Test Suites (`6 suites / 17 tests`)
Located in `admin/src/test/java/com/nexbook/admin/`:
1. `AdminDatabaseRobolectricTest.kt` — `AdminDatabase` v4 schema, migrations `1->4`, plan & COA seeding, invoices/payments, outbox.
2. `AdminErpEntitlementsUnitTest.kt` — Plan ERP 2.0 toggles (`maxBranches`, 8 module toggles) & `PlanCatalog` serialization parity.
3. `AdminSecurityAndPlanUnitTest.kt` — `PasswordSecurity` PBKDF2, `AdminAccountingEngine` P&L/Balance Sheet, `AdminPhoneHelper`.
4. `AdminSupportUiTest.kt` — Support queue filters, ticket detail, internal admin note UI rendering.
5. `AdminSupportValidatorAndFlowTest.kt` — Attachment validator, ticket triage/reply/note flows.
6. `AdminUiSmokeTest.kt` — `AdminAuthScreen`, `AdminOverviewScreen`, navigation tabs, `PlansDesignerScreen` smoke checks.

### 12.3 Firebase Security Rules Suite
- `/firestore.test.js` — Node/Firebase Emulator suite covering `platformAdmins`, `businessUsers`, `subscriptionPlans`, `supportTickets`, and `/users/{uid}/*`. *(Note: requires updates to cover `erpRecords`, `canListUserSpace` active-status check, and execution in CI with Firebase Emulator.)*

---

## 13. Production Release & Build Requirements

- **Distinct Distribution Channels:**
  - **`:app` (`com.nexbook.business.gaxnon`):** Public Google Play Store distribution (`./gradlew :app:bundleRelease` -> AAB).
  - **`:admin` (`com.nexbook.admin.hubxzk`):** Restricted Google Play Private App / Internal Testing Track / Managed Enterprise distribution (`./gradlew :admin:bundleRelease` / `assembleRelease`).
- **Signing Configuration (`build.gradle.kts`):**
  - Debug builds sign with `${rootDir}/debug.keystore` (`debugConfig` — never modify `debug.keystore` or `signingConfigs`).
  - Release builds read `KEYSTORE_PATH` (fallback `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, `keyAlias = "upload"` from CI environment variables. *(Release packaging fails locally without an external upload keystore injected via env vars.)*
- **Mandatory Pre-Release Hardening Checklist:**
  1. Resolve `SEC-01` through `SEC-04` (Custom Token auth + strict Firestore/Storage rules + DB backup exclusions + Custom Claims primary admin).
  2. Enable `isMinifyEnabled = true` and `isShrinkResources = true` in both `app/build.gradle.kts` and `admin/build.gradle.kts`, and verify `proguard-rules.pro` for Room, Kotlinx Serialization, Firebase, Credential Manager, and ML Kit.
  3. Deploy `firestore.rules` and `storage.rules` (`firebase deploy --only firestore:rules,storage`), plus Cloud Functions v2 for Custom Token auth, ClamAV attachment scanning, and FCM push triggers (`SUPPORT_SETUP_AND_SECURITY.md`).
  4. Verify Google Play Console Data Safety disclosures (Financial info, Contact info, Camera for POS barcode only, Crash/Analytics if added).

---

## 14. Master Gap, Inconsistency & Improvement Register

| Gap ID | Severity | Area | Verified Evidence / Observation | Recommended Engineering Action |
|---|---|---|---|---|
| **GAP-SEC-01** | **Critical** | Auth / Rules | `BusinessAuthManager.kt`, `firestore.rules:40-56,538,551,566`, `storage.rules:28-29` permit unauthenticated `biz_<16hex>` reads/writes & expose PBKDF2 hashes. | Issue Firebase Auth Custom Tokens via Cloud Function upon PBKDF2 login; require `request.auth != null && request.auth.uid == userId` on all tenant & Storage paths. |
| **GAP-SEC-02** | **High** | Device Backup | `AndroidManifest.xml` (`allowBackup="true"`) + `backup_rules.xml` / `admin_backup_rules.xml` omit `<exclude domain="database" path="." />`. | Exclude `database` domain in both backup & data-extraction XMLs or set `android:allowBackup="false"`. |
| **GAP-SEC-03** | **High** | Admin Auth | `AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL` & `firestore.rules:16,497` hardcode personal email literal. | Replace hardcoded email check with Firebase Custom Claims (`admin == true`). |
| **GAP-BLD-01** | **High** | Release Build | `app/build.gradle.kts` & `admin/build.gradle.kts` keep `isMinifyEnabled = false`, `isCrunchPngs = false` in `release`. | Enable R8 shrinking/obfuscation + resource shrinking and verify release APK/AAB smoke tests. |
| **GAP-SUP-01** | **High** | Support Infra | `PENDING_SERVER_SCAN` badge & killed-app push notifications await external Cloud Functions v2 (`ClamAV` + `FCM`) documented in `SUPPORT_SETUP_AND_SECURITY.md`. | Implement & deploy Cloud Functions v2 in Firebase repo targeting named DB & Storage bucket. |
| **GAP-FIN-01** | **Medium** | Console Math | `AdminViewModel` MRR estimator (`monthlyPricePkr`) & `AdminInvoice` dashboards sum mixed currencies without FX conversion (`AdminUiState`). | Normalize MRR by `durationDays` (`priceAmount * 30 / durationDays`) and group KPI cards by `currencyCode`. |
| **GAP-FIN-02** | **Medium** | Voucher Math | `VoucherEditorScreen.kt` tax-inclusive toggle divides gross price before engine recalculation, risking minor-unit rounding drift. | Persist gross rate + `taxInclusive` flag and perform exact `BigDecimal` `SCALE = 4` tax extraction inside `AccountingEngine`. |
| **GAP-POS-01** | **Medium** | POS Guards | `PosScreens.kt` does not enforce `Party.creditLimit` checks on credit tenders or configurable negative-stock blocking / batch picking on checkout. | Add configurable negative-stock policy, batch selector, and credit-limit warning/override modal in POS checkout. |
| **GAP-DB-01** | **Medium** | DB Schemas | Exported Room schema JSONs `1.json`, `3.json`, `5.json` (`:app`) and `3.json` (`:admin`) are missing from `schemas/`, preventing full sequential `MigrationTestHelper` replay. | Generate/archive complete versioned schema JSONs for every DB version and add automated `1->7` / `1->4` upgrade tests. |
| **GAP-ADM-01** | **Medium** | Plans UX | `PlansDesignerScreen` "New Plan" FAB initializes Kotlin default flags (`manufacturingEnabled = false`, `hrPayrollEnabled = false`, `auditTrailEnabled = false`, etc.) asymmetrically with `PRO` tier preset. | Initialize new custom plans from `PlanDefinition.defaultsForTier(SubscriptionPlanTier.PRO)` for consistent defaults. |
| **GAP-DATA-01** | **Medium** | Sync & IDs | Sequential voucher/invoice numbering (`max + 1`) risks collision offline across multi-device teams; Firestore listeners lack `updatedAtEpochMs` delta cursors. | Append short device/random collision-proof suffixes on offline numbers and add incremental `updatedAtEpochMs` sync watermarks. |
| **GAP-UX-01** | **Low–Med** | Copy & i18n | `ManagementScreens.kt:864,872` still display stale `"Version 1.0 • 100% Free..."` and `"Room v3"` copy; UI prose is hardcoded in Kotlin instead of `strings.xml`. | Update About text to **MAXBOOK 2.0 / Room v7 / SaaS tiers**, externalize strings to `strings.xml` for Urdu/Arabic RTL readiness. |
| **GAP-OBS-01** | **Low–Med** | Telemetry & Cleanup | No Firebase Crashlytics / non-fatal sync error reporting; ~13 minor Kotlin deprecation/nullability compiler warnings remain (`AdminRepository`, `VoucherEditorScreen`, `Icons.Filled.*` vs `AutoMirrored`); root still holds legacy `NEXBOOK_*` docs. | Add Crashlytics (PII-scrubbed), clean Kotlin compiler warnings, decompose >500-line ViewModels/Repos into feature modules, and remove deprecated root `NEXBOOK_*` artifacts after sign-off. |
