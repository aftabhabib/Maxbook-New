# 3. APPLICATION_FEATURE_SPECIFICATION.md — Functional Matrix

Every feature below is classified strictly from source-code inspection: **Fully Implemented**, **Partially Implemented**, **UI Only**, **Not Implemented**, or **Cannot Be Verified**.

## 3.1 MAXBOOK (`:app`) Features

| Feature Area | Key Capabilities & Workflow | Primary Source Files | Status |
|---|---|---|---|
| **Authentication & Session** | Username/Email + PBKDF2 password login, Google Sign-In (`CredentialManager`), offline Room cache fallback, account recovery lookup, expiry/suspension enforcement, live plan/user listeners | `BusinessAuthManager.kt`, `AuthScreen.kt`, `BusinessPlanModels.kt` | **Fully Implemented** (requires live Firebase for first-time cloud sign-in) |
| **Isolated Demo Sandbox** | Offline one-tap `Explore Interactive Demo` running on separate `nexbook_demo.db` seeded by `DemoDataSeeder` | `DemoDataSeeder.kt`, `BusinessAuthManager.kt` | **Fully Implemented** |
| **Multi-Company Management** | Create/edit/switch/archive companies, logo base64, fiscal year dates, currency, tax/registration info | `CompanySetupScreen.kt`, `ManagementScreens.kt`, `NexbookRepository.kt` | **Fully Implemented** |
| **Double-Entry Accounting & Vouchers** | 12 voucher types (`SALES_INVOICE`, `SALES_RETURN`, `QUOTATION`, `PURCHASE_INVOICE`, `PURCHASE_RETURN`, `RECEIPT`, `PAYMENT`, `CASH_TRANSFER`, `BANK_TRANSFER`, `JOURNAL`, `STOCK_ADJUSTMENT`, `STOCK_TRANSFER`), DRAFT/POSTED/CANCELLED/REVERSED lifecycle, atomic reversal | `AccountingEngine.kt`, `VoucherEditorScreen.kt`, `VoucherDetailScreen.kt`, `VouchersScreen.kt` | **Fully Implemented** |
| **Chart of Accounts & Ledgers** | 10 seeded system accounts (`1010`..`5100`), custom accounts, delete guard on `systemAccount = true` | `AccountingEngine.kt`, `AccountsScreen.kt` | **Fully Implemented** |
| **Parties (Customers & Suppliers)** | CRUD, credit limit, payment terms, opening balance, WhatsApp E.164 phone, party detail ledger & statements | `PartiesScreen.kt`, `BusinessHubEditors.kt` | **Fully Implemented** |
| **Inventory & Warehouses** | Multi-warehouse stock, `FIFO`/`WEIGHTED_AVG` valuation selector, goods vs service items, automatic SKU generation (`SkuGenerator`), low-stock alert threshold, batch/expiry fields | `InventoryScreen.kt`, `SkuGenerator.kt`, `BusinessHubEditors.kt` | **Fully Implemented** (`FIFO` batch depletion is recorded via `costPrice` in `AccountingEngine.buildPosting`; full FIFO layer queue cost re-consumption should be verified during reconstruction) |
| **Retail POS Terminal** | Registers, shifts (`OPEN`/`CLOSED`), opening float, cash-in/cash-out movements, suspended carts, split payments (`CASH`/`BANK`/`CARD`/`CREDIT`), returns, reprint counter | `PosScreens.kt`, `NexbookRepository.kt` | **Fully Implemented** |
| **POS Barcode Scanning** | Runtime `CAMERA` permission + CameraX preview + ML Kit barcode analyzer | `PosBarcodeScannerSheet.kt` | **Cannot Be Verified** at runtime here (no physical camera/emulator); code complete |
| **Thermal Printing** | Receipt formatting & print dispatch gated by `thermalPrintingEnabled` plan entitlement | `PosScreens.kt`, `PdfDocumentGenerator.kt` | **Partially Implemented** (Android print/PDF share implemented; direct Bluetooth ESC/POS hardware driver not verified) |
| **10 Master Data Modules** | Party Groups, Item Categories, Units, Brands, Tax Rates, Price Lists, Payment Modes, Voucher Series, Regional Locations, plus Chart/Warehouses | `HubMastersTab.kt`, `BusinessHubMasterDialogs.kt` | **Fully Implemented** |
| **21 Financial & Operational Reports** | Trial Balance, P&L, Balance Sheet, Cash Flow, Party Ledger, Aging, Stock Valuation, Sales/Purchase Registers, POS Shift summaries, etc. | `ReportCalculator.kt`, `ReportsScreen.kt` | **Fully Implemented** |
| **Customizable Dashboard** | Toggle/reorder dashboard widgets persisted in DataStore, quick-action modal sheet, notifications modal sheet | `HomeDashboardScreen.kt`, `HomeDashboardComponents.kt`, `DashboardWidgetId.kt` | **Fully Implemented** |
| **PDF & CSV Export / Import** | `PdfDocument` generation, in-app `PdfPreviewDialog`, `FileProvider` sharing, CSV export/import | `PdfDocumentGenerator.kt`, `CsvImportExportManager.kt`, `PdfPreviewDialog.kt` | **Fully Implemented** |
| **Backup & Restore** | JSON backup export with SHA-256 digest + atomic restore & sync queue re-enqueueing | `BackupRestoreManager.kt`, `ManagementScreens.kt` | **Fully Implemented** |
| **WhatsApp Integration** | Custom report templates + `com.whatsapp` / `com.whatsapp.w4b` intent launcher | `WhatsAppTemplatesScreen.kt`, `WhatsAppTemplateRegistry.kt`, `WhatsAppStatementHelper.kt` | **Fully Implemented** (device intent delivery untested in container) |
| **Support Desk (Bidirectional)** | Ticket CRUD, chat thread, attachment validation (2 MB, safe types), Firebase Storage upload, unread counters, local notifications | `SupportScreens.kt`, `SupportAttachmentComponents.kt`, `SupportRepository.kt`, `FirestoreSupportSync.kt` | **Fully Implemented** (requires live Firebase Storage rules deployment) |
| **MAXBOOK 2.0 Modular ERP Suite** | 20 ERP record kinds across Finance, Sales/CRM/Procurement, Operations/Manufacturing/Projects/HR, Automation/Workflows/BI | `ui/screens/erp/*.kt`, `domain/erp/*.kt` | **Fully Implemented** (entitlement-gated by plan flags) |
| **Security & App Lock** | Salted PIN hashing in DataStore, `BiometricPrompt`, team roles, audit history log | `AppPreferencesStore.kt`, `MainActivity.kt`, `ManagementScreens.kt` | **Fully Implemented** |
| **Localization & Themes** | 12 in-app languages (RTL for `UR`/`AR`), Light/Dark/System theme persisted in DataStore | `AppLanguage.kt`, `AppLanguagePicker.kt`, `Theme.kt` | **Fully Implemented** |
| **Product Tour & Help/About** | Interactive multi-slide onboarding tour with skip/completion/restart tracking | `ProductTourScreen.kt`, `ManagementScreens.kt` | **Fully Implemented** |

## 3.2 MAXBOOK CONSOLE (`:admin`) Features

| Feature Area | Key Capabilities & Workflow | Primary Source Files | Status |
|---|---|---|---|
| **Verified Google Sign-In & RBAC** | `CredentialManager` (`GetSignInWithGoogleOption` + `GetGoogleIdOption`), Primary Admin email gate, invited Co-Admin activation (`/platformAdminInvites` -> `/platformAdmins`), `verifyMutex`, offline Room cache fallback | `AdminAuthHelper.kt`, `AdminAuthScreen.kt`, `AdminFirestoreManager.kt`, `AdminMainActivity.kt` | **Fully Implemented** |
| **Tenant Provisioning** | Create/edit/suspend/reactivate/delete `businessUsers` with `biz_<16-hex>` UID, PBKDF2 password hashing, temp password generator & reset dialog, email SHA-256 index, `tenantDirectory` sync | `BusinessUsersScreen.kt`, `AdminRepository.kt`, `PasswordSecurity.kt` | **Fully Implemented** |
| **Subscription Plans Designer** | Unlimited custom plans (billing cycle, duration, currency, trial days, quotas, ERP module toggles), live preview card, protected system plans (`LITE`/`PRO`/`MAX`) | `PlansDesignerScreen.kt`, `AdminModels.kt` | **Fully Implemented** |
| **Internal SaaS Billing & Invoicing** | Invoices, counterparties, tax rates, payments, PDF/share dispatch | `AdminBillingScreen.kt`, `AdminDocumentGenerator.kt` | **Fully Implemented** |
| **Internal SaaS Double-Entry Accounting** | Chart of accounts, manual journal entries, Trial Balance, P&L, Balance Sheet, Cash Flow, Business Revenue report | `AdminAccountingScreen.kt`, `AdminAccountingEngine.kt`, `AdminReportsScreen.kt` | **Fully Implemented** |
| **Spreadsheet & PDF Exports** | PDF reports/invoices, CSV/Excel exports via `FileProvider` | `AdminDocumentGenerator.kt`, `AdminSpreadsheetExporter.kt`, `AdminShareHelper.kt` | **Fully Implemented** |
| **Platform Operations & Audit Logs** | Co-Admin invites, active admins list, append-only `adminAuditLogs`, `subscriptionHistory` | `PlatformOpsScreen.kt`, `AdminViewModel.kt` | **Fully Implemented** |
| **Support Desk Triage** | Ticket status transitions, assignment, customer replies, **admin-only `internalNotes`**, history timeline, attachments, notifications | `AdminSupportScreens.kt`, `AdminSupportRepository.kt`, `AdminSupportRemoteManager.kt` | **Fully Implemented** |
| **Dashboard, Settings & i18n** | Customizable widgets, 12 languages + RTL, Light/Dark/System theme, notification permission prompt, sync status banner | `AdminOverviewScreen.kt`, `AdminSettingsScreen.kt`, `AdminLanguage.kt` | **Fully Implemented** |

## 3.3 Features Explicitly Not Present / Out of Scope
- No AI/LLM chatbot, Gemini API integration, or Firebase AI Logic calls exist in either module.
- No server-side Cloud Functions backend, Stripe/payment-gateway checkout webhook, or FCM push notification server exists; notifications are triggered locally via `NotificationCompat` when snapshot listeners / `SyncWorker` observe updates.
