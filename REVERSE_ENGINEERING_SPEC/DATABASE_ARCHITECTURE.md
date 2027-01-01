# 7. DATABASE_ARCHITECTURE.md — Room v7 / v4 & Firestore Schemas

## 7.1 Local Room Databases

### `:app` — `NexbookDatabase` (**v7**, `34` tables, `15` DAOs)
- Dual isolated SQLite files: **`nexbook_business.db`** (live tenant cache) and **`nexbook_demo.db`** (offline sandbox seeded by `DemoDataSeeder`).
- Migrations preserved in `NexbookDatabase.kt`: `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`, `MIGRATION_6_7`.
- Exported schema snapshots: `app/schemas/com.nexbook.business.data.local.NexbookDatabase/{2,4,6,7}.json`.

| # | Table Name | PK | Cols | Foreign Keys | Primary Role |
|---:|---|---|---:|---|---|
| 1 | `companies` | `id` | 21 | — | Multi-company profiles, currency, fiscal year, base64 logo |
| 2 | `accounts` | `id` | 13 | — | Chart of accounts (`ASSET`..`EXPENSE`, `systemAccount`) |
| 3 | `parties` | `id` | 23 | — | Customers/suppliers, credit limits, E.164 phone, opening bal |
| 4 | `warehouses` | `id` | 9 | — | Multi-warehouse locations |
| 5 | `items` | `id` | 31 | — | Goods/services, SKU, barcode, valuation method, prices, batch |
| 6 | `vouchers` | `id` | 34 | — | All 12 voucher headers, POS fields, payment breakdown JSON |
| 7 | `voucher_lines` | `id` | 18 | — | Line items, tax, discount, debit/credit, batch/expiry |
| 8 | `journal_entries` | `id` | 10 | — | Double-entry posting headers linked to `voucherId` |
| 9 | `journal_lines` | `id` | 11 | — | Immutable debit/credit posting legs per account/party |
| 10 | `stock_movements` | `id` | 15 | — | Perpetual inventory ledger (`IN`/`OUT`/`ADJUSTMENT`/`TRANSFER`) |
| 11 | `team_members` | `id` | 8 | — | Staff users & role (`OWNER`..`VIEWER`) |
| 12 | `audit_events` | `id` | 10 | — | Local immutable audit log |
| 13 | `sync_operations` | `id` | 11 | — | Offline-first Firestore sync outbox queue |
| 14 | `pos_registers` | `id` | 12 | `companies` | POS terminal registers & linked accounts |
| 15 | `pos_shifts` | `id` | 22 | `pos_registers` | Open/closed shifts, expected vs counted cash, variance |
| 16 | `register_cash_movements` | `id` | 10 | `pos_shifts` | `CASH_IN` / `CASH_OUT` drawer adjustments |
| 17 | `suspended_carts` | `id` | 10 | `companies` | Held POS carts (`itemsJson`) |
| 18 | `whatsapp_templates` | `id` | 8 | `companies` | Statement/invoice message templates |
| 19–27 | `party_groups` (9), `item_categories` (9), `units_of_measure` (9), `brands` (8), `tax_rates` (10), `price_lists` (12), `payment_modes` (9), `voucher_series` (12), `regional_locations` (11) | `id` | 8–12 | `companies` | 9 configurable business master catalogs |
| 28 | `cached_business_users` | `id` | 12 | — | Cached tenant auth profile for offline PBKDF2 / Google login |
| 29 | `cached_subscription_plans` | `id` | 36 | — | Cached plan quotas & ERP feature toggles |
| 30 | `support_tickets` | `id` | 26 | — | Local mirror of tenant tickets |
| 31 | `support_messages` | `id` | 13 | `support_tickets` | Chat thread messages & delivery state |
| 32 | `support_history` | `id` | 11 | `support_tickets` | Ticket audit timeline |
| 33 | `support_notifications` | `id` | 11 | — | Support alerts & read state |
| 34 | `erp_records` | `id` | 10 | `companies` | Polymorphic MAXBOOK 2.0 ERP records (`recordKind` + `payloadJson`) |

### `:admin` — `AdminDatabase` (**v4**, `18` tables, `14` DAOs)
- File: **`nexbook_admin.db`**. Migrations: `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`.
- Exported schemas: `admin/schemas/com.nexbook.admin.data.local.AdminDatabase/{1,2,4}.json`.
- Tables: `subscription_plans` (37 cols), `business_users` (17 cols, unique index on `tenantUid`), `platform_admins` (PK `uid`, 6 cols), `platform_admin_invites` (PK `emailLower`, 8 cols), `subscription_history` (13 cols), `admin_accounts` (9 cols), `admin_journal_entries` (12 cols), `admin_tax_rates` (7 cols), `admin_counterparties` (13 cols), `admin_invoices` (23 cols), `admin_payments` (16 cols), `admin_audit_logs` (7 cols), `admin_sync_outbox` (9 cols), `admin_support_tickets` (26 cols), `admin_support_messages` (12 cols), `admin_support_internal_notes` (7 cols), `admin_support_history` (10 cols), `admin_support_notifications` (11 cols).

## 7.2 Entity Relationship Overview (Mermaid)

```mermaid
erDiagram
    COMPANIES ||--o{ POS_REGISTERS : owns
    POS_REGISTERS ||--o{ POS_SHIFTS : tracks
    POS_SHIFTS ||--o{ REGISTER_CASH_MOVEMENTS : adjusts
    COMPANIES ||--o{ SUSPENDED_CARTS : holds
    COMPANIES ||--o{ WHATSAPP_TEMPLATES : defines
    COMPANIES ||--o{ ERP_RECORDS : stores
    COMPANIES ||--o{ VOUCHERS : posts
    VOUCHERS ||--o{ VOUCHER_LINES : contains
    VOUCHERS ||--o| JOURNAL_ENTRIES : generates
    JOURNAL_ENTRIES ||--o{ JOURNAL_LINES : balances
    VOUCHERS ||--o{ STOCK_MOVEMENTS : moves
    SUPPORT_TICKETS ||--o{ SUPPORT_MESSAGES : contains
    SUPPORT_TICKETS ||--o{ SUPPORT_HISTORY : logs
    SUBSCRIPTION_PLANS ||--o{ BUSINESS_USERS : entitles
    BUSINESS_USERS ||--o{ SUBSCRIPTION_HISTORY : records
```

## 7.3 Cloud Firestore Collection Hierarchy (`firestore.rules`)
- **Global Platform Collections:**
  - `/platformAdmins/{uid}`
  - `/platformAdminInvites/{emailLower}`
  - `/subscriptionPlans/{planId}` (`LITE`, `PRO`, `MAX`, plus custom IDs matching `^[A-Z0-9_]{2,32}$`)
  - `/businessUsers/{usernameKey}` (`^[a-z0-9_\-]{3,40}$`)
  - `/businessEmailIndex/{emailHash}` (SHA-256 hex of lowercased email)
  - `/tenantDirectory/{tenantUid}` (`^biz_[a-f0-9]{16}$`)
  - `/subscriptionHistory/{recordId}` (append-only)
  - `/adminAccounts/{accountId}`, `/adminJournalEntries/{entryId}`, `/adminTaxRates/{rateId}`, `/adminCounterparties/{counterpartyId}`, `/adminInvoices/{invoiceId}`, `/adminPayments/{paymentId}`, `/adminAuditLogs/{logId}`
- **Tenant-Scoped Subcollections (`/users/{userId}/...`):**
  - `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucherLines`, `journalEntries`, `journalLines`, `stockMovements`, `teamMembers`, `auditLogs`, `posRegisters`, `posShifts`, `registerCashMovements`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords`, `supportNotifications`.
- **Support Desk Collections:**
  - `/supportTickets/{ticketId}` with subcollections `messages`, `internalNotes` (admin-only), `history`.
  - `/adminNotifications/{notifId}`.

## 7.4 Precision & Data Format Rules
- Monetary values are persisted as **canonical decimal strings** (`"0.00"`, `MONEY_SCALE = 2`, `RoundingMode.HALF_UP`) to avoid IEEE-754 floating-point drift across SQLite and Firestore.
- Quantities use **`QUANTITY_SCALE = 3`** (`"0.000"`).
- Timestamps use both `updatedAtEpochMs` (`INTEGER`/`int`) and Firestore `FieldValue.serverTimestamp()` (`updatedAt`, `createdAt`).
