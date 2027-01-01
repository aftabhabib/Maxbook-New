# Testing & QA Specification — MAXBOOK Dual-App Suite

> **Source of truth:** `app/src/test/`, `app/src/androidTest/`, `admin/src/test/`, `firestore.test.js` (if present), and `CLONE_VERIFICATION_REPORT.md`.

---

## 1. Automated Test Inventory

### 1.1 `:app` — MAXBOOK Business (`15` JVM/Robolectric files, `77` `@Test` + `1` androidTest)

| # | File Path | `@Test` Count | Scope Covered |
| --- | --- | --- | --- |
| 1 | `app/src/test/java/com/nexbook/business/NexbookUiSmokeTest.kt` | `18` | Compose UI smoke tests across key business screens, tabs, forms, navigation |
| 2 | `app/src/test/java/com/nexbook/business/ErpDomainAndAnalyticsUnitTest.kt` | `9` | ERP domain envelopes, analytics rollups, KPI calculations |
| 3 | `app/src/test/java/com/nexbook/business/AccountingAndReportUnitTest.kt` | `7` | Double-entry balancing, Trial Balance, P&L, Balance Sheet, aging, cash flow |
| 4 | `app/src/test/java/com/nexbook/business/NexbookDatabaseRobolectricTest.kt` | `7` | Room `v7` schema, migrations, DAOs, CRUD, multi-tenant isolation |
| 5 | `app/src/test/java/com/nexbook/business/BusinessAuthAndPlanTest.kt` | `6` | Username/email PBKDF2 login, plan quota gates (`LITE`/`PRO`/`MAX`), expiry |
| 6 | `app/src/test/java/com/nexbook/business/SkuLanguageAndWidgetsUnitTest.kt` | `6` | SKU generation, locale/RTL (`EN`/`UR`/`AR`), dashboard widgets |
| 7 | `app/src/test/java/com/nexbook/business/PdfValidationAndAssetTest.kt` | `5` | PDF invoice/report generation (`TestShadowPdfDocument`) & asset validation |
| 8 | `app/src/test/java/com/nexbook/business/SupportAttachmentValidatorTest.kt` | `5` | Support attachment `<= 2 MB` size limit, MIME allowlist, executable blocklist |
| 9 | `app/src/test/java/com/nexbook/business/PosAndTemplatesTest.kt` | `4` | POS checkout, shifts, held carts, WhatsApp templates |
| 10 | `app/src/test/java/com/nexbook/business/SupportUiAndTopBarTest.kt` | `4` | Helpdesk UI threads, top bar notifications/badges |
| 11 | `app/src/test/java/com/nexbook/business/GoogleAuthResilienceTest.kt` | `2` | Bounded timeouts, unreachable Firestore fallback, session preservation |
| 12 | `app/src/test/java/com/nexbook/business/SupportDatabaseAndRepositoryTest.kt` | `2` | Support ticket Room persistence, sync queueing, messages |
| 13 | `app/src/test/java/com/example/ExampleRobolectricTest.kt` | `1` | Robolectric baseline test |
| 14 | `app/src/test/java/com/example/ExampleUnitTest.kt` | `1` | JUnit baseline test |
| 15 | `app/src/test/java/com/nexbook/business/TestShadowPdfDocument.kt` | `0` | Robolectric custom shadow for `android.graphics.pdf.PdfDocument` |
| 16 | `app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt` | `1` | Instrumented baseline (requires emulator/device; **not run in cloud container**) |

### 1.2 `:admin` — MAXBOOK CONSOLE (`8` JVM/Robolectric files, `23` `@Test`)

| # | File Path | `@Test` Count | Scope Covered |
| --- | --- | --- | --- |
| 1 | `admin/src/test/java/com/nexbook/admin/AdminSecurityAndPlanUnitTest.kt` | `6` | Plan definitions, PBKDF2 hashing, role/status validation |
| 2 | `admin/src/test/java/com/nexbook/admin/AdminDatabaseRobolectricTest.kt` | `3` | Room `v4` schema, migrations, DAOs, outbox queue |
| 3 | `admin/src/test/java/com/nexbook/admin/AdminSupportUiTest.kt` | `3` | Admin ticket list, conversation thread, internal notes UI |
| 4 | `admin/src/test/java/com/nexbook/admin/AdminUiSmokeTest.kt` | `3` | Admin dashboard, tenant list, navigation smoke tests |
| 5 | `admin/src/test/java/com/nexbook/admin/AdminAuthVerificationTest.kt` | `2` | Primary admin / invited co-admin verification & offline resilience |
| 6 | `admin/src/test/java/com/nexbook/admin/AdminErpEntitlementsUnitTest.kt` | `2` | Plan entitlement toggles & ERP module flags |
| 7 | `admin/src/test/java/com/nexbook/admin/AdminLanguageAndWidgetsUnitTest.kt` | `2` | Admin locale/RTL & KPI widgets |
| 8 | `admin/src/test/java/com/nexbook/admin/AdminSupportValidatorAndFlowTest.kt` | `2` | Attachment validation & ticket workflow state transitions |

### 1.3 Combined Automated Totals
- **Unit / Robolectric suites:** **`23` files, `100` `@Test` methods** (`77` `:app` + `23` `:admin`).
- **Instrumented tests:** `1` baseline file (`ExampleInstrumentedTest.kt`).

---

## 2. Honest Execution Status

| Target | Status | Notes |
| --- | --- | --- |
| Original `:app` & `:admin` unit/Robolectric tests | **Previously built/verified during development** | Run locally with `./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest` to confirm clean pass on your workstation |
| Original APK artifacts | **Built & V2-signed (`debug.keystore`)** | `MAXBOOK-Business.apk` (`com.nexbook.business.gaxnon`, v2.0) and `MAXBOOK-Console.apk` (`com.nexbook.admin.hubxzk`, v2.0), matching SHA-1 |
| `MAXBOOK-Clone/` Gradle build & unit tests | **Not executed in cloud container** | Platform background `gradlew assembleDebug` daemon saturated CPU and caused `HTTP 504` timeout; must be run locally |
| Physical-device / Streaming Emulator manual QA | **Pending** | Must verify CameraX barcode scanning, BiometricPrompt, WhatsApp intents, thermal/PDF printing, RTL visuals, and live Firestore sync |
| Firebase Emulator Security Rules tests | **Pending (recommended)** | Execute rules suite against remediated `firestore.rules` & `storage.rules` before production release |

---

## 3. Running Tests Locally

```bash
# Run all JVM & Robolectric unit tests across both apps
./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest

# Build debug APKs for both modules
./gradlew :app:assembleDebug :admin:assembleDebug

# Run Firebase Emulator Firestore rules tests (when Node/Firebase CLI installed)
firebase emulators:exec --only firestore "node firestore.test.js"
```

---

## 4. Complete Manual QA & Acceptance Test Matrix

### 4.1 Authentication, Demo & Security
- [ ] **QA-01** — Launch `:app` fresh: welcome/tour displays with exact red/maroon palette and `Plus Jakarta Sans`/`Inter`/`JetBrains Mono` typography.
- [ ] **QA-02** — Enter **Demo Mode (`nexbook_demo`)**: sample workspace loads offline from `nexbook_demo.db`; confirm zero network calls or Firestore writes occur.
- [ ] **QA-03** — Business login with **username + password**: authenticates against `businessUsers`, checks status/expiry, caches session.
- [ ] **QA-04** — Business login with **email + password**: hashes email via SHA-256 → `businessEmailIndex` → resolves `usernameLower`.
- [ ] **QA-05** — Expired or suspended tenant blocked with clear localized message.
- [ ] **QA-06** — Invalid password rejected without revealing whether username exists.
- [ ] **QA-07** — Login with Airplane Mode ON: bounded timeout returns friendly offline message; no infinite spinner/ANR.
- [ ] **QA-08** — Enable App PIN + Biometric lock → background & reopen → lock screen prompts correctly; wrong PIN rejected.
- [ ] **QA-09** — `:admin` Google Sign-In: primary admin (`aftabhabib.pk@gmail.com`) and invited active co-admin succeed; non-invited Google accounts are **denied**.

### 4.2 Core Accounting, Vouchers & Reports
- [ ] **QA-10** — Create company with logo (`<= 750 KB` base64), currency, FY start/end, tax ID.
- [ ] **QA-11** — Create Chart of Accounts entries (Asset, Liability, Equity, Income, Expense).
- [ ] **QA-12** — Create Customer/Supplier party and verify opening balance ledger line.
- [ ] **QA-13** — Create multi-line Sales Invoice with tax & discount → verify double-entry journal entry balances (`sum(debit) == sum(credit)`) and stock decreases.
- [ ] **QA-14** — Create Purchase Invoice → verify stock increases and payable updates.
- [ ] **QA-15** — Create Receipt/Payment voucher → verify party balance and Cash/Bank balance update accurately.
- [ ] **QA-16** — Create Credit Note / Debit Note → verify reversing stock and journal entries.
- [ ] **QA-17** — Verify Trial Balance, Profit & Loss, Balance Sheet, Party Ledger, Cash Book, Stock Valuation, and Aging reports match manual calculations.
- [ ] **QA-18** — Verify plan quotas (`LITE` / `PRO` / `MAX`): hitting max companies/items/vouchers/warehouses/POS registers blocks creation with clear upgrade prompt.

### 4.3 POS, Inventory & Barcode Scanning
- [ ] **QA-19** — Open POS shift with opening float → ring up items (including camera barcode scan via CameraX + ML Kit) → apply discount/tax → complete sale.
- [ ] **QA-20** — Hold/suspend cart → ring up another customer → recall suspended cart → checkout.
- [ ] **QA-21** — Record Cash-In / Cash-Out movement → close shift → verify expected vs. counted variance calculation.
- [ ] **QA-22** — Deny `CAMERA` permission → verify graceful fallback (manual SKU/barcode search still works, no crash).
- [ ] **QA-23** — Verify low-stock notification triggers when `qty <= reorderPoint` and `POST_NOTIFICATIONS` is granted (silent no-op if denied).
- [ ] **QA-24** — Verify warehouse stock transfer updates both source and destination warehouse balances.

### 4.4 PDF, Exports, Backup & WhatsApp Sharing
- [ ] **QA-25** — Generate PDF invoice, receipt, and financial report → verify layout, monospace tabular numbers (`tnum`), logo, totals, and open via `FileProvider` viewer.
- [ ] **QA-26** — Export CSV/Excel file → open in external spreadsheet app.
- [ ] **QA-27** — Create full JSON backup → clear/restore into fresh company → verify all entities restore and queue to Firestore.
- [ ] **QA-28** — Share invoice/reminder to WhatsApp (`com.whatsapp`) and WhatsApp Business (`com.whatsapp.w4b`); verify graceful fallback share sheet if neither is installed.

### 4.5 Helpdesk Support & Attachments
- [ ] **QA-29** — Create support ticket in `:app` → attach valid JPEG/PNG/PDF (`<= 2 MB`) → confirm upload and appearance in `:admin`.
- [ ] **QA-30** — Attempt to attach `> 2 MB` file or `.apk`/`.exe`/`.zip` → confirm client-side **and** server-side rejection.
- [ ] **QA-31** — Add private **internal note** in `:admin` → verify it is **never visible** in `:app`.
- [ ] **QA-32** — Reply from `:admin` → verify real-time notification and message update in `:app`.

### 4.6 Offline Sync, Localization, Theme & Accessibility
- [ ] **QA-33** — Create 5 vouchers in Airplane Mode → force-close & reopen app → verify records persist → restore network → verify outbox drains cleanly to Firestore with no duplicates.
- [ ] **QA-34** — Toggle `LIGHT` / `DARK` / `SYSTEM` themes across both apps → verify contrast and persisted preference.
- [ ] **QA-35** — Switch language to **Urdu (`UR`)** and **Arabic (`AR`)** → verify RTL layout mirroring, back arrows (`AutoMirrored`), and readable text without clipping.
- [ ] **QA-36** — Check tablet/expanded layout and `1.3x` system font scale → verify no overflow, overlap, or `< 48.dp` interactive touch targets.
- [ ] **QA-37** — Verify R8-minified release APK (`isMinifyEnabled = true`) performs login, Firestore sync, Room read/write, serialization, and barcode scanning cleanly.

### 4.7 Security Regression Tests (Post-Remediation)
- [ ] **QA-38** — Unauthenticated client attempting to read `/users/{tenantUid}/...`, `/businessUsers/{username}`, or `support_attachments/...` is **denied** (`PERMISSION_DENIED`).
- [ ] **QA-39** — Tenant A attempting to read/write Tenant B's subcollections or support tickets/attachments is **denied**.
- [ ] **QA-40** — Business tenant attempting to access `adminAccounts`, `adminInvoices`, `platformAdmins`, or `internalNotes` is **denied**.
