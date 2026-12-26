# MAXBOOK Dual-Application Android Suite — Master Reconstruction Prompt

> **Purpose:** Use this standalone prompt to instruct an Android engineering team or coding agent to rebuild the complete **MAXBOOK** multi-module Kotlin/Jetpack Compose system (`:app` **MAXBOOK Business** and `:admin` **MAXBOOK CONSOLE**) to full functional parity, incorporating recommended security & architecture upgrades discovered during reverse engineering.

---

## 1. System Overview & Module Boundaries

Build a single Android Studio Gradle multi-module project (`settings.gradle.kts` `rootProject.name = "MAXBOOK"`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`, AGP 9.x, Kotlin 2.4+, Jetpack Compose Material 3, KSP, Room 2.7+, Navigation Compose 2.8+ `@Serializable` routes, DataStore, WorkManager, Firebase BOM 35+ Auth/Firestore/Storage, Credential Manager, `libphonenumber`) containing two independent installable Android applications:

1. **`:app` — MAXBOOK** (Launcher label: `MAXBOOK`, namespace `com.example`, unique `applicationId`, e.g. `ai.maxbook.business.pk` or `com.nexbook.business.kwicup`):
   Offline-first multi-company SME ERP, double-entry accounting, FIFO/Weighted-Avg/Standard inventory valuation across multi-warehouses, CameraX + ML Kit barcode POS terminal with cash register shifts, 21 dynamic-date reports, WhatsApp templated communication, branded A4/58mm/80mm PDF & CSV/JSON-backup tools, RBAC (6 roles), Biometric/PIN app lock, interactive isolated sandbox (`MAXBOOK DEMO`), and real-time Support Tickets & Live Chat.
2. **`:admin` — MAXBOOK CONSOLE** (Launcher label: `MAXBOOK CONSOLE`, namespace `com.nexbook.admin`, unique `applicationId`, e.g. `ai.maxadmin.console.pk` or `com.nexbook.admin.hubxzk`):
   Operator command center restricted to Google-authenticated Super Admins and email-invited Co-Admins: tenant credential provisioning & lifecycle control, unlimited custom subscription plan designer with live Business card preview, internal SaaS double-entry accounting (`AdminAccountingEngine`), billing invoices/bills/payments with auto-journals, native OOXML `.xlsx` + `.csv` + branded PDF reporting, and a Cross-Tenant Support Desk featuring private Admin-only Internal Notes.

---

## 2. Visual Identity & Design System

- **Theme Palette:** Obsidian charcoal dark mode (`#130B0C` / `#11090B` background, `#211516` / `#1D1214` elevated cards), Warm paper light mode (`#FAF8F8` background), Primary Crimson Red (`#D91E2A` / `#FF525D`), Deep Maroon (`#5A0C14`), Secondary Amber (`#F48116`), plus semantic tokens (`success`, `warning`, `info`, `error`, `heroGradient`) via `CompositionLocalProvider`. Do NOT use wallpaper dynamic colors; keep `ProductTourScreen` theme-aware in both Light and Dark modes.
- **Typography:** Bundle `plus_jakarta_sans.ttf` (Display/Headlines/Titles), `inter.ttf` (Body/Labels), and `jetbrains_mono.ttf` (`tnum` tabular numerals for currency, vouchers, SKUs, and `TKT-XXXXXX` IDs) locally in `res/font/`.
- **Branding Assets:** Custom adaptive & legacy mipmaps + Android 12 `values-v31` splash layers (`splash_screen.png` centered with `44dp` inset, `ic_biz_foreground_mark.png` on `#FEFEFE` for Business, `ic_adm_foreground_mark.png` on `#800A08 -> #B51B19` vertical crimson gradient for CONSOLE).
- **Adaptive Layout & A11y:** Call `enableEdgeToEdge()`, apply `WindowInsets.safeDrawing`, adapt via `BoxWithConstraints` (bottom `NavigationBar` `<700dp`, side `NavigationRail` `>=700dp`), enforce `>= 48.dp` touch targets on all buttons/icons/chips, use Material 3 `PrimaryTabRow`/`SecondaryTabRow` and `Icons.AutoMirrored`, and attach `Modifier.testTag(...)` to every primary interactive element.

---

## 3. Core Architecture & Offline-First Data Rules

1. **Money & Precision:** Implement `Money` (`:app`: internal `BigDecimal` scale 4, display scale 2, `HALF_UP`) and `AdminMoney` (`:admin`: scale 2, `HALF_UP`). Never use `Double`/`Float` for currency or quantities.
2. **Offline-First Transactional Outbox:** Commit every mutation locally inside a Room `@Transaction` alongside an outbox record (`sync_operations` / `admin_sync_outbox`). Flush asynchronously via WorkManager (15m periodic + expedited `NetworkType.CONNECTED`) and sync inbound via live Firestore snapshot listeners.
3. **Database Isolation & Backup Safety:**
   - `:app` Room DB (`33` tables): Core accounting (`companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucher_lines`, `journal_entries`, `journal_lines`, `stock_movements`), RBAC/Audit/Sync (`team_members`, `audit_events`, `sync_operations`), POS (`pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`), Comms & 9 Masters (`whatsapp_templates`, `party_groups`, `item_categories`, `units_of_measure`, `brands`, `tax_rates`, `price_lists`, `payment_modes`, `voucher_series`, `regional_locations`), Local Auth/Plans (`cached_business_users`, `cached_subscription_plans`), and Support (`support_tickets`, `support_messages`, `support_history`, `support_notifications`). Use a separate DB file for Interactive Demo mode (`demo_nexbook_sandbox`).
   - `:admin` Room DB (`18` tables): `subscription_plans`, `business_users`, `platform_admins`, `platform_admin_invites`, `subscription_history`, `admin_accounts`, `admin_journal_entries`, `admin_tax_rates`, `admin_counterparties`, `admin_invoices`, `admin_payments`, `admin_audit_logs`, `admin_sync_outbox`, `admin_support_tickets`, `admin_support_messages`, `admin_support_internal_notes`, `admin_support_history`, `admin_support_notifications`.
   - **Mandatory AutoBackup Hardening:** Exclude `<exclude domain="database" path="." />` alongside DataStore preferences in `backup_rules.xml` and `data_extraction_rules.xml` (or set `android:allowBackup="false"`).
4. **Authentication Upgrade (Recommended over Legacy):** Never leave tenant `/users/{tenantUid}` or `/storage` paths open to unauthenticated `request.auth == null`. Issue Firebase Custom Auth Tokens (or Google Auth linking) upon PBKDF2 verification so `firestore.rules` & `storage.rules` enforce `request.auth != null` and matching `tenantUid` / `admin` claims on every read, list, and write.

---

## 4. Required Functional Feature Set

### 4.1 MAXBOOK Business (`:app` — 5 Tabs + 22 Secondary Routes)
- **Compact `MaxbookTopAppBar`:** Left brand mark + app title + active business dropdown switcher (`A A Trading v`); right compact live Sync badge (`Synced`/`Syncing`/`Offline`/`Retry`) + Notification bell with live unread badge.
- **Pre-Shell Gates:** Auth (Username/Email + PBKDF2 Password, Linked Google Sign-In, Google-verified Password Recovery, Isolated Demo Sandbox) → Subscription Active/Expiry Gate → PIN/Biometric App Lock Gate → Company Onboarding Wizard → Optional 7-Slide Product Tour.
- **Double-Entry Accounting & Vouchers (12 Types):** Sales Invoice, Purchase Bill, Sales Return, Purchase Return, Receipt In, Payment Out, Expense, Journal, Credit Note, Debit Note, Stock Adjustment, Stock Transfer; Draft/Posted/Reversed states with balanced `SUM(debit) == SUM(credit)` assertions.
- **POS Terminal & Register Shifts:** Live search + CameraX/ML Kit barcode scan, price-list overrides, suspended/held carts, split-tender checkout (Cash + Bank/Card + Credit), open/close shift variance reconciliation, Paid-In/Paid-Out drawer tracking, 58mm/80mm thermal PDF receipts.
- **21 Reports + Custom Date Filters:** P&L, Balance Sheet, Trial Balance, General Ledger, Cash Flow, Cash Book, Bank Book, AR/AP Aging, Daybook, Sales/Purchase Registers, Tax Summary, Item Profitability, Stock Summary/Movement/Valuation/Low Stock/Expiry; export via A4 PDF (`PdfDocument`), `PrintManager`, UTF-8 BOM CSV, and editable WhatsApp templates (`{{placeholder}}` binding + `wa.me` E.164 deep-link via `libphonenumber`).
- **Subscription Quota Enforcement:** Live enforcement of `maxCompanies`, `maxStaffUsers`, `maxItems`, `maxMonthlyVouchers`, `maxWarehouses`, `maxPosRegisters`, and boolean feature flags (`posEnabled`, `thermalPrintingEnabled`, `customWhatsappTemplates`, `csvImportExport`, `backupRestoreEnabled`, `auditTrailEnabled`, `multiBranchSync`).
- **Backup & Import:** Full-company SAF JSON backup/restore verified by SHA-256 checksum; CSV import/export for Parties, Items, and Vouchers.

### 4.2 MAXBOOK CONSOLE (`:admin` — 5 Tabs + 6 Sub-Routes)
- **Google-Verified Admin Governance:** `CredentialManager` Google Sign-In verified against primary admin or `/platformAdmins` + auto-activating email invites (`/platformAdminInvites/{emailLower}`).
- **Tenant Lifecycle Management:** Provision `biz_<16hex>` tenants with random-salted PBKDF2 hashes, E.164 phone pickers, assign/switch plans, extend expiry (`+30d`/custom), suspend/reactivate, reset passwords, and log immutable `subscriptionHistory` + `adminAuditLogs`.
- **Unlimited Custom Plans Designer:** Create/edit `LITE`, `PRO`, `MAX`, and custom `^[A-Z0-9_]{2,32}$` plans with custom currencies, billing cycles, trial periods, quotas, feature switches, and a live preview simulating the Business app card.
- **Internal Platform Accounting & Billing:** 10 seeded COA accounts (`1010–5100`), tax rates, counterparties, 4 invoice/bill types (`Subscription Invoice`, `Customer Invoice`, `Vendor Bill`, `Renewal Notice`), `Receipt In` / `Payment Out` w/ auto invoice settlement and auto double-entry journals, manual journals, multi-currency-grouped financial KPIs, Branded PDFs, and native OOXML `.xlsx` + `.csv` spreadsheet exports.

### 4.3 Shared Support Tickets, Live Chat & Attachment Security (`:app` & `:admin`)
- **Ticket Lifecycle:** `TKT-XXXXXX` generated IDs, 6 categories, 4 priorities (`LOW`–`URGENT`), 5 statuses (`OPEN`, `IN_PROGRESS`, `AWAITING_RESPONSE`, `RESOLVED`, `CLOSED`), Business reopen/close vs Admin full triage + assignment.
- **Real-Time Chat & Notifications:** Bidirectional chat with delivery state (`SENDING`/`SENT`/`FAILED` + manual retry), business read receipts, `supportNotifications` / `adminNotifications` real-time modal sheets, and `NotificationCompat` local alerts deep-linking directly to the ticket conversation.
- **Strict Attachment Safety:** Client + Storage rules cap at `2 MB`/file, `5` files, `10 MB`/message; allow only `image/jpeg`, `image/png`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`; inspect magic bytes (`FF D8 FF`, `89 50 4E 47`, `RIFF....WEBP`, `%PDF-`, UTF-8) and reject spoofed binaries (`MZ`, `ELF`, `PK`, `#!`). Upload to `support_attachments/{tenantUid}/{ticketId}/{messageId}/{id}_{name}` marked `PENDING_SERVER_SCAN` until a deployed ClamAV Cloud Function verifies `CLEAN`/`QUARANTINED`.
- **Absolute Internal Notes Privacy:** `/supportTickets/{id}/internalNotes` is strictly Admin-only in `firestore.rules` (`allow get, list, create: if isAdmin()`), stored only in `:admin` (`admin_support_internal_notes`), and completely absent from `:app`.

---

## 5. Verification Suite Requirements
Deliver comprehensive JUnit 4 + Robolectric (SDK 36) tests covering accounting invariants, stock valuation, PBKDF2 security, E.164 phone parsing, quota enforcement, Room migrations, attachment magic-byte validation, Compose UI smoke & Support flows across 360dp Light / 840dp Dark viewports, plus `@firebase/rules-unit-testing` coverage for both `firestore.rules` (including `.list()` tests) and `storage.rules`.
