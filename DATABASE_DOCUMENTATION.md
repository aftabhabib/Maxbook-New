# MAXBOOK v2.0 — Database Documentation

> Covers both Room SQLite databases (`NexbookDatabase` v7 with **34 entities**; `AdminDatabase` v4 with **18 entities**), explicit migration chains, schema JSON status, and Cloud Firestore collection hierarchy. For every individual column, see [`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`](ANDROID_APPLICATION_MASTER_SPECIFICATION.md) §10.

---

## 1. `:app` Room Database — `NexbookDatabase` (`version = 7`, 34 Entities)

- **Database Files:** `nexbook_business.db` (live tenant) and `nexbook_demo.db` (isolated local demo sandbox).
- **Schema Export:** `exportSchema = true` (`ksp("room.schemaLocation", "$projectDir/schemas")`).
- **Archived JSON Schemas on Disk:** `2.json`, `4.json`, `6.json`, `7.json` — **`1.json`, `3.json`, `5.json` missing (`GAP-DB-01`)**.
- **Destructive Fallback:** Not enabled; all migrations wired explicitly.

### Entity Groups (34 Tables)
| Group | Count | Tables |
|---|:---:|---|
| Core ERP & Accounting | 12 | `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucher_lines`, `journal_entries`, `journal_lines`, `stock_movements`, `team_members`, `audit_events` |
| Sync & Cache | 3 | `sync_operations`, `cached_business_users`, `cached_subscription_plans` |
| POS & Communications | 5 | `pos_registers` *(FK→companies)*, `pos_shifts` *(FK→pos_registers)*, `register_cash_movements` *(FK→pos_shifts)*, `suspended_carts` *(FK→companies)*, `whatsapp_templates` *(FK→companies)* |
| Business Masters | 9 | `party_groups`, `item_categories`, `units_of_measure`, `brands`, `tax_rates`, `price_lists`, `payment_modes`, `voucher_series`, `regional_locations` *(all FK→companies `CASCADE`)* |
| Support Desk | 4 | `support_tickets`, `support_messages` *(FK→support_tickets)*, `support_history` *(FK→support_tickets)*, `support_notifications` |
| ERP 2.0 Suite | 1 | `erp_records` *(FK→companies `CASCADE`, indexed `(userId, companyId, recordKind)`)* |

### Migration History (`NexbookDatabase.kt`)
| Migration | Summary of DDL Changes |
|---|---|
| `MIGRATION_1_2` | Added `website`, `logoBase64` (`companies`); `imageBase64` (`items`); 10 POS columns (`vouchers`); created `pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`, `whatsapp_templates`. |
| `MIGRATION_2_3` | Added `accountGroup`/`parentAccountId` (`accounts`), CRM/shipping fields (`parties`), item type/brand/wholesale/serial fields (`items`), `paymentModeId`/`priceListId` (`vouchers`); created all **9 master tables**. |
| `MIGRATION_3_4` | Created `cached_business_users` and `cached_subscription_plans`. |
| `MIGRATION_4_5` | Added `billingCycle`, `durationDays`, `currencyCode`, `priceAmount`, `trialDays`, `isSystemPlan`, `isActive` to `cached_subscription_plans`. |
| `MIGRATION_5_6` | Created `support_tickets`, `support_messages`, `support_history`, `support_notifications`. |
| `MIGRATION_6_7` | Added `maxBranches` + 8 ERP 2.0 flags (`crmEnabled`, `procurementEnabled`, `manufacturingEnabled`, `hrPayrollEnabled`, `projectsEnabled`, `advancedFinanceEnabled`, `biAnalyticsEnabled`, `automationEnabled`) to `cached_subscription_plans`; created `erp_records`. |

### Backup Format (`BackupRestoreManager.kt`)
- `schemaVersion = 4`, single JSON archive containing **27 business/master/ERP collections** (`erpRecords` included), integrity-protected with **SHA-256** checksum; atomic restore re-queues `sync_operations`.

---

## 2. `:admin` Room Database — `AdminDatabase` (`version = 4`, 18 Entities)

- **Database File:** `nexbook_admin.db`.
- **Archived JSON Schemas on Disk:** `1.json`, `2.json`, `4.json` — **`3.json` missing (`GAP-DB-01`)**.

### Entity Groups (18 Tables)
- **Platform & Auth (5):** `subscription_plans`, `business_users` *(UNIQUE `tenantUid`)*, `platform_admins`, `platform_admin_invites`, `subscription_history`.
- **Internal Billing & Accounting (6):** `admin_accounts`, `admin_journal_entries`, `admin_tax_rates`, `admin_counterparties`, `admin_invoices`, `admin_payments`.
- **Ops & Audit (2):** `admin_audit_logs`, `admin_sync_outbox`.
- **Support Desk (5):** `admin_support_tickets`, `admin_support_messages`, `admin_support_internal_notes`, `admin_support_history`, `admin_support_notifications`.

### Migration History (`AdminDatabase.kt`)
| Migration | Summary of DDL Changes |
|---|---|
| `MIGRATION_1_2` | Added billing cycle/duration/currency/price/trial/isSystemPlan/sortOrder to `subscription_plans`; created `platform_admin_invites`, `subscription_history`, `admin_accounts`, `admin_journal_entries`, `admin_tax_rates`, `admin_counterparties`, `admin_invoices`, `admin_payments`. |
| `MIGRATION_2_3` | Created all 5 `admin_support_*` tables with indices on `tenantUid`, `status`, `lastActivityAtEpochMs`, and `(ticketId, createdAtEpochMs)`. |
| `MIGRATION_3_4` | Added `maxBranches` + 8 ERP 2.0 feature toggle columns to `subscription_plans`. |

---

## 3. Core Entity Relationship Diagram
```mermaid
erDiagram
    COMPANIES ||--o{ POS_REGISTERS : "has"
    POS_REGISTERS ||--o{ POS_SHIFTS : "opens"
    POS_SHIFTS ||--o{ REGISTER_CASH_MOVEMENTS : "logs"
    COMPANIES ||--o{ SUSPENDED_CARTS : "holds"
    COMPANIES ||--o{ WHATSAPP_TEMPLATES : "configures"
    COMPANIES ||--o{ ERP_RECORDS : "stores"
    COMPANIES ||--o{ PARTY_GROUPS : "masters"
    COMPANIES ||--o{ ITEM_CATEGORIES : "masters"
    COMPANIES ||--o{ TAX_RATES : "masters"
    COMPANIES ||--o{ VOUCHER_SERIES : "masters"
    SUPPORT_TICKETS ||--o{ SUPPORT_MESSAGES : "contains"
    SUPPORT_TICKETS ||--o{ SUPPORT_HISTORY : "audits"
    VOUCHERS ||--o{ VOUCHER_LINES : "logical"
    VOUCHERS ||--o{ JOURNAL_ENTRIES : "logical"
    JOURNAL_ENTRIES ||--o{ JOURNAL_LINES : "logical"
    VOUCHERS ||--o{ STOCK_MOVEMENTS : "logical"
```

---

## 4. Data Integrity & Security Notes
- **Money Representation:** All monetary/quantity columns are stored as decimal `TEXT` (parsed via `BigDecimal`) to avoid SQLite IEEE-754 floating-point drift.
- **OS Auto-Backup Exposure (`SEC-02`):** Both manifests set `android:allowBackup="true"` while backup/extraction XML rules exclude DataStore only — Room `.db` files must be excluded via `<exclude domain="database" path="." />`.
- **Missing Migrations Coverage:** Once schema JSONs `1, 3, 5` (`:app`) and `3` (`:admin`) are archived, add automated `MigrationTestHelper` sequential replay tests.
