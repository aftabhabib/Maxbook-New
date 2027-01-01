# MAXBOOK-Clone — Complete Project Inventory & Replication Plan

## 1. Source Project Structure & Counts

| Category | Original `:app` (MAXBOOK) | Original `:admin` (MAXBOOK CONSOLE) |
|---|---|---|
| **Application ID (Original)** | `com.nexbook.business.gaxnon` | `com.nexbook.admin.hubxzk` |
| **Application ID (Clone)** | `com.maxbook.clone.business` | `com.maxbook.clone.admin` |
| **Namespace** | `com.example` | `com.nexbook.admin` |
| **Application Class** | `com.example.NexbookApp` | `com.nexbook.admin.AdminApp` |
| **Main Activity** | `com.example.MainActivity` | `com.nexbook.admin.AdminMainActivity` |
| **Main Kotlin Files** | 79 | 44 |
| **Test Kotlin Files** | 15 (`src/test`) + 1 (`src/androidTest`) | 8 (`src/test`) |
| **`@Composable` Functions** | 150 | 60 |
| **Screen Composables** | 34 | 13 |
| **Dialog / Sheet Composables** | 46 | 18 |
| **`@Serializable` Nav Routes** | 33 | 12 |
| **ViewModels** | 1 (`NexbookViewModel`) | 1 (`AdminViewModel`) |
| **Repositories** | 2 (`NexbookRepository`, `SupportRepository`) | 2 (`AdminRepository`, `AdminSupportRepository`) |
| **WorkManager Workers** | 1 (`SyncWorker`) | 1 (`AdminSyncWorker`) |
| **Room Database** | `NexbookDatabase` **v7** (34 entities, 15 DAOs) | `AdminDatabase` **v4** (18 entities, 14 DAOs) |
| **Exported Room Schemas** | `2.json`, `4.json`, `6.json`, `7.json` | `1.json`, `2.json`, `4.json` |
| **Bundled Fonts (`.ttf`)** | `inter.ttf`, `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf` | `inter.ttf`, `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf` |
| **Image / Icon Assets** | 14 (`.png`/`.jpg`) | 14 (`.png`/`.jpg`) |
| **XML Resources** | 20 (including localized `ar`, `bn`, `hi`, `ur`, `zh`) | 20 (including localized `ar`, `bn`, `hi`, `ur`, `zh`) |

## 2. Complete Screen & Route Inventory

### `:app` — 33 Navigation Routes & 34 Screen Composables
- **Routes:** `Home`, `Vouchers`, `Reports`, `Hub`, `More`, `CompanySetup`, `CompaniesList`, `VoucherEditor`, `VoucherDetail`, `ReportDetail`, `PartiesList`, `PartyDetail`, `InventoryHome`, `AccountsList`, `PosTerminal`, `PosRegisters`, `WhatsAppTemplates`, `TeamAndRoles`, `DocumentsAndImportExport`, `BackupAndRestore`, `AuditHistory`, `SecuritySettings`, `PreferencesSettings`, `SupportTickets`, `SupportTicketDetail`, `HelpAndAbout`, `ProductTour`, `ErpModulesHub`, `CompanyProfileConfig`, `ErpFinance`, `ErpSalesProcurement`, `ErpOperations`, `ErpAutomationBi`.
- **Auth & Setup Screens (outside main tab shell):** `AuthScreen`, `CompanySetupScreen`.
- **ERP Suite Screens:** `ErpModulesHubScreen`, `ErpFinanceWorkspaceScreen`, `ErpSalesProcurementScreen`, `ErpOperationsScreen`, `ErpAutomationBiScreen`, `CompanyProfileConfigScreen`.
- **Data Management, Security & Support:** `DocumentsAndImportExportScreen`, `BackupAndRestoreScreen`, `AuditHistoryScreen`, `SecuritySettingsScreen`, `PreferencesSettingsScreen`, `SupportTicketsScreen`, `SupportTicketDetailScreen`, `HelpAndAboutScreen`, `ProductTourScreen`.

### `:admin` — 12 Navigation Routes & 13 Screen Composables
- **Routes:** `AdminOverviewRoute`, `BusinessUsersRoute`, `AdminBillingRoute`, `AdminAccountingRoute`, `AdminMoreHubRoute`, `PlansDesignerRoute`, `AdminReportsRoute`, `SubscriptionHistoryRoute`, `AdminSettingsRoute`, `AdminSupportTicketsRoute`, `AdminSupportTicketDetailRoute`, `PlatformOpsRoute`.
- **Auth & Hub Screens:** `AdminAuthScreen`, `AdminConsoleHubScreen`, `SubscriptionHistoryScreen`.

## 3. Design System, Branding & Localization
- **`:app` Theme:** `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` (Material 3 light/dark/system, bundled TTF font families).
- **`:admin` Theme:** `ui/theme/AdminTheme.kt` (Material 3 light/dark/system, bundled TTF font families).
- **Localization:** 12 in-app languages (`EN`, `UR`, `AR`, `HI`, `ES`, `FR`, `PT`, `DE`, `TR`, `ID`, `BN`, `ZH`) with RTL support (`android:supportsRtl="true"`) and Android locale string packs (`values`, `values-ar`, `values-bn`, `values-hi`, `values-ur`, `values-zh`).
- **Icons & Branding:** Adaptive launcher icons (`mipmap-anydpi-v26`), splash screen layers, and brand assets replicated verbatim.

## 4. Storage, Cloud & Background Architecture
- **Local:** Room `2.7.0` (`exportSchema = true`), DataStore Preferences `1.1.7` (`AppPreferencesStore`, `AdminPreferencesStore`), WorkManager `2.10.0` (`SyncWorker`, `AdminSyncWorker`).
- **Remote (Sanitized in Clone):** Firebase BoM `35.1.0` (`firebase-auth`, `firebase-firestore`, `firebase-storage`), Jetpack Credential Manager `1.5.0`, Google ID `1.1.1`.
- **Hardware / Utilities:** CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0`, Biometric `1.1.0`, `libphonenumber` `8.13.52`, Coil `2.7.0`, Kotlinx Serialization `1.8.1`.
- **Security Rules:** `firestore.rules`, `storage.rules`, `firestore.test.js`, `firebase-blueprint.json`, `proguard-rules.pro` replicated verbatim.

## 5. Build Toolchain & Dependencies (`gradle/libs.versions.toml`)
- Gradle `9.3.1` (`gradlew`, `gradlew.bat`, `gradle/wrapper/`), AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`, Secrets Gradle Plugin `2.0.1`, Google Services Plugin `4.5.0`.
- SDK levels: `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36` (minor API level 1), Java `11` bytecode compatibility on JDK `21`.

## 6. Replication & Sanitization Plan
1. Replicate all source files, XML/drawable/font resources, schemas, tests, ProGuard rules, Gradle wrapper, and Firebase rules into `MAXBOOK-Clone/` (leaving original root project untouched).
2. Exclude all private signing keys (`debug.keystore`, `debug.keystore.base64`, `*.jks`, `*.keystore`), `.env`, `local.properties`, `build/`, `.gradle/`, and original `google-services.json` files.
3. Update `applicationId` to `com.maxbook.clone.business` and `com.maxbook.clone.admin`, keep `namespace` unchanged, switch `debug` buildType to default Android debug signing, and provide sanitized `google-services.json.example` templates plus compile-safe `firebase_applet_config.xml` placeholders.
4. Run byte-for-byte parity verification across all replicated assets/code, verify zero leaked secrets, attempt compilation & Robolectric tests on `MAXBOOK-Clone`, package `MAXBOOK-Clone.zip`, and produce `CLONE_VERIFICATION_REPORT.md`.
