# 2. SOURCE_CODE_ANALYSIS.md — Complete File & Layer Inventory

Every Kotlin source file across both modules (`79` files / `39,421` lines in `:app`; `44` files / `16,639` lines in `:admin`) is cataloged below with line counts and `@Composable` counts (`C`).

## 2.1 `:app` Module — MAXBOOK Business (`79` files, `39,421` lines, `150` `@Composable`)

### Entry Points (`com.example`)
| File | Lines | C | Responsibility |
|---|---:|---:|---|
| `app/src/main/java/com/example/NexbookApp.kt` | 63 | 0 | `Application` subclass; lazy singletons (`database`, `firestore` using `R.string.firestore_database_id`, `prefs`, `syncManager`, `authManager`, `repository`, `supportRepository`, `connectivityObserver`). |
| `app/src/main/java/com/example/MainActivity.kt` | 285 | 2 | Edge-to-edge host, biometric app lock gate (`BlockedBusinessGate`), `BusinessAnimatedSplashOverlay`, auth/session switching (`AuthScreen`, `CompanySetupScreen`, `NexbookAppShell`), WorkManager scheduling. |

### Domain Layer (`com.nexbook.business.domain.*`)
| File | Lines | Responsibility |
|---|---:|---|
| `domain/model/AccountingEngine.kt` | 542 | Double-entry posting (`defaultAccounts`, `buildPosting`, `buildReversal`) for all 12 voucher types + POS split payments + COGS/stock movements. |
| `domain/model/BusinessPlanModels.kt` | 293 | `PlanEntitlement`, `PlanDefaults`, `BusinessSession`, `SubscriptionPlanTier`, `DemoConstants`. |
| `domain/model/DashboardWidgetId.kt` | 50 | Reorderable/toggleable home dashboard widget IDs. |
| `domain/model/DomainEnums.kt` | 330 | `AccountType`, `AccountSubType`, `PartyType`, `VoucherType`, `VoucherStatus`, `StockMovementType`, `ValuationMethod`, `ItemType`, `PosPaymentMethod`, `ReportType`, `ThemeMode`, etc. |
| `domain/model/DomainModels.kt` | 675 | `@Serializable` domain models (`Company`, `Account`, `Party`, `Warehouse`, `Item`, `Voucher`, `VoucherLine`, `JournalEntry`, `JournalLine`, `StockMovement`, `TeamMember`, `AuditEvent`, `PosRegister`, `PosShift`, `SuspendedCart`, `WhatsAppReportTemplate`, master records). |
| `domain/model/Money.kt` | 79 | Fixed-scale `BigDecimal` arithmetic (`MONEY_SCALE = 2`, `QUANTITY_SCALE = 3`, `RoundingMode.HALF_UP`), 10 currencies. |
| `domain/model/PhoneNumberHelper.kt` | 170 | `libphonenumber` E.164 normalization, country picker metadata, formatting. |
| `domain/model/ReportCalculator.kt` | 524 | Pure computation engine for all 21 financial & operational reports. |
| `domain/model/SkuGenerator.kt` | 50 | Deterministic uppercase SKU generator (`CAT-BRA-NAM-001` / `SRV-...`). |
| `domain/model/SupportAttachmentValidator.kt` | 284 | MIME type, extension denylist, and 2 MB attachment size validation. |
| `domain/model/SupportModels.kt` | 262 | `SupportTicket`, `SupportMessage`, `SupportAttachment`, `SupportTicketHistory`, `SupportNotification`. |
| `domain/model/WhatsAppTemplateRegistry.kt` | 257 | Default & placeholder-substituted WhatsApp statement templates. |
| `domain/erp/ErpAnalyticsEngine.kt` | 466 | MAXBOOK 2.0 KPI, budget variance, depreciation, and BI analytics computations. |
| `domain/erp/ErpModulesAndProfiles.kt` | 393 | ERP module catalog, industry profile templates, feature entitlement gates. |
| `domain/erp/ErpRecordsModels.kt` | 348 | `ErpRecordEnvelope` + 20 typed ERP payloads (`BRANCH`, `COST_CENTER`, `BUDGET`, `FIXED_ASSET`, `BOM`, `EMPLOYEE`, `PAYROLL_RUN`, etc.). |

### Data Layer (`com.nexbook.business.data.*`)
| File | Lines | Responsibility |
|---|---:|---|
| `data/local/RoomEntities.kt` | 1,429 | All 34 Room entity definitions + domain mappers. |
| `data/local/NexbookDaos.kt` | 644 | 15 Room DAO interfaces (`CompanyDao`..`ErpRecordDao`). |
| `data/local/NexbookDatabase.kt` | 651 | Room v7 DB (`nexbook_business.db` & `nexbook_demo.db`), `MIGRATION_1_2`..`MIGRATION_6_7`. |
| `data/local/DemoDataSeeder.kt` | 651 | Seeds isolated offline demo sandbox (`nexbook_demo.db`). |
| `data/prefs/AppPreferencesStore.kt` | 232 | DataStore Preferences (session, theme, language, active company, alerts, tour, dashboard layout, salted PIN lock). |
| `data/remote/BusinessAuthManager.kt` | 544 | PBKDF2 username/email login, Google Sign-In (`CredentialManager`), offline Room fallback, timeouts, account recovery, live plan/user watchers. |
| `data/remote/FirestoreErrorHandler.kt` | 57 | Structured Firestore exception classification & logging. |
| `data/remote/FirestoreModels.kt` | 435 | Firestore document DTOs & converters. |
| `data/remote/FirestoreSyncManager.kt` | 835 | Bi-directional offline-first outbox sync & snapshot listeners for tenant collections. |
| `data/remote/FirestoreSupportSync.kt` | 422 | Real-time Support Desk Firestore + Firebase Storage upload/sync manager. |
| `data/repository/NexbookRepository.kt` | 1,709 | Primary orchestrator for CRUD, atomic voucher posting/reversal, POS shifts, masters, ERP records, audit trail, sync enqueueing. |
| `data/repository/SupportRepository.kt` | 401 | Support ticket CRUD, messages, attachments, notifications, unread counters. |
| `data/tools/BackupRestoreManager.kt` | 326 | JSON backup export with SHA-256 integrity hash + atomic restore with re-queueing. |
| `data/tools/ConnectivityObserver.kt` | 52 | `ConnectivityManager` reactive online `Flow<Boolean>`. |
| `data/tools/CsvImportExportManager.kt` | 212 | CSV import/export with validation and escaping. |
| `data/tools/PdfDocumentGenerator.kt` | 1,093 | Android `PdfDocument` generator for invoices, receipts, ledgers, and reports. |
| `data/tools/SupportAttachmentManager.kt` | 259 | Photo Picker / SAF URI reading, SHA-256 hashing, thumbnailing, validation. |
| `data/tools/SupportLocalNotifier.kt` | 72 | NotificationChannel & `NotificationCompat` alerts (Android 13+ aware). |
| `data/tools/WhatsAppStatementHelper.kt` | 114 | WhatsApp / WhatsApp Business intent launcher with E.164 normalization. |
| `data/work/SyncWorker.kt` | 141 | Periodic/immediate WorkManager background sync + low-stock notifications. |

### UI Layer (`com.nexbook.business.ui.*`)
| File | Lines | C | Responsibility |
|---|---:|---:|---|
| `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` | 58 / 115 / 201 | 0 / 0 / 2 | Brand hex palette, bundled font families, light/dark schemes, semantic colors, shapes, dimens. |
| `ui/i18n/AppLanguage.kt`, `AppLanguagePicker.kt` | 918 / 241 | 2 / 2 | 12-language string table, RTL `LayoutDirection` provider, picker dialog. |
| `ui/navigation/NexbookRoutes.kt`, `NexbookAppShell.kt` | 50 / 883 | 0 / 2 | 33 `@Serializable` routes, adaptive bottom bar/rail, `NavHost`, global top bar & sync banner. |
| `ui/state/NexbookViewModel.kt` | 1,274 | 0 | Single centralized state holder exposing `StateFlow` UI state and action methods. |
| `ui/auth/AuthScreen.kt` | 495 | 3 | Sign-in form, Google Sign-In button, Demo Sandbox CTA, `AccountRecoveryDialog`. |
| `ui/onboarding/CompanySetupScreen.kt` | 461 | 1 | Create/edit company onboarding wizard. |
| `ui/components/NexbookComponents.kt`, `CountryPhoneField.kt`, `PdfPreviewDialog.kt` | 1,105 / 249 / 507 | 22 / 2 / 2 | Shared M3 design system cards, pills, date pickers, confirm dialogs, phone input, PDF viewer. |
| `ui/screens/HomeDashboardScreen.kt`, `HomeDashboardComponents.kt` | 1,107 / 1,129 | 4 / 8 | Customizable KPI dashboard, quick actions sheet, notifications sheet. |
| `ui/screens/VouchersScreen.kt`, `VoucherEditorScreen.kt`, `VoucherDetailScreen.kt` | 243 / 1,045 / 352 | 1 / 3 / 1 | 12 voucher types list, multi-line editor, posting, reversal, PDF/WhatsApp share. |
| `ui/screens/ReportsScreen.kt` | 421 | 2 | 21-report hub and filterable report detail viewer. |
| `ui/screens/HubScreen.kt`, `HubDirectoryTabs.kt`, `HubMastersTab.kt`, `BusinessHubEditors.kt`, `BusinessHubMasterDialogs.kt` | 600 / 592 / 493 / 1,168 / 667 | 1 / 3 / 1 / 4 / 10 | Parties, items, warehouses, accounts, 9 business master catalogs + all editor dialogs. |
| `ui/screens/PartiesScreen.kt`, `InventoryScreen.kt`, `AccountsScreen.kt` | 709 / 352 / 318 | 3 / 1 / 1 | Directory lists and party statement detail screen. |
| `ui/screens/PosScreens.kt`, `PosBarcodeScannerSheet.kt` | 1,105 / 245 | 6 / 1 | POS checkout terminal, split payments, suspended carts, registers/shifts, CameraX + ML Kit scanner. |
| `ui/screens/WhatsAppTemplatesScreen.kt` | 201 | 1 | Custom WhatsApp message template editor. |
| `ui/screens/ManagementScreens.kt` | 888 | 8 | Companies list, Team & Roles, Import/Export, Backup/Restore, Audit History, Security, Preferences, Help/About. |
| `ui/screens/MoreScreen.kt` | 360 | 5 | Secondary module launcher hub & account card. |
| `ui/screens/ProductTourScreen.kt` | 1,007 | 9 | Interactive onboarding / feature tour slides. |
| `ui/screens/SupportScreens.kt`, `SupportAttachmentComponents.kt` | 942 / 408 | 4 / 6 | Ticket list, detail chat thread, attachment picker/gallery/preview. |
| `ui/screens/erp/*.kt` (7 files) | 3,162 total | 27 | `ErpModulesHubScreen`, `CompanyProfileConfigScreen`, `ErpFinanceWorkspaceScreen`, `ErpSalesProcurementScreen`, `ErpOperationsScreen`, `ErpAutomationBiScreen`, `ErpSharedComponents`. |

## 2.2 `:admin` Module — MAXBOOK CONSOLE (`44` files, `16,639` lines, `60` `@Composable`)

| Layer | Files | Key Responsibility |
|---|---|---|
| Entry (`com.nexbook.admin`) | `AdminApp.kt` (44L), `AdminMainActivity.kt` (256L) | Lazy DI container, named Firestore DB init, biometric/splash overlay, Google Sign-In verification (`verifyMutex` + `suppressAutoOneTap`). |
| Domain (`domain/`) | `AdminAccountingEngine.kt` (404L), `AdminAccountingModels.kt` (259L), `AdminDashboardWidgetId.kt` (47L), `AdminModels.kt` (337L), `AdminPhoneHelper.kt` (162L), `AdminSupportAttachmentValidator.kt` (211L), `AdminSupportModels.kt` (252L), `PasswordSecurity.kt` (83L) | SaaS double-entry accounting engine, plan/tenant models, PBKDF2 password hashing & `biz_<16-hex>` UID generator, support validators. |
| Local Data (`data/local/`, `data/prefs/`) | `AdminEntities.kt` (892L), `AdminDaos.kt` (303L), `AdminDatabase.kt` (383L), `AdminPreferencesStore.kt` (75L) | Room v4 (`18` tables, `14` DAOs, `MIGRATION_1_2`..`MIGRATION_3_4`), DataStore prefs. |
| Remote & Work (`data/remote/`, `data/work/`, `data/repository/`) | `AdminFirestoreManager.kt` (1,132L), `AdminFirestoreErrorHandler.kt` (45L), `AdminSupportRemoteManager.kt` (430L), `AdminSyncWorker.kt` (48L), `AdminRepository.kt` (989L), `AdminSupportRepository.kt` (351L) | Multi-admin verification with offline Room fallback, outbox push (`syncMutex`), 12 snapshot listeners, support ticket triage. |
| Tools (`data/tools/`) | `AdminConnectivityObserver.kt` (51L), `AdminDocumentGenerator.kt` (460L), `AdminLocalNotifier.kt` (71L), `AdminSpreadsheetExporter.kt` (183L), `AdminSupportAttachmentManager.kt` (228L) | PDF invoicing/reports, CSV/Excel exports, support attachments & local alerts. |
| UI (`ui/`) | `AdminTheme.kt` (214L), `AdminLanguage.kt` (617L), `AdminLanguagePicker.kt` (241L), `AdminAuthHelper.kt` (146L), `AdminAuthScreen.kt` (272L), `AdminViewModel.kt` (648L), `AdminAppShell.kt` (722L), `AdminCountryPhoneField.kt` (183L), `AdminFormDialog.kt` (206L), `AdminShareHelper.kt` (252L), and 9 screen files in `ui/screens/` | Overview dashboard, tenant management, plan designer, billing, SaaS accounting, reports, platform ops, settings, support desk. |

## 2.3 Structural Observations & Code Quality Notes
- Several source files exceed 1,000 lines (`NexbookRepository.kt` 1,709L, `RoomEntities.kt` 1,429L, `AdminSupportScreens.kt` 1,291L, `NexbookViewModel.kt` 1,274L, `BusinessHubEditors.kt` 1,168L, `AdminFirestoreManager.kt` 1,132L, `HomeDashboardComponents.kt` 1,129L, `HomeDashboardScreen.kt` 1,107L, `NexbookComponents.kt` 1,105L, `PosScreens.kt` 1,105L, `PdfDocumentGenerator.kt` 1,093L, `VoucherEditorScreen.kt` 1,045L, `ProductTourScreen.kt` 1,007L). They work cleanly as-is; keep decomposition optional for maintainability during reconstruction.
- Both modules rely on manual lazy DI in `NexbookApp` / `AdminApp` (no Hilt/Dagger).
