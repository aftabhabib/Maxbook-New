# MAXBOOK — Database, DataStore & Cloud Storage Schema

---

## 1. Local Room Databases Overview

| Module | Database Class | File Name(s) | Schema Version | Exported JSON | Entities | DAOs | Migrations |
|---|---|---|---|---:|---:|---:|---|
| `:app` | `NexbookDatabase` | `nexbook_business.db` (live), `nexbook_demo.db` (demo sandbox) | **v6** | `2.json`, `4.json`, `6.json` | **33** | **14** | `MIGRATION_1_2`, `2_3`, `3_4`, `4_5`, `5_6` |
| `:admin` | `AdminDatabase` | `nexbook_admin.db` | **v3** | `1.json`, `2.json`, `3.json` | **18** | **14** | `MIGRATION_1_2`, `MIGRATION_2_3` |

> **Schema Evolution Note:** Earlier documentation (`README.md`, `ManagementScreens.kt`) cites Room v3 or v5 for `:app` and v2 for `:admin`. Inspection of `NexbookDatabase.kt` (`version = 6`), `6.json`, `AdminDatabase.kt` (`version = 3`), and `3.json` confirms the current live versions are **`:app` v6 (33 tables)** and **`:admin` v3 (18 tables)** following the Support Tickets & Live Chat feature expansion.

---

## 2. `:app` Room v6 Schema (`NexbookDatabase` — 33 Tables)

Verified directly against `/app/schemas/com.nexbook.business.data.local.NexbookDatabase/6.json`:

### 2.1 Core Accounting & Multi-Company Tables
| # | Table (`tableName`) | Cols | PK | Foreign Keys | Indices | Purpose |
|---:|---|---:|---|---|---|---|
| 1 | `companies` | 21 | `id` | — | `userId` | Tenant business entities (name, legal name, currency, tax ID, invoice prefix, FY start) |
| 2 | `accounts` | 13 | `id` | — | `companyId` | Chart of Accounts (code, name, `AccountType`, system flag, opening balance, active) |
| 3 | `parties` | 23 | `id` | — | `companyId` | Customers, Suppliers, Both (E.164 phone, credit limit, payment terms, GST/NTN, balances) |
| 4 | `warehouses` | 9 | `id` | — | `companyId` | Multi-branch/godown storage locations (`defaultWarehouse` flag) |
| 5 | `items` | 31 | `id` | — | `companyId`, `sku` | Catalog products/services (SKU, barcode, sale/purchase/cost prices, valuation method, batch/expiry, reorder qty) |
| 6 | `vouchers` | 34 | `id` | — | `companyId_dateIso`, `voucherNumber` | Header for 12 voucher types (Draft/Posted/Reversed, totals, tax, discount, paid, due, payment mode, POS refs) |
| 7 | `voucher_lines` | 18 | `id` | — | `voucherId`, `itemId` | Line items (qty, unit price, discount %, tax rate/amount, cost-of-goods unit price, warehouse) |
| 8 | `journal_entries` | 10 | `id` | — | `companyId_dateIso`, `voucherId` | Double-entry posting headers linked to vouchers (`isReversal` / `reversedJournalId`) |
| 9 | `journal_lines` | 11 | `id` | — | `journalEntryId`, `accountId`, `partyId` | Immutable debit/credit ledger rows (`BigDecimal` string values) |
| 10 | `stock_movements` | 15 | `id` | — | `companyId_dateIso`, `itemId`, `warehouseId` | Immutable inventory in/out valuation ledger (batch, expiry, unit cost, qty delta) |

### 2.2 Team, Audit, Sync & POS Tables
| # | Table (`tableName`) | Cols | PK | Foreign Keys | Indices | Purpose |
|---:|---|---:|---|---|---|---|
| 11 | `team_members` | 8 | `id` | — | `companyId` | Staff roster mapped to `Role` (`OWNER`, `MANAGER`, `ACCOUNTANT`, `SALES`, `INVENTORY`, `AUDITOR`) |
| 12 | `audit_events` | 10 | `id` | — | `companyId_createdAtEpochMs` | Append-only action trail inside tenant company |
| 13 | `sync_operations` | 11 | `id` | — | `status` | Transactional Firestore outbox queue (`PENDING`, `SYNCING`, `SYNCED`, `FAILED`) |
| 14 | `pos_registers` | 12 | `id` | `companies(companyId)` CASCADE | `userId_companyId`, `companyId` | POS checkout counters bound to default warehouse, cash & bank accounts |
| 15 | `pos_shifts` | 22 | `id` | `pos_registers(registerId)` CASCADE | `companyId`, `registerId` | Shift cash open/close totals, tender breakdowns, variance, status |
| 16 | `register_cash_movements` | 10 | `id` | `pos_shifts(shiftId)` CASCADE | `shiftId`, `companyId` | Mid-shift Paid-In / Paid-Out drawer cash adjustments |
| 17 | `suspended_carts` | 10 | `id` | `companies(companyId)` CASCADE | `userId_companyId`, `companyId` | Held POS carts serialized as JSON |
| 18 | `whatsapp_templates` | 8 | `id` | `companies(companyId)` CASCADE | `userId_companyId`, `companyId` | Customizable message templates per report/statement (`{{variables}}`) |

### 2.3 Configurable Business Masters (9 Tables)
All 9 cascade on `companies(companyId)` and index `(userId, companyId)` & `(companyId)`:
`party_groups` (9 cols), `item_categories` (9 cols), `units_of_measure` (9 cols), `brands` (8 cols), `tax_rates` (10 cols), `price_lists` (12 cols), `payment_modes` (9 cols), `voucher_series` (12 cols), `regional_locations` (11 cols).

### 2.4 Local Auth, Plan Cache & Support System Tables
| # | Table (`tableName`) | Cols | PK | Foreign Keys | Indices | Purpose |
|---:|---|---:|---|---|---|---|
| 28 | `cached_business_users` | 12 | `id` | — | — | Offline login cache of `businessUsers` (includes `passwordSalt`, `passwordHash`, `planId`, `status`, `expiresAtEpochMs`) |
| 29 | `cached_subscription_plans` | 27 | `id` | — | — | Offline quota & entitlement cache synced from `/subscriptionPlans` |
| 30 | `support_tickets` | 26 | `id` | — | `tenantUid`, `lastActivityAtEpochMs` | Tenant's support tickets + unread counts + staged/ticket attachments JSON |
| 31 | `support_messages` | 13 | `id` | `support_tickets(ticketId)` CASCADE | `ticketId_createdAtEpochMs`, `tenantUid` | Ticket chat messages (`deliveryState`, attachments JSON, read receipt) |
| 32 | `support_history` | 11 | `id` | `support_tickets(ticketId)` CASCADE | `ticketId_createdAtEpochMs`, `tenantUid` | Immutable lifecycle audit timeline per ticket |
| 33 | `support_notifications` | 11 | `id` | — | `recipientUid_createdAtEpochMs`, `ticketId` | In-app/system support notification log w/ `read` flag |

---

## 3. `:admin` Room v3 Schema (`AdminDatabase` — 18 Tables)

Verified directly against `/admin/schemas/com.nexbook.admin.data.local.AdminDatabase/3.json`:

| # | Table (`tableName`) | Cols | PK | Indices | Purpose |
|---:|---|---:|---|---|---|
| 1 | `subscription_plans` | 28 | `id` | — | Tier & custom plan catalog (billing cycles, currency, trial days, limits, feature flags) |
| 2 | `business_users` | 17 | `id` | `planId`, `status`, `tenantUid` (UNIQUE) | Managed tenant records (`username`, salted PBKDF2 `passwordHash`, `tenantUid`, `planId`, `status`, `expiresAtEpochMs`) |
| 3 | `platform_admins` | 6 | `uid` | — | Active authorized CONSOLE admins (`uid`, `email`, `displayName`, `roleLabel`, `active`) |
| 4 | `platform_admin_invites` | 8 | `emailLower` | — | Email-based Co-Admin invitations awaiting activation |
| 5 | `subscription_history` | 13 | `id` | `tenantUid`, `createdAtEpochMs` | Append-only plan/status/expiry/renewal ledger |
| 6 | `admin_accounts` | 9 | `id` | `code` | Console COA (10 seeded accounts `1010–5100`: Cash, Bank, AR, AP, Deferred Rev, Sub Rev, Sales, Fee Exp, Infra Exp, OpEx) |
| 7 | `admin_journal_entries` | 12 | `id` | `entryDateIso`, `createdAtEpochMs` | Balanced double-entry headers + JSON lines (`linesJson`) |
| 8 | `admin_tax_rates` | 7 | `id` | — | Default GST/VAT rates (`0%`, `5%`, `17%` / configurable) |
| 9 | `admin_counterparties` | 13 | `id` | `tenantUid` | Customers, SaaS Tenants, Vendors for CONSOLE billing |
| 10 | `admin_invoices` | 23 | `id` | `issueDateIso`, `counterpartyId`, `tenantUid` | Subscription Invoices, Customer Invoices, Vendor Bills, Renewal Notices |
| 11 | `admin_payments` | 16 | `id` | `paymentDateIso`, `invoiceId` | Receipts In & Payments Out linked to invoices & bank/cash accounts |
| 12 | `admin_audit_logs` | 7 | `id` | `createdAtEpochMs` | Immutable admin operation log |
| 13 | `admin_sync_outbox` | 9 | `id` | `status` | Transactional Firestore sync outbox |
| 14 | `admin_support_tickets` | 26 | `id` | `tenantUid`, `status`, `lastActivityAtEpochMs` | Global all-tenant support queue |
| 15 | `admin_support_messages` | 12 | `id` | `ticketId_createdAtEpochMs` | Customer & Admin chat messages |
| 16 | `admin_support_internal_notes` | 7 | `id` | `ticketId_createdAtEpochMs` | **Admin-only private notes** (synced exclusively with `:admin`) |
| 17 | `admin_support_history` | 10 | `id` | `ticketId_createdAtEpochMs` | Global ticket audit history |
| 18 | `admin_support_notifications` | 11 | `id` | `createdAtEpochMs`, `ticketId` | Admin support alerts |

---

## 4. DataStore Preferences (`AppPreferencesStore` & `AdminPreferencesStore`)

| Store Name | Module | Persisted Keys & Behavior |
|---|---|---|
| `nexbook_prefs` | `:app` | `active_company_id`, `theme_mode` (`SYSTEM`/`LIGHT`/`DARK`), `security_lock_enabled`, `pin_hash` (`pbkdf2_sha256$...` or legacy SHA-256), `biometric_enabled`, `hide_amounts_on_home`, `demo_mode_active`, `product_tour_seen`, `selected_date_preset`, `custom_date_from`, `custom_date_to`, `last_sync_epoch_ms`, `auth_session_uid`, `auth_username`, `auth_display_name`, `auth_business_name`, `auth_plan_id`, `auth_status`, `auth_expires_ms`. |
| `nexbook_admin_prefs` | `:admin` | `admin_theme_mode` (`SYSTEM`/`LIGHT`/`DARK`), `admin_support_alerts` (`Boolean`), `admin_last_sync_epoch_ms` (`Long`). |

---

## 5. Cloud Firestore Architecture (`firebase-blueprint.json` — 39 Paths)

Named Firestore database ID (configured in both `firebase_applet_config.xml` files and `firebase.json`):  
`ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa`

### 5.1 Root Platform & Governance Collections (14 Collections)
1. `/platformAdmins/{uid}` — Active CONSOLE operators
2. `/platformAdminInvites/{emailLower}` — Invited Co-Admins by lowercase email
3. `/subscriptionPlans/{planId}` — Publicly readable plan catalog (`LITE`, `PRO`, `MAX`, custom `^[A-Z0-9_]{2,32}$`)
4. `/businessUsers/{usernameKey}` — Salted credential records, `tenantUid`, `planId`, `status`, expiry
5. `/businessEmailIndex/{emailHash}` — SHA-256 email → `usernameKey` + `tenantUid` O(1) lookup index
6. `/tenantDirectory/{tenantUid}` — Authoritative `status` (`ACTIVE`/`SUSPENDED`) & `expiresAtEpochMs` gate evaluated inside `firestore.rules`
7. `/subscriptionHistory/{recordId}` — Append-only subscription audit history
8. `/adminAccounts/{accountId}` — Platform COA
9. `/adminJournalEntries/{journalId}` — Platform double-entry journals
10. `/adminTaxRates/{taxId}` — Platform tax rates
11. `/adminCounterparties/{partyId}` — Platform customers/vendors
12. `/adminInvoices/{invoiceId}` — Platform invoices/bills
13. `/adminPayments/{paymentId}` — Platform payments
14. `/adminAuditLogs/{logId}` — Append-only admin audit trail

### 5.2 Tenant Namespace (`/users/{userId}/...` — 19 Subcollections + Profile)
1. `/users/{userId}` (User profile doc)
2. `companies/{companyId}`
3. `accounts/{accountId}`
4. `parties/{partyId}`
5. `warehouses/{warehouseId}`
6. `items/{itemId}`
7. `vouchers/{voucherId}`
8. `journalEntries/{journalId}`
9. `journalLines/{lineId}` *(append-only; delete/update blocked by rules)*
10. `stockMovements/{movementId}` *(append-only; delete/update blocked by rules)*
11. `teamMembers/{memberId}`
12. `auditLogs/{logId}` *(append-only; delete/update blocked by rules)*
13. `posRegisters/{registerId}`
14. `posShifts/{shiftId}`
15. `registerCashMovements/{movementId}` *(append-only)*
16. `suspendedCarts/{cartId}`
17. `whatsappTemplates/{templateId}`
18. `businessMasters/{masterId}` *(holds all 9 configurable master types via `masterKind` discriminator)*
19. `supportNotifications/{notifId}`

### 5.3 Shared Support Desk Collections (5 Paths)
1. `/supportTickets/{ticketId}`
2. `/supportTickets/{ticketId}/messages/{messageId}`
3. `/supportTickets/{ticketId}/internalNotes/{noteId}` *(Admin-only read/create)*
4. `/supportTickets/{ticketId}/history/{eventId}` *(Append-only)*
5. `/adminNotifications/{notifId}`

---

## 6. Entity Relationship Diagram (Key Entities)

```mermaid
erDiagram
    BUSINESS_USER ||--|| TENANT_DIRECTORY : "maps to tenantUid"
    SUBSCRIPTION_PLAN ||--o{ BUSINESS_USER : "governs quotas"
    BUSINESS_USER ||--o{ SUBSCRIPTION_HISTORY : "audits"

    COMPANY ||--o{ ACCOUNT : "has COA"
    COMPANY ||--o{ PARTY : "customers/suppliers"
    COMPANY ||--o{ WAREHOUSE : "branches"
    COMPANY ||--o{ ITEM : "inventory"
    COMPANY ||--o{ VOUCHER : "transactions"
    COMPANY ||--o{ POS_REGISTER : "counters"
    POS_REGISTER ||--o{ POS_SHIFT : "shifts"
    POS_SHIFT ||--o{ REGISTER_CASH_MOVEMENT : "cash drawer"

    VOUCHER ||--o{ VOUCHER_LINE : "lines"
    VOUCHER ||--o{ JOURNAL_ENTRY : "posts"
    JOURNAL_ENTRY ||--o{ JOURNAL_LINE : "debits & credits"
    VOUCHER ||--o{ STOCK_MOVEMENT : "stock delta"
    ITEM ||--o{ STOCK_MOVEMENT : "valuation trail"
    WAREHOUSE ||--o{ STOCK_MOVEMENT : "location"

    BUSINESS_USER ||--o{ SUPPORT_TICKET : "raises"
    SUPPORT_TICKET ||--o{ SUPPORT_MESSAGE : "live chat"
    SUPPORT_TICKET ||--o{ SUPPORT_HISTORY : "lifecycle"
    SUPPORT_TICKET ||--o{ ADMIN_INTERNAL_NOTE : "admin private"
```
