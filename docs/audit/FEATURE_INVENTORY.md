# MAXBOOK — Verified Feature Inventory & Domain Math

**Classification Legend:**
- **A — Implemented & Verified:** End-to-end UI → ViewModel → Repository → Local/Remote chain verified AND covered by automated unit/Robolectric/rules tests.
- **B — Implemented (Verification Incomplete):** Full code path exists end-to-end in production code, though automated test coverage is partial or relies on manual/device verification.
- **C — Partially Implemented:** Core structure exists, but edge workflow or server companion step is incomplete.
- **E — Planned / Documented Only:** Described in docs without code on disk.

---

## 1. `:app` MAXBOOK Business Feature Matrix

| Domain | Feature | Class | End-to-End Evidence Chain | Key Business Rules / Formula |
|---|---|---|---|---|
| **Auth & Security** | Username / Email + Password Sign-In | **A** | `AuthScreen` → `NexbookViewModel` → `BusinessAuthManager.signInWithPassword` → `Firestore /businessUsers` / `cached_business_users` | Verifies PBKDF2-HMAC-SHA256 (`12,000` iters) or legacy SHA-256; rejects `SUSPENDED` or expired tenants |
| **Auth & Security** | Linked Google Sign-In & Password Recovery | **A** | `AuthScreen` → `BusinessAuthManager.signInWithGoogle` / `recoverPasswordViaGoogle` → `CredentialManager` → Firebase Auth → `businessEmailIndex` | SHA-256 normalized email lookup; recovery updates salt & PBKDF2 hash if Google email matches `contactEmail` |
| **Auth & Security** | App Lock (PIN + `BiometricPrompt`) | **B** | `AppLockGateScreen` + `MainActivity` → `AppPreferencesStore` (`verifyPin` / `setPin`) | Supports 4–8 digit PIN (`pbkdf2_sha256$...` w/ legacy `nexbook:$pin` fallback) + Android Biometric |
| **Sandbox** | Isolated `MAXBOOK DEMO` Mode | **A** | `AuthScreen` (`auth_launch_demo_button`) → `NexbookViewModel.enterDemoMode` → `NexbookDatabase(isDemo=true)` (`nexbook_demo.db`) + `DemoDataSeeder` | Disables Firestore push/pull; loads full Pakistani SME demo company, POS shifts, items & vouchers |
| **Multi-Company & Plans** | Multi-Company CRUD & Live Plan Quotas | **A** | `CompanySetupScreen` → `NexbookRepository` → `CompanyDao` + `PlanCatalog.checkQuota` | Enforces `maxCompanies`, `maxStaffUsers`, `maxItems`, `maxMonthlyVouchers`, `maxWarehouses`, `maxPosRegisters` (`-1` = unlimited) |
| **Accounting** | Chart of Accounts (10 Default + Custom) | **A** | `AccountsScreen` → `NexbookRepository` → `AccountingEngine.defaultAccounts` → `AccountDao` | Enforces `Asset/Expense` debit-normal vs `Liability/Equity/Income` credit-normal sign |
| **Accounting** | 12 Voucher Workflows & Double-Entry Engine | **A** | `VoucherEditorScreen` → `NexbookRepository.saveVoucher` → `AccountingEngine.buildJournalAndStock` → `VoucherDao`, `JournalDao`, `StockMovementDao` | Enforces `SUM(debit) == SUM(credit)` to `BigDecimal(scale=4, HALF_UP)`; supports `DRAFT` (no ledger effect), `POSTED`, and `REVERSED` (negating reversal journal + reversing stock movement) |
| **Inventory** | Multi-Warehouse Valuation (`FIFO`, `WEIGHTED_AVERAGE`, `STANDARD`) | **A** | `InventoryScreen` / `VoucherEditorScreen` → `AccountingEngine` → `StockMovementDao` | `FIFO` consumes oldest positive layers (`unitCost`); `WEIGHTED_AVERAGE` maintains rolling average; tracks `lowStockThreshold` & `expiryDateIso` |
| **POS** | Retail Terminal, Split Tender, Held Carts, Shifts | **A** | `PosScreens` → `PosTerminalScreen` / `PosRegistersScreen` → `NexbookRepository` → `PosDao` + `VoucherDao` | Open/close shift calculates `expectedCash = opening + cashSales + paidIn - paidOut - cashRefunds`; `variance = closingCounted - expectedCash`; split tender enforces `paidTotal == billTotal` (or customer credit balance for due) |
| **POS Hardware** | CameraX + ML Kit Barcode Scanner | **B** | `PosBarcodeScannerSheet` (`PosScreens.kt`) → `CameraX` `ImageAnalysis` + `BarcodeScanning.getClient()` | Runtime `CAMERA` permission flow via `ActivityResultContracts.RequestPermission`; auto-adds matched SKU/barcode to cart |
| **Parties & Masters** | Customers/Suppliers + `libphonenumber` + 9 Masters | **A** | `PartiesScreen`, `HubScreen`, `BusinessHubMasterDialogs` → `NexbookRepository` → `PhoneNumberHelper` + 9 Master DAOs + `businessMasters` | Validates/normalizes phone numbers to E.164 across 45+ country prefixes; syncs 9 masters cleanly via `BusinessMasterEntity` discriminator |
| **Reports** | 21 Financial, Tax, Operational & Stock Reports | **A** | `ReportsScreen` → `ReportCalculator` → `ReportDetailScreen` | Covers P&L, Balance Sheet, Trial Balance, General Ledger, Cash Flow, Cash Book, Bank Book, AR/AP Aging, Daybook, Sales/Purchase Registers, Tax Summary, Item Profitability, Stock Summary/Movement/Valuation/Low Stock/Expiry |
| **Exports & Comms** | Branded PDF (`A4`, `58mm`, `80mm`), CSV, WhatsApp, JSON Backup | **A** | `PdfDocumentGenerator`, `CsvImportExportManager`, `WhatsAppHelper`, `BackupRestoreManager` | Thermal `58mm`/`80mm` & A4 PDFs; UTF-8 BOM CSV; WhatsApp dynamic `{{placeholder}}` templates; SAF JSON backup w/ SHA-256 checksum |
| **RBAC & Audit** | 6-Role Team Matrix & Company Audit Trail | **B** | `ManagementScreens` (`TeamAndRoles`, `AuditHistory`) → `RolePermissions` → `TeamMemberDao`, `AuditEventDao` | Append-only `auditLogs` in Firestore rules; role gating on UI actions |
| **Support** | Support Tickets, Live Chat & Attachment Safety | **A** | `SupportScreens` → `SupportRepository` → `SupportAttachmentManager` + `FirestoreSupportSync` + `SupportLocalNotifier` | Ticket `TKT-XXXXXX`; magic-byte validator (`2MB`/file, `5` files, `10MB`/msg); read receipts; retryable `FAILED` messages; local notification deep-link |

---

## 2. `:admin` MAXBOOK CONSOLE Feature Matrix

| Domain | Feature | Class | End-to-End Evidence Chain | Key Business Rules / Formula |
|---|---|---|---|---|
| **Auth & Co-Admins** | Google Sign-In & Email Co-Admin Invites | **A** | `AdminAuthScreen` → `AdminAuthHelper` → `AdminFirestoreManager.resolveAndActivateAdmin` | Primary email or `/platformAdmins/{uid}` or pending `/platformAdminInvites/{emailLower}` (auto-promotes on first sign-in) |
| **Tenants** | Tenant Provisioning, Reset Password, Expiry & Status | **A** | `BusinessUsersScreen` → `AdminRepository` → `PasswordSecurity` → `BusinessUserDao` + `AdminSyncOutbox` | Generates random `biz_<16hex>` `tenantUid`, 16-byte random salt, PBKDF2-HMAC-SHA256 hash; updates `/businessUsers`, `/businessEmailIndex`, `/tenantDirectory`, `/subscriptionHistory` atomically |
| **Plans** | Unlimited Custom Plans Designer & Live Preview | **A** | `PlansDesignerScreen` → `AdminRepository.savePlan` → `SubscriptionPlanDao` → `/subscriptionPlans` | Custom ID regex `^[A-Z0-9_]{2,32}$`; custom billing cycles, currencies, trial days, `-1` unlimited quotas, feature flags |
| **SaaS Billing** | 4 Doc Types + Auto Settlement + Auto Journals | **B** | `AdminBillingScreen` → `AdminRepository.createInvoiceWithJournal` / `recordPaymentWithJournal` | `DRAFT` & `RENEWAL_NOTICE` post 0 journals; posted `SUBSCRIPTION_INVOICE`/`CUSTOMER_INVOICE`/`VENDOR_BILL` & `RECEIPT_IN`/`PAYMENT_OUT` auto-create balanced double-entry journals and update `paidAmount`/`dueAmount`/`InvoiceStatus` |
| **Platform Accounting** | Internal COA, Manual Journals, Statements | **A** | `AdminAccountingScreen` + `AdminReportsScreen` → `AdminAccountingEngine` | 10 seeded accounts (`1010–5100`); `Trial Balance`, `P&L` (`Net Profit = Income - Expense`), `Balance Sheet` (`Assets == Liabilities + Equity + Net Profit`), `Cash Flow`, `Tenant Revenue` |
| **Exports** | Branded PDF + Native OOXML `.xlsx` + `.csv` | **B** | `AdminDocumentGenerator` + `AdminSpreadsheetExporter` + `AdminShareHelper` | Pure Kotlin `ZipOutputStream` OOXML `.xlsx` workbook builder (`sheet1.xml`, `styles.xml`, `[Content_Types].xml`) + `PrintManager` + SAF save |
| **Support Desk** | Cross-Tenant Queue, Assignment, Chat, Private Notes | **A** | `AdminSupportScreens` → `AdminSupportRepository` → `AdminSupportRemoteManager` + `AdminLocalNotifier` | `internalNotes` stored only in `/supportTickets/{id}/internalNotes` (`allow get, list, create: if isAdmin()`); status transitions logged to immutable `history`; notification bell deep-links to ticket |
| **Server Security & Push** | Cloud ClamAV Antivirus Scan & FCM Push | **E** | Documented in `SUPPORT_SETUP_AND_SECURITY.md` (`PENDING_SERVER_SCAN` -> `CLEAN`/`QUARANTINED`), **no Cloud Functions code in workspace** | Client marks uploads `PENDING_SERVER_SCAN` and warns users; server-side scanner & FCM trigger require Cloud Functions deployment |
