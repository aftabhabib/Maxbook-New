# 4. COMPLETE_SCREEN_INVENTORY.md — Screens, Dialogs & Modals

## 4.1 `:app` Screens (`34` Screen Composables + `33` Routes)

| # | Screen / Route | Source File | Purpose & Key UI Elements | Loading / Empty / Error States | Back Behaviour |
|---:|---|---|---|---|---|
| 1 | `BusinessAnimatedSplashOverlay` | `MainActivity.kt` | Animated brand logo splash overlay on app start | Auto-dismisses | Non-backable overlay |
| 2 | `BlockedBusinessGate` | `MainActivity.kt` | Biometric / PIN unlock gate & suspended/expired block screen | Error banner + retry unlock | Blocks app access until unlocked |
| 3 | `AuthScreen` | `ui/auth/AuthScreen.kt` | Business credential login, Google Sign-In, Interactive Demo button, Forgot Password | Spinner on buttons; inline error card | Exits app |
| 4 | `CompanySetupScreen` (`CompanySetup`) | `ui/onboarding/CompanySetupScreen.kt` | Create/edit company wizard (name, currency, fiscal year, contact) | Saving indicator; field validation | Pops back or enters shell |
| 5 | `HomeDashboardScreen` (`Home`) | `ui/screens/HomeDashboardScreen.kt` | Primary tab: customizable KPI widgets, quick actions, alerts, sync banner | Empty CTA if no vouchers; widget toggles | Root tab |
| 6 | `VouchersScreen` (`Vouchers`) | `ui/screens/VouchersScreen.kt` | Primary tab: searchable/filterable list of all 12 voucher types + FAB | Empty state prompt | Returns to `Home` |
| 7 | `ReportsHubScreen` (`Reports`) | `ui/screens/ReportsScreen.kt` | Primary tab: catalog of 21 financial, party, stock, and POS reports | Empty-safe | Returns to `Home` |
| 8 | `HubScreen` (`Hub`) | `ui/screens/HubScreen.kt` | Primary tab: unified directory for Parties, Inventory, Accounts, 9 Masters | Tabbed empty states | Returns to `Home` |
| 9 | `MoreScreen` (`More`) | `ui/screens/MoreScreen.kt` | Primary tab: module launcher, account summary, sign-out, tour/help links | Displays demo/offline badges | Returns to `Home` |
| 10 | `VoucherEditorScreen` (`VoucherEditor`) | `ui/screens/VoucherEditorScreen.kt` | Create/edit vouchers with multi-line items/accounts, tax, discount, splits | Validation errors; DRAFT/POSTED actions | Pops back |
| 11 | `VoucherDetailScreen` (`VoucherDetail`) | `ui/screens/VoucherDetailScreen.kt` | Read-only voucher, journal lines, stock moves, reverse/PDF/WhatsApp | Not-found guard | Pops back |
| 12 | `ReportDetailScreen` (`ReportDetail`) | `ui/screens/ReportsScreen.kt` | Filtered report table, date range selector, PDF/CSV/WhatsApp share | Empty dataset card | Pops back |
| 13 | `PartiesListScreen` (`PartiesList`) | `ui/screens/PartiesScreen.kt` | Customer/Supplier directory, search, add/edit party | Empty state | Pops back |
| 14 | `PartyDetailScreen` (`PartyDetail`) | `ui/screens/PartiesScreen.kt` | Party ledger balance, transactions, statement PDF/WhatsApp | Empty transactions card | Pops back |
| 15 | `InventoryScreen` (`InventoryHome`) | `ui/screens/InventoryScreen.kt` | Items/services catalog, warehouse stock balances, valuation & SKU gen | Empty catalog card | Pops back |
| 16 | `AccountsScreen` (`AccountsList`) | `ui/screens/AccountsScreen.kt` | Chart of Accounts grouped by `ASSET`/`LIABILITY`/`EQUITY`/`INCOME`/`EXPENSE` | Delete blocked on system accounts | Pops back |
| 17 | `PosTerminalScreen` (`PosTerminal`) | `ui/screens/PosScreens.kt` | Fast checkout grid, cart, barcode scan, hold/resume, split pay | Entitlement gate if POS disabled | Pops back |
| 18 | `PosRegistersScreen` (`PosRegisters`) | `ui/screens/PosScreens.kt` | Register setup, open/close shift, cash-in/out reconciliation | Variance highlight | Pops back |
| 19 | `WhatsAppTemplatesScreen` (`WhatsAppTemplates`) | `ui/screens/WhatsAppTemplatesScreen.kt` | Edit/preview statement message templates | Plan entitlement hint | Pops back |
| 20 | `CompaniesListScreen` (`CompaniesList`) | `ui/screens/ManagementScreens.kt` | Switch/create/archive companies | Active badge | Pops back |
| 21 | `TeamAndRolesScreen` (`TeamAndRoles`) | `ui/screens/ManagementScreens.kt` | Staff roster and RBAC roles (`OWNER`..`VIEWER`) | Quota check | Pops back |
| 22 | `DocumentsAndImportExportScreen` (`DocumentsAndImportExport`) | `ui/screens/ManagementScreens.kt` | CSV import/export & document center | Validation error summary | Pops back |
| 23 | `BackupAndRestoreScreen` (`BackupAndRestore`) | `ui/screens/ManagementScreens.kt` | JSON backup creation & SHA-256 validated atomic restore | Progress/result banner | Pops back |
| 24 | `AuditHistoryScreen` (`AuditHistory`) | `ui/screens/ManagementScreens.kt` | Immutable audit event timeline | Empty card | Pops back |
| 25 | `SecuritySettingsScreen` (`SecuritySettings`) | `ui/screens/ManagementScreens.kt` | App PIN setup/clear, biometric toggle, lock timeout | Validation errors | Pops back |
| 26 | `PreferencesSettingsScreen` (`PreferencesSettings`) | `ui/screens/ManagementScreens.kt` | Theme (Light/Dark/System), 12-language picker, alert toggles | Instant reactive apply | Pops back |
| 27 | `HelpAndAboutScreen` (`HelpAndAbout`) | `ui/screens/ManagementScreens.kt` | Version info, restart tour CTA, support link | Static/safe | Pops back |
| 28 | `ProductTourScreen` (`ProductTour`) | `ui/screens/ProductTourScreen.kt` | Multi-slide interactive app walkthrough, skip/next/finish | Persists completion flag | Pops back |
| 29 | `SupportTicketsScreen` (`SupportTickets`) | `ui/screens/SupportScreens.kt` | Tenant ticket list, unread counts, filter chips, create ticket FAB | Offline banner & empty state | Pops back |
| 30 | `SupportTicketDetailScreen` (`SupportTicketDetail`) | `ui/screens/SupportScreens.kt` | Ticket chat thread, attachment upload progress, status/history sheet | Retry failed upload | Pops back |
| 31 | `ErpModulesHubScreen` (`ErpModulesHub`) | `ui/screens/erp/ErpModulesHubScreen.kt` | MAXBOOK 2.0 modular ERP launcher with entitlement badges | Locked badge if plan lacks module | Pops back |
| 32 | `CompanyProfileConfigScreen` (`CompanyProfileConfig`) | `ui/screens/erp/CompanyProfileConfigScreen.kt` | Industry profile templates & ERP module activation config | Saves to `erp_records` | Pops back |
| 33 | `ErpFinanceWorkspaceScreen` (`ErpFinance`) | `ui/screens/erp/ErpFinanceWorkspaceScreen.kt` | Branches, cost centers, budgets, fixed assets, loans, FX rates, recurring | Tabbed empty cards | Pops back |
| 34 | `ErpSalesProcurementScreen` (`ErpSalesProcurement`) | `ui/screens/erp/ErpSalesProcurementScreen.kt` | CRM leads, purchase requisitions, RFQ quotes | Tabbed empty cards | Pops back |
| 35 | `ErpOperationsScreen` (`ErpOperations`) | `ui/screens/erp/ErpOperationsScreen.kt` | BOM, production orders, projects, timesheets, employees, leave, payroll | Tabbed empty cards | Pops back |
| 36 | `ErpAutomationBiScreen` (`ErpAutomationBi`) | `ui/screens/erp/ErpAutomationBiScreen.kt` | Workflow rules, approvals, BI analytics dashboards | Tabbed empty cards | Pops back |

### `:app` Dialogs & Bottom Sheets (`46` Composables)
- **Business Hub & Master Editors:** `PartyEditorDialog`, `ItemEditorDialog`, `AccountEditorDialog`, `WarehouseEditorDialog`, `MasterDetailDialog`, `PartyGroupEditorDialog`, `ItemCategoryEditorDialog`, `UnitOfMeasureEditorDialog`, `BrandEditorDialog`, `TaxRateEditorDialog`, `PriceListEditorDialog`, `PaymentModeEditorDialog`, `VoucherSeriesEditorDialog`, `RegionalLocationEditorDialog`.
- **Dashboard & Messaging:** `NotificationsModalSheet`, `QuickActionsAllSheet`, `PartyWhatsAppTemplateDialog`.
- **POS:** `PosBarcodeScannerDialog`, `PosSplitCheckoutDialog`, `PosReceiptsAndReturnsSheet`.
- **Support:** `SupportImagePreviewDialog`, `CreateSupportTicketDialog`, `TicketMetadataAndHistorySheet`.
- **Vouchers & ERP:** `VoucherLineEditorDialog`, `NewApprovalRequestDialog`, `NewWorkflowRuleDialog`, `AddBranchOrCostCenterDialog`, `AddBudgetDialog`, `AddFixedAssetDialog`, `AddLoanOrFxDialog`, `AddBomDialog`, `AddProjectDialog`, `AddEmployeeDialog`, `AddTimesheetDialog`, `AddLeaveDialog`, `AddLeadDialog`, `AddRequisitionDialog`, `AddRfqDialog`.
- **Shared / System:** `LanguagePickerDialog`, `AccountRecoveryDialog`, `CountryPickerModalDialog`, `NexbookDatePickerDialog`, `NexbookConfirmDeleteDialog`, `NexbookDialogSectionTitle`, `NexbookFormDialog`, `PdfPreviewDialog`.

## 4.2 `:admin` Screens (`13` Screen Composables + `12` Routes)

| # | Screen / Route | Source File | Purpose & Key UI Elements |
|---:|---|---|---|
| 1 | `AdminAnimatedSplashOverlay` | `AdminMainActivity.kt` | Animated console splash overlay |
| 2 | `AdminAuthScreen` | `ui/auth/AdminAuthScreen.kt` | Google Sign-In button, feature highlights, external verification error banner |
| 3 | `AdminOverviewScreen` (`AdminOverviewRoute`) | `ui/screens/AdminOverviewScreen.kt` | Customizable SaaS KPI widgets, plan distribution bars, sync banner |
| 4 | `BusinessUsersScreen` (`BusinessUsersRoute`) | `ui/screens/BusinessUsersScreen.kt` | Tenant list, search/status/plan filters, create/edit/suspend/reset password |
| 5 | `AdminBillingScreen` (`AdminBillingRoute`) | `ui/screens/AdminBillingScreen.kt` | Invoices, payments, counterparties, tax rates, PDF share |
| 6 | `AdminAccountingScreen` (`AdminAccountingRoute`) | `ui/screens/AdminAccountingScreen.kt` | Internal SaaS chart of accounts & manual journal posting |
| 7 | `AdminConsoleHubScreen` (`AdminMoreHubRoute`) | `ui/screens/AdminAppShell.kt` | Secondary module hub for console tools |
| 8 | `PlansDesignerScreen` (`PlansDesignerRoute`) | `ui/screens/PlansDesignerScreen.kt` | Custom subscription plan CRUD, quotas, ERP toggles, live card preview |
| 9 | `AdminReportsScreen` (`AdminReportsRoute`) | `ui/screens/AdminReportsScreen.kt` | Trial Balance, P&L, Balance Sheet, Cash Flow, Revenue reports + PDF/CSV/Excel |
| 10 | `SubscriptionHistoryScreen` (`SubscriptionHistoryRoute`) | `ui/screens/AdminAppShell.kt` | Tenant subscription change ledger |
| 11 | `AdminSettingsScreen` (`AdminSettingsRoute`) | `ui/screens/AdminSettingsScreen.kt` | Theme, 12-language picker, notification permissions, sign-out |
| 12 | `AdminSupportTicketsScreen` (`AdminSupportTicketsRoute`) | `ui/screens/AdminSupportScreens.kt` | Multi-tenant ticket queue, status/priority filters |
| 13 | `AdminSupportTicketDetailScreen` (`AdminSupportTicketDetailRoute`) | `ui/screens/AdminSupportScreens.kt` | Reply thread, internal admin-only notes tab, history tab, assignment, attachments |
| 14 | `PlatformOpsScreen` (`PlatformOpsRoute`) | `ui/screens/PlatformOpsScreen.kt` | Primary/Co-Admin management, invites, audit log stream |

### `:admin` Dialogs & Bottom Sheets (`18` Composables)
`NewAdminAccountDialog`, `ManualJournalDialog`, `CreateInvoiceDialog`, `RecordPaymentDialog`, `CounterpartyEditorDialog`, `NewTaxRateDialog`, `AdminImagePreviewDialog`, `BusinessUserEditorDialog`, `SubscriptionHistoryDialog`, `ResetPasswordDialog`, `PlanEditorDialog`, `PlanLivePreviewDialog`, `AdminLanguagePickerDialog`, `AdminCountryPickerDialog`, `AdminSafeDialog`, `AdminFormDialog`, `AdminPdfPreviewDialog`, `AdminNotificationsModalSheet`.
