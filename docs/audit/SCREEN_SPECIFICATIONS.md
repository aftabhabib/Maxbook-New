# MAXBOOK — Complete Screen & Navigation Specifications

---

## 1. `:app` MAXBOOK Business — Pre-Shell Gates & 27 Navigation Routes

Defined in `NexbookRoutes.kt` and wired in `NexbookAppShell.kt` (`rememberNavController`, type-safe `@Serializable` routes).

### 1.1 Pre-Shell Gate Screens
| Gate | Trigger Condition | Source File | Visible Controls & Actions | Validation / Security |
|---|---|---|---|---|
| **Auth Gate (`AuthScreen`)** | `uid.isBlank() && !isDemoMode` | `ui/auth/AuthScreen.kt` | Logo, 3 tabs/modes (`Sign In`, `Recover Password`, `Try MAXBOOK DEMO`), Username/Email + Password fields, *"Continue with Google"* (`CredentialManager`), Demo launcher button (`auth_launch_demo_button`) | Verifies salted PBKDF2-HMAC-SHA256 hash offline or via `/businessUsers` + `/businessEmailIndex`; checks `status != SUSPENDED` & expiry |
| **Suspended / Expired Gate** | `subscriptionStatus == SUSPENDED` or `expiresAtEpochMs <= now` | `NexbookAppShell.kt` | Lock card showing tenant status, expiry timestamp, *"Retry Sync"* button, *"Sign Out"* button | Hard blocks access to company data while gate active |
| **App Lock Gate (`AppLockGateScreen`)** | `securityLockEnabled && isSessionLocked` | `ui/onboarding/AppLockGateScreen.kt` | Numeric PIN keypad (`4–8` digits), *"Biometric Unlock"* (`BiometricPrompt`) when enabled | Verifies PBKDF2 PIN hash (or legacy SHA-256 fallback) in `AppPreferencesStore` |
| **Company Setup Gate (`CompanySetupScreen`)** | `companies.isEmpty()` | `ui/onboarding/CompanySetupScreen.kt` | Company name, legal name, country/currency (`PKR` default), phone (`CountryPhoneField`), tax ID, fiscal start, invoice prefix | Seeds 10 COA accounts, default warehouse, POS register, WhatsApp templates & 9 master catalogs on submit |
| **Product Tour (`ProductTourScreen`)** | `showProductTour == true` | `ui/screens/ProductTourScreen.kt` | 7 swipeable dark onboarding slides (`HorizontalPager`), Skip & Finish CTAs | Persists `productTourSeen` in DataStore |

### 1.2 Primary Bottom Bar / Navigation Rail Tabs (5 Routes)
| Route Key | Screen | Core Capabilities | Key `testTag`s |
|---|---|---|---|
| `Home` | `HomeDashboardScreen` | Compact `MaxbookTopAppBar` (logo, company switcher, sync pill, unread support/alert bell), date-range preset bar, Hero Cash/Profit Banner (w/ hide-amounts eye toggle), 4 KPI tiles (Sales, Purchases, Net Profit, Stock Value), Receivable/Payable cards, Top Low Stock alerts, Recent Vouchers, Quick Action shortcuts, Support Center entry | `maxbook_top_bar`, `top_bar_switch_business_button`, `sync_status_chip`, `home_notifications_button`, `home_notifications_badge`, `home_hide_amounts_toggle` |
| `Vouchers` | `VouchersScreen` | Searchable ledger across all 12 `VoucherType`s, Type & Status filter chips (`POSTED`, `DRAFT`, `REVERSED`), `+` FAB to `VoucherEditor` | `vouchers_search_input`, `voucher_card_*`, `new_voucher_fab` |
| `Reports` | `ReportsHubScreen` | Date preset filter strip, search input, WhatsApp Template shortcut, categorized list of all **21 reports** opening `ReportDetail` | `reports_hub_list`, `report_item_PROFIT_AND_LOSS`, etc. |
| `Hub` | `HubScreen` | 5-tab Directory & Masters center (`Overview`, `Catalog`, `Directory`, `Finance`, `Masters`) with contextual FABs for Items, Parties, Accounts, Warehouses, and 9 Master Config types | `hub_tab_*`, `hub_fab` |
| `More` | `MoreScreen` | Grouped tile launcher to POS Terminal, POS Registers, Parties, Inventory, Accounts, Companies, Team & Roles, Docs/CSV, Backup/Restore, Audit History, Security, Preferences, WhatsApp Templates, **Support & Live Chat**, Product Tour, Help & Sign Out | `more_tile_*`, `more_support_tile`, `more_sign_out_button` |

### 1.3 Secondary Push Destinations (22 Routes)
| Route Key | Screen / File | Key Functionality |
|---|---|---|
| `CompanySetup(companyId?)` | `CompanySetupScreen` | Create/edit business company (gated by `PlanCatalog` maxCompanies quota) |
| `CompaniesList` | `CompaniesListScreen` (`ManagementScreens.kt`) | Switch active company, add/edit companies |
| `VoucherEditor(voucherId?, initialType)` | `VoucherEditorScreen` | Create/edit 12 voucher types: party picker, warehouse, payment mode, multi-line items w/ qty/rate/discount/tax, payment status, Draft vs Post |
| `VoucherDetail(voucherId)` | `VoucherDetailScreen` | Full double-entry journal lines breakdown, PDF preview (`A4`/`58mm`/`80mm`), WhatsApp share, Duplicate, Reverse Voucher |
| `ReportDetail(reportType)` | `ReportDetailScreen` | Renders any of 21 tabular/KPI reports w/ custom date filter, PDF Preview/Print, CSV export, WhatsApp statement |
| `PartiesList` & `PartyDetail(partyId)` | `PartiesScreen` | Customer/Supplier/Both CRUD (`CountryPhoneField`), credit limits, statement ledger, PDF & WhatsApp aging notice |
| `InventoryHome` | `InventoryScreen` | Multi-tab Inventory (Items, Stock Ledger, Transfers & Adjustments, Expiry/Low Stock alerts) |
| `AccountsList` | `AccountsScreen` | Chart of Accounts CRUD, type filter, per-account running ledger drill-down |
| `PosTerminal` | `PosScreens` | Live cart, CameraX/MLKit barcode scanner modal (`pos_scan_button`), price-list override, held carts (`SuspendedCart`), split-tender checkout (Cash/Card/Credit), quick return, 58mm/80mm thermal PDF print |
| `PosRegisters` | `PosScreens` | POS Register CRUD, Open/Close Shift cash reconciliation, Paid-In / Paid-Out drawer movements |
| `WhatsAppTemplates` | `WhatsAppTemplatesScreen` | View/edit/reset templates for all 21 reports with live variable placeholder substitution |
| `TeamAndRoles` | `ManagementScreens` | Add/edit staff mapped to 6 RBAC roles (quota-checked against `maxStaffUsers`) |
| `DocumentsAndImportExport` | `ManagementScreens` | Export/Import Parties, Items, Vouchers CSV (`Documents & CSV`) |
| `BackupAndRestore` | `ManagementScreens` | Full-tenant JSON export/import via SAF w/ SHA-256 integrity checksum |
| `AuditHistory` | `ManagementScreens` | Searchable company audit event log (`audit_events`) |
| `SecuritySettings` | `ManagementScreens` | Toggle App Lock, configure 4–8 digit PIN, toggle Biometric unlock |
| `PreferencesSettings` | `ManagementScreens` | Theme mode (`System`/`Light`/`Dark`), date preset default, account sign-out |
| `SupportTickets` | `SupportScreens` | Filter/search support tickets (`support_create_ticket_dialog`), stage <=5 attachments (`<=2MB`), submit new ticket (`TKT-XXXXXX`) |
| `SupportTicketDetail(ticketId)` | `SupportScreens` | Ticket metadata banner, Reopen/Close actions, two-way real-time chat bubbles, `FAILED` message retry, inline image/PDF preview & `FileProvider` open (`0` internal notes) |
| `HelpAndAbout` | `ManagementScreens` | App version, features overview, Help info (contains stale `Schema v3` / `100% Free` copy) |
| `ProductTour` | `ProductTourScreen` | Replay 7-slide product tour |

---

## 2. `:admin` MAXBOOK CONSOLE — Gate & 11 Navigation Routes

Defined in `AdminAppShell.kt` using `@Serializable` routes and adaptive `NavigationBar` (`<700dp`) / `NavigationRail` (`>=700dp`).

### 2.1 Auth Gate (`AdminAuthScreen`)
- **Flow:** Google Sign-In via `CredentialManager` (`GetSignInWithGoogleOption`) → Firebase Auth sign-in → checks primary admin email or `/platformAdmins/{uid}` or `/platformAdminInvites/{emailLower}`. Unauthorized emails display an explicit *Access Denied* card with *Sign Out*.

### 2.2 Primary Tabs (5 Routes)
| Route Key | Screen | Core Capabilities & Controls |
|---|---|---|
| `AdminOverviewRoute` | `AdminOverviewScreen` | Hero MRR/ARR & Tenant stats card (`ACTIVE`/`SUSPENDED`/Trial counts), Pending Outbox & Unread Support Alerts badges, Quick Actions (`+ Provision Tenant`, `Plans`, `Billing & PDF`, `Reports & Excel`, `Support Desk`), Recent Tenants & Audit Log feed |
| `BusinessUsersRoute` | `BusinessUsersScreen` | Search & filter tenants (`All`, `Active`, `Suspended`, `Expiring`); Create/Edit Tenant modal (`AdminPhoneField`, username, display/business name, initial password / rotate password, plan picker, expiry days); Quick Actions: Suspend/Activate, Extend +30d, Change Plan, View History |
| `AdminBillingRoute` | `AdminBillingScreen` | 4-tab Billing Center (`Subscription Invoices`, `Customer Invoices`, `Vendor Bills`, `Payments & Receipts`): create draft/posted invoices & bills w/ tax & discount + automatic balanced journals; record Receipts In / Payments Out settling invoices; generate PDF/Print/Share |
| `AdminAccountingRoute` | `AdminAccountingScreen` | 4-tab Internal Platform Accounting (`Chart of Accounts`, `Journal Entries`, `Counterparties`, `Tax Rates`): 10 system accounts (`1010–5100`), manual balanced double-entry journal modal, counterparty CRUD w/ E.164 phone |
| `AdminMoreHubRoute` | `AdminMoreHubScreen` | Hub launcher to Custom Plans, Support Tickets Desk, Financial Reports & Excel/CSV Exports, Subscription Audit History, and Admin Settings & Co-Admins |

### 2.3 Secondary Sub-Destinations (6 Routes)
| Route Key | Screen | Key Capabilities |
|---|---|---|
| `PlansDesignerRoute` | `PlansDesignerScreen` | Full CRUD for built-in (`LITE`, `PRO`, `MAX`) & unlimited custom plans (`^[A-Z0-9_]{2,32}$`), billing cycles, custom currency, trial days, integer quotas (`-1` = Unlimited), feature switches, and **live preview card** |
| `AdminReportsRoute` | `AdminReportsScreen` | Custom date presets (`This Month`, `Last Month`, `This Quarter`, `This Year`, `Custom Range`, `All Time`) generating Trial Balance, Profit & Loss, Balance Sheet, Cash Flow, Business Revenue by Tenant, General Ledger — exportable to **PDF**, **OOXML `.xlsx`**, and **UTF-8 `.csv`** |
| `SubscriptionHistoryRoute` | `SubscriptionHistoryScreen` | Searchable immutable history of tenant creations, plan upgrades/downgrades, renewals, and suspensions |
| `AdminSettingsRoute` | `AdminSettingsScreen` | Theme switcher (`System`/`Light`/`Dark`), Support Push Alerts toggle w/ `POST_NOTIFICATIONS` runtime permission check, Co-Admin Email Invite modal (`platformAdminInvites`), Active Co-Admin list w/ Revoke/Remove (protects primary admin), full Excel/CSV export triggers, Outbox flush & Sign Out |
| `AdminSupportTicketsRoute` | `AdminSupportScreens` (`AdminSupportTicketsScreen`) | Searchable all-tenant queue with status & unread filters (`admin_ticket_card_*`), status/priority pills, unassigned badge |
| `AdminSupportTicketDetailRoute(ticketId)` | `AdminSupportScreens` (`AdminSupportTicketDetailScreen`) | Assign-to-Me / Team Assignment modal, Status transition modal (`OPEN`, `IN_PROGRESS`, `AWAITING_RESPONSE`, `RESOLVED`, `CLOSED`), and **3 tabs**: `Customer Chat` (public, w/ validated attachments & retry), `Internal Notes` (`admin_internal_notes_banner`: *"Private to MAXBOOK Admins • Never shared with Business users"*), and `History` timeline |

### 2.4 Modal Sheets Shared Across Top Bars
- **`:app` `NotificationsModalSheet`:** Displays both system alerts (low stock, sync failures) and real-time `SupportNotification` items (tapping opens `SupportTicketDetail(ticketId)`).
- **`:admin` `AdminNotificationsModalSheet`:** Displays `AdminSupportNotification` items with *Mark Read* / *Mark All Read* and deep-link navigation to `AdminSupportTicketDetailRoute(ticketId)`.
