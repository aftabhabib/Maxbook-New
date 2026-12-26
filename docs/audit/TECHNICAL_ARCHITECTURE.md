# MAXBOOK — Technical Architecture Specification

---

## 1. Architectural Pattern & Module Topology

The workspace is a **single multi-module Android Gradle project (`settings.gradle.kts` `rootProject.name = "MAXBOOK"`)** containing two standalone application modules (`:app` and `:admin`) with **zero Gradle dependency between them** (`:app` and `:admin` compile independently into separate APKs). Inter-app integration happens asynchronously through shared **Cloud Firestore** collections and **Firebase Storage**.

Both applications implement a **4-Layer Offline-First MVVM Architecture** with **Manual Constructor Dependency Injection** initialized at the `Application` subclass:

1. **UI Layer (Jetpack Compose + Material 3):** Declarative screens observing a single immutable `StateFlow<UiState>` via `collectAsStateWithLifecycle()`. Both launch activities (`MainActivity` and `AdminMainActivity`) extend `FragmentActivity` (supporting `BiometricPrompt` in `:app`), invoke `enableEdgeToEdge()`, and host Jetpack Navigation Compose (`2.8.9`) with `@Serializable` type-safe routes.
2. **State Layer (`ViewModel`):**
   - `:app`: `NexbookViewModel` (1,180 lines) combines active Room `Flow`s, DataStore preferences, connectivity state, sync status, support ticket flows, and `ReportCalculator` metrics into `NexbookUiState`.
   - `:admin`: `AdminViewModel` (636 lines) combines Room `Flow`s, DataStore preferences, connectivity, and `AdminAccountingEngine` statements into `AdminUiState`.
3. **Domain Layer (Pure Kotlin + `BigDecimal`):** Encapsulates accounting invariants, stock valuation, entitlement quotas, RBAC permissions, phone normalization, and attachment validation without Android UI dependencies.
4. **Data & Sync Layer (`Repository` + `Room` + `Outbox` + `Firestore`/`Storage` + `WorkManager`):** Local-first persistence ensures every mutation commits locally in a Room transaction and inserts/updates an outbox record (`sync_operations` or `admin_sync_outbox`), which is flushed to Firestore asynchronously when connectivity is available.

---

## 2. System & Sync Architecture Diagram

```mermaid
flowchart TB
    subgraph BusinessApp[":app — MAXBOOK Business (com.nexbook.business.kwicup)"]
        direction TB
        B_ACT["MainActivity (FragmentActivity, Edge-to-Edge, Splash)"]
        B_SHELL["NexbookAppShell (27 @Serializable Routes, NavBar/NavRail, Gates)"]
        B_VM["NexbookViewModel (StateFlow<NexbookUiState>)"]
        B_DOM["Domain Engines: AccountingEngine, ReportCalculator, Money, PlanCatalog, RolePermissions"]
        B_REPO["NexbookRepository & SupportRepository"]
        B_DB[("NexbookDatabase (Room v6, 33 Tables)\n+ Isolated nexbook_demo.db")]
        B_PREFS["AppPreferencesStore & BusinessAuthManager"]
        B_WORK["SyncWorker (WorkManager 15m + Expedited)"]
        B_TOOLS["Tools: PdfDocumentGenerator, CsvImportExport, BackupRestore, SupportAttachmentManager, WhatsAppHelper"]

        B_ACT --> B_SHELL --> B_VM
        B_VM --> B_DOM
        B_VM --> B_REPO
        B_VM --> B_TOOLS
        B_REPO <--> B_DB
        B_REPO <--> B_PREFS
        B_WORK --> B_REPO
    end

    subgraph FirebaseBackend["Firebase Project (Named Firestore DB + Storage + Auth)"]
        direction TB
        FB_AUTH["Firebase Authentication\n(Google Sign-In via CredentialManager)"]
        FB_FS[("Cloud Firestore\n• Platform Catalogs & Plans\n• Tenant Credentials & Directory\n• /users/{tenantUid}/* (18 subcollections + supportNotifications)\n• /supportTickets/{ticketId}/{messages,internalNotes,history}\n• /adminNotifications")]
        FB_ST["Firebase Storage\nsupport_attachments/{tenantUid}/{ticketId}/{messageId}/*"]
        FB_RULES["firestore.rules (1,017 lines) & storage.rules (41 lines)"]
        FB_RULES -.enforces.-> FB_FS
        FB_RULES -.enforces.-> FB_ST
    end

    subgraph AdminApp[":admin — MAXBOOK CONSOLE (com.nexbook.admin.hubxzk)"]
        direction TB
        A_ACT["AdminMainActivity (FragmentActivity, Edge-to-Edge, Splash)"]
        A_SHELL["AdminAppShell (11 @Serializable Routes, Rail >=700dp / NavBar)"]
        A_VM["AdminViewModel (StateFlow<AdminUiState>)"]
        A_DOM["Domain: AdminAccountingEngine, AdminMoney, PasswordSecurity (PBKDF2)"]
        A_REPO["AdminRepository & AdminSupportRepository"]
        A_DB[("AdminDatabase (Room v3, 18 Tables)")]
        A_PREFS["AdminPreferencesStore & AdminAuthHelper"]
        A_WORK["AdminSyncWorker (WorkManager 15m + Expedited)"]
        A_TOOLS["Tools: AdminDocumentGenerator (PDF), AdminSpreadsheetExporter (.xlsx/.csv), AdminSupportAttachmentManager"]

        A_ACT --> A_SHELL --> A_VM
        A_VM --> A_DOM
        A_VM --> A_REPO
        A_VM --> A_TOOLS
        A_REPO <--> A_DB
        A_REPO <--> A_PREFS
        A_WORK --> A_REPO
    end

    B_REPO <-->|"FirestoreSyncManager (18 listeners)\nFirestoreSupportSync (Tickets/Chat/Notifs)"| FB_FS
    B_TOOLS -->|"Attachments <=2MB"| FB_ST
    B_PREFS -->|"Google CredentialManager"| FB_AUTH
    B_PREFS -->|"Direct Doc Get (No Firebase Session)"| FB_FS

    A_REPO <-->|"AdminFirestoreManager (12 listeners)\nAdminSupportRemoteManager (incl. internalNotes)"| FB_FS
    A_TOOLS -->|"Attachments <=2MB"| FB_ST
    A_PREFS -->|"Google CredentialManager + Co-Admin Check"| FB_AUTH
```

---

## 3. Manual Dependency Injection Graph

Neither module uses Hilt or Koin. Both construct singleton object graphs lazily in `Application`:

### 3.1 `com.example.NexbookApp` (`:app`)
- Holds lazy singletons: `preferencesStore`, `firestoreSyncManager`, `firestoreSupportSync`, `supportAttachmentManager`, `supportLocalNotifier`, `connectivityObserver`, `authManager`, `workManager`, and `repository` / `supportRepository`.
- **Dual-Database Runtime Switching:** `NexbookDatabase.getInstance(context, isDemoMode)` returns either `nexbook_business.db` or `nexbook_demo.db`. When demo mode activates (`DemoDataSeeder`), `NexbookRepository` pauses cloud sync, targets `nexbook_demo.db`, and enforces `DemoDataSeeder` boundaries so zero demo records leak to Firestore or live Room storage.
- Schedules `SyncWorker.schedulePeriodic(workManager)` (`ExistingPeriodicWorkPolicy.KEEP`, 15-minute interval, `NetworkType.CONNECTED`).

### 3.2 `com.nexbook.admin.AdminApp` (`:admin`)
- Holds lazy singletons: `preferencesStore`, `database` (`nexbook_admin.db`), `firestoreManager`, `supportRemoteManager`, `supportAttachmentManager`, `localNotifier`, `connectivityObserver`, `repository`, and `supportRepository`.
- Schedules `AdminSyncWorker.schedulePeriodic(workManager)` (`ExistingPeriodicWorkPolicy.KEEP`, 15-minute interval, `NetworkType.CONNECTED`).

---

## 4. Navigation Ownership & Pre-Shell Gating

### 4.1 `:app` Pre-Shell Gates & Routes (`NexbookAppShell.kt`, `NexbookRoutes.kt`)
Before displaying the `NavHost`, `NexbookAppShell` evaluates gating conditions in priority order:
1. **Unauthenticated (`uid.isBlank() && !isDemoMode`)** → Renders `AuthScreen`.
2. **Tenant Suspended or Expired (`subscriptionStatus == SUSPENDED` or `expiresAtEpochMs` passed)** → Renders blocking subscription status overlay with *Retry Sync* and *Sign Out*.
3. **App Lock (`securityLockEnabled && isSessionLocked`)** → Renders `AppLockGateScreen` (`PIN` keypad + `BiometricPrompt`).
4. **No Companies (`companies.isEmpty()`)** → Forces `CompanySetupScreen` until initial company & default accounts/warehouses/masters are created.
5. **Product Tour (`showProductTour == true`)** → Full-screen overlay `ProductTourScreen` (7 slides).
6. **Main Shell:** Adaptive bottom `NavigationBar` / `NavigationRail` across **5 top-level tabs** (`Home`, `Vouchers`, `Reports`, `Hub`, `More`) plus **22 secondary routes** (total **27 `@Serializable` routes**).

### 4.2 `:admin` Pre-Shell Gates & Routes (`AdminMainActivity.kt`, `AdminAppShell.kt`)
1. **Auth & Admin Whitelist Gate:** `AdminAuthScreen` runs `CredentialManager` Google Sign-In → checks `isAuthorizedPlatformAdmin` (`aftabhabib.pk@gmail.com`, active `/platformAdmins/{uid}`, or pending `/platformAdminInvites/{emailLower}` which auto-promotes to `/platformAdmins/{uid}`). Signed-in unauthorized users receive an *Access Denied* card with *Sign Out*.
2. **Main Shell:** `BoxWithConstraints` switches cleanly between bottom `NavigationBar` (`< 700.dp`) and `NavigationRail` (`>= 700.dp`), hosting **5 top-level tabs** (`Overview`, `Tenants`, `Billing`, `Accounts`, `Console`) and **6 sub-destinations** (total **11 `@Serializable` routes**).

---

## 5. Offline-First Synchronization & Conflict Handling

| Aspect | `:app` (`NexbookRepository` + `FirestoreSyncManager`) | `:admin` (`AdminRepository` + `AdminFirestoreManager`) |
|---|---|---|
| **Local Write Path** | Room `@Transaction` writes domain entity + `SyncOperationEntity` (`UPSERT`/`DELETE`, JSON payload, `PENDING`). | Room `@Transaction` writes domain entity + `AdminSyncOutboxEntity` (`UPSERT`/`DELETE`, JSON payload, `PENDING`). |
| **Immediate & Background Flush** | Immediate coroutine trigger + `SyncWorker` (`PeriodicWorkRequest` 15m + `OneTimeWorkRequest` expedited). | Immediate coroutine trigger + `AdminSyncWorker` (`PeriodicWorkRequest` 15m + `OneTimeWorkRequest` expedited). |
| **Retry Strategy** | Stores `retryCount` & `lastError` on failed outbox items; status transitions `PENDING -> SYNCING -> SYNCED` or `FAILED`. | Same state machine (`PENDING`, `IN_PROGRESS`, `SYNCED`, `FAILED`), surfaced in TopAppBar sync chip. |
| **Cloud Inbound Sync** | 18 real-time Firestore snapshot listeners under `/users/{tenantUid}/...` + `/subscriptionPlans` + `/businessUsers/{usernameKey}` + `/tenantDirectory/{tenantUid}`. | 12 real-time Firestore snapshot listeners across `/subscriptionPlans`, `/businessUsers`, `/platformAdmins`, `/platformAdminInvites`, `/subscriptionHistory`, `/adminAuditLogs`, and 6 `admin*` accounting collections. |
| **Support Real-Time Sync** | `FirestoreSupportSync` attaches listener on `/supportTickets` (`whereEqualTo("tenantUid", uid)`), `/users/{uid}/supportNotifications`, and active ticket `messages` + `history` subcollections. | `AdminSupportRemoteManager` attaches listener on `/supportTickets`, `/adminNotifications`, and active ticket `messages` + private `internalNotes` + `history`. |
| **Conflict Resolution** | Last-writer-wins by `updatedAtEpochMs` / Firestore `serverTimestamp()` (`updatedAt`); immutable append-only logs (`journal_lines`, `stock_movements`, `audit_events`, `subscription_history`, `support_messages`, `support_history`) prevent destructive overwrites. | Last-writer-wins on mutable docs; append-only rules on `subscriptionHistory`, `adminAuditLogs`, `internalNotes`, and `history`. |

---

## 6. Concurrency, Threading & Resource Safety
- **Coroutines:** UI mutations launch via `viewModelScope.launch`; disk, PDF rendering, `.xlsx` zip assembly, CSV parsing, and SHA-256 hashing offload to `Dispatchers.IO` inside repository/tool classes.
- **No Blocking Main-Thread I/O:** Room `Flow` queries, `DataStore`, and Firebase `Task.await()` execute off the main thread.
- **Lifecycle Awareness:** Compose UI collects state via `collectAsStateWithLifecycle()`. Both `MainActivity` and `AdminMainActivity` re-check lock/connectivity/notification deep links cleanly across `onNewIntent` / lifecycle callbacks.
- **Architectural Deviations / Risks:**
  - `NexbookViewModel` (1,180 lines) and `NexbookRepository` (1,584 lines) act as God objects handling all domains in `:app`; splitting by bounded context (Accounting, Inventory, POS, Support) is recommended for future maintainability.
  - `NexbookDatabase` clears/switches singleton instance for Demo mode; rotating screens during database reset requires clean ViewModel collector restart (currently handled via `uiModeRevision` triggers).
