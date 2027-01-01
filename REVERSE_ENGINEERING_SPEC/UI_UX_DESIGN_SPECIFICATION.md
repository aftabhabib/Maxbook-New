# 5. UI_UX_DESIGN_SPECIFICATION.md — Exact Design System & Tokens

All tokens extracted verbatim from `app/src/main/java/com/nexbook/business/ui/theme/{Color,Type,Theme}.kt` and `admin/src/main/java/com/nexbook/admin/ui/theme/AdminTheme.kt`.

## 5.1 Brand & Core Color Palette (HEX)

### `:app` — MAXBOOK (`Color.kt`)
| Token | HEX | Usage |
|---|---|---|
| `BrandRed` | `#D91E2A` | Light primary, hero accent, expense chart |
| `BrightRed` | `#EF323D` | Dark tertiary accent |
| `CrimsonAccent` | `#A6121E` | Hero gradient end (Light) |
| `DeepMaroon` | `#5A0C14` | Hero gradient mid, table header background, `onPrimaryContainer` |
| `DarkMaroon` | `#2B060A` | Hero gradient start (Light) |
| `ObsidianHeader` | `#160709` | Sticky header background (`94%` alpha) |
| `BrandOrange` | `#F48116` | Light secondary |
| `WarmOrange` | `#FFA73B` | Dark secondary / warning accent |
| `SoftWarmWhite` | `#FAF8F8` | Light scaffold background |
| `PureWhite` | `#FFFFFF` | Light card surface, `onPrimary`, glass highlights |
| `SubtleSurface` | `#F3EFF0` | Light `surfaceVariant`, `surfaceContainer` |
| `PaleRose` | `#FCECEE` | Light `primaryContainer` |
| `DarkText` | `#1A1315` | Light `onBackground` / `onSurface` |
| `MutedText` | `#6B6064` | Light `onSurfaceVariant` |
| `OutlineToken` | `#E3DADD` | Light `outline` & `cardBorder` |
| `DarkBackground` | `#130B0C` | Dark obsidian scaffold background |
| `DarkSurface` | `#211516` | Dark card surface |
| `DarkSurfaceVariant` | `#2A1B1D` | Dark `surfaceVariant` |
| `DarkSurfaceHigh` | `#352326` | Dark `surfaceContainerHigh` |
| `DarkTextPrimary` | `#FFFFFF` | Dark primary text |
| `DarkTextSecondary` | `#BDB3B5` | Dark secondary text |
| `DarkPrimary` | `#FF525D` | Dark `primary`, hero accent, dark error semantic |
| `DarkOutline` | `#49383B` | Dark `outline` & `cardBorder` |

### `:app` Semantic Status Colors
| State | Light FG / BG / OnBG | Dark FG / BG / OnBG |
|---|---|---|
| **Success** | `#15803D` / `#E8F7EE` / `#0E4F26` | `#4ADE80` / `#123522` / `#8CE0AE` |
| **Warning** | `#B45309` / `#FEF3C7` / `#78350F` | `#FFA73B` / `#3E2712` / `#FCD34D` |
| **Error** | `#B91C1C` / `#FEE2E2` / `#7F1D1D` | `#FF525D` / `#45161B` / `#FCA5A5` |
| **Info** | `#1D4ED8` / `#DBEAFE` / `#1E3A8A` | `#60A5FA` / `#17274D` / `#93C5FD` |

### `:admin` — MAXBOOK CONSOLE (`AdminTheme.kt`)
- **Brand Tokens:** `NexbookRed = #D91E2A`, `NexbookRedBright = #FF525D`, `NexbookDeepMaroon = #5A0C14`, `NexbookCharcoal = #14090B`, `NexbookAmber = #F48116`.
- **Light Surfaces:** bg `#FAF8F8`, surface `#FFFFFF`, variant `#F3EFF0`, onSurface `#1A1315`, onSurfaceVariant `#65595D`, outline `#E3DADD`, hero gradient `#1A070A` -> `#5A0C14`.
- **Dark Surfaces:** bg `#120B0C`, surface `#1E1315`, variant `#291A1C`, onSurface `#FFFFFF`, onSurfaceVariant `#C2B7B9`, outline `#48363A`, hero gradient `#13080A` -> `#420A10`.
- **Plan Tier Badges:** `LITE` (`#1D4ED8` / dark `#60A5FA`), `PRO` (`#D91E2A` / dark `#FF525D`), `MAX` (`#D97706` / dark `#FFB74D`).

## 5.2 Typography & Bundled Local Fonts
Both modules bundle identical local `.ttf` files in `res/font/` (no runtime downloadable font calls):
- `PlusJakartaFamily`: `plus_jakarta_sans.ttf` (Display, Headlines, Titles)
- `InterFamily`: `inter.ttf` (Body, Labels, UI controls)
- `JetBrainsMonoFamily`: `jetbrains_mono.ttf` (Financial figures with `fontFeatureSettings = "tnum"` via `MonoFinancialStyle`, codes, monospaced labels)

### `:app` Type Scale (`NexbookTypography`)
| Style | Font | Weight | Size / LineHeight / Tracking |
|---|---|---|---|
| `displaySmall` | Plus Jakarta Sans | Bold | `30.sp / 36.sp / -0.5.sp` |
| `headlineMedium` | Plus Jakarta Sans | Bold | `24.sp / 30.sp / -0.25.sp` |
| `headlineSmall` | Plus Jakarta Sans | SemiBold | `20.sp / 26.sp / -0.15.sp` |
| `titleLarge` | Plus Jakarta Sans | SemiBold | `18.sp / 24.sp` |
| `titleMedium` / `titleSmall` | Inter | SemiBold | `16.sp / 22.sp` and `14.sp / 20.sp` |
| `bodyLarge` / `bodyMedium` / `bodySmall` | Inter | Normal | `15.sp / 22.sp`, `14.sp / 20.sp`, `12.sp / 16.sp` |
| `labelLarge` / `labelMedium` / `labelSmall` | Inter | SemiBold / Medium / Medium | `13.sp / 18.sp`, `12.sp / 16.sp`, `11.sp / 14.sp` |

### `:admin` Type Scale (`AdminTypography`)
- `headlineMedium` (`24/30 Bold`, Plus Jakarta), `headlineSmall` (`20/26 Bold`), `titleLarge` (`18/24 Bold`), `titleMedium` (`16/22 SemiBold`), `titleSmall` (`14/20 SemiBold`, Inter), `bodyLarge` (`15/22`), `bodyMedium` (`14/20`), `bodySmall` (`12/16`), `labelLarge` (`14/20 SemiBold`), `labelMedium` (`12/16 Medium`), `labelSmall` (`11/15 Medium`, **JetBrains Mono**).

## 5.3 Shapes, Spacing & Layout Rules
- **Corner Radii (`NexbookShapes` & `AdminShapes`):** `extraSmall = 6.dp`, `small = 10.dp`, `medium = 14.dp`, `large = 20.dp`, `extraLarge = 26.dp`.
- **Dimensions (`NexbookDimens`):** `ScreenPadding = 16.dp`, `CardPadding = 14.dp`, `SectionSpacing = 14.dp`, `MinTouchTarget = 48.dp`.
- **Edge-to-Edge & Adaptive:** `enableEdgeToEdge()`, `WindowInsets` handled via `Scaffold`, `windowSoftInputMode="adjustResize"`, floating translucent bottom navigation bar (`floatingNavBg` `95–96%` alpha) adapting to tablet layouts, RTL layout mirroring via `ProvideAppLocale` / `ProvideAdminLocale` for `UR` and `AR`.
- **Theme Switching:** `LIGHT`, `DARK`, `SYSTEM` persisted in DataStore (`AppPreferencesStore` / `AdminPreferencesStore`). No Material You dynamic colors override the brand red/maroon identity.
