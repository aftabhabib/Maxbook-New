# MAXBOOK v2.0 — Application Specification Summary

> Companion reference to [`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`](ANDROID_APPLICATION_MASTER_SPECIFICATION.md) (which contains full field-by-field forms, column-level schemas, APK forensics, and screenshot evidence).

---

## 1. Dual-App Scope
- **MAXBOOK (`:app`, `com.nexbook.business.gaxnon`):** Offline-first SME accounting, double-entry vouchers, retail POS & shifts, multi-warehouse inventory, 10 master sections, 21 reports, WhatsApp `{token}` sharing, Support Desk, Demo sandbox, and MAXBOOK 2.0 modular ERP (12 modules, 16 industry profiles, 20 record kinds).
- **MAXBOOK CONSOLE (`:admin`, `com.nexbook.admin.hubxzk`):** Multi-admin SaaS control plane with Google Sign-In, tenant provisioning, dynamic plan designer, internal SaaS billing/accounting, PDF/CSV/OOXML `.xlsx` reporting, Platform Ops matrix, and Support Desk triage with admin-only internal notes.

---

## 2. Role-Based Access Control (`:app` — 6 Roles × 19 Permissions)
Verified from `app/src/main/java/com/nexbook/business/domain/model/DomainEnums.kt`:

| Role | Permission Count | Granted Scope |
|---|:---:|---|
| `OWNER` | **19 / 19** | All permissions including `MANAGE_COMPANY`. |
| `ADMIN` | **18 / 19** | All permissions except `MANAGE_COMPANY`. |
| `ACCOUNTANT` | **12 / 19** | `VIEW_REPORTS`, `CREATE_VOUCHER`, `EDIT_VOUCHER`, `REVERSE_VOUCHER`, `DELETE_VOUCHER`, `MANAGE_PARTIES`, `MANAGE_ACCOUNTS`, `EXPORT_DOCUMENTS`, `USE_POS`, `POS_PARTIAL_PAYMENT`, `POS_REFUND`, `MANAGE_WHATSAPP_TEMPLATES`. |
| `SALES` | **9 / 19** | `VIEW_REPORTS`, `CREATE_VOUCHER`, `EDIT_VOUCHER`, `MANAGE_PARTIES`, `EXPORT_DOCUMENTS`, `USE_POS`, `POS_DISCOUNT`, `POS_PARTIAL_PAYMENT`, `POS_REFUND`. |
| `INVENTORY` | **4 / 19** | `VIEW_REPORTS`, `CREATE_VOUCHER`, `MANAGE_INVENTORY`, `EXPORT_DOCUMENTS`. |
| `VIEWER` | **2 / 19** | `VIEW_REPORTS`, `EXPORT_DOCUMENTS`. |

---

## 3. Navigation Inventory
- **`:app` (`33` `@Serializable` routes — `NexbookRoutes.kt`):**
  - *Primary Tabs (5):* `Home`, `Vouchers`, `Reports`, `Hub`, `More`.
  - *Secondary (22):* `CompanySetup(companyId?)`, `CompaniesList`, `VoucherEditor(voucherId?, initialType)`, `VoucherDetail(voucherId)`, `ReportDetail(reportType)`, `PartiesList`, `PartyDetail(partyId)`, `InventoryHome`, `AccountsList`, `PosTerminal`, `PosRegisters`, `WhatsAppTemplates`, `TeamAndRoles`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`, `SecuritySettings`, `PreferencesSettings`, `SupportTickets`, `SupportTicketDetail(ticketId)`, `HelpAndAbout`, `ProductTour`.
  - *ERP 2.0 Workspaces (6):* `ErpModulesHub`, `CompanyProfileConfig`, `ErpFinance`, `ErpSalesProcurement`, `ErpOperations`, `ErpAutomationBi`.
- **`:admin` (`12` `@Serializable` routes — `AdminAppShell.kt`):**
  - *Primary Tabs (5):* `AdminOverviewRoute`, `BusinessUsersRoute`, `AdminBillingRoute`, `AdminAccountingRoute`, `AdminMoreHubRoute`.
  - *Secondary (7):* `PlansDesignerRoute`, `AdminReportsRoute`, `SubscriptionHistoryRoute`, `AdminSettingsRoute`, `AdminSupportTicketsRoute`, `AdminSupportTicketDetailRoute(ticketId)`, `PlatformOpsRoute`.

---

## 4. Core Business Invariants
1. **Strict Double-Entry:** Every posted journal enforces `totalDebit == totalCredit` using `BigDecimal` (`SCALE = 4`, `DISPLAY_SCALE = 2`, `RoundingMode.HALF_UP`).
2. **Immutable Ledgers:** Posted `journal_lines`, `stock_movements`, `register_cash_movements`, and `audit_events` are append-only; corrections use compensating reversals.
3. **Fiscal Period Lock:** Vouchers dated on or before `CompanyErpConfig.lockedThroughDateIso` are rejected before posting.
4. **ERP 2.0 Entitlement Gate (`ErpEntitlementEvaluator`):** Company Toggle → Plan Flag → Role Permission → Module Dependencies.
5. **No Fake External Services:** Unconfigured payment gateways, webhooks, and push relays are labeled *Not Connected* in `PlatformOpsScreen.kt`.

---

## 5. Non-Functional Requirements & Design Tokens
- **Adaptive Layouts:** `:app` switches pill bottom bar ↔ `NavigationRail` at `600.dp`; `:admin` switches `NavigationBar` ↔ `NavigationRail` at `700.dp`.
- **Brand Tokens:** Primary `#D91E2A` (Light) / `#FF525D` (Dark); Background `#FAF8F8` / `#130B0C`–`#120B0C`; Bundled `.ttf` fonts: `Plus Jakarta Sans`, `Inter`, `JetBrains Mono` (`tnum`).
- **Accessibility & Testability:** `>= 48.dp` touch targets, `contentDescription` on interactive icons, `Modifier.testTag("snake_case")`, light/dark/system themes.
- **Known UI/UX Defects:** See `GAP-UX-01` and `GAP-UX-02` in `VERIFICATION_REPORT.md` (3-button nav bar modal clipping, `"30..."` chip clipping, FY label truncation, stale About copy).
