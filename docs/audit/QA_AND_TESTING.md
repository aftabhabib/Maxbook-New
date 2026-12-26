# MAXBOOK — QA, Test Suite Inventory & Quality Audit

> **Verification Notice:** All metrics below are derived from static inspection of test source files and static code analysis (`grep`/AST inspection). Automated Gradle/Emulator test runs were not executed during this read-only audit turn.

---

## 1. Automated Test Suite Inventory

### 1.1 `:app` Unit & Robolectric Tests (`app/src/test` — 12 files, 53 `@Test` methods, 2,596 lines)
| File | Runner | `@Test` Count | Scope Covered |
|---|---|---:|---|
| `AccountingAndReportUnitTest.kt` | JVM JUnit 4 | 7 | `AccountingEngine` double-entry balance invariants, FIFO/Weighted Avg/Std stock math, `ReportCalculator` P&L/Balance Sheet/Trial Balance/Cash Flow |
| `BusinessAuthAndPlanTest.kt` | Robolectric (SDK 36) | 6 | `PlanCatalog` quota checks (`LITE`/`PRO`/`MAX`/custom), PBKDF2 password hashing, email index hashing, Demo mode boundaries |
| `NexbookDatabaseRobolectricTest.kt` | Robolectric (SDK 36) | 7 | `NexbookDatabase` v6 schema persistence, Room `MIGRATION_1_2..5_6`, dual live/demo DB isolation, `AppPreferencesStore` DataStore |
| `NexbookUiSmokeTest.kt` | Robolectric (SDK 36) | 16 | Compose UI smoke tests at 360dp Light & 840dp Dark (`HomeDashboardScreen`, `VouchersScreen`, `ReportsHubScreen`, `PosTerminalScreen`, `WhatsAppTemplatesScreen`, `HubScreen`, `PdfPreviewDialog`, etc.) |
| `PdfValidationAndAssetTest.kt` | Robolectric (SDK 36) | 5 | `PdfDocumentGenerator` (using `TestShadowPdfDocument`) A4 + 58mm/80mm thermal PDF output, non-empty pages, MAXBOOK asset presence |
| `PosAndTemplatesTest.kt` | JVM JUnit 4 | 4 | POS split-tender validation, shift cash variance math, WhatsApp template placeholder substitution |
| `SupportAttachmentValidatorTest.kt` | JVM JUnit 4 | 5 | JPEG/PNG/WEBP/PDF magic bytes, UTF-8 text validation, EXE/APK/ZIP spoofing rejection, `2MB`/file & `10MB`/msg limits, traversal strip |
| `SupportDatabaseAndRepositoryTest.kt` | Robolectric (SDK 36) | 2 | Room v5→v6 migration preserving vouchers/parties while adding `support_*` tables; Support ticket/chat local DB queries |
| `SupportUiAndTopBarTest.kt` | Robolectric (SDK 36) | 4 | Compact `MaxbookTopAppBar` (360dp Light), `NotificationsModalSheet`, `SupportTicketsScreen` validation, `SupportTicketDetailScreen` retry/reopen & zero `Internal Notes` assertion |
| `com/example/ExampleUnitTest.kt` & `ExampleRobolectricTest.kt` | JUnit / Robolectric | 2 | Default template sanity tests (`addition_isCorrect`, Robolectric app context) |
| `TestShadowPdfDocument.kt` | Robolectric Shadow | 0 | Shadow helper enabling `android.graphics.pdf.PdfDocument` inspection under JVM Robolectric |

### 1.2 `:app` Instrumented Tests (`app/src/androidTest` — 1 file, 1 `@Test`)
- `com/example/ExampleInstrumentedTest.kt` — Default package name template test (`appContext.packageName`). No UI/Espresso CUJs exist here; Compose UI verification lives in Robolectric tests.

### 1.3 `:admin` Unit & Robolectric Tests (`admin/src/test` — 5 files, 15 `@Test` methods, 746 lines)
| File | Runner | `@Test` Count | Scope Covered |
|---|---|---:|---|
| `AdminDatabaseRobolectricTest.kt` | Robolectric (SDK 36) | 3 | Plan & tenant persistence w/ PBKDF2 verify, DataStore theme prefs, `MIGRATION_1_2` + `MIGRATION_2_3` preserving data while adding accounting & support tables |
| `AdminSecurityAndPlanUnitTest.kt` | JVM JUnit 4 | 6 | `PasswordSecurity` PBKDF2/salt/`biz_<16hex>`, `AdminPhoneHelper` E.164 normalization, `AdminAccountingEngine` Trial Balance/P&L/Balance Sheet, Custom Plan validation |
| `AdminSupportUiTest.kt` | Robolectric (SDK 36) | 3 | `AdminSupportTicketsScreen` search/open, `AdminSupportTicketDetailScreen` Customer Chat + Assign + Status + Private `Internal Notes` banner + History, `AdminNotificationsModalSheet` deep-link |
| `AdminSupportValidatorAndFlowTest.kt` | JVM JUnit 4 | 2 | `AdminSupportAttachmentValidator` magic bytes & limits + allowed ticket status transition rules |
| `AdminUiSmokeTest.kt` | Robolectric (SDK 36) | 1 | `AdminOverviewScreen` smoke render |

### 1.4 Firestore Rules Emulator Suite (`firestore.test.js` — 1,297 lines)
Uses `@firebase/rules-unit-testing` + `node:test` across **6 test groups**:
1. Unauthenticated read/write denial on `/platformAdmins`, `/platformAdminInvites`, `/subscriptionPlans`, `/adminAuditLogs`, `/adminAccounts`, `/adminInvoices`.
2. `/businessUsers/{username}` & `/businessEmailIndex/{hash}` lookup isolation (single `get` allowed, `list` denied to non-admins) & Co-Admin invite activation (`/platformAdminInvites` → `/platformAdmins`).
3. `/users/{biz_...}` tenant active vs `SUSPENDED` / expired blocking + ledger/stock/audit immutability (`update`/`delete` denied on `journalLines`, `stockMovements`, `auditLogs`).
4. POS, Team, BusinessMasters & Multi-company validation under `/users/{biz_...}`.
5. Console Admin accounting, custom plans (`^[A-Z0-9_]{2,32}$`), and `adminInvoices` rules.
6. Support Tickets (`TKT-*` regex, business vs admin status transitions, `internalNotes` completely unreadable/unwritable by non-admins, `adminNotifications`).

---

## 2. Static UI, Accessibility & Concurrency Defect Register

| ID | Module | Location | Defect Description | Severity |
|---|---|---|---|---|
| `QA-A11Y-01` | `:app` | `HubDirectoryTabs.kt:391–396, 575–582` | `IconButton`s styled to `40.dp` (< `48.dp` M3 minimum touch target) | Medium |
| `QA-A11Y-02` | `:admin` | `AdminOverviewScreen.kt:146, 160` | `"Billing & PDF"` and `"Reports & Excel"` `OutlinedButton`s use `.heightIn(min = 44.dp)` (< `48.dp` M3 minimum) | Low |
| `QA-M3-01` | `:app`, `:admin` | `InventoryScreen.kt:170`, `AdminBillingScreen.kt:110`, `AdminAccountingScreen.kt:64` | Uses deprecated `TabRow` instead of `PrimaryTabRow` / `SecondaryTabRow` | Low |
| `QA-THM-01` | `:app` | `ProductTourScreen.kt:68–76` | Hardcoded `TourPalette` dark hex colors ignore Light Mode selection | Low |
| `QA-DATA-01` | `:admin` | `AdminRepository.kt` (`createInvoiceWithJournal`) | Sequential numbers generated via `"${shortCode}-${1001 + existingInvoices.size}"` and `"AJE-${1001 + existingJournals.size}"` — deleting a record or concurrent multi-admin creation can collide on invoice/journal numbers | Medium |
| `QA-FIN-01` | `:admin` | `AdminViewModel.kt` (`AdminUiState.estimatedMonthlyPkr`, `totalInvoiced`, `totalCollected`) | Aggregates mixed-currency (`PKR`, `USD`, `SAR`, `AED`, `GBP`, `EUR`) plan prices & invoices as raw numbers without FX conversion | Medium |
| `QA-DATA-02` | `:app` | `NexbookRepository.kt` (`voucherNumber`) | Local counter uses count/existing max per company; simultaneous multi-device offline voucher creation under same tenant could produce duplicate display numbers | Medium |

---

## 3. UI Testability Coverage (`Modifier.testTag`)
- **`:app` (`app/src/main/java`):** `225` explicit `testTag(...)` modifiers across top bars, navigation, forms, POS scanner, vouchers, reports, and support chat.
- **`:admin` (`admin/src/main/java`):** `101` explicit `testTag(...)` modifiers across auth, overview, tenants, plans, billing, accounting, settings, and support desk.

---

## 4. Major QA Coverage Gaps
1. **Live CameraX / ML Kit Integration:** Barcode scanner UI button is tested, while actual `ImageAnalysis` + `BarcodeScanning` frame decoding requires physical camera instrumented/manual QA.
2. **Firebase Storage Rules Emulator Tests:** `firestore.test.js` covers Firestore thoroughly, whereas **zero automated rules tests exist for `storage.rules`**.
3. **`canListUserSpace` Suspended Tenant Test Gap:** `firestore.test.js` verifies `.get()` and `.set()` denial for suspended tenants, but does not execute a collection `.list()` query against a suspended tenant (which currently passes `canListUserSpace`).
4. **Offline Conflict & Large-Dataset Stress Tests:** No benchmark tests cover Room + Compose performance at `10,000+` ledger lines or concurrent multi-device sync conflicts.
