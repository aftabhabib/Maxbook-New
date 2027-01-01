# MAXBOOK v2.0 — Complete Master Project Prompt (Dual-App Native Android Suite)

Build the complete **MAXBOOK v2.0** dual-application native Android suite inside a single multi-module Gradle Android Studio project (`rootProject.name = "MAXBOOK"`, `include(":app", ":admin")`). Do **not** redesign, simplify, drop screens, add mock AI/LLM features, or replace real local/cloud logic with placeholders. Zero AI/chatbot features exist in either application.

---

## 1. App Overview & Architecture

### 1.1 Core Purpose & Target Audience
- **`:app` — MAXBOOK (Business Accounting, POS, Inventory & Modular ERP)**
  - **Target Audience:** Small-to-medium businesses, retail shops, wholesalers, distributors, service providers, and multi-branch/multi-company owners.
  - **Core Purpose:** Offline-first multi-company double-entry accounting, 12-type voucher engine, retail Point of Sale (POS) terminal with shifts/cash movements/CameraX+ML Kit barcode scanning/A4-80mm-58mm PDF printing, multi-warehouse inventory (`FIFO` / `WEIGHTED_AVG`), automatic SKU generation, 9 master data catalogs, 21 real-time financial & operational reports, customizable dashboard widgets, WhatsApp statement templates, PDF/CSV exports, JSON backup/restore, bidirectional Support Desk, isolated offline Demo Sandbox (`nexbook_demo.db`), and the MAXBOOK 2.0 Modular ERP Suite (branches, cost centers, budgets, fixed assets, loans, FX, recurring entries, CRM leads, requisitions, RFQ quotes, BOM, production orders, projects, timesheets, HR/leave/payroll, workflow rules, approvals, BI analytics).
- **`:admin` — MAXBOOK CONSOLE (SaaS Platform Governance, Billing & Helpdesk)**
  - **Target Audience:** Platform owner (Primary Admin) and email-verified invited Co-Admins.
  - **Core Purpose:** Provision and govern business tenants (`biz_<16-hex>`), design unlimited custom subscription plans (`LITE`, `PRO`, `MAX`, and custom plans) with live card preview and ERP entitlement toggles, track immutable subscription history, manage internal double-entry SaaS accounting/invoicing/payments/tax rates/counterparties, export PDF/CSV/Excel reports, audit platform actions, and triage support tickets with admin-only internal notes.

### 1.2 Application Identifiers & Platform Metadata
- **`:app`:** `applicationId = "com.maxbook.clone.business"` *(replace with unique production ID; original: `com.nexbook.business.gaxnon`)*, `namespace = "com.example"`, `Application` = `com.example.NexbookApp`, `MainActivity` = `com.example.MainActivity`, `versionCode = 2`, `versionName = "2.0"`, `FileProvider` authority = `${applicationId}.fileprovider` (`@xml/file_paths`), `android:supportsRtl="true"`.
- **`:admin`:** `applicationId = "com.maxbook.clone.admin"` *(replace with unique production ID; original: `com.nexbook.admin.hubxzk`)*, `namespace = "com.nexbook.admin"`, `Application` = `com.nexbook.admin.AdminApp`, `MainActivity` = `com.nexbook.admin.AdminMainActivity`, `versionCode = 2`, `versionName = "2.0"`, `FileProvider` authority = `${applicationId}.fileprovider` (`@xml/admin_file_paths`), `android:supportsRtl="true"`.
- **SDK & Runtime:** `minSdk = 24` (Android 7.0), `targetSdk = 36`, `compileSdk = 36 (minorApiLevel = 1)`, `JavaVersion.VERSION_11`, `enableEdgeToEdge()`, `windowSoftInputMode="adjustResize"`.
- **Localization:** 12 in-app languages (`EN`, `UR`, `AR`, `HI`, `ES`, `FR`, `PT`, `DE`, `TR`, `ID`, `BN`, `ZH`) with dynamic RTL layout mirroring for `UR` and `AR`, plus localized `app_name` packs (`values`, `values-ar`, `values-bn`, `values-hi`, `values-ur`, `values-zh`).

### 1.3 Architecture Pattern
- **UI Framework:** Kotlin `2.4.21` + Jetpack Compose (Material 3, BoM `2024.09.00`). No XML layouts.
- **Layering:** Pragmatic **MVVM + Repository** following Clean Architecture separation (`domain/`, `data/`, `ui/`).
- **Dependency Injection:** Manual lazy DI container inside `NexbookApp` and `AdminApp` (no Hilt/Dagger overhead).
  - `:app` isolates live instances (`database`, `syncManager`, `supportSync`, `repository`, `supportRepository`) from Demo Sandbox instances (`demoDatabase`, `demoSyncManager`, `demoSupportSync`, `demoRepository`, `demoSupportRepository`).
- **State Management:** Unidirectional Data Flow — one `ViewModel` per app (`NexbookViewModel`, `AdminViewModel`) exposing immutable `StateFlow` consumed via `collectAsStateWithLifecycle()`.
- **Navigation:** Jetpack Navigation Compose (`2.8.9`) with `@Serializable` type-safe route keys (`33` routes in `:app`, `12` routes in `:admin`).
- **Offline-First Sync:** Room SQLite is the single UI source of truth. Mutations commit atomically to Room, enqueue an outbound operation (`sync_operations` / `admin_sync_outbox`), and synchronize via WorkManager (`15`-minute periodic + immediate connected) and live Firestore snapshot listeners.
- **Concurrency & Resilience:** Coroutines + `Flow`, `Mutex` (`verifyMutex`, `syncMutex`) to serialize auth/sync, bounded `withTimeout` / `withTimeoutOrNull` (10 s default on auth lookups), unreachable error classification (`UNAVAILABLE`, `DEADLINE_EXCEEDED`, `NOT_FOUND`, `FAILED_PRECONDITION`), and offline Room cache fallbacks.
- **Gradle Configuration (`gradle.properties`):** `-Xmx4g`, `org.gradle.parallel=true`, `org.gradle.caching=true`, `org.gradle.configuration-cache=true`, `org.gradle.workers.max=4`, `android.nonTransitiveRClass=true`, `kotlin.compiler.execution.strategy=in-process`, `googleServices.missing.passthrough=true`.

### 1.4 Required Pinned Dependencies (`gradle/libs.versions.toml`)
- **Plugins:** AGP `9.1.1`, Kotlin `2.4.21` (`kotlin-compose`, `kotlin-serialization`), KSP `2.3.14`, Google Services `4.5.0`, Secrets Gradle Plugin `2.0.1`.
- **AndroidX & UI:** `core-ktx:1.18.0`, `activity-compose:1.10.1`, `lifecycle-runtime-ktx / viewmodel-compose / runtime-compose:2.8.7`, `compose-bom:2024.09.00` (`ui`, `ui-graphics`, `ui-tooling-preview`, `material3`, `material-icons-core`, `material-icons-extended`), `navigation-compose:2.8.9`.
- **Persistence & Background:** `room-runtime / room-ktx / room-compiler:2.7.0` (KSP), `datastore-preferences:1.1.7`, `work-runtime-ktx:2.10.0`.
- **Coroutines & Serialization:** `kotlinx-coroutines-core / android / play-services:1.10.2`, `kotlinx-serialization-json:1.8.1`.
- **Firebase & Identity:** `firebase-bom:35.1.0` (`firebase-firestore`, `firebase-auth`, `firebase-storage`; add Play Integrity App Check for production), `credentials:1.5.0`, `credentials-play-services-auth:1.5.0`, `googleid:1.1.1`.
- **Media, Security & Hardware:** `biometric:1.1.0`, `coil-compose:2.7.0`; **`:app` only:** `camera-core / camera2 / lifecycle / view:1.5.0`, `mlkit:barcode-scanning:17.3.0`, `libphonenumber:8.13.52`.
- **Testing:** `junit:4.13.2`, `robolectric:4.16.1`, `kotlinx-coroutines-test:1.10.2`, `androidx.test:core:1.6.1`, `runner:1.6.2`, `ext:junit:1.3.0`, `espresso-core:3.7.0`.
- **Do NOT include unused libraries** (`retrofit`, `okhttp`, `moshi`, `firebase-ai`, `play-services-location`).

---

## 2. UI/UX Theme & Design System

Disable Material You dynamic colors so the signature MAXBOOK red/maroon/obsidian identity is preserved verbatim across all Android versions. Persist `ThemeMode` (`LIGHT`, `DARK`, `SYSTEM`) in DataStore.

### 2.1 Color Palette (HEX)

#### `:app` — MAXBOOK (`NexbookLightColorScheme` / `NexbookDarkColorScheme`)
| Role | Light Mode | Dark Mode |
| --- | --- | --- |
| `primary` | `#D91E2A` (`BrandRed`) | `#FF525D` (`DarkPrimary`) |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` |
| `primaryContainer` | `#FCECEE` (`PaleRose`) | `#4E171D` |
| `onPrimaryContainer` | `#5A0C14` (`DeepMaroon`) | `#FFDADF` |
| `secondary` | `#F48116` (`BrandOrange`) | `#FFA73B` (`WarmOrange`) |
| `onSecondary` | `#FFFFFF` | `#3D1C00` |
| `secondaryContainer` | `#FFF0DB` | `#4A2B0A` |
| `onSecondaryContainer` | `#5C2C00` | `#FFE4BE` |
| `tertiary` | `#5A0C14` (`DeepMaroon`) | `#EF323D` (`BrightRed`) |
| `onTertiary` | `#FFFFFF` | `#FFFFFF` |
| `background` | `#FAF8F8` (`SoftWarmWhite`) | `#130B0C` (`DarkBackground`) |
| `onBackground` | `#1A1315` (`DarkText`) | `#FFFFFF` (`DarkTextPrimary`) |
| `surface` | `#FFFFFF` (`PureWhite`) | `#211516` (`DarkSurface`) |
| `onSurface` | `#1A1315` | `#FFFFFF` |
| `surfaceVariant` | `#F3EFF0` (`SubtleSurface`) | `#2A1B1D` (`DarkSurfaceVariant`) |
| `onSurfaceVariant` | `#6B6064` (`MutedText`) | `#BDB3B5` (`DarkTextSecondary`) |
| `surfaceContainerLowest` | `#FFFFFF` | `#130B0C` |
| `surfaceContainerLow` | `#FAF8F8` | `#211516` |
| `surfaceContainer` | `#F3EFF0` | `#2A1B1D` |
| `surfaceContainerHigh` | `#EDE6E8` | `#352326` (`DarkSurfaceHigh`) |
| `surfaceContainerHighest` | `#E6DDE0` | `#422C30` |
| `outline` | `#E3DADD` (`OutlineToken`) | `#49383B` (`DarkOutline`) |
| `outlineVariant` | `#EDE6E8` | `#352326` |
| `error` | `#B91C1C` (`ErrorCrimson`) | `#F87171` |
| `onError` | `#FFFFFF` | `#2B060A` (`DarkMaroon`) |
| `errorContainer` | `#FEE2E2` | `#45161B` |
| `onErrorContainer` | `#7F1D1D` | `#FCA5A5` |

#### `:app` Semantic & Hero Tokens (`LocalNexbookColors`)
| Token | Light | Dark |
| --- | --- | --- |
| `success` / `Container` / `OnContainer` | `#15803D` / `#E8F7EE` / `#0E4F26` | `#4ADE80` / `#123522` / `#8CE0AE` |
| `warning` / `Container` / `OnContainer` | `#B45309` / `#FEF3C7` / `#78350F` | `#FFA73B` / `#3E2712` / `#FCD34D` |
| `error` / `Container` / `OnContainer` | `#B91C1C` / `#FEE2E2` / `#7F1D1D` | `#FF525D` / `#45161B` / `#FCA5A5` |
| `info` / `Container` / `OnContainer` | `#1D4ED8` / `#DBEAFE` / `#1E3A8A` | `#60A5FA` / `#17274D` / `#93C5FD` |
| `heroStart` / `heroMid` / `heroEnd` / `heroAccent` | `#2B060A` / `#5A0C14` / `#A6121E` / `#D91E2A` | `#1D0609` / `#4A0A12` / `#8C101C` / `#FF525D` |
| `headerBg` | `#160709` (94% alpha) | `#140709` (90% alpha) |
| `glassSurface` / `glassBorder` | `#FFFFFF` (13% / 24% alpha) | `#FFFFFF` (10% / 20% alpha) |
| `floatingNavBg` | `#FFFFFF` (96% alpha) | `#211516` (95% alpha) |
| `tableHeaderBg` | `#5A0C14` | `#3B1218` |
| `chartIncome` / `chartExpense` | `#15803D` / `#D91E2A` | `#4ADE80` / `#FF525D` |

#### `:admin` — MAXBOOK CONSOLE (`AdminLightScheme` / `AdminDarkScheme`)
| Role | Light Mode | Dark Mode |
| --- | --- | --- |
| `primary` / `onPrimary` | `#D91E2A` / `#FFFFFF` | `#FF525D` / `#FFFFFF` |
| `primaryContainer` / `onPrimaryContainer` | `#FCECEE` / `#5A0C14` | `#4E171D` / `#FFDADF` |
| `secondary` / `onSecondary` | `#14090B` / `#FFFFFF` | `#E4DCDD` / `#1E1315` |
| `secondaryContainer` / `onSecondaryContainer` | `#EDE7E9` / `#1A1315` | `#332326` / `#F4ECEE` |
| `tertiary` / `onTertiary` | `#F48116` / `#FFFFFF` | `#FFA73B` / `#3D1C00` |
| `tertiaryContainer` / `onTertiaryContainer` | `#FFF0DB` / `#5C2C00` | `#4A2B0A` / `#FFE4BE` |
| `background` / `onBackground` | `#FAF8F8` / `#1A1315` | `#120B0C` / `#FFFFFF` |
| `surface` / `onSurface` | `#FFFFFF` / `#1A1315` | `#1E1315` / `#FFFFFF` |
| `surfaceVariant` / `onSurfaceVariant` | `#F3EFF0` / `#65595D` | `#291A1C` / `#C2B7B9` |
| `surfaceContainerLowest` / `Low` / `Base` / `High` / `Highest` | `#FFFFFF` / `#FAF8F8` / `#F3EFF0` / `#EDE6E8` / `#E6DDE0` | `#120B0C` / `#1E1315` / `#291A1C` / `#342225` / `#412B2F` |
| `outline` / `outlineVariant` | `#E3DADD` / `#EDE6E8` | `#48363A` / `#342225` |
| `error` / `onError` / `errorContainer` / `onErrorContainer` | `#B91C1C` / `#FFFFFF` / `#FEE2E2` / `#7F1D1D` | `#F87171` / `#2D060A` / `#45161B` / `#FCA5A5` |
| `heroStart` / `heroEnd` / `cardBorder` | `#1A070A` / `#5A0C14` / `#E3DADD` | `#13080A` / `#420A10` / `#453336` |
| **Plan Badges:** `LITE` / `PRO` / `MAX` | `#1D4ED8` / `#D91E2A` / `#D97706` | `#60A5FA` / `#FF525D` / `#FFB74D` |
| **Semantic Status:** `success` / `warning` / `danger` / `info` | `#15803D` (`#E8F7EE`) / `#B45309` (`#FEF3C7`) / `#B91C1C` (`#FEE2E2`) / `#1D4ED8` (`#DBEAFE`) | `#4ADE80` (`#123522`) / `#FBBF24` (`#3E2712`) / `#F87171` (`#45161B`) / `#60A5FA` (`#17274D`) |

#### Product Tour Dedicated Dark Palette (`ProductTourPalette`)
- `PrimaryRed = #F20D24`, `SecondaryRed = #FF3045`, `Background = #100708`, `Surface = #211416`, `ElevatedSurface = #321C20`, `PrimaryText = #FFFFFF`, `SecondaryText = #D6C9CC`, `Border = #55353A`, `Success = #20C997`.

### 2.2 Typography & Bundled Local Fonts (`res/font/`)
Bundle `.ttf` fonts locally (never use downloadable fonts):
- `PlusJakartaFamily` (`plus_jakarta_sans.ttf`): Medium, SemiBold, Bold (Display, Headlines, Titles).
- `InterFamily` (`inter.ttf`): Normal, Medium, SemiBold (Body, Labels, UI controls).
- `JetBrainsMonoFamily` (`jetbrains_mono.ttf`): Normal, Medium, Bold (Financial figures via `MonoFinancialStyle` with `fontFeatureSettings = "tnum"`, voucher/account codes, admin `labelSmall`).

| Text Style | `:app` (`NexbookTypography`) | `:admin` (`AdminTypography`) |
| --- | --- | --- |
| `displaySmall` | Plus Jakarta Sans, Bold, `30.sp / 36.sp`, tracking `-0.5.sp` | — |
| `headlineMedium` | Plus Jakarta Sans, Bold, `24.sp / 30.sp`, tracking `-0.25.sp` | Plus Jakarta Sans, Bold, `24.sp / 30.sp` |
| `headlineSmall` | Plus Jakarta Sans, SemiBold, `20.sp / 26.sp`, tracking `-0.15.sp` | Plus Jakarta Sans, Bold, `20.sp / 26.sp` |
| `titleLarge` | Plus Jakarta Sans, SemiBold, `18.sp / 24.sp` | Plus Jakarta Sans, Bold, `18.sp / 24.sp` |
| `titleMedium` | Inter, SemiBold, `16.sp / 22.sp` | Plus Jakarta Sans, SemiBold, `16.sp / 22.sp` |
| `titleSmall` | Inter, SemiBold, `14.sp / 20.sp` | Inter, SemiBold, `14.sp / 20.sp` |
| `bodyLarge` | Inter, Normal, `15.sp / 22.sp` | Inter, Normal, `15.sp / 22.sp` |
| `bodyMedium` | Inter, Normal, `14.sp / 20.sp` | Inter, Normal, `14.sp / 20.sp` |
| `bodySmall` | Inter, Normal, `12.sp / 16.sp` | Inter, Normal, `12.sp / 16.sp` |
| `labelLarge` | Inter, SemiBold, `13.sp / 18.sp` | Inter, SemiBold, `14.sp / 20.sp` |
| `labelMedium` | Inter, Medium, `12.sp / 16.sp` | Inter, Medium, `12.sp / 16.sp` |
| `labelSmall` | Inter, Medium, `11.sp / 14.sp` | **JetBrains Mono**, Medium, `11.sp / 15.sp` |

### 2.3 Component Styling, Spacing & Button States
- **Shapes (`NexbookShapes` / `AdminShapes`):** `extraSmall = 6.dp`, `small = 10.dp`, `medium = 14.dp`, `large = 20.dp`, `extraLarge = 26.dp`. Pills use `RoundedCornerShape(50)`. Auth logo box uses `24.dp`, Auth text fields/buttons use `14.dp`, Tour hero card uses `22.dp`, Tour feature cards use `20.dp`.
- **Spacing Grid (`NexbookDimens`):** `ScreenPadding = 16.dp`, `CardPadding = 14.dp`, `SectionSpacing = 14.dp`, `MinTouchTarget = 48.dp` on **all** interactive elements (including chips, icon buttons, steppers, and tour dots).
- **Elevation & Borders:** Flat-elevated M3 cards with `1.dp` hairline border (`sem.cardBorder`). Auth hero card uses `shadowElevation = 8.dp` (`:app`) / `12.dp` (`:admin`). Tour cards animate elevation (`2.dp` -> `8.dp`), border (`1.dp` -> `1.3.dp`), and press scale (`0.98f` card, `0.97f` primary pill button).
- **Standard Button States:**
  - **Filled (`Button`):** Primary `#D91E2A` / `#FF525D` fill, `#FFFFFF` text/icon, `52.dp` height on primary auth CTAs, `14.dp` radius (`50%` pill on Tour CTA with gradient `#FF3045 -> #F20D24` and `56.dp` min height). Shows inline `20.dp` `CircularProgressIndicator` + busy label during async calls.
  - **Tonal (`FilledTonalButton`):** Used for secondary prominent CTA (e.g., `"Explore Interactive Demo (MAXBOOK DEMO)"`, `50.dp` height, `14.dp` radius).
  - **Outlined (`OutlinedButton`):** `1.dp` outline border, transparent surface, used for Google Sign-In (`50.dp` height) and secondary actions (`Sign Out`, `Cancel`).
  - **Text (`TextButton`):** Minimum `48.dp` height, used for `"Forgot Password / Recover Account"`, `"Explore Later"`, dialog dismissals.
  - **Disabled:** Uses M3 disabled container/content tokens while keeping `!anyBusy` guards so rapid double-taps cannot submit duplicate auth/mutation requests.
- **Adaptive Breakpoints:** Mobile-first `widthIn(max = 520.dp)` for auth/gates, `widthIn(max = 580.dp)` compact / `1040.dp` wide (`>= 720.dp`) two-column layout on Product Tour, and floating translucent bottom nav bar transitioning gracefully on tablets.

---

## 3. Onboarding Flow

### 3.1 Splash / Welcome Screen & Routing Logic

#### `:app` — `BusinessAnimatedSplashOverlay` (`MainActivity.kt`)
- **Visual Layout:** Full-screen `Box` with vertical gradient (`sem.heroStart -> sem.heroEnd`) displaying centered `R.drawable.splash_screen` (`ContentScale.Fit`, `height = 210.dp`, `widthIn(max = 300.dp)`, `padding = 32.dp`).
- **Animation:** Scale `0.84f -> 1.0f` (`500 ms`, `FastOutSlowInEasing`) + Alpha `0f -> 1f` (`360 ms`, `FastOutSlowInEasing`), auto-dismissed after **`850 ms`** with `fadeOut(tween(320))`.
- **Routing Logic (evaluated reactively from DataStore `sessionFlow`):**
  1. `activeSession == null` -> Route to **`AuthScreen`** (with Login, Google Sign-In, Account Recovery, and Interactive Demo).
  2. `activeSession.isSuspended || activeSession.isExpired` -> Route to **`BlockedBusinessGate`** (displays block icon, `"Business Account Suspended"` or `"Subscription Plan Expired"`, `"Check Status"` refresh button, and `"Sign Out"` button).
  3. Active valid session -> Launch **`NexbookAppShell`** scoped via `key(activeSession.tenantUid)`. If `isDemo` (`nexbook_demo`), seed `nexbook_demo.db` via `DemoDataSeeder.seedIfEmpty(...)` with zero cloud calls; else call `refreshSession` + `startSessionWatchers`. Handles deep-link ticket notification extra (`SupportLocalNotifier.EXTRA_TICKET_ID`).

#### `:admin` — `AdminAnimatedSplashOverlay` (`AdminMainActivity.kt`)
- **Visual Layout:** Full-screen vertical gradient (`sem.heroStart -> sem.heroEnd`) with `R.drawable.splash_screen` (`height = 190.dp`, `widthIn(max = 280.dp)`), frosted pill badge `"MAXBOOK CONSOLE"`, and subtitle `"Platform Governance, Billing & Subscriptions"` (`#E7DADB`).
- **Animation:** Scale `0.84f -> 1.0f` (`520 ms`) + Alpha `0f -> 1f` (`380 ms`), auto-dismissed after **`950 ms`** with `fadeOut(tween(320))`.
- **Routing Logic:**
  1. `Firebase.auth.currentUser == null` -> Route to **`AdminAuthScreen`** (attempts One-Tap auto sign-in unless suppressed after a denial/cancel).
  2. User signed in, `verifiedAdminUid != activeUser.uid` -> Loading gate `"Verifying platform administrator privileges..."` + `"Cancel"` button while running `syncManager.verifyAndRegisterAdmin(active)`. On failure: sets `accessDeniedMsg`, suppresses One-Tap, and signs out.
  3. Verified admin -> Route to **`AdminAppShell`** scoped via `key(activeUser.uid)`.

### 3.2 Product Tour (`ProductTourScreen.kt`)
- **Design:** Obsidian dark canvas (`#100708`) with top-right crimson radial glow (`#F20D24`, 24% alpha), bottom-left subtle glow (`#FF3045`, 14% alpha), and two flowing cubic-Bezier red ribbon curves.
- **Header:** Circular Back button (`48.dp`, `tour_back`), center `NexbookCompactBrandBadge(28.dp)` + `"MAXBOOK"` + subtitle `"Next-generation business software."`, and right pill `"Skip"` button (`48.dp` min height, `tour_skip_button`, triggers `onFinishTour`).
- **Hero Header:** Two-tone headline `"Product\n"` (white) + `"Tour"` (`#F20D24`, `36.sp / 40.sp ExtraBold`), subtitle `"Discover powerful features to grow your business."` (`15.sp / 22.sp`).
- **Interactive Showcase:** `HorizontalPager` with **EXACTLY 4 slides** (`ProductTourFeature`), floating sparkline art (`-3f..3f` infinite reverse tween `2600 ms`), mini 3-bar progress graphic, `"Live ERP"` green pill badge, and clickable list of all 4 `FeatureCard` items synchronized with the pager. Responsive 2-column layout when `maxWidth >= 720.dp`.
- **Exact 4 Slides:**
  1. **Badge `01` | Pill: `Multi-Entity ERP` | Icon: `Icons.Filled.Business`**
     - **Headline:** `Multi-Company Books`
     - **Body:** `Run separate businesses with independent Charts of Accounts, currencies, warehouses, and POS registers.`
     - **Preview Card:** `Active Books & Warehouses` — `Isolated • Multi-Currency`
     - **Mini Bars:** `0.85`, `0.55`, `0.72`
  2. **Badge `02` | Pill: `Auto-Balanced Ledger` | Icon: `Icons.AutoMirrored.Filled.ReceiptLong`**
     - **Headline:** `Double-Entry Vouchers`
     - **Body:** `Create Sales, Purchases, Receipts, Payments, Transfers, Journals, Quotations, and Stock Adjustments — balanced automatically.`
     - **Preview Card:** `Trial Balance Precision` — `Dr = Cr Verified`
     - **Mini Bars:** `0.75`, `0.75`, `0.90`
  3. **Badge `03` | Pill: `Fast Retail Checkout` | Icon: `Icons.Filled.PointOfSale`**
     - **Headline:** `Point of Sale Terminal`
     - **Body:** `Open shifts, scan barcodes with CameraX + ML Kit, split tenders across Cash/Card/Bank/Credit, and print A4/80mm/58mm receipts.`
     - **Preview Card:** `Barcode + Split Tenders` — `A4 • 80mm • 58mm`
     - **Mini Bars:** `0.95`, `0.68`, `0.82`
  4. **Badge `04` | Pill: `21 Live Statements` | Icon: `Icons.Filled.Assessment`**
     - **Headline:** `Reports, PDFs & WhatsApp`
     - **Body:** `Inspect 21 real-time financial and stock reports, export branded PDFs, and share customized WhatsApp summaries.`
     - **Preview Card:** `Export & Statement Share` — `Branded PDF + Templates`
     - **Mini Bars:** `0.65`, `0.88`, `0.96`
- **Pagination Indicators (`TourProgressIndicator`):** 4 animated pill dots (`8.dp` inactive `#55353A` -> `28.dp` active `#F20D24`, `220 ms` tween). Each dot has `minWidth = 36.dp, minHeight = 48.dp` touch target and jumps directly to that slide on tap.
- **CTA Behaviors:**
  - **`Skip` (Header pill):** Immediately calls `onFinishTour` and marks tour complete.
  - **`Complete Tour` (Primary gradient pill, `56.dp` min height, `CheckCircle` + `ArrowForward` icons, `finish_tour_button`):** Completes tour, persists completion flag, and navigates to the app shell / home.
  - **`Explore Later` (Divider-flanked `TextButton`, `48.dp` min height, `explore_later_button`):** Dismisses tour without blocking access (`onExploreLater`).
  - **Tapping a `FeatureCard` or Hero Preview:** Animates pager to that slide and calls `onOpenFeature(feature)` to jump into that module.

---

## 4. Complete Screen-by-Screen Breakdown

### 4.1 `:app` — MAXBOOK (`36` Screens/Overlays, `33` `@Serializable` Routes, `46` Dialogs/Sheets)
Primary bottom navigation bar (floating translucent `floatingNavBg`) exposes **5 root tabs**: `Home`, `Vouchers`, `Reports`, `Hub`, `More`. All secondary screens show a top bar with `AutoMirrored` Back arrow and pop back to the previous route.

1. **`BusinessAnimatedSplashOverlay`** — No nav bars; animated logo overlay; auto-dismisses after 850 ms.
2. **`BlockedBusinessGate`** — No nav bars; error icon, suspension/expiry notice, `Check Status` & `Sign Out` actions.
3. **`AuthScreen`** — No nav bars; gradient hero, dark brand card (`#1A0608`), pill `"BUSINESS ACCOUNTING • POS • LEDGERS"`, `"MAXBOOK Business"` card with Username/Email & Password fields, visibility toggle, `"Forgot Password / Recover Account"` dialog trigger, `"Sign In to MAXBOOK"`, `"OR"` divider, `"Continue with Google"`, `"Explore Interactive Demo (MAXBOOK DEMO)"`, and two feature bullets. Busy spinner states lock all buttons during auth; inline `errorContainer` banner displays errors.
4. **`CompanySetupScreen` (`CompanySetup`)** — Onboarding wizard; company name, currency (10 currencies), country/dial code picker, phone, fiscal year dates, address, optional logo (`<= 750 KB` base64). Validation inline error banner; saving spinner.
5. **`HomeDashboardScreen` (`Home` tab)** — Sticky translucent obsidian header, sync/demo status banner, notification bell sheet, customizable KPI widget grid, quick actions grid + `"All Actions"` sheet, income/expense chart. Empty CTA if no vouchers yet.
6. **`VouchersScreen` (`Vouchers` tab)** — Top search/filter chips for all 12 voucher types (`SALES_INVOICE`, `SALES_RETURN`, `PURCHASE_INVOICE`, `PURCHASE_RETURN`, `RECEIPT`, `PAYMENT`, `JOURNAL`, `CONTRA`, `QUOTATION`, `DELIVERY_NOTE`, `STOCK_ADJUSTMENT`, `STOCK_TRANSFER`), list cards with status badges (`DRAFT`/`POSTED`/`REVERSED`), FAB to open editor. Empty state prompt.
7. **`ReportsHubScreen` (`Reports` tab)** — Catalog of 21 real-time financial, party, inventory, tax, and POS reports. Empty-safe.
8. **`HubScreen` (`Hub` tab)** — Unified directory tabs for Parties, Inventory, Accounts, Warehouses, and 9 Master Data catalogs. Tabbed empty states.
9. **`MoreScreen` (`More` tab)** — Module launcher (POS, ERP Hub, Companies, Team & Roles, WhatsApp Templates, Import/Export, Backup/Restore, Audit History, Security, Preferences, Support Tickets, Product Tour, Help & About), account summary card, offline/demo badges, Sign Out.
10. **`VoucherEditorScreen` (`VoucherEditor`)** — Multi-line editor with party/warehouse/account pickers, line items (`VoucherLineEditorDialog`), tax/discount/shipping, payment splits, Save Draft / Post buttons. Blocks editing posted/reversed vouchers in place; inline validation error text.
11. **`VoucherDetailScreen` (`VoucherDetail`)** — Read-only summary, posted journal debit/credit legs, stock movements, Reverse Voucher action, PDF preview/share, WhatsApp share. Not-found guard.
12. **`ReportDetailScreen` (`ReportDetail`)** — Date-range picker, filter chips, monospace tabular (`tnum`) table with maroon header, PDF/CSV export and WhatsApp share. Empty dataset card.
13. **`PartiesListScreen` (`PartiesList`)** — Customer/Supplier/Dual directory with search, filter chips, add/edit `PartyEditorDialog`. Empty state.
14. **`PartyDetailScreen` (`PartyDetail`)** — Running ledger balance, transaction list, statement PDF/WhatsApp share (`PartyWhatsAppTemplateDialog`). Empty transactions card.
15. **`InventoryScreen` (`InventoryHome`)** — Goods/services catalog, warehouse stock balances, valuation (`FIFO`/`WEIGHTED_AVG`), reorder badges, auto SKU generator (`ItemEditorDialog`). Empty catalog card.
16. **`AccountsScreen` (`AccountsList`)** — Chart of Accounts grouped by `ASSET`, `LIABILITY`, `EQUITY`, `INCOME`, `EXPENSE`; blocks deletion of system accounts (`AccountEditorDialog`).
17. **`PosTerminalScreen` (`PosTerminal`)** — Fast checkout item grid, cart panel, CameraX + ML Kit barcode scanner dialog (`PosBarcodeScannerDialog`), hold/recall suspended carts, split tender checkout (`PosSplitCheckoutDialog`), receipts & returns sheet (`PosReceiptsAndReturnsSheet`). Gated by plan `posEnabled` entitlement.
18. **`PosRegistersScreen` (`PosRegisters`)** — Register CRUD, open/close shift with opening float & counted cash variance highlight, cash-in/cash-out movements.
19. **`WhatsAppTemplatesScreen` (`WhatsAppTemplates`)** — Create/edit/preview customizable WhatsApp statement & invoice message templates. Shows plan entitlement hint when restricted.
20. **`CompaniesListScreen` (`CompaniesList`)** — Switch active company, create/edit/archive companies with active badge and plan quota check.
21. **`TeamAndRolesScreen` (`TeamAndRoles`)** — Staff member list and RBAC role assignment (`OWNER`..`VIEWER`) with plan quota enforcement.
22. **`DocumentsAndImportExportScreen` (`DocumentsAndImportExport`)** — CSV import/export and document center with validation error summaries.
23. **`BackupAndRestoreScreen` (`BackupAndRestore`)** — Full JSON backup creation and SHA-256 validated atomic restore with progress/result banner.
24. **`AuditHistoryScreen` (`AuditHistory`)** — Chronological immutable audit log timeline. Empty card.
25. **`SecuritySettingsScreen` (`SecuritySettings`)** — App PIN setup/confirm/clear, biometric unlock toggle, lock timeout selector. Inline error messages.
26. **`PreferencesSettingsScreen` (`PreferencesSettings`)** — Theme (`Light`/`Dark`/`System`), 12-language picker (`LanguagePickerDialog` with instant RTL apply), low-stock & support notification toggles.
27. **`HelpAndAboutScreen` (`HelpAndAbout`)** — App version `2.0`, restart Product Tour button, open Support Tickets link.
28. **`ProductTourScreen` (`ProductTour`)** — Detailed in Section 3.2.
29. **`SupportTicketsScreen` (`SupportTickets`)** — Ticket list, unread badges, status filter chips, offline banner, create ticket FAB (`CreateSupportTicketDialog`). Empty state.
30. **`SupportTicketDetailScreen` (`SupportTicketDetail`)** — Bidirectional chat thread, attachment picker/upload progress/retry, image preview dialog (`SupportImagePreviewDialog`), metadata & history sheet (`TicketMetadataAndHistorySheet`).
31. **`ErpModulesHubScreen` (`ErpModulesHub`)** — MAXBOOK 2.0 ERP module launcher with locked/entitled plan badges.
32. **`CompanyProfileConfigScreen` (`CompanyProfileConfig`)** — Industry profile templates & ERP module activation config persisted to `erp_records`.
33. **`ErpFinanceWorkspaceScreen` (`ErpFinance`)** — Tabs for Branches, Cost Centers, Budgets, Fixed Assets, Loans, FX Rates, Recurring entries.
34. **`ErpSalesProcurementScreen` (`ErpSalesProcurement`)** — Tabs for CRM Leads, Purchase Requisitions, RFQ Quotes.
35. **`ErpOperationsScreen` (`ErpOperations`)** — Tabs for BOM, Production Orders, Projects, Timesheets, Employees, Leave, Payroll.
36. **`ErpAutomationBiScreen` (`ErpAutomationBi`)** — Tabs for Workflow Rules, Approvals, and BI Analytics dashboards.

**`:app` Dialogs & Bottom Sheets (`46`):** `PartyEditorDialog`, `ItemEditorDialog`, `AccountEditorDialog`, `WarehouseEditorDialog`, `MasterDetailDialog`, `PartyGroupEditorDialog`, `ItemCategoryEditorDialog`, `UnitOfMeasureEditorDialog`, `BrandEditorDialog`, `TaxRateEditorDialog`, `PriceListEditorDialog`, `PaymentModeEditorDialog`, `VoucherSeriesEditorDialog`, `RegionalLocationEditorDialog`, `NotificationsModalSheet`, `QuickActionsAllSheet`, `PartyWhatsAppTemplateDialog`, `PosBarcodeScannerDialog`, `PosSplitCheckoutDialog`, `PosReceiptsAndReturnsSheet`, `SupportImagePreviewDialog`, `CreateSupportTicketDialog`, `TicketMetadataAndHistorySheet`, `VoucherLineEditorDialog`, `NewApprovalRequestDialog`, `NewWorkflowRuleDialog`, `AddBranchOrCostCenterDialog`, `AddBudgetDialog`, `AddFixedAssetDialog`, `AddLoanOrFxDialog`, `AddBomDialog`, `AddProjectDialog`, `AddEmployeeDialog`, `AddTimesheetDialog`, `AddLeaveDialog`, `AddLeadDialog`, `AddRequisitionDialog`, `AddRfqDialog`, `LanguagePickerDialog`, `AccountRecoveryDialog`, `CountryPickerModalDialog`, `NexbookDatePickerDialog`, `NexbookConfirmDeleteDialog`, `NexbookDialogSectionTitle`, `NexbookFormDialog`, `PdfPreviewDialog`.

### 4.2 `:admin` — MAXBOOK CONSOLE (`14` Screens/Overlays, `12` `@Serializable` Routes, `18` Dialogs/Sheets)
1. **`AdminAnimatedSplashOverlay`** — Animated console splash overlay (950 ms).
2. **`AdminAuthScreen`** — Gradient hero, dark header card with `maxbook_icon_mark`, pill `"AUTHORIZED PLATFORM OPERATORS ONLY"`, 3 feature rows, error banner, `"Continue with Google"` button (`admin_google_sign_in_button`), security footer. Auto One-Tap sign-in unless suppressed.
3. **`AdminOverviewScreen` (`AdminOverviewRoute`)** — Customizable SaaS KPI widgets, plan distribution bars (`LITE`/`PRO`/`MAX`), sync status banner.
4. **`BusinessUsersScreen` (`BusinessUsersRoute`)** — Tenant list, search/status/plan filters, create/edit/suspend/extend/reset-password (`BusinessUserEditorDialog`, `ResetPasswordDialog`, `SubscriptionHistoryDialog`).
5. **`AdminBillingScreen` (`AdminBillingRoute`)** — Invoices (`CreateInvoiceDialog`), payments (`RecordPaymentDialog`), counterparties (`CounterpartyEditorDialog`), tax rates (`NewTaxRateDialog`), PDF share (`AdminPdfPreviewDialog`).
6. **`AdminAccountingScreen` (`AdminAccountingRoute`)** — Internal SaaS Chart of Accounts (`NewAdminAccountDialog`) and manual balanced journals (`ManualJournalDialog`).
7. **`AdminConsoleHubScreen` (`AdminMoreHubRoute`)** — Secondary module launcher hub.
8. **`PlansDesignerScreen` (`PlansDesignerRoute`)** — Custom plan designer (`PlanEditorDialog`), quotas/pricing/ERP toggles, live preview (`PlanLivePreviewDialog`). Prevents deleting `LITE`, `PRO`, `MAX`, or assigned plans.
9. **`AdminReportsScreen` (`AdminReportsRoute`)** — Trial Balance, P&L, Balance Sheet, Cash Flow, and Business Revenue reports + PDF/CSV/Excel export.
10. **`SubscriptionHistoryScreen` (`SubscriptionHistoryRoute`)** — Immutable ledger of tenant plan/status changes.
11. **`AdminSettingsScreen` (`AdminSettingsRoute`)** — Theme (`Light`/`Dark`/`System`), 12-language picker, notification permissions, Sign Out.
12. **`AdminSupportTicketsScreen` (`AdminSupportTicketsRoute`)** — Multi-tenant ticket queue with status/priority filters & unread counts.
13. **`AdminSupportTicketDetailScreen` (`AdminSupportTicketDetailRoute`)** — Reply thread, **admin-only Internal Notes tab** (strictly hidden from `:app`), history tab, assignment, attachments (`AdminImagePreviewDialog`).
14. **`PlatformOpsScreen` (`PlatformOpsRoute`)** — Primary/Co-Admin roster, invite management, immutable admin audit log stream.

---

## 5. Forms, Inputs & Validation Rules

| Form / Screen | Field | Input Type / Placeholder / Helper | Exact Validation Rule | Exact Error Message |
| --- | --- | --- | --- | --- |
| **`:app` Login** (`AuthScreen`) | Username or Email | `KeyboardType.Email`; placeholder `"e.g. al_noor_traders or owner@store.com"` | Required; if email: valid SHA-256 lookup; if username: `^[a-z0-9_\-]{3,40}$` | `"Enter your MAXBOOK username or registered email."` / `"Enter a valid email address."` / `"Enter a valid username (3–40 letters, numbers, '-' or '_') or email."` / `"No MAXBOOK Business account found for '<raw>'."` / `"No MAXBOOK Business account is linked to '<raw>'."` |
| **`:app` Login** | Password | `KeyboardType.Password`, eye toggle; placeholder `"Enter password"` | Required; `length >= 6` | `"Password must be at least 6 characters."` / `"Incorrect password for '<raw>'."` |
| **`:app` Login** | Account Status / Network | Server + Room cache check | `status == ACTIVE`, unexpired, reachable or cached | `"This Business account is suspended by MAXBOOK CONSOLE Admin."` / `"This subscription plan has expired. Contact MAXBOOK CONSOLE Admin to renew."` / `"Cannot reach server and no cached login exists for '<raw>'. Connect to the internet for your first sign-in."` / `"Google Sign-In timed out while contacting Firebase. Please try again."` |
| **`:app` Account Recovery** (`AccountRecoveryDialog`) | Username or Email | Single-line text; prefilled from Login field | Required; valid username/email | `"Enter your MAXBOOK username or registered email."` / `"Enter a valid username or email address."` / `"No Business account found for '<raw>'."` |
| **`:app` Company Setup** | Business Name | Single-line text | Required non-blank (`<= 120` chars) | `"Business name is required."` |
| **`:app` Company Setup** | Phone | Country picker + phone (`libphonenumber`) | Valid or possible phone for selected country | `"Please enter a valid phone number for <Country>."` |
| **`:app` Party Editor** | Name / Phone / WhatsApp | Text + country dial pickers | Name required; phones validated against selected country dial code | `"Party name is required."` / `"Enter a valid phone number for <Country> (<DialCode>)."` / `"Enter a valid WhatsApp number for <Country> (<DialCode>)."` |
| **`:app` Item Editor** | Name & SKU | Text + auto SKU generator button | Both required non-blank | `"Item name and SKU are required."` |
| **`:app` Account Editor** | Code & Name | Text | Both required non-blank | `"Account code and name are required."` |
| **`:app` Warehouse Editor** | Name & Code | Text | Both required non-blank | `"Warehouse name and code are required."` |
| **`:app` Voucher Editor** | Status / Amount / Transfer / Lines | Numeric decimal, pickers | Cannot edit POSTED/REVERSED; total `> 0`; transfer needs 2 distinct warehouses; journal balanced `Dr == Cr > 0`; `>= 1` line item | `"Posted or reversed vouchers cannot be edited in place. Use Reverse on the voucher detail screen."` / `"Amount must be greater than zero."` / `"Select two different source and destination warehouses."` / `"Journal Debits (<dr>) must equal Credits (<cr>) and exceed 0."` / `"Add at least one line item."` |
| **`:app` App PIN Lock** (`SecuritySettings`) | PIN & Confirm PIN | Digits only | Length `4..8` digits; both must match | `"PIN must be 4 to 8 digits."` / `"PINs do not match."` / `"Invalid PIN"` |
| **`:app` Support Ticket** (`CreateSupportTicketDialog`) | Subject / Description | Text / multi-line | Subject `>= 4` chars; Description `>= 10` chars | `"Please enter a brief subject (at least 4 characters)."` / `"Please describe your issue in at least 10 characters."` |
| **Support Attachments** (Both Apps) | File Upload | Document/Photo Picker | Max `5` files/msg, `0 < size <= 2 MB`, combined `<= 10 MB`, filename `<= 150` chars, allowed ext: `jpg, jpeg, png, webp, pdf, txt, csv`, blocked: `exe, dll, msi, bat, cmd, sh, bash, ps1, vbs, vbe, js, mjs, cjs, jar, apk, aab, dex, so, elf, bin, com, scr, hta, php, py, rb, pl, zip, rar, 7z, tar, gz, dmg, iso` | `"Maximum 5 attachments allowed per message or ticket."` / `"Empty files (0 bytes) cannot be uploaded."` / `"File exceeds the 2 MB per-file limit (<x> MB)."` / `"Combined attachments exceed the 10 MB total limit per message."` / `"Filename exceeds 150 characters."` / `"Executable, script, and archive files (.<ext>) are blocked for security."` / `"Unsupported file type '.<ext>'. Allowed: JPG, PNG, WEBP, PDF, TXT, CSV."` |
| **`:admin` Business User Editor** | Username / Owner / Business / Plan / Password | Text, plan picker, password generator | Username `^[a-z0-9_\-]{3,40}$`; names non-blank; plan matches `^[A-Z0-9_]{2,32}$`; password `>= 6` chars | `"Owner/Contact name is required."` / `"Business name is required."` / `"Select a valid subscription plan."` |
| **`:admin` Plans Designer** | Plan ID / Name / Price / Duration | Uppercase ID, text, numeric | ID `^[A-Z0-9_]{2,32}$`; name non-blank; price `>= 0`; duration `>= 1` day; cannot delete `LITE`/`PRO`/`MAX` or in-use plans | `"Invalid Plan ID. Use 2-32 chars A-Z, 0-9, '_'."` / `"Plan display name is required."` / `"Duration must be at least 1 day."` |
| **`:admin` Co-Admin Invite** | Google Email | Email input | Regex `^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`; cannot duplicate Primary Admin | `"Enter a valid Google email address."` |
| **`:admin` Billing & Accounting** | Account / Tax / Counterparty / Invoice / Payment / Journal | Forms | Non-blank names/codes/memo; `>= 1` invoice line; total/payment `> 0`; balanced journal (`Dr == Cr`) | `"Account code and name are required."` / `"Tax name and code are required."` / `"Counterparty name is required."` / `"Customer/Tenant/Vendor name is required."` / `"Add at least one invoice line item."` / `"Total amount must be greater than zero."` / `"Payment amount must be greater than zero."` / `"Journal memo is required."` |

---

## 6. Core Functions & Business Logic

### 6.1 Local Room Databases & DataStore
- **`:app` — `NexbookDatabase` (v7, `34` entities, `15` DAOs, migrations `1→7`, exported schemas `2/4/6/7.json`):**
  - Dual isolated SQLite files: `nexbook_business.db` (live tenant cache) and `nexbook_demo.db` (offline sandbox, never syncs).
  - Tables: `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucher_lines`, `journal_entries`, `journal_lines`, `stock_movements`, `team_members`, `audit_events`, `sync_operations`, `pos_registers`, `pos_shifts`, `register_cash_movements`, `suspended_carts`, `whatsapp_templates`, 9 master catalogs (`party_groups`, `item_categories`, `units_of_measure`, `brands`, `tax_rates`, `price_lists`, `payment_modes`, `voucher_series`, `regional_locations`), `cached_business_users`, `cached_subscription_plans`, `support_tickets`, `support_messages`, `support_history`, `support_notifications`, `erp_records`.
- **`:admin` — `AdminDatabase` (v4, `18` entities, `14` DAOs, migrations `1→4`, exported schemas `1/2/4.json`):**
  - File: `nexbook_admin.db`.
  - Tables: `subscription_plans`, `business_users`, `platform_admins`, `platform_admin_invites`, `subscription_history`, `admin_accounts`, `admin_journal_entries`, `admin_tax_rates`, `admin_counterparties`, `admin_invoices`, `admin_payments`, `admin_audit_logs`, `admin_sync_outbox`, `admin_support_tickets`, `admin_support_messages`, `admin_support_internal_notes`, `admin_support_history`, `admin_support_notifications`.
- **DataStore Preferences:** `nexbook_prefs.preferences_pb` (`:app`) and `nexbook_admin_prefs.preferences_pb` (`:admin`) persist session, theme mode, language code, active company ID, salted PIN hash, biometric toggle, and low-stock alert toggle.

### 6.2 Cloud Firestore & Storage Schema (Named Database)
Instantiate Firestore with explicit named database ID from `R.string.firestore_database_id` (not `(default)`).
- **Top-Level Collections:** `subscriptionPlans/{planId}`, `businessUsers/{usernameKey}`, `businessEmailIndex/{emailHash}`, `tenantDirectory/{tenantUid}`, `subscriptionHistory/{recordId}` (append-only), `platformAdmins/{uid}`, `platformAdminInvites/{emailLower}`, `adminAccounts`, `adminJournalEntries`, `adminTaxRates`, `adminCounterparties`, `adminInvoices`, `adminPayments`, `adminAuditLogs`, `adminNotifications`.
- **Tenant Subcollections (`/users/{userId}/...`):** `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucherLines`, `journalEntries`, `journalLines`, `stockMovements`, `teamMembers`, `auditLogs`, `posRegisters`, `posShifts`, `registerCashMovements`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords`, `supportNotifications`.
- **Support Desk:** `/supportTickets/{ticketId}` with subcollections `messages`, `internalNotes` (admin-only), `history`.
- **Cloud Storage:** `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}` (`<= 2 MB`, JPEG/PNG/WEBP/PDF/TXT/CSV allowlist, executable/archive denylist).
- **Timestamps:** Set `createdAt` and `updatedAt` with `FieldValue.serverTimestamp()`; keep `createdAt` immutable on update; `logoBase64 <= 750,000` chars.

### 6.3 Double-Entry Accounting, Arithmetic & Inventory Rules
- **Decimal Precision (`Money.kt`):** Store money as canonical decimal strings (`MONEY_SCALE = 2`, `RoundingMode.HALF_UP`) and quantities with `QUANTITY_SCALE = 3`. Supported currencies (10): `PKR`, `USD`, `AED`, `SAR`, `GBP`, `EUR`, `CAD`, `AUD`, `JPY` (`#,##0`), `INR`.
- **Seeded System Accounts (10):** `1010` Cash in Hand, `1020` Main Bank Account, `1100` Accounts Receivable, `1200` Inventory Stock, `2010` Accounts Payable, `2100` Sales Tax / GST Payable, `3010` Owner's Capital, `4010` Sales Revenue, `5010` Cost of Goods Sold, `5100` Operating Expenses.
- **Posting Rules (`AccountingEngine.kt`):**
  - Only `POSTED` vouchers with `postsToLedger == true` post journals and stock movements (`QUOTATION` does not).
  - `SALES_INVOICE`: Debit split accounts (`CASH`/`BANK`/`CARD`/`CREDIT` -> AR `1100`); Credit Sales Revenue `4010` (`total - tax`) + Tax Payable `2100` (`tax`); for `GOODS`, emit `StockMovement(OUT, -qty)`, Debit COGS `5010`, Credit Inventory `1200`.
  - `SALES_RETURN`: Exact inverse + `StockMovement(IN, +qty)`.
  - `PURCHASE_INVOICE`: Goods -> Inventory `1200` (`StockMovement(IN, +qty)`), non-goods -> Operating Expenses `5100`, Credit AP `2010` / payment account.
  - **Reversals:** Flip every debit/credit leg and mark `reversed = true` (immutable ledger; never delete journal rows).
- **SKU Generator (`SkuGenerator.kt`):** `<CAT>-<BRAND>-<NAME>-<SEQ3>` (uppercase, alphanumeric tokens truncated to 3 chars, defaults `GEN`/`SRV` and `ITM`/`JOB`, sequence `001`..`9999`).
- **Plan Quotas:** `-1` = unlimited; `>= 0` enforces caps (`maxCompanies`, `maxStaffUsers`, `maxItems`, `maxMonthlyVouchers`, `maxWarehouses`, `maxPosRegisters`, `maxBranches`) plus boolean ERP/feature flags.

### 6.4 Background Tasks & Device Integrations
- **`SyncWorker` (`:app`):** `nexbook_periodic_sync` every `15 min` (`NetworkType.CONNECTED`, exponential backoff `30 s`), `nexbook_immediate_sync` (`15 s` backoff). Short-circuits immediately for `nexbook_demo`. Checks `qty <= reorderPoint` for non-archived `GOODS` and posts local notification on channel `nexbook_alerts` (ID `1042`) only when `POST_NOTIFICATIONS` is granted.
- **`AdminSyncWorker` (`:admin`):** `nexbook_admin_periodic_sync` (`15 min`) and `nexbook_admin_immediate_sync` draining `admin_sync_outbox` atomically (co-writes `businessUsers` + `tenantDirectory` + `businessEmailIndex`).
- **External Integrations:** WhatsApp intents (`com.whatsapp`, `com.whatsapp.w4b`) with system share fallback; native `PdfDocument` generator (A4, 80mm, 58mm receipts + reports) shared via `FileProvider` (`exported="false"`); CameraX + ML Kit on-device barcode scanning. No FCM push server, no Cloud Functions, no payment gateway.

---

## 7. Security & Privacy Rules

### 7.1 Authentication, Credentials & App Lock
- **`:app` Business Auth:** Username (`^[a-z0-9_\-]{3,40}$`) or Email (normalized + `SHA-256` lookup in `businessEmailIndex`) + Password (`>= 6` chars) verified with `PBKDF2WithHmacSHA256` (16-byte random salt, `256`-bit derived key, constant-time `MessageDigest.isEqual`; target **`>= 210,000` iterations** for production). Also supports Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`).
- **`:admin` Auth:** Mandatory verified Google Sign-In via `CredentialManager` + Firebase Auth (`isEmailVerified == true`). Checked against `platformAdmins/{uid}` (`active == true`) and `platformAdminInvites/{emailLower}` (`active == true`). **Production rule:** Replace any hardcoded admin email with Firebase Auth custom claims or a protected server-managed allowlist.
- **Local App Lock:** Salted PIN hash stored in DataStore + optional `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).

### 7.2 Mandatory Backend Security Hardening (Zero-Trust Rules)
- Global `allow read, write: if false;` deny-all fallback at the top of both `firestore.rules` and `storage.rules`.
- **CRITICAL — Do NOT replicate unauthenticated tenant access:** Authenticate every business tenant with **Firebase Auth** (e.g., server-minted Custom Auth Token from a backend auth endpoint, or Firebase Auth Email/Password) and enforce:
  - Firestore `/users/{tenantUid}/...`: `request.auth != null && (request.auth.uid == tenantUid || isAdmin())`.
  - Storage `support_attachments/{tenantUid}/...`: `request.auth != null && (request.auth.uid == tenantUid || isAdmin())`, plus path regex, `<= 2 MB`, MIME allowlist, and blocked extension rules.
  - Disable unauthenticated reads on `/businessUsers/{usernameKey}` so password salts/hashes are never exposed publicly.
- Strictly isolate `/supportTickets/{ticketId}/internalNotes` to `isAdmin()` only.
- Initialize **Firebase App Check (Play Integrity)** in production for both apps.
- Never hardcode API keys, OAuth tokens, passwords, or keystores in source code; use a dedicated production Firebase project containing only your `:app` and `:admin` package entries and release SHA-1/SHA-256 fingerprints.

### 7.3 Local Storage, Backup & Network/Build Hardening
- **Backup Exclusion:** Exclude DataStore prefs (`nexbook_prefs.preferences_pb`, `nexbook_admin_prefs.preferences_pb`, `datastore/`) **AND** Room SQLite databases (`nexbook_business.db`, `nexbook_demo.db`, `nexbook_admin.db` plus `-wal`/`-shm` sidecars) from Android Auto Backup and device transfer, or set `android:allowBackup="false"`. Prefer explicit encrypted backup/restore.
- **ProGuard / R8:** Enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release` builds with keep rules preserving `@Keep` Firestore models, `kotlinx.serialization` serializers/companions, `RoomDatabase` subclasses, `androidx.credentials.**`, `com.google.android.libraries.identity.googleid.**`, and `-dontwarn com.google.mlkit.**`.
- **`FileProvider` Scope:** Set `android:exported="false"`, `android:grantUriPermissions="true"`, and restrict `file_paths.xml` / `admin_file_paths.xml` to dedicated `exports/` and `attachments/` subdirectories (do not expose root `/`).

### 7.4 Least-Privilege Manifest Permissions
- **`:app`:** `INTERNET`, `ACCESS_NETWORK_STATE`, `USE_BIOMETRIC`, `POST_NOTIFICATIONS` (runtime on API 33+, graceful silent no-op if denied), `CAMERA` (runtime only when opening barcode scanner; `<uses-feature android:name="android.hardware.camera" android:required="false" />`). **Zero broad storage permissions** (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, etc.) — use zero-permission Photo Picker / SAF. `<queries>` restricted to `com.whatsapp`, `com.whatsapp.w4b`, and `SEND`/`VIEW` intents for `application/pdf`, `image/*`, `text/plain`.
- **`:admin`:** `INTERNET`, `ACCESS_NETWORK_STATE`, `USE_BIOMETRIC`, `POST_NOTIFICATIONS` only (no `CAMERA`, no WhatsApp queries).
- **Play Policy Compliance:** Zero Dynamic Code Loading (DCL), zero arbitrary WebView JS injection, app title `<= 30` chars without emojis/buzzwords.

### 7.5 Acceptance Verification Checklist
- Mirror unit/Robolectric tests (`>= 77` `:app` tests + `>= 23` `:admin` tests) covering accounting, reports, ERP, Room migrations, auth/plan quotas, SKU/i18n/RTL, PDF rendering, support attachment validation, and UI smoke checks.
- Run `./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest`, `./gradlew :app:assembleDebug :admin:assembleDebug`, Firebase Emulator security-rules tests (verifying unauthenticated & cross-tenant denial), and physical-device QA (offline sync, Demo isolation, CameraX, BiometricPrompt, WhatsApp, PDF/CSV/Backup, Urdu/Arabic RTL, tablet layout, and R8 release build).
