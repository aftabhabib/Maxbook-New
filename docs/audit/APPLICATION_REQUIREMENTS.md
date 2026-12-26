# MAXBOOK — Application Requirements Specification

---

## 1. Product Purpose & Dual-Application Boundaries

**MAXBOOK** is a dual-application Android platform separating **tenant SME ERP operations (`:app` — MAXBOOK)** from **SaaS platform governance and internal vendor accounting (`:admin` — MAXBOOK CONSOLE)**:

- **MAXBOOK Business (`:app`):** Multi-company accounting, inventory valuation, multi-warehouse stock control, retail POS terminal, 21 real-time financial/tax/inventory reports, CRM/WhatsApp communication, team RBAC, backup/import/export, and in-app Customer Support & Live Chat.
- **MAXBOOK CONSOLE (`:admin`):** Operator command center for tenant provisioning and credential rotation, unlimited custom subscription plan authoring, tenant lifecycle & audit tracking, internal SaaS double-entry accounting, billing/receipt PDF & `.xlsx`/`.csv` reporting, email-based Co-Admin invitation governance, and Customer Support Desk with private internal notes.

### Strict Non-Scope (Verified Absent)
- **No Cloud AI / LLM / Gemini Runtime Features:** Neither `:app` nor `:admin` invokes `Firebase.ai` or Gemini REST endpoints (`firebase-ai` is commented out in `app/build.gradle.kts`; `.env.example` `GEMINI_API_KEY` is commented out).
- **No Live Payment Gateway Checkout SDKs:** Payment collection in `:admin` records offline/external payments (`CASH`, `BANK_TRANSFER`, `CARD`, `JAZZCASH`, `EASYPAISA`, `STRIPE`, `OTHER`) as accounting documents without an embedded checkout SDK.
- **No Raw Bluetooth ESC/POS Byte Streams:** Thermal receipts render as `58mm`/`80mm` PDFs shared/printed via Android `PrintManager` and `FileProvider`.
- **No Background FCM Push Service:** Alerts operate via live Firestore listeners + Android `NotificationCompat` local notifications while app processes/listeners run (`FirebaseMessagingService` is not implemented).

---

## 2. Target Users & Role-Based Access Control (RBAC)

### 2.1 MAXBOOK Business (`:app`) Roles
Enforced in `RolePermissions.kt` across 6 team roles plus external tenant auth:

| Role | Vouchers Write | Vouchers Delete / Reverse | Inventory Edit | POS Terminal | Financial Reports | Team / Settings / Backup |
|---|---|---|---|---|---|---|
| `OWNER` | Yes | Yes | Yes | Yes | All 21 | Yes (Full access) |
| `MANAGER` | Yes | Yes | Yes | Yes | All 21 | Partial (No company delete / critical security) |
| `ACCOUNTANT` | Yes | Yes | Read/Adjust | Optional | All 21 | Financial setup & Audit |
| `SALES` | Sales/Receipts | No | Read-only | Yes | Sales / Party / Aging | No |
| `INVENTORY` | Transfers/Adj. | No | Yes | No | Stock / Movement / Expiry | No |
| `AUDITOR` | Read-only | No | Read-only | No | All 21 + Audit Logs | No mutations |

### 2.2 MAXBOOK CONSOLE (`:admin`) Roles
Enforced by Google Sign-In (`AdminAuthHelper`), `AdminFirestoreManager`, and `firestore.rules`:
- **Primary Super Admin:** Hardcoded root identity (`aftabhabib.pk@gmail.com`) + active `/platformAdmins/{uid}` record. Full control including inviting/revoking Co-Admins and deleting other admin records.
- **Co-Admin:** Email invited in `/platformAdminInvites/{emailLower}` (normalized email PK). On first Google Sign-In, automatically activates a `/platformAdmins/{uid}` document and consumes the invite. Full tenant, plan, billing, accounting, and support access; cannot remove the primary super admin.

---

## 3. Core Functional Requirements

### 3.1 Authentication, Session Isolation & Demo Mode (`:app`)
- **REQ-AUTH-01:** Authenticate tenants via Console-provisioned Username or Registered Email + Password (verified locally against `/businessUsers/{usernameKey}` PBKDF2-HMAC-SHA256 hash or `/businessEmailIndex/{sha256Email}`) OR linked Google Sign-In via Jetpack `CredentialManager`.
- **REQ-AUTH-02:** Support instant in-app **Password Recovery** for accounts linked with matching Google Sign-In (`recoverPasswordViaGoogle` updates `businessUsers` salt/hash if Google email matches `contactEmail`).
- **REQ-AUTH-03:** Provide an isolated **Interactive Demo Sandbox (`MAXBOOK DEMO`)** backed by a completely separate SQLite database (`nexbook_demo.db`), demo tenant ID `demo_nexbook_sandbox`, and pre-seeded retail ERP dataset (`DemoDataSeeder`).
- **REQ-AUTH-04:** Enforce real-time subscription gates (`ACTIVE` vs `SUSPENDED` / expired `expiresAtEpochMs`) blocking usage with a lock overlay when suspended or expired.
- **REQ-AUTH-05:** Provide optional local **App Lock** (`4–8` digit PIN stored salted in DataStore + `BiometricPrompt` hardware unlock).

### 3.2 Subscription Plan Quotas & Entitlements (`:app` & `:admin`)
Published by `:admin` to `/subscriptionPlans/{planId}` (`LITE`, `PRO`, `MAX`, and unlimited admin-defined `^[A-Z0-9_]{2,32}$` custom plans) and enforced live by `:app` (`PlanCatalog` / `NexbookRepository`):

| Entitlement / Quota | `LITE` (Default) | `PRO` (Default) | `MAX` (Default) | Custom Plans |
|---|---|---|---|---|
| **Default Price** | Rs. 2,500 / $9 | Rs. 7,900 / $29 | Rs. 19,500 / $79 | Any currency & cycle (`MONTHLY`, `QUARTERLY`, `YEARLY`, `CUSTOM` days, trial days) |
| **Max Companies** | 1 | 3 | Unlimited (`-1`) | Configurable (`-1` or `>= 1`) |
| **Max Staff Users** | 1 | 5 | Unlimited (`-1`) | Configurable |
| **Max Inventory Items** | 100 | 2,500 | Unlimited (`-1`) | Configurable |
| **Monthly Vouchers** | 200 | Unlimited (`-1`) | Unlimited (`-1`) | Configurable |
| **Max Warehouses** | 1 | 3 | Unlimited (`-1`) | Configurable |
| **POS Registers** | 0 (Disabled) | 2 | Unlimited (`-1`) | Configurable |
| **Feature Toggles** | Thermal=No, WhatsApp=No, CSV=No, Backup=No, Audit=No, MultiBranch=No | Thermal=Yes, WhatsApp=Yes, CSV=Yes, MultiBranch=Yes | All Enabled | Individually toggleable |

### 3.3 Accounting, Inventory, POS & Reporting (`:app`)
- **REQ-ACC-01:** Multi-company isolation with default Pakistani SME Chart of Accounts (`AccountingEngine.defaultAccounts()`: 10 root/operating accounts across Asset, Liability, Equity, Income, Expense).
- **REQ-ACC-02:** Support 12 `VoucherType` workflows (`SALES_INVOICE`, `PURCHASE_BILL`, `SALES_RETURN`, `PURCHASE_RETURN`, `RECEIPT_IN`, `PAYMENT_OUT`, `EXPENSE`, `JOURNAL`, `CREDIT_NOTE`, `DEBIT_NOTE`, `STOCK_ADJUSTMENT`, `STOCK_TRANSFER`) with Draft/Posted/Reversed lifecycles and strict `SUM(debit) == SUM(credit)` enforcement using `BigDecimal` (`Money`).
- **REQ-INV-01:** Multi-warehouse inventory supporting `FIFO`, `WEIGHTED_AVERAGE`, and `STANDARD` cost valuation, reorder thresholds, expiry dates, batch tracking, and immutable `stock_movements` audit rows.
- **REQ-POS-01:** Barcode-driven POS Terminal using CameraX + ML Kit (`PosBarcodeScannerSheet`), register shift opening/closing with expected vs counted cash reconciliation, paid-in/paid-out drawers, split tender (Cash + Bank/Card + Credit), held/suspended carts, and 58mm/80mm thermal PDF receipts.
- **REQ-RPT-01:** Compute 21 reports on-demand (`ReportCalculator`) filtered by date presets (Today, This Week, This Month, Quarter, Year, Custom Range, All Time) with branded A4 PDF export, CSV export, and WhatsApp dynamic-placeholder sharing.
- **REQ-SUP-01:** Real-time Support Center enabling tenants to submit categorized/prioritized tickets (`TKT-XXXXXX`), stage/upload up to 5 validated attachments (`<=2 MB` each, `<=10 MB` per message), engage in bidirectional chat with delivery states (`SENDING`/`SENT`/`FAILED`) & read receipts, and receive unread badge + local system notifications.

### 3.4 Platform Governance & Accounting (`:admin`)
- **REQ-ADM-01:** Create, edit, renew, suspend/activate, extend expiry, assign plans, and reset credentials for business tenants with immutable `subscriptionHistory` and `adminAuditLogs`.
- **REQ-ADM-02:** Craft unlimited custom subscription plans with live preview simulating the Business Plan modal card.
- **REQ-ADM-03:** Maintain internal platform double-entry accounting (`AdminAccountingEngine`, 10 system accounts `1010–5100`, 3 default tax rates), issue Subscription Invoices / Customer Invoices / Vendor Bills / Renewal Notices, record Payments (`Receipt In` / `Payment Out`) with automatic invoice settlement & balanced journal entries, and export Branded PDF, true OOXML `.xlsx`, and UTF-8 `.csv` reports.
- **REQ-ADM-04:** Manage support queue across all tenants with filtering, self/team assignment, lifecycle state transitions, customer chat, attachments, and strictly admin-isolated **Internal Notes** (`internalNotes` subcollection blocked from Business users by Firestore rules).

---

## 4. Non-Functional Requirements

| Category | Verified Requirement / Implementation |
|---|---|
| **Offline-First & Durability** | All primary reads/writes in both apps target local Room SQLite first; mutations atomically enqueue JSON payloads to outbox tables (`sync_operations` / `admin_sync_outbox`) and sync via WorkManager (15-min periodic + expedited network-connected runs) + live Firestore snapshot listeners. |
| **Financial Precision** | Monetary & quantity math strictly uses `BigDecimal` (`Money`: internal scale 4 / display scale 2 `HALF_UP`; `AdminMoney`: scale 2 `HALF_UP`). |
| **Responsive / Adaptive UI** | `enableEdgeToEdge()`, `WindowInsets.safeDrawing`, `BoxWithConstraints` switching between bottom `NavigationBar` (`< 700.dp` in `:admin`, compact in `:app`) and `NavigationRail` (`>= 700.dp` in `:admin`, expanded widths in `:app`). |
| **Phone Normalization** | `libphonenumber` (`8.13.52`) + curated 45+ country dial-code pickers enforce valid E.164 storage. |
| **Platform Compatibility** | `minSdk = 24` (Android 7.0), `targetSdk = 36`, `compileSdk = 36 (minor 1)`, Java 11 bytecode target. |

---

## 5. Requirements Traceability Matrix (Verified)

| Req ID | Requirement Summary | Module | Primary Evidence (Code / Rules) | Status | Gap / Note |
|---|---|---|---|---|---|
| `AUTH-001` | Tenant Username/Email + PBKDF2 Login & Recovery | `:app` | `BusinessAuthManager.kt`, `AuthScreen.kt` | Implemented & tested (`BusinessAuthAndPlanTest`) | Client-side hash verify causes unauth Firestore access risk (`SEC-CRIT-01`) |
| `AUTH-002` | Google Sign-In via Credential Manager | `:app`, `:admin` | `BusinessAuthManager.kt`, `AdminAuthHelper.kt` | Implemented & tested (rules verified in `firestore.test.js`) | Requires SHA-1/SHA-256 registered in Firebase Console |
| `AUTH-003` | App Lock (PIN + BiometricPrompt) | `:app` | `AppPreferencesStore.kt`, `AppLockGateScreen.kt`, `MainActivity.kt` | Implemented | Legacy fallback accepts `legacySha256` if `pinHash` format lacks `$` |
| `PLAN-001` | Live Dynamic Plan Catalog & Quota Enforcement | `:app`, `:admin` | `PlanCatalog`, `PlansDesignerScreen.kt`, `NexbookRepository.kt` | Implemented & tested | Stale Help text in `ManagementScreens.kt` says "100% Free" |
| `ACC-001` | Double-Entry Vouchers & Ledger Math | `:app` | `AccountingEngine.kt`, `NexbookRepository.kt`, `VoucherEditorScreen.kt` | Implemented & tested (`AccountingAndReportUnitTest`) | Doc counter uses simple size/max + 1 locally |
| `INV-001` | Multi-Warehouse Valuation (FIFO/Avg/Std) | `:app` | `AccountingEngine.kt`, `InventoryScreen.kt`, `StockMovement` | Implemented & tested | Warehouse transfer/adjustment flows verified in repo & tests |
| `POS-001` | POS Terminal, CameraX/MLKit Scan, Shifts, Thermal PDF | `:app` | `PosScreens.kt`, `PosBarcodeScannerSheet`, `PdfDocumentGenerator.kt` | Implemented & tested (`PosAndTemplatesTest`, `PdfValidationAndAssetTest`) | Thermal output is PDF-based (no Bluetooth ESC/POS driver) |
| `RPT-001` | 21 Reports + Custom Date Ranges + PDF/CSV/WA | `:app` | `ReportCalculator.kt`, `ReportsScreen.kt`, `CsvImportExportManager.kt`, `WhatsAppHelper.kt` | Implemented & tested | — |
| `ADM-001` | Tenant Provisioning, History & Co-Admin Invites | `:admin` | `AdminRepository.kt`, `BusinessUsersScreen.kt`, `AdminSettingsScreen.kt` | Implemented & tested (`AdminSecurityAndPlanUnitTest`, `firestore.test.js`) | Super-admin email hardcoded in `AdminFirestoreManager.kt` & `firestore.rules` |
| `ADM-002` | Internal Platform Accounting, Billing & `.xlsx` | `:admin` | `AdminAccountingEngine.kt`, `AdminBillingScreen.kt`, `AdminSpreadsheetExporter.kt` | Implemented & tested | Mixed-currency sums in `AdminUiState` aggregate raw values without FX |
| `SUP-001` | Shared Support Tickets, Live Chat, Attachments & Internal Notes | `:app`, `:admin` | `SupportScreens.kt`, `AdminSupportScreens.kt`, `SupportRepository.kt`, `AdminSupportRepository.kt`, `firestore.rules`, `storage.rules` | Implemented & tested (`Support*Test.kt`, `firestore.test.js`) | ClamAV scan & FCM background push Cloud Functions are recommended in docs only (`SUPPORT_SETUP_AND_SECURITY.md`) |
| `SYNC-001` | Offline Outbox + WorkManager + Live Firestore Sync | `:app`, `:admin` | `SyncWorker.kt`, `FirestoreSyncManager.kt`, `AdminSyncWorker.kt`, `AdminFirestoreManager.kt` | Implemented & tested (rules + DB tests) | `AdminSyncWorker` & `SyncWorker` rely on eventual consistency; Storage rules allow unauth read/write on matching `biz_*` regex |
