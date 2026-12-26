# MAXBOOK — Project Structure & Codebase Inventory

> **Audit Scope:** Strictly read-only reverse-engineering inventory of the multi-module Android Studio workspace (`:app` MAXBOOK Business and `:admin` MAXBOOK CONSOLE).  
> **Repository Note:** Workspace is not initialized as a Git repository (no `.git` directory). Counts below exclude `build/`, `.gradle/`, and `.build-outputs/`.

---

## 1. Repository Footprint Summary

| Scope | Source & Resource Files | Total Lines | Kotlin Files | Kotlin Lines | Exported Room Schemas |
|---|---|---|---|---|---|
| `:app` (`app/src/main`) | 80 | 32,599 | 65 | 32,436 | `2.json`, `4.json`, `6.json` (v6, 33 tables) |
| `:app` Unit/Robolectric (`app/src/test`) | 12 | 2,596 | 12 | 2,596 | — (53 `@Test` methods across 11 suites + 1 shadow helper) |
| `:app` Instrumented (`app/src/androidTest`) | 1 | 22 | 1 | 22 | — (1 template `@Test`) |
| `:admin` (`admin/src/main`) | 55 | 15,008 | 40 | 14,840 | `1.json`, `2.json`, `3.json` (v3, 18 tables) |
| `:admin` Unit/Robolectric (`admin/src/test`) | 5 | 746 | 5 | 746 | — (15 `@Test` methods across 5 suites) |
| **Root Config / Firebase / Docs** | Root configs, Firebase rules/tests, prebuilt APKs, specs | — | — | — | `firestore.rules` (1,017 lines), `storage.rules` (41 lines), `firestore.test.js` (1,297 lines), `firebase-blueprint.json` (804 lines) |

### Files Exceeding 500 Lines (Modularity Watchlist)

| Module | File | Line Count | Architectural Role |
|---|---|---:|---|
| `:app` | `data/repository/NexbookRepository.kt` | 1,584 | Offline-first repository, voucher posting, outbox, backup/restore, reports |
| `:app` | `data/local/RoomEntities.kt` | 1,353 | 33 Room `@Entity` classes & domain mappers |
| `:app` | `ui/state/NexbookViewModel.kt` | 1,180 | Single shared ViewModel + combined `NexbookUiState` |
| `:app` | `ui/screens/HomeDashboardComponents.kt` | 1,125 | Compact `MaxbookTopAppBar`, KPI strip, charts, modals, support widgets |
| `:app` | `ui/screens/PosScreens.kt` | 1,103 | POS Terminal, split-tender checkout, held carts, registers & shifts |
| `:app` | `ui/components/NexbookComponents.kt` | 1,096 | Design-system cards, buttons, KPI tiles, status badges, safe dialogs |
| `:app` | `data/tools/PdfDocumentGenerator.kt` | 1,092 | Native A4, 58mm, and 80mm thermal PDF generation |
| `:app` | `ui/screens/BusinessHubEditors.kt` | 1,064 | Item, Party, Account, Warehouse, and Company modal editors |
| `:app` | `ui/screens/VoucherEditorScreen.kt` | 1,044 | Multi-line voucher creation/editing with live tax/totals |
| `:app` | `ui/screens/ProductTourScreen.kt` | 1,006 | 7-slide dark-theme onboarding walkthrough |
| `:app` | `ui/screens/SupportScreens.kt` | 941 | Support tickets list, create ticket modal, live chat & attachments |
| `:app` | `ui/screens/ManagementScreens.kt` | 873 | Team/Roles, Docs/CSV, Backup/Restore, Audit, Settings, Help |
| `:app` | `data/remote/FirestoreSyncManager.kt` | 810 | 18 tenant subcollection snapshot listeners + batch outbox push |
| `:app` | `ui/screens/HomeDashboardScreen.kt` | 744 | Dashboard orchestration, quick actions, recent ledger |
| `:app` | `ui/navigation/NexbookAppShell.kt` | 735 | Adaptive NavBar/NavRail, NavHost (27 routes), gates |
| `:admin` | `ui/screens/AdminSupportScreens.kt` | 1,290 | Support queue, filters, 3-tab detail (Chat / Internal Notes / History) |
| `:admin` | `data/repository/AdminRepository.kt` | 988 | Tenant CRUD, plans, invites, invoices/payments w/ auto-journals |
| `:admin` | `data/remote/AdminFirestoreManager.kt` | 970 | 12 platform snapshot listeners + batch outbox push |
| `:admin` | `data/local/AdminEntities.kt` | 864 | 18 Room `@Entity` classes & domain mappers |
| `:admin` | `ui/screens/BusinessUsersScreen.kt` | 728 | Tenant provisioning, renewals, plan assignment, status toggle |
| `:admin` | `ui/navigation/AdminAppShell.kt` | 697 | Adaptive NavBar/NavRail, 11 routes, notifications modal |
| `:admin` | `ui/screens/PlansDesignerScreen.kt` | 683 | Unlimited custom plans CRUD + live Business preview card |
| `:admin` | `ui/state/AdminViewModel.kt` | 636 | Single shared admin ViewModel + accounting aggregations |
| `:admin` | `ui/screens/AdminBillingScreen.kt` | 622 | Invoices, customer invoices, vendor bills, receipts/payments tabs |

---

## 2. Root Workspace Tree

```text
/
├── build.gradle.kts                      # Root Gradle plugin declarations (AGP, Compose, Serialization, KSP, Secrets, GMS)
├── settings.gradle.kts                   # rootProject.name = "MAXBOOK"; includes :app and :admin
├── gradle.properties                     # JVM 4GB heap, parallel=true, config cache, nonTransitiveRClass, missing google-services passthrough
├── gradlew                               # Gradle wrapper launcher
├── gradle/
│   └── libs.versions.toml                # Centralized version catalog (AGP 9.1.1, Kotlin 2.4.21, Room 2.7.0, Firebase BOM 35.1.0, etc.)
├── metadata.json                         # AI Studio project metadata ("name": "MAXBOOK")
├── .env.example                          # Placeholder env template (GEMINI_API_KEY commented out)
├── .gitignore                            # Ignore rules (.env, build/, keystore, etc.)
├── debug.keystore.base64                 # Debug signing material reference
├── firebase.json                         # Single-DB Firestore & Storage rules mapping + local emulator (port 8085)
├── firestore.rules                       # Zero-trust multi-tenant + admin + support Firestore rules (1,017 lines)
├── storage.rules                         # Support attachment Firebase Storage rules (41 lines, max 2 MB)
├── firebase-blueprint.json               # Canonical schema blueprint (22 entity specs, 39 Firestore paths)
├── firestore.test.js                     # @firebase/rules-unit-testing verification suite (1,297 lines)
├── README.md                             # Dual-app technical README
├── MAXBOOK_APPLICATION_PROMPT.md         # Earlier pre-Support single-file audit document
├── NEXBOOK_APPLICATION_PROMPT.md         # Historical legacy prompt
├── NEXBOOK_APPLICATION_SPEC.md           # Historical legacy specification
├── SUPPORT_SETUP_AND_SECURITY.md         # Support/Storage/ClamAV/FCM operational guide
├── MAXBOOK-Business.apk                  # Prebuilt Business APK (53,832,485 bytes)
├── MAXBOOK-Console.apk                   # Prebuilt Console APK (29,118,265 bytes)
├── public/assets/aistudio/...            # Uploaded visual references, branding images, and specification attachment
├── app/                                  # MAXBOOK Business Android application module
└── admin/                                # MAXBOOK CONSOLE Android application module
```

---

## 3. `:app` Module Tree (MAXBOOK Business)

```text
app/
├── build.gradle.kts                      # namespace="com.example", applicationId="com.nexbook.business.kwicup", minSdk 24, target/compileSdk 36
├── google-services.json                  # Firebase project configuration (uncommitted client secrets redacted in docs)
├── proguard-rules.pro                    # Keep rules for @Keep Firestore DTOs, kotlinx.serialization, Room, CredentialManager
├── schemas/com.nexbook.business.data.local.NexbookDatabase/
│   ├── 2.json
│   ├── 4.json
│   └── 6.json                            # Current Room v6 schema (33 tables)
└── src/
    ├── main/
    │   ├── AndroidManifest.xml           # .NexbookApp, .MainActivity, FileProvider, INTERNET/NETWORK/NOTIFICATIONS/BIOMETRIC/CAMERA
    │   ├── java/
    │   │   ├── com/example/
    │   │   │   ├── NexbookApp.kt         # Manual DI container, dual Room DBs (live + demo), WorkManager scheduler
    │   │   │   └── MainActivity.kt       # FragmentActivity entry, enableEdgeToEdge, splash overlay, notification deep-link intent
    │   │   └── com/nexbook/business/
    │   │       ├── data/
    │   │       │   ├── local/
    │   │       │   │   ├── DemoDataSeeder.kt        # Rich "MAXBOOK DEMO" offline retail sandbox seeder (650 lines)
    │   │       │   │   ├── NexbookDaos.kt           # 14 Room DAO interfaces (619 lines)
    │   │       │   │   ├── NexbookDatabase.kt       # Room v6 DB + MIGRATION_1_2..5_6 + live/demo switching (614 lines)
    │   │       │   │   └── RoomEntities.kt          # 33 Room entities + Entity<->Domain mappers (1,353 lines)
    │   │       │   ├── prefs/
    │   │       │   │   ├── AppPreferencesStore.kt   # DataStore ("nexbook_prefs"), PBKDF2/SHA-256 PIN, theme, active company, cached profile
    │   │       │   │   └── BusinessAuthManager.kt   # CredentialManager Google Sign-In + Username/Email PBKDF2 verification + recovery
    │   │       │   ├── remote/
    │   │       │   │   ├── FirestoreCollections.kt  # Firestore collection path constants
    │   │       │   │   ├── FirestoreErrorHandler.kt # User-friendly Firebase exception translator
    │   │       │   │   ├── FirestoreSupportSync.kt  # Real-time support tickets, chat messages, history & notification listeners
    │   │       │   │   └── FirestoreSyncManager.kt  # 18 tenant subcollection listeners + outbox push (810 lines)
    │   │       │   ├── repository/
    │   │       │   │   ├── NexbookRepository.kt     # Offline-first accounting/inventory/POS/backup coordinator (1,584 lines)
    │   │       │   │   └── SupportRepository.kt     # Ticket creation, live chat replies, attachment upload & retry
    │   │       │   ├── tools/
    │   │       │   │   ├── BackupRestoreManager.kt  # JSON backup/restore w/ SHA-256 checksum via SAF
    │   │       │   │   ├── ConnectivityObserver.kt  # Reactive NetworkCallback connectivity flow
    │   │       │   │   ├── CsvImportExportManager.kt# UTF-8 BOM CSV import/export (Parties, Items, Vouchers, Reports)
    │   │       │   │   ├── PdfDocumentGenerator.kt  # Branded A4 & 58mm/80mm thermal PDF generator (1,092 lines)
    │   │       │   │   ├── SupportAttachmentManager.kt # Stage, SHA-256, Firebase Storage upload, PdfRenderer preview, FileProvider open
    │   │       │   │   ├── SupportLocalNotifier.kt  # Android NotificationCompat alert channel + ticket deep-link
    │   │       │   │   └── WhatsAppHelper.kt        # WhatsApp/Business intent launcher + E.164 phone helper
    │   │       │   └── work/
    │   │       │       └── SyncWorker.kt            # WorkManager 15m periodic + expedited outbox sync + low-stock/status alerts
    │   │       ├── domain/model/
    │   │       │   ├── AccountingEngine.kt          # Double-entry posting rules, voucher numbering, balance/COGS engine
    │   │       │   ├── BusinessMastersModels.kt     # 9 master catalogs + WhatsApp template registry
    │   │       │   ├── BusinessPlanModels.kt        # Quota enforcement, PlanCatalog (LITE/PRO/MAX/custom), Auth/Demo models
    │   │       │   ├── DomainModels.kt              # Core ERP domain models (Company, Account, Party, Item, Voucher, POS)
    │   │       │   ├── Money.kt                     # BigDecimal(scale=4/2, HALF_UP) + currency formatting
    │   │       │   ├── PhoneNumberHelper.kt         # libphonenumber E.164 + 45+ country dial codes
    │   │       │   ├── PosModels.kt                 # PosRegister, PosShift, RegisterCashMovement, SuspendedCart
    │   │       │   ├── ReportCalculator.kt          # 21 financial, operational, tax & inventory reports
    │   │       │   ├── ReportModels.kt              # ReportType enum, date presets, report DTOs
    │   │       │   ├── RolePermissions.kt           # 6-role RBAC matrix (OWNER..AUDITOR)
    │   │       │   ├── SupportAttachmentValidator.kt# Magic-byte + MIME + 2MB/5-file/10MB safety validator
    │   │       │   └── SupportModels.kt             # SupportTicket, SupportMessage, SupportHistory, SupportNotification
    │   │       └── ui/
    │   │           ├── auth/AuthScreen.kt           # Login (Google/Username/Email), Password Recovery, Demo launch
    │   │           ├── components/
    │   │           │   ├── CountryPhoneField.kt     # Searchable country dial picker + E.164 validation field
    │   │           │   ├── NexbookComponents.kt     # Core design system components & FormDialog (1,096 lines)
    │   │           │   └── PdfPreviewDialog.kt      # PdfRenderer page viewer + PrintManager + Share + Download
    │   │           ├── navigation/
    │   │           │   ├── NexbookAppShell.kt       # Adaptive Rail/NavBar, NavHost (27 routes), gates (735 lines)
    │   │           │   └── NexbookRoutes.kt         # @Serializable route hierarchy
    │   │           ├── onboarding/
    │   │           │   ├── AppLockGateScreen.kt     # PIN keypad + BiometricPrompt unlock overlay
    │   │           │   └── CompanySetupScreen.kt    # First company wizard
    │   │           ├── screens/                     # Feature UI screens (Accounts, Hub tabs/editors/dialogs, Home, Inventory, Management, Parties, POS, Reports, Support, Vouchers, WhatsApp)
    │   │           ├── state/NexbookViewModel.kt    # Unified ViewModel & UiState (1,180 lines)
    │   │           └── theme/                       # Color.kt, Theme.kt (Light/Dark + NexbookSemanticColors), Type.kt
    │   └── res/
    │       ├── drawable/                            # icon_biz.jpg, splash_screen.png, maxbook_icon_mark.png, ic_biz_foreground_mark.png, adaptive XMLs
    │       ├── font/                                # inter.ttf, jetbrains_mono.ttf, plus_jakarta_sans.ttf
    │       ├── mipmap-{mdpi..xxxhdpi,anydpi-v26}/   # Custom MAXBOOK Business adaptive & legacy launcher icons
    │       ├── values/                              # strings.xml ("MAXBOOK"), colors.xml, themes.xml ("Theme.Nexbook")
    │       ├── values-v31/themes.xml                # Android 12+ SplashScreen API layer
    │       └── xml/                                 # backup_rules.xml, data_extraction_rules.xml, file_paths.xml
    ├── test/java/                                   # 12 unit & Robolectric test files (53 @Test)
    └── androidTest/java/com/example/                # ExampleInstrumentedTest.kt (template placeholder)
```

---

## 4. `:admin` Module Tree (MAXBOOK CONSOLE)

```text
admin/
├── build.gradle.kts                      # namespace="com.nexbook.admin", applicationId="com.nexbook.admin.hubxzk", minSdk 24, target/compileSdk 36
├── google-services.json                  # Firebase config for CONSOLE app ID
├── proguard-rules.pro                    # Keep rules for @Keep, serialization, Room, CredentialManager
├── schemas/com.nexbook.admin.data.local.AdminDatabase/
│   ├── 1.json
│   ├── 2.json
│   └── 3.json                            # Current Room v3 schema (18 tables)
└── src/
    ├── main/
    │   ├── AndroidManifest.xml           # .AdminApp, .AdminMainActivity, FileProvider, INTERNET/NETWORK/NOTIFICATIONS/BIOMETRIC
    │   ├── java/com/nexbook/admin/
    │   │   ├── AdminApp.kt               # Manual DI container + WorkManager periodic sync scheduler
    │   │   ├── AdminMainActivity.kt      # FragmentActivity, enableEdgeToEdge, splash overlay, notification ticket deep-link
    │   │   ├── data/
    │   │   │   ├── local/
    │   │   │   │   ├── AdminDaos.kt                 # 14 Room DAO interfaces (303 lines)
    │   │   │   │   ├── AdminDatabase.kt             # Room v3 DB ("nexbook_admin.db") + MIGRATION_1_2, MIGRATION_2_3 (369 lines)
    │   │   │   │   └── AdminEntities.kt             # 18 Room entities + Entity<->Domain mappers (864 lines)
    │   │   │   ├── prefs/
    │   │   │   │   └── AdminPreferencesStore.kt     # DataStore ("nexbook_admin_prefs"): theme, alerts toggle, last sync
    │   │   │   ├── remote/
    │   │   │   │   ├── AdminFirestoreErrorHandler.kt# Firebase exception mapper
    │   │   │   │   ├── AdminFirestoreManager.kt     # 12 collection listeners + 14-collection batch outbox push (970 lines)
    │   │   │   │   └── AdminSupportRemoteManager.kt # Support tickets, messages, private internalNotes, history, alerts listeners
    │   │   │   ├── repository/
    │   │   │   │   ├── AdminRepository.kt           # Tenant provisioning, plans, invites, invoices/payments/journals, exports (988 lines)
    │   │   │   │   └── AdminSupportRepository.kt    # Customer chat reply w/ retry, internal notes, assignment, status transitions
    │   │   │   ├── tools/
    │   │   │   │   ├── AdminConnectivityObserver.kt # Reactive network connectivity observer
    │   │   │   │   ├── AdminDocumentGenerator.kt    # Branded A4 Landscape/Portrait PDF generator (Invoices, Receipts, P&L, Ledger, Plans)
    │   │   │   │   ├── AdminLocalNotifier.kt        # Support alert NotificationCompat builder w/ deep-link
    │   │   │   │   ├── AdminSpreadsheetExporter.kt  # Native OOXML .xlsx (ZipOutputStream) + UTF-8 BOM CSV exporter
    │   │   │   │   └── AdminSupportAttachmentManager.kt # Attachment stage, magic-byte validation, Storage upload, PdfRenderer, FileProvider
    │   │   │   └── work/AdminSyncWorker.kt          # WorkManager 15m periodic + expedited outbox sync
    │   │   ├── domain/
    │   │   │   ├── AdminAccountingEngine.kt         # Platform COA defaults (10 accounts), AdminMoney, double-entry validation, Trial Balance, P&L, Balance Sheet, Cash Flow
    │   │   │   ├── AdminAccountingModels.kt         # Accounts, Journals, TaxRates, Counterparties, Invoices, Payments, DatePresets
    │   │   │   ├── AdminModels.kt                   # Plans, BusinessUserAccounts, CoAdminInvites, SubscriptionHistory, AuditLogs, Outbox
    │   │   │   ├── AdminPhoneHelper.kt              # libphonenumber E.164 normalization + 45+ country prefixes
    │   │   │   ├── AdminSupportAttachmentValidator.kt # Magic-byte + MIME + 2MB/5-file/10MB safety validator
    │   │   │   ├── AdminSupportModels.kt            # Tickets, Messages, InternalNotes, History, AdminNotifications
    │   │   │   └── PasswordSecurity.kt              # SecureRandom + PBKDF2WithHmacSHA256 + SHA-256 fallback + biz_<16hex> generator
    │   │   └── ui/
    │   │       ├── auth/                            # AdminAuthHelper.kt (CredentialManager), AdminAuthScreen.kt
    │   │       ├── components/                      # AdminCountryPhoneField.kt, AdminFormDialog.kt, AdminShareHelper.kt (PDF preview/print/save)
    │   │       ├── navigation/AdminAppShell.kt      # Adaptive Rail (>=700dp) / NavBar, TopAppBar, 11 routes, Notifications sheet
    │   │       ├── screens/                         # Overview, BusinessUsers, PlansDesigner, Billing, Accounting, Reports, Settings, Support
    │   │       ├── state/AdminViewModel.kt          # Unified ViewModel + AdminUiState
    │   │       └── theme/AdminTheme.kt              # Theme, Colors, Typography, Shapes, LocalAdminColors
    │   └── res/
    │       ├── drawable/                            # icon_adm.jpg, splash_screen.png, maxbook_icon_mark.png, ic_adm_foreground_mark.png, adaptive XMLs
    │       ├── font/                                # inter.ttf, jetbrains_mono.ttf, plus_jakarta_sans.ttf
    │       ├── mipmap-{mdpi..xxxhdpi,anydpi-v26}/   # Custom MAXBOOK CONSOLE adaptive & legacy launcher icons
    │       ├── values/                              # strings.xml ("MAXBOOK CONSOLE"), colors.xml, themes.xml ("Theme.NexbookAdmin")
    │       ├── values-v31/themes.xml                # Android 12+ SplashScreen API layer
    │       └── xml/                                 # admin_backup_rules.xml, admin_data_extraction_rules.xml, admin_file_paths.xml
    └── test/java/com/nexbook/admin/                 # 5 unit & Robolectric test files (15 @Test)
```
