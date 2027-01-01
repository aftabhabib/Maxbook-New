# Offline-First & Cloud Sync Specification — MAXBOOK Dual-App Suite

> **Source of truth:** `NexbookApp.kt`, `AdminApp.kt`, `SyncWorker.kt`, `AdminSyncWorker.kt`, `FirestoreSyncManager.kt`, `FirestoreSupportSync.kt`, `BusinessAuthManager.kt`, `AdminFirestoreManager.kt`, `AdminSupportRemoteManager.kt`, `ConnectivityObserver.kt`, `AdminConnectivityObserver.kt`, `NexbookDatabase.kt`, `AdminDatabase.kt`.

---

## 1. Offline-First Design Philosophy

MAXBOOK treats **local Room SQLite as the single source of truth for the UI**. Every read observes a reactive Room `Flow<T>` via `ViewModel` `StateFlow`, and every user write:
1. Commits immediately to Room (atomic transaction where multi-table, e.g., voucher + lines + journal entry + journal lines + stock movements).
2. Enqueues an outbound sync record into a durable local outbox table (`sync_operations` in `:app`, `admin_sync_outbox` in `:admin`).
3. Schedules an expedited connected `OneTimeWorkRequest` (`SyncWorker.enqueueImmediate` / `AdminSyncWorker.enqueueImmediate`) **or** pushes directly via the sync manager when online.
4. Reconciles inbound changes through live Firestore snapshot listeners back into Room, automatically triggering Compose UI recomposition.

As a result, core business operations (POS billing, vouchers, double-entry accounting, inventory adjustments, reports, PDF/CSV export, barcode scanning) work with **zero network dependency**.

---

## 2. Database Isolation Architecture

| Database File | Module | Purpose | Cloud Sync |
| --- | --- | --- | --- |
| `nexbook_business.db` (`Room v7`) | `:app` | Authenticated tenant business data (`34` entities, `15` DAOs) | Syncs to `/users/{tenantUid}/...` |
| `nexbook_demo.db` (`Room v7`, `DB_DEMO_NAME`) | `:app` | Isolated interactive demo workspace (`nexbook_demo`) | **Never syncs** (`DemoConstants.isDemoUid(uid)` guard) |
| `nexbook_admin.db` (`Room v4`) | `:admin` | Platform console data (`18` entities, `14` DAOs) | Syncs to top-level admin collections |

`NexbookApp` maintains **completely separate** lazy instances of `database`/`demoDatabase`, `syncManager`/`demoSyncManager`, `supportSync`/`demoSupportSync`, `repository`/`demoRepository`, and `supportRepository`/`demoSupportRepository`. Demo activity can never contaminate a real tenant's local tables or Firestore space.

---

## 3. Sync Architecture Flow

```mermaid
flowchart TD
    UI["Jetpack Compose UI (StateFlow)"] -->|User Action| VM["NexbookViewModel / AdminViewModel"]
    VM -->|Local Write| REPO["Repository"]
    REPO -->|1. Atomic Tx| ROOM[("Room SQLite\n(nexbook_business.db / nexbook_admin.db)")]
    REPO -->|2. Enqueue| OUTBOX[("Outbox Table\nsync_operations / admin_sync_outbox")]
    ROOM -->|Reactive Flow| UI

    OUTBOX -->|Online Trigger| WORK["WorkManager\nSyncWorker / AdminSyncWorker"]
    CONN["ConnectivityObserver"] -->|Network Restored| WORK
    WORK -->|Push Pending| MGR["FirestoreSyncManager / AdminFirestoreManager\n(syncMutex + bounded timeout)"]
    MGR -->|toCreateMap / toUpdateMap / Delete| FS[("Cloud Firestore\nNamed Database")]
    FS -->|Snapshot Listeners| MGR
    MGR -->|Upsert / Delete| ROOM
    MGR -->|Clear Synced Row| OUTBOX
```

---

## 4. Outbox Queue Mechanics

### 4.1 Business App Outbox (`sync_operations` in `:app`)
- Every write in `NexbookRepository.kt` and `BackupRestoreManager.kt` calls `queueSync(uid, companyId, collection, documentId, operation, payloadJson)`.
- Supported operations: `"UPSERT"` and `"DELETE"`.
- Covered collections (all 19 synced tenant subcollections): `companies`, `accounts`, `parties`, `warehouses`, `items`, `vouchers`, `voucherLines`, `journalEntries`, `journalLines`, `stockMovements`, `teamMembers`, `auditLogs`, `posRegisters`, `posShifts`, `registerCashMovements`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords`.
- Payloads are serialized via `kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }` and converted into Firestore maps by `FirestoreMapper.toCreateMap` / `toUpdateMap`.
- `BackupRestoreManager` queues restored entities for full re-upload into Firestore so restored backups propagate across devices.

### 4.2 Admin Console Outbox (`admin_sync_outbox` in `:admin`)
- Deterministic document-scoped IDs (e.g., `"${AdminFirestoreCollections.PLATFORM_ADMINS}_${member.uid}"`) allow coalescing multiple edits to the same entity before push.
- `AdminFirestoreManager.pushPendingOperations()` handles atomic multi-document writes when syncing `BUSINESS_USERS` (updating `businessUsers/{id}`, `tenantDirectory/{tenantUid}`, and `businessEmailIndex/{emailHash}` together).

---

## 5. Background Scheduling & WorkManager Configuration

### 5.1 `:app` — `SyncWorker` (`app/src/main/java/com/nexbook/business/data/work/SyncWorker.kt`)
- **Periodic Work:**
  - Unique name: `"nexbook_periodic_sync"` (`ExistingPeriodicWorkPolicy.KEEP`)
  - Interval: **`15 minutes`** (Android minimum periodic interval)
  - Constraints: `NetworkType.CONNECTED`
  - Backoff: `BackoffPolicy.EXPONENTIAL`, initial delay **`30 seconds`**
  - Scheduled in `NexbookApp.onCreate()` (wrapped in `runCatching`).
- **Immediate Work:**
  - Unique name: `"nexbook_immediate_sync"` (`ExistingWorkPolicy.REPLACE`)
  - Input data: `KEY_USER_ID = "user_id"`
  - Constraints: `NetworkType.CONNECTED`
  - Backoff: `BackoffPolicy.EXPONENTIAL`, initial delay **`15 seconds`**
  - Short-circuits immediately if `userId.isBlank() || DemoConstants.isDemoUid(userId)`.
- **Additional Periodic Responsibility — Low-Stock Alerts:**
  - Reads `lowStockAlertsEnabled` from `AppPreferencesStore`.
  - Queries active company's non-archived `GOODS` items and `stock_movements`.
  - Computes real quantity via `ReportCalculator.computeItemQuantity(...) <= Money.parseQty(entity.reorderPoint)`.
  - Posts local notification on channel `"nexbook_alerts"` (`IMPORTANCE_DEFAULT`, notification ID `1042`) only if `POST_NOTIFICATIONS` permission is granted (API 33+).
- **Result handling:** Returns `Result.success()` on clean push, `Result.retry()` if `syncResult.isFailure`.

### 5.2 `:admin` — `AdminSyncWorker` (`admin/src/main/java/com/nexbook/admin/data/work/AdminSyncWorker.kt`)
- **Periodic Work:**
  - Unique name: `"nexbook_admin_periodic_sync"` (`ExistingPeriodicWorkPolicy.KEEP`)
  - Interval: **`15 minutes`**, `NetworkType.CONNECTED`, exponential backoff **`30 seconds`**.
  - Scheduled in `AdminApp.onCreate()`.
- **Immediate Work:**
  - Unique name: `"nexbook_admin_immediate_sync"` (`ExistingWorkPolicy.REPLACE`)
  - `NetworkType.CONNECTED`, exponential backoff **`15 seconds`**.
- Calls `app.syncManager.pushPendingOperations()`; retries on failure.

---

## 6. Real-Time Listeners & Inbound Reconciliation

### 6.1 `:admin` Listeners (`AdminFirestoreManager.kt` lines 387–455)
Attaches `addSnapshotListener` to 11 collections simultaneously:
1. `subscriptionPlans` (supports upsert + removal)
2. `businessUsers` (supports upsert + removal)
3. `platformAdmins` (supports upsert + removal)
4. `platformAdminInvites` (supports upsert + removal)
5. `adminAccounts`
6. `adminJournalEntries`
7. `adminTaxRates` (supports upsert + removal)
8. `adminCounterparties` (supports upsert + removal)
9. `adminInvoices` (supports upsert + removal)
10. `adminPayments` (supports upsert + removal)
11. `adminAuditLogs`

### 6.2 `:app` Listeners
- `FirestoreSyncManager` attaches tenant-scoped snapshot listeners under `/users/{userId}/...` for the authenticated active tenant only (never attached for `nexbook_demo`).
- `FirestoreSupportSync` listens on `supportTickets` (filtered to tenant UID) and `users/{userId}/supportNotifications` for real-time ticket updates.
- `AdminSupportRemoteManager` listens on `supportTickets` and `adminNotifications`.

---

## 7. Resilience, Concurrency & Timeout Protections

Both `BusinessAuthManager.kt` and `AdminFirestoreManager.kt` include explicit resilience guards developed to prevent ANRs, hangs, and auth deadlocks on flaky mobile networks or unreachable Firestore endpoints:

- **Mutex Serialization:**
  - `verifyMutex` serializes concurrent admin verification calls so duplicate Google Sign-In callbacks don't race.
  - `syncMutex` serializes outbound queue draining so `SyncWorker` and foreground triggers never double-push the same outbox item.
- **Bounded Timeouts:** Uses Kotlin coroutines `withTimeout` / `withTimeoutOrNull` around Firestore `.get().await()` and `.set().await()` calls so unreachable endpoints return promptly instead of hanging login/loading spinners indefinitely.
- **Unreachable Classification:** Helper checks (`isFirestoreUnavailable` / `isFirestoreUnreachable`) detect `UNAVAILABLE`, `DEADLINE_EXCEEDED`, offline network errors, and fall back cleanly to cached Room state + queued outbox writes (`enqueueAdminSync`).
- **Connectivity Observer:** `ConnectivityObserver` / `AdminConnectivityObserver` register `ConnectivityManager.NetworkCallback` to expose reactive online/offline state and automatically trigger queue drain when connectivity returns.

---

## 8. Conflict Resolution & Data Integrity Rules

| Scenario | Strategy |
| --- | --- |
| Concurrent edits to same mutable doc (e.g., item, party) | Last-write-wins using server `updatedAt` timestamp (`FieldValue.serverTimestamp()`) |
| Immutable records (`journalEntries` posting fields, `subscriptionHistory`, `auditLogs`) | `FirestoreMapper.toUpdateMap` preserves immutable fields; `firestore.rules` blocks `createdAt` edits and blocks `update`/`delete` on `subscriptionHistory` |
| Duplicate outbox enqueue | Coalesced by deterministic doc ID or processed sequentially inside `syncMutex` |
| Delete-before-push | `DELETE` operation removes remote document; snapshot listener propagates removal to Room |
| Network drop mid-push | Failed operation remains in outbox; WorkManager retries with exponential backoff (`15s`/`30s` base) |
| App process killed during write | Room transaction guarantees local consistency; WorkManager periodic job replays remaining outbox entries on next connected wake-up |
| Support attachments offline | Local file metadata validated (`<= 2 MB`, MIME & extension check); upload waits until connected |

---

## 9. Sync Failure Observability & User Experience

- **UI Feedback:** Sync status banner/chip surfaces `Online`, `Offline`, `Syncing`, and pending outbox count without blocking data entry.
- **Zero Data Loss Guarantee on Logout/Switch:** Before switching tenant or resetting demo data, Room isolation guarantees no cross-tenant leak. Local pending outbox rows are keyed by `userId` so logging out of Tenant A never syncs Tenant A's rows under Tenant B.
- **Error Classification:** `FirestoreErrorHandler.kt` (`handleFirestoreError(...)`) maps `FirebaseFirestoreException` codes (`PERMISSION_DENIED`, `UNAVAILABLE`, `DEADLINE_EXCEEDED`, `NOT_FOUND`, `RESOURCE_EXHAUSTED`, etc.) into user-safe messages and structured logs without exposing stack traces or credentials.
