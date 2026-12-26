# MAXBOOK 2.0 Audit, Traceability & Roadmap

## 1. Applications & Build Identities
| App | Gradle Module | `applicationId` | `namespace` | Version | Root Debug APK | Size | SHA-256 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| MAXBOOK Business | `:app` | `com.nexbook.business.gaxnon` | `com.example` | `2.0` (`2`) | `/MAXBOOK-Business.apk` | 52M | `7e7bb0f9516d127b66fba1acf0a5c65dc02a0adb311aeb0538ff4d66b47a27a3` |
| MAXBOOK CONSOLE | `:admin` | `com.nexbook.admin.hubxzk` | `com.nexbook.admin` | `2.0` (`2`) | `/MAXBOOK-Console.apk` | 28M | `3abff4241a5faf818a0380b65eefcd79d47ef260b1fac325305bf5472891e2b1` |

> Note: Earlier audit references to `com.nexbook.business.kwicup` are superseded by the actual `app/build.gradle.kts` `applicationId` (`com.nexbook.business.gaxnon`). Both APKs passed `unzip -tq` integrity checks.

## 2. Preserved Existing Capabilities (Phase 0 Inventory)
- Double-entry accounting engine, vouchers, journals, trial balance, P&L, balance sheet, and stock movements.
- Multi-company books, isolated demo database, Room migrations, offline sync outbox, and backup/restore.
- Retail POS terminal, registers, shifts, suspended carts, barcode support, and thermal receipt formatting.
- Business masters (units, categories, brands, taxes, price lists, payment modes, voucher series, regions), WhatsApp report templates, and CSV/PDF exports.
- Tenant isolation (`biz_<16hex>` UID space), Google Sign-In via Credential Manager for CONSOLE/auth, and bidirectional Support Desk.

## 3. MAXBOOK 2.0 Requirement-to-Implementation Traceability
| Capability | Implementation | Storage / Sync |
| --- | --- | --- |
| 12 Modular ERP Capabilities & Dependency Rules | `ErpModulesAndProfiles.kt` (`ErpModuleId`, `ModuleAccessResult`, `ErpEntitlementEvaluator`) | `CompanyErpConfig` inside `erp_records` (`COMPANY_CONFIG`) |
| 16 Industry Profiles (with non-compliance disclaimers) | `ErpModulesAndProfiles.kt` (`IndustryProfileId`), `CompanyProfileConfigScreen.kt` | `CompanyErpConfig` inside `erp_records` |
| Unified ERP Storage & Additive Migration | `RoomEntities.kt` (`ErpRecordEntity`), `NexbookDaos.kt` (`ErpRecordDao`), `NexbookDatabase.kt` (`v6 -> v7`, `MIGRATION_6_7`) | Local `erp_records` + Firestore `/users/{userId}/erpRecords/{recordId}` |
| Period Lock Enforcement & ISO Date Validation | `ErpAnalyticsEngine.isDateLocked`, enforced in `NexbookRepository.saveVoucher` and `reverseVoucher`, validated in `CompanyProfileConfigScreen.kt` | `CompanyErpConfig.lockedThroughDateIso` |
| Finance+ (Branches w/ Plan Cap, Cost Centers, Budgets vs Actual + Delete/Calendar Month-End/Scrollable Picker, Fixed Assets Depreciation + Salvage Value, Loans, FX Rates) | `ErpFinanceWorkspaceScreen.kt`, `ErpAnalyticsEngine.kt` (`computeDepreciation`, `computeBudgetVsActual`, `convertExplicit`, `sumSameCurrency`) | `erp_records` |
| Sales & Procurement (CRM Pipeline + Mark Lost/Error Badge/Scrollable Open Stages, Purchase Requisitions + Queue State/Delete, RFQ Quote Comparison + Award/Unselect) | `ErpSalesProcurementScreen.kt` | `erp_records` |
| Operations (BOM & MRP Shortfalls + Draft PR Shortcut, Production Orders Start/Complete/Cancel/Delete, Projects Status Chips, HR Employees, Leave Approve/Reject/Delete, Payroll Worksheets Approve/Mark Disbursed/Delete, Scrollable Dialog Pickers) | `ErpOperationsScreen.kt`, `ErpAnalyticsEngine.computeMrpShortfalls` | `erp_records` |
| BI & Automation (Executive Ratios, AR/AP Aging, Reorder Suggestions + Create PR, Scrollable Local Factual Q&A, 5-Type Approval Requests + PR Status Sync/Delete, 4-Trigger Workflow Rule Builder + Delete) | `ErpAutomationBiScreen.kt`, `ErpAnalyticsEngine.kt` (`evaluateWorkflowTrigger`) | `erp_records` |
| Recurring Schedules, Timesheets & Leave Requests | `ErpFinanceWorkspaceScreen.kt` (`RECURRING_RULE`), `ErpOperationsScreen.kt` (`TIMESHEET`, `LEAVE_REQUEST`) | `erp_records` |
| Backup & Restore v4 & CSV Export (ERP Records Included) | `BackupRestoreManager.kt` (`schemaVersion = 4`), `NexbookDaos.kt` (`deleteAllForUser`), `CsvImportExportManager.kt` (`exportErpRecordsCsv`), `ManagementScreens.kt` | SHA-256 verified JSON + RFC-4180 escaped CSV export |
| Module-Aware Launcher, Deep-Link `ErpModuleGate` & Navigation | `ErpModulesHubScreen.kt` (accurate record counts & scrollable chips), `ErpSharedComponents.kt`, `NexbookRoutes.kt`, `NexbookAppShell.kt`, `HomeDashboardScreen.kt`, `MoreScreen.kt` | Live UI state (`activePlan`, `currentUserRole`, `resolvedErpConfig`) in `NexbookViewModel` |
| Console Plan Entitlements (9 New Controls) | `AdminModels.kt`, `AdminEntities.kt`, `AdminDatabase.kt` (`v3 -> v4`, `MIGRATION_3_4`), `AdminFirestoreManager.kt`, `PlansDesignerScreen.kt` | Local `subscription_plans` + Firestore `/subscriptionPlans/{planId}` |
| Console Platform Ops & Honest Integration Readiness | `PlatformOpsScreen.kt`, `AdminAppShell.kt` | Real tenant counts, outbox state, entitlement matrix; webhooks/integrations explicitly shown as "Not Connected" |
| Firestore Rules & Schema | `firestore.rules` (`isValidErpRecord`, extended `isValidPlanDefinition`, `/users/{userId}/erpRecords/{recordId}`), `firebase-blueprint.json` | Deployed to Firebase project `gen-lang-client-0082926323` via `fax.DeployRules` |

## 4. Verification Results
- **Firestore Rules Deployment:** `fax.DeployRules` succeeded (`{}`).
- **Auth Hygiene Scan:** Zero occurrences of `signInAnonymously`, `signInWithEmailAndPassword`, or `.apps.googleusercontent.com` in `app/src/main/` and `admin/src/main/`.
- **Full Unit & Robolectric Test Suites Executed:**
  - `:app` — **12 suites, 67 tests, 0 failures, 0 errors, 0 skipped** (including `NexbookDatabaseRobolectricTest` `MIGRATION_1_2`→`MIGRATION_6_7` and `ErpDomainAndAnalyticsUnitTest`).
  - `:admin` — **6 suites, 17 tests, 0 failures, 0 errors, 0 skipped** (including `AdminDatabaseRobolectricTest` `MIGRATION_1_2`→`MIGRATION_3_4` and `AdminErpEntitlementsUnitTest`).
- **Builds Executed (v2.0 / versionCode 2):**
  - `:admin:assembleDebug` — `BUILD SUCCESSFUL` (includes ERP 2.0 rows in `PlanLivePreviewDialog`).
  - `:app:assembleDebug` — `BUILD SUCCESSFUL`.

## 5. Known Limitations & Deferred External Items
- Industry profiles provide starter notes, units, and module suggestions; they do **not** represent legal, tax, or statutory certification.
- Draft payroll runs are calculation worksheets only and do **not** auto-post payroll journals or file statutory withholdings.
- Local BI Q&A computes factual summaries strictly from authorized on-device/synced company records and never auto-posts transactions.
- Server-side webhooks, scheduled Cloud Functions, bank feeds, certified e-invoicing connectors (e.g., ZATCA/FBR/GST), and iOS/Web clients are deferred external integrations and are not claimed as connected.
- `:app:compileDebugKotlin` completes with zero warnings after replacing `Icons.Filled.FactCheck` with `Icons.AutoMirrored.Filled.FactCheck` in `ErpModulesHubScreen.kt`.
