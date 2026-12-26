# MAXBOOK — UI/UX Design System Specification

---

## 1. Visual Language & Color Architecture

Both modules apply a cohesive dark-obsidian, crimson-red, deep-maroon, and warm-paper **Material 3** visual identity tailored for financial legibility (`Light`, `Dark`, and `System` modes).

### 1.1 `:app` Color Tokens (`app/src/main/java/com/nexbook/business/ui/theme/Color.kt`, `Theme.kt`)
| Token Name | Hex | Role |
|---|---|---|
| `BrandRed` / `primary` (Light) | `#D91E2A` | Primary brand actions, FABs, primary indicators |
| `BrightRed` / `primary` (Dark) | `#EF323D` / `#FF525D` | High-contrast dark-surface CTA |
| `CrimsonAccent` | `#A6121E` | Gradients & pressed states |
| `DeepMaroon` | `#5A0C14` | Hero containers & dark brand gradients |
| `ObsidianHeader` | `#160709` | Dark app-bar glass backdrop |
| `BrandOrange` / `WarmOrange` | `#F48116` / `#FFA73B` | Secondary amber highlights, trial/warning chips |
| `SoftWarmWhite` (Light `background`) | `#FAF8F8` | Clean warm off-white canvas |
| `DarkBackground` (Dark `background`) | `#130B0C` | Rich espresso-charcoal dark canvas |
| `DarkSurface` / `DarkSurfaceVariant` / `DarkSurfaceHigh` | `#211516` / `#2A1B1D` / `#352326` | Stepped dark tonal elevation |

### 1.2 `:admin` Color Tokens (`admin/src/main/java/com/nexbook/admin/ui/theme/AdminTheme.kt`)
Uses equivalent dark/crimson palette under legacy symbol names (`NexbookRed #D91E2A`, `NexbookRedBright #FF525D`, `NexbookDeepMaroon #5A0C14`, `NexbookCharcoal #14090B`, `NexbookAmber #F48116`, Dark BG `#11090B`, Dark Surface `#1D1214`, Light BG `#FAF7F7`).

### 1.3 Semantic `CompositionLocal` Tokens
Both modules expose typed semantic palettes (`LocalNexbookColors` / `LocalAdminColors`) instead of raw colors in screens:
- `success` / `successContainer` / `onSuccessContainer` (Green `#16A34A` / `#4ADE80`)
- `warning` / `warningContainer` / `onWarningContainer` (Amber)
- `info` / `infoContainer` / `onInfoContainer` (Blue `#2563EB` / `#60A5FA`)
- `error` / `errorContainer`
- `heroStart` / `heroMid` / `heroEnd` (Crimson-maroon dashboard banner gradients)
- `headerBg`, `tableHeaderBg`, `chartIncome`, `chartExpense`

> **Dynamic Color Deliberately Off:** `NexbookTheme` disables Material You wallpaper dynamic color (`dynamicColor = false` by default) to preserve strict MAXBOOK crimson/obsidian brand consistency across Android 12+ devices.

---

## 2. Typography & Custom Local Font Assets

Both modules bundle the **exact same three `.ttf` font assets** locally in `res/font/` (no runtime downloadable font dependency):
1. **`plus_jakarta_sans.ttf`** (`PlusJakartaSans`) — Display (`32/28/24sp` SemiBold/Bold), Headlines (`22/20/18sp`), Titles (`18/16/14sp`).
2. **`inter.ttf`** (`Inter`) — Body (`16/14/12sp`), Labels (`14/12/11sp`).
3. **`jetbrains_mono.ttf`** (`JetBrainsMono`) — Tabular numeric formatting (`fontFeatureSettings = "tnum"`), voucher numbers, currency KPIs, invoice codes, and ticket IDs (`TKT-XXXXXX`).

---

## 3. Shapes, Spacing & Component Library

- **Spacing Grid:** `4dp` / `8dp` / `12dp` / `16dp` / `24dp` Material 3 scale (`16dp` standard screen margin, `12dp` card gap).
- **Shapes:**
  - `extraSmall`: `8.dp`
  - `small`: `12.dp` (buttons, chips, inputs)
  - `medium`: `16.dp` (standard cards)
  - `large`: `20.dp`–`22.dp` (hero banners, dialogs)
  - `extraLarge`: `28.dp` (modal bottom sheets)
- **Reusable Design System Primitives:**
  - **`:app` (`NexbookComponents.kt`):** `NexbookCard`, `NexbookSectionHeader`, `NexbookKpiCard`, `NexbookStatusBadge`, `NexbookEmptyState`, `NexbookFormDialog` (keyboard-IME safe modal with sticky header/footer and horizontal padding), `NexbookFilterChipRow`, `MoneyText`.
  - **`:admin` (`AdminFormDialog.kt`):** `AdminSafeDialog`, `AdminFormDialog` (`imePadding()`, max width `560dp`, 88% screen height constraint, sticky title + dismiss/confirm actions).
  - **PDF Preview Component (`PdfPreviewDialog` / `AdminShareHelper`):** In-app `PdfRenderer` page carousel + *Print* (`PrintManager`) + *Share* (`FileProvider`) + *Save As* (SAF `CreateDocument`).

---

## 4. Adaptive & Responsive Layout Behavior

- **Edge-to-Edge & Insets:** Both activities call `enableEdgeToEdge()`, and `Scaffold`s apply `WindowInsets.safeDrawing` / `navigationBarsPadding()` + `imePadding()`.
- **Tablet & Foldable Navigation Adaptation:**
  - `:admin` (`AdminAppShell.kt:161`): `BoxWithConstraints` switches bottom `NavigationBar` (`maxWidth < 700.dp`) to side `NavigationRail` (`maxWidth >= 700.dp`).
  - `:app` (`NexbookAppShell.kt`): Similarly switches bottom bar to `NavigationRail` (`nexbook_nav_rail`) on wider viewports and constrains content column widths on tablets.
- **Dashboard & Top App Bar Redesign (`HomeDashboardComponents.kt`):**
  - Replaced legacy oversized header with compact `MaxbookTopAppBar` (`maxbook_top_bar`) containing: MAXBOOK icon + wordmark, active company switcher dropdown (`A A Trading v`), compact real-time sync badge (`Synced` / `Syncing` / `Offline` / `Retry`), and notification bell with live unread support/system count badge.

---

## 5. Verified Theme, Accessibility & M3 Compliance Findings

Static inspection across all `.kt` UI files detected the following minor UI/accessibility defects (documented without altering source):

1. **Product Tour Ignores Light Theme (`ProductTourScreen.kt:68–76`):** Defines private `TourPalette` (`Background = #100708`, `Surface = #211416`, etc.) overriding `MaterialTheme.colorScheme` regardless of user Light/Dark setting.
2. **Hardcoded Hex Colors Outside `Theme.kt` / `Color.kt`:**
   - `:app`: `ManagementScreens.kt:847` (`Color(0xFF1A0608)`), `HomeDashboardComponents.kt:103–111, 322, 993–995` (dark status colors & ticket status pill hexes).
   - `:admin`: `AdminAuthScreen.kt:84, 96, 120`, `AdminMainActivity.kt:252`, `AdminOverviewScreen.kt:95`, `AdminShareHelper.kt:183`.
3. **Sub-48dp Interactive Touch Targets (A11y Violation):**
   - `:app`: `HubDirectoryTabs.kt:391–396` and `575–582` set `40.dp` on `IconButton`s (below Material 3 `48.dp` minimum).
   - `:admin`: `AdminOverviewScreen.kt:146, 160` set `.heightIn(min = 44.dp)` on `OutlinedButton`s (`Billing & PDF`, `Reports & Excel`).
4. **Deprecated M3 `TabRow` Usage (3 Occurrences):** `InventoryScreen.kt:170`, `AdminBillingScreen.kt:110`, `AdminAccountingScreen.kt:64` still use `TabRow` instead of `PrimaryTabRow` / `SecondaryTabRow`.
