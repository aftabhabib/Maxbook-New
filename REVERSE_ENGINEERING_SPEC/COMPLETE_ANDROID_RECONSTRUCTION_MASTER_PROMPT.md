# Complete Android Reconstruction Master Prompt — MAXBOOK Dual-App Suite

> Copy and paste the prompt inside the section below into an engineering brief or agent workflow to reconstruct **both** MAXBOOK Android applications from scratch with exact visual, architectural, database, and business-logic parity. All secrets, keys, and signing credentials are intentionally omitted.

---

## MASTER RECONSTRUCTION PROMPT

You are a Principal Android Architect, Senior Kotlin & Jetpack Compose Engineer, Database Architect, Backend/Firebase Engineer, Security Engineer, and QA Lead. Reconstruct the complete **MAXBOOK Dual-App Suite** as a single multi-module Gradle Android Studio project containing **two independent applications**:

1. **`:app` — MAXBOOK (Business Accounting, POS, Inventory & ERP)**
   - `namespace = "com.example"`
   - `applicationId = "<your.unique.business.id>"` *(Original: `com.nexbook.business.gaxnon`; Clone: `com.maxbook.clone.business`)*
2. **`:admin` — MAXBOOK CONSOLE (SaaS Platform Admin, Subscriptions, Billing & Helpdesk)**
   - `namespace = "com.nexbook.admin"`
   - `applicationId = "<your.unique.admin.id>"` *(Original: `com.nexbook.admin.hubxzk`; Clone: `com.maxbook.clone.admin`)*

**Core rule:** Exact functional and visual fidelity—do not redesign, simplify, drop screens, or insert mock placeholders. Zero AI/LLM/chatbot features exist in either app; do not add any.

### 1. Required Toolchain & Pinned Dependencies
- `rootProject.name = "MAXBOOK"`, `include(":app", ":admin")`
- **AGP** `9.1.1`, **Kotlin** `2.4.21` (with Compose & Serialization plugins), **KSP** `2.3.14`, **Google Services** `4.5.0`, **Secrets Plugin** `2.0.1`
- `compileSdk = 36` (`minorApiLevel = 1`), `targetSdk = 36`, `minSdk = 24`, `JavaVersion.VERSION_11`
- `gradle.properties`: `-Xmx4g`, `parallel=true`, `caching=true`, `configuration-cache=true`, `nonTransitiveRClass=true`, `workers.max=4`, `googleServices.missing.passthrough=true`
- Libraries:
  - Compose BoM `2024.09.00` (Material 3, Icons Core & Extended)
  - Navigation Compose `2.8.9` (`@Serializable` type-safe routes)
  - Lifecycle Runtime/VM/Compose `2.8.7`, Activity Compose `1.10.1`, Core KTX `1.18.0`
  - Room `2.7.0` (`runtime`, `ktx`, `compiler` via KSP)
  - DataStore Preferences `1.1.7`
  - WorkManager KTX `2.10.0`
  - Coroutines `1.10.2` (`core`, `android`, `play-services`), Kotlinx Serialization JSON `1.8.1`
  - Firebase BoM `35.1.0` (`firebase-firestore`, `firebase-auth`, `firebase-storage`, plus `firebase-appcheck-playintegrity` recommended for production)
  - Credential Manager `1.5.0` (`credentials`, `credentials-play-services-auth`) + Google ID `1.1.1`
  - Biometric `1.1.0`, Coil Compose `2.7.0`
  - `:app` only: CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0`, `libphonenumber` `8.13.52`
  - Testing: JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, AndroidX Test Core `1.6.1`, Runner `1.6.2`, Espresso `3.7.0`
- Do **not** include unused libraries (`retrofit`, `okhttp`, `moshi`, `firebase-ai`, `play-services-location`).

### 2. Architecture
- **Pattern:** MVVM + Repository with Clean Architecture layers (`domain/`, `data/`, `ui/`).
- **DI:** Manual lazy DI inside `Application` subclasses (`NexbookApp`, `AdminApp`). No Hilt/Dagger required.
- **State:** Single `ViewModel` per app (`NexbookViewModel`, `AdminViewModel`) exposing immutable `StateFlow` collected via `collectAsStateWithLifecycle()`.
- **Offline-First:** Room SQLite is the UI single source of truth. All mutations commit to Room (atomic transactions for multi-table postings), enqueue an outbox record (`sync_operations` / `admin_sync_outbox`), and sync via `WorkManager` (`15`-min periodic + immediate connected) + live Firestore snapshot listeners.
- **Isolated Demo Mode:** `:app` instantiates a completely separate `nexbook_demo.db` (`DemoConstants.DEMO_USERNAME = "nexbook_demo"`). Demo sessions **never** read/write Firestore or attach listeners.
- **Resilience:** Guard concurrent auth/sync with `Mutex` (`verifyMutex`, `syncMutex`), wrap Firestore calls with bounded `withTimeout`/`withTimeoutOrNull`, classify unreachable errors, and fall back gracefully to cached Room data.

### 3. Exact Design System & Branding
Reproduce every token verbatim (disable Material You dynamic colors):
- **`:app` Brand & Light:** `BrandRed #D91E2A`, `CrimsonAccent #A6121E`, `DeepMaroon #5A0C14`, `DarkMaroon #2B060A`, `ObsidianHeader #160709`, `BrandOrange #F48116`, `SoftWarmWhite #FAF8F8` (bg), `PureWhite #FFFFFF` (surface), `SubtleSurface #F3EFF0`, `PaleRose #FCECEE`, `DarkText #1A1315`, `MutedText #6B6064`, `OutlineToken #E3DADD`.
- **`:app` Dark:** `DarkBackground #130B0C`, `DarkSurface #211516`, `DarkSurfaceVariant #2A1B1D`, `DarkSurfaceHigh #352326`, `DarkTextPrimary #FFFFFF`, `DarkTextSecondary #BDB3B5`, `DarkPrimary #FF525D`, `BrightRed #EF323D`, `WarmOrange #FFA73B`, `DarkOutline #49383B`.
- **Semantic Status:**
  - Success: Light `#15803D / #E8F7EE / #0E4F26` | Dark `#4ADE80 / #123522 / #8CE0AE`
  - Warning: Light `#B45309 / #FEF3C7 / #78350F` | Dark `#FFA73B / #3E2712 / #FCD34D`
  - Error: Light `#B91C1C / #FEE2E2 / #7F1D1D` | Dark `#FF525D / #45161B / #FCA5A5`
  - Info: Light `#1D4ED8 / #DBEAFE / #1E3A8A` | Dark `#60A5FA / #17274D / #93C5FD`
- **`:admin` Brand:** `NexbookRed #D91E2A`, `NexbookRedBright #FF525D`, `NexbookDeepMaroon #5A0C14`, `NexbookCharcoal #14090B`, `NexbookAmber #F48116`; Plan badges: `LITE #1D4ED8/#60A5FA`, `PRO #D91E2A/#FF525D`, `MAX #D97706/#FFB74D`.
- **Bundled Local Fonts (`res/font/`):** `plus_jakarta_sans.ttf` (display/headlines/titles), `inter.ttf` (body/labels), `jetbrains_mono.ttf` (financial figures with `fontFeatureSettings = "tnum"`).
- **Shapes & Spacing:** Corners `6/10/14/20/26.dp`, `ScreenPadding = 16.dp`, `CardPadding = 14.dp`, `SectionSpacing = 14.dp`, `MinTouchTarget = 48.dp`, `enableEdgeToEdge()`, proper `WindowInsets`, `LIGHT`/`DARK`/`SYSTEM` theme persistence, full RTL support (`EN`/`UR`/`AR`) with `AutoMirrored` icons.

### 4. Screens & Navigation
- **`:app` (`34` screens, `46` dialogs/sheets, `33` `@Serializable` routes):** Onboarding/Product Tour, Auth (Username/Email/Password + Google + Demo Mode), App Lock (PIN/Biometric), Dashboard (KPI cards, charts, quick actions, widgets), Companies, Chart of Accounts, Parties (Customers/Suppliers), Warehouses, Items & SKU Generator, Barcode Scanner (CameraX/ML Kit), Multi-line Voucher Editor (Sales, Purchase, Receipt, Payment, Credit/Debit Notes, Journal), POS Terminal (Register, Shift Open/Close/Variance, Cash-In/Out, Held Carts, Checkout), ERP Modules (polymorphic `erpRecords`), Reports (Trial Balance, P&L, Balance Sheet, Party Ledger, Cash Book, Stock Valuation, Aging), PDF/CSV/Excel Export, Backup/Restore (JSON), WhatsApp Templates & Sharing (`com.whatsapp`, `com.whatsapp.w4b`), Team/RBAC, Audit Logs, Subscription Plan View, Support Tickets/Chat/Attachments, Settings (Theme, Language/RTL, Alerts, Security).
- **`:admin` (`13` screens, `18` dialogs/sheets, `12` `@Serializable` routes):** Google Sign-In Gate, Admin Dashboard, Subscription Plans Editor (`LITE`/`PRO`/`MAX` protected from delete), Business Users Management (create/edit/suspend/extend/reset password), Subscription History (immutable), Co-Admins & Invites, SaaS Accounting (Accounts, Journals, Tax Rates, Counterparties, Invoices, Payments), Admin Audit Logs, Support Helpdesk Console (queue, filters, replies, private internal notes, attachments), Settings.

### 5. Local Databases (Room)
- **`:app` (`nexbook_business.db` + `nexbook_demo.db`, `v7`):** `34` entities, `15` DAOs, explicit migrations `1→7`, exported JSON schemas (`2/4/6/7.json`).
- **`:admin` (`nexbook_admin.db`, `v4`):** `18` entities, `14` DAOs, explicit migrations `1→4`, exported JSON schemas (`1/2/4.json`).
- **DataStore:** `nexbook_prefs.preferences_pb` (`:app`) and `nexbook_admin_prefs.preferences_pb` (`:admin`) storing session, theme, locale, salted PIN hash, active company, and alert toggles.

### 6. Firebase Backend Contract
- Instantiate Firestore via explicit database resource `FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))`.
- **Top-level collections:** `subscriptionPlans`, `businessUsers`, `businessEmailIndex`, `tenantDirectory`, `subscriptionHistory` (immutable), `platformAdmins`, `platformAdminInvites`, `adminAccounts`, `adminJournalEntries`, `adminTaxRates`, `adminCounterparties`, `adminInvoices`, `adminPayments`, `adminAuditLogs`, `adminNotifications`, `supportTickets` (+ `messages`, `internalNotes`, `history`).
- **Tenant subcollections (`/users/{userId}/...`):** `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucherLines`, `journalEntries`, `journalLines`, `stockMovements`, `teamMembers`, `auditLogs`, `posRegisters`, `posShifts`, `registerCashMovements`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords`, `supportNotifications`.
- **Cloud Storage:** `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}` (`<= 2 MB`, JPEG/PNG/WEBP/PDF/TXT/CSV allowlist, executable/archive extension blocklist).
- **Timestamps:** `createdAt`/`updatedAt` via `FieldValue.serverTimestamp()`; block mutation of `createdAt` on update; `logoBase64 <= 750,000` chars.

### 7. Mandatory Business Logic Invariants
1. Every posted voucher produces a **balanced double-entry journal** (`sum(debit) == sum(credit)`).
2. Inventory quantities derive deterministically from `openingQty + sum(stockMovements.quantityDelta)`.
3. POS shift closing calculates expected cash = `openingFloat + cashSales + cashIn - cashOut - cashRefunds` and records exact variance.
4. Enforce subscription plan quotas (`maxCompanies`, `maxStaffUsers`, `maxItems`, `maxMonthlyVouchers`, `maxWarehouses`, `maxPosRegisters`, feature flags) across creation flows.
5. Passwords use `PBKDF2WithHmacSHA256` with 16-byte random salt and constant-time `MessageDigest.isEqual` verification (prefer `>= 210,000` iterations for new accounts).
6. Support attachments validate size (`<= 2 MB`), MIME type, and safe extension **both** client-side and server-side.
7. Internal admin ticket notes (`internalNotes`) are strictly inaccessible to business tenants.
8. Low-stock alerts post local notification on channel `nexbook_alerts` (ID `1042`) only when `POST_NOTIFICATIONS` is granted.

### 8. Mandatory Security Hardening (Do Not Copy Known Weaknesses)
Fix these vulnerabilities from the original prototype before launching publicly:
1. **Authenticate every business tenant with Firebase Auth** (e.g., server-minted Custom Auth Token or Firebase Auth Email/Password). Enforce `request.auth != null && (request.auth.uid == tenantUid || isAdmin())` across **all** `/users/{tenantUid}/...` Firestore rules and `support_attachments/...` Storage rules. Do **not** allow unauthenticated `biz_*` regex access or unauthenticated reads on `/businessUsers`.
2. **Replace hardcoded primary admin email** with Firebase Auth custom claims or a protected server-managed allowlist.
3. **Use a clean, dedicated Firebase project** containing only your `:app` and `:admin` package entries and release SHA-1/SHA-256 fingerprints.
4. **Exclude Room SQLite databases** from Android Auto Backup (or set `android:allowBackup="false"`).
5. **Narrow `FileProvider` paths** to dedicated `exports/` and `attachments/` subdirectories.
6. **Enable R8** (`isMinifyEnabled = true`, `isShrinkResources = true`) with keep rules for `@Keep`, `kotlinx.serialization`, `RoomDatabase`, `Credential Manager`, and `ML Kit`.
7. **Initialize Firebase App Check (Play Integrity)** in production.
8. **Zero hardcoded secrets:** Never commit API keys, keystores, passwords, or service accounts to source control.

### 9. Verification & Definition of Done
- Mirror the automated test suite (`>= 77` `:app` JVM/Robolectric tests + `>= 23` `:admin` JVM/Robolectric tests) covering accounting, reports, ERP, Room migrations, auth/plan quotas, SKU/i18n/RTL, PDF generation, support attachment validation, and UI smoke checks.
- Run `./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest` and `./gradlew :app:assembleDebug :admin:assembleDebug` cleanly.
- Run Firebase Emulator security rules tests confirming cross-tenant denial and unauthenticated denial.
- Complete all `40` manual QA checks (offline sync, Demo isolation, CameraX, BiometricPrompt, WhatsApp, PDF/CSV/Backup, Urdu/Arabic RTL, tablet layouts, R8 release APK) on physical Android devices before claiming production readiness.
