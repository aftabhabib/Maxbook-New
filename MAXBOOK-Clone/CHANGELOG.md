# MAXBOOK — Changelog

> Version history reconstructed strictly from verified Room database migration chains (`NexbookDatabase.kt`, `AdminDatabase.kt`), workspace files, and documentation audits. Dates are recorded only where verified on disk.

---

## `v2.0` (`versionCode = 2`) — Modular ERP 2.0, Support Desk & Reverse-Engineering Audit (`2026-12`)

### Added
- **MAXBOOK 2.0 ERP Suite (`:app` Room `v6 → v7`, `:admin` Room `v3 → v4`):**
  - Added `erp_records` table + Firestore `/users/{userId}/erpRecords/{recordId}` rules.
  - Added 12 `ErpModuleId`s, 16 `IndustryProfileId` presets, 20 `ErpRecordKind` schemas, `ErpEntitlementEvaluator`, and `ErpAnalyticsEngine`.
  - Added 6 ERP workspaces (`ErpModulesHub`, `CompanyProfileConfig`, `ErpFinance`, `ErpSalesProcurement`, `ErpOperations`, `ErpAutomationBi`).
  - Added `maxBranches` + 8 ERP 2.0 plan flags to `PlanDefinition`, `cached_subscription_plans`, and `subscription_plans`.
- **Bidirectional Support Desk (`:app` Room `v5 → v6`, `:admin` Room `v2 → v3`):**
  - Added `support_tickets`, `support_messages`, `support_history`, `support_notifications`, and `:admin` `admin_support_internal_notes` (`isAdmin()` only in `firestore.rules`).
  - Added `SupportAttachmentValidator` (`:app`) and `AdminSupportAttachmentManager` (`:admin`) + `storage.rules` (`<= 2MB`, MIME allowlist, magic-byte check, SHA-256).
- **Platform Ops & Rebrand:**
  - Added `PlatformOpsScreen` with outbox queue diagnostics, ERP 2.0 entitlement matrix, and honest *Not Connected* integration indicators.
  - Rebranded launcher labels & `metadata.json` to `MAXBOOK` / `MAXBOOK CONSOLE` and updated `:app` `applicationId` to `com.nexbook.business.gaxnon`.
- **Documentation & Reverse-Engineering Audit (`2026-12-22`):**
  - Rewrote `MAXBOOK_APPLICATION_PROMPT.md` and `ANDROID_APPLICATION_MASTER_SPECIFICATION.md` (`108 KB`, 860 lines).
  - Performed static APK forensics (`aapt2`/`apksigner`/ZIP) on `MAXBOOK-Console.apk` & `.build-outputs/app-debug.apk` and analyzed all 6 runtime screenshots.
  - Added/refreshed `README.md`, `APPLICATION_SPECIFICATION.md`, `DATABASE_DOCUMENTATION.md`, `API_DOCUMENTATION.md`, `TESTING_DOCUMENTATION.md`, `CHANGELOG.md`, and `VERIFICATION_REPORT.md`.

### Known Open Issues Logged in v2.0 Audit
- Critical/High security items: `SEC-01` (sessionless PBKDF2 rules), `SEC-02` (OS backup DB exclusion), `SEC-03` (hardcoded `PRIMARY_ADMIN_EMAIL`), `SEC-04` (`canListUserSpace` active check), `GAP-SEC-06` (runtime `PERMISSION_DENIED` sync toast in screenshot).
- Release & UI items: `GAP-BLD-01`/`02` (`isMinifyEnabled = false`, root `MAXBOOK-Console.apk` debuggable, `MAXBOOK-Business.apk` absent from root), `GAP-UX-02` (3-button nav bar bottom modal clipping & `"30..."` chip clipping), `GAP-UX-01` (stale About v1.0 / Room v3 text & legacy `NEXBOOK` footer in screenshots).

---

## `v1.x` Pre-v2.0 Schema Milestones (Verified via Migrations)
- **`:app` Room `v4 → v5`:** Added plan billing cycle, duration days, currency, price amount, trial days, `isSystemPlan`, and `isActive` to `cached_subscription_plans`.
- **`:app` Room `v3 → v4`:** Added offline auth/plan cache tables (`cached_business_users`, `cached_subscription_plans`).
- **`:app` Room `v2 → v3`:** Added 9 business master tables (`party_groups`, `item_categories`, `units_of_measure`, `brands`, `tax_rates`, `price_lists`, `payment_modes`, `voucher_series`, `regional_locations`), account groups, party CRM/shipping fields, and item brand/wholesale/serial fields.
- **`:app` Room `v1 → v2` & `:admin` Room `v1 → v2`:** Added POS registers/shifts/cash movements/suspended carts/WhatsApp templates (`:app`); added co-admin invites, subscription history, and full internal SaaS billing/accounting tables (`:admin`).
