# Backend & Integration Specification — MAXBOOK Dual-App Suite

> **Source of truth:** `app/src/main/java/com/nexbook/business/data/remote/`, `admin/src/main/java/com/nexbook/admin/data/remote/`, `firestore.rules`, `storage.rules`, `app/src/main/AndroidManifest.xml`, `admin/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml`, `admin/src/main/res/xml/admin_file_paths.xml`.
> **Secret safety:** No API keys, OAuth client IDs, signing secrets, or service-account tokens are reproduced in this document.

---

## 1. Backend Architecture Summary

MAXBOOK operates **without a custom REST/GraphQL server or Cloud Functions**. Both Android apps connect directly to **Google Firebase** services plus on-device OS sharing/intent integrations:

| Capability | Provider / Mechanism | `:app` (MAXBOOK) | `:admin` (MAXBOOK CONSOLE) |
| --- | --- | --- | --- |
| Primary Cloud Database | **Cloud Firestore (named DB)** | Read/write tenant space, auth lookup, plans, support | Full admin CRUD, plans, users, accounting, support |
| Identity (Admin & optional Google) | **Firebase Auth + Jetpack Credential Manager (`GetSignInWithGoogleOption`)** | Supported for Google Sign-In flow | Mandatory gate (`isAdmin()` verified against email/invite/`platformAdmins`) |
| Identity (Business Username/Password) | **Custom PBKDF2-verified Firestore lookup** (`/businessUsers`, `/businessEmailIndex`, `/tenantDirectory`) | Primary business login flow | Provisions/resets credentials |
| File / Attachment Storage | **Firebase Cloud Storage** | Upload/download support ticket attachments (`<= 2 MB`) | Download/upload support ticket attachments (`<= 2 MB`) |
| Background Sync | **WorkManager** (`SyncWorker`, `AdminSyncWorker`) | 15-min periodic + immediate connected sync + low-stock alerts | 15-min periodic + immediate connected sync |
| Push / Notifications | **Local `NotificationCompat` only** (no FCM) | Low-stock alerts (`nexbook_alerts`), support notification listener | Admin support notification listener |
| AI / LLM / Gemini | **None** | Not implemented | Not implemented |
| Payment Gateway | **None** (manual billing/invoice recording) | Plan quota display only | Invoices, payments, subscription history |
| Cloud Functions | **None** | Not implemented | Not implemented |
| External Messaging | **Android Intent (`com.whatsapp`, `com.whatsapp.w4b`)** | Invoice/ledger/payment reminders | None |
| Local Export / Sharing | **Android `FileProvider` + `ACTION_SEND`/`ACTION_VIEW`** | PDF, CSV, Excel, JSON backup | Admin PDF, CSV, support attachments |

---

## 2. Firebase Project & Named Firestore Database

Both `Application` classes instantiate the **same explicit named Firestore database** rather than `(default)`:

- `app/src/main/java/com/example/NexbookApp.kt` (lines 21–23):
  ```kotlin
  val firestore: FirebaseFirestore by lazy {
      FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
  }
  ```
- `admin/src/main/java/com/nexbook/admin/AdminApp.kt` (lines 19–21):
  ```kotlin
  val firestore: FirebaseFirestore by lazy {
      FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
  }
  ```
- **Firebase Project ID (original deployment):** `gen-lang-client-0082926323`
- **Firestore Database ID:** `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa`
- **Config resource files:**
  - `app/src/main/res/values/firebase_applet_config.xml` (provides `firestore_database_id`, `default_web_client_id`, etc.)
  - `admin/src/main/res/values/firebase_applet_config.xml`
  - `app/google-services.json` and `admin/google-services.json` (gitignored/excluded from sanitized clones; replace with `google-services.json.example` templates when extracting).
- **Verified Live REST Probe Status** (against the named database endpoint):
  - `GET /documents/subscriptionPlans/LITE` → **`HTTP 200`**
  - `GET /documents/subscriptionPlans/PRO` → **`HTTP 200`**
  - `GET /documents/subscriptionPlans/MAX` → **`HTTP 200`**
  - `POST /documents:runQuery` (public plans) → **`HTTP 200`**
  - `GET /documents/subscriptionPlans` (unauthenticated collection list) → **`HTTP 403`** (expected under rules evaluation differences; SDK `get()` and `runQuery` succeed; note `firestore.rules` line 521 specifies `allow get, list: if true;`).

> **Note for reconstruction:** Ensure the target Firebase project enables **Cloud Firestore**, **Firebase Authentication (Google provider)**, and **Firebase Storage**. If using a custom named database, set `firestore_database_id` consistently in both `:app` and `:admin`.

---

## 3. Complete Firestore Collection Contract

### 3.1 Top-Level Platform & Directory Collections

Defined in `admin/src/main/java/com/nexbook/admin/data/remote/AdminFirestoreManager.kt` (`AdminFirestoreCollections`) and enforced by `firestore.rules`:

| Collection Path | Document ID Pattern | Purpose | `:app` Access | `:admin` Access | Rules Summary (`firestore.rules`) |
| --- | --- | --- | --- | --- | --- |
| `subscriptionPlans/{planId}` | `^[A-Z0-9_]{2,32}$` (`LITE`, `PRO`, `MAX`, custom) | Feature flags, limits, PKR/USD pricing | `get`, `list` (read-only) | Full CRUD (cannot delete `LITE`/`PRO`/`MAX`) | Lines 520–534; `allow get, list: if true;` |
| `businessUsers/{usernameKey}` | `^[a-z0-9_\-]{3,40}$` | Business login record incl. `tenantUid`, `planId`, `status`, PBKDF2 `passwordSalt` + `passwordHash`, `expiresAtEpochMs` | `get` by username for auth | Full CRUD + `list` | Lines 536–548; `allow get: if isAdmin() \|\| isValidUsernameId(usernameKey)` |
| `businessEmailIndex/{emailHash}` | SHA-256 hex (`^[a-f0-9]{64}$`) | Maps email hash → `usernameLower` + `tenantUid` | `get` by email hash | Full CRUD + `list` | Lines 550–562 |
| `tenantDirectory/{tenantUid}` | `^biz_[a-f0-9]{16}$` | Fast tenant status/plan/expiry directory checked by rules | `get` during auth/access checks | Full CRUD + `list` | Lines 564–575 |
| `subscriptionHistory/{recordId}` | `isValidId` | Immutable audit history of plan changes | None | `get`, `list`, `create` (`update`/`delete` denied) | Lines 577–587 |
| `platformAdmins/{uid}` | Firebase Auth UID | Active co-admin roster & roles | None | `get`, `list`, `create`, `update`, `delete` | Lines 470–499 |
| `platformAdminInvites/{emailLower}` | Lowercase email | Pre-authorized co-admin invites | None | Primary admin / invited co-admin verification | Lines 500–519 |
| `adminAccounts/{accountId}` | `isValidId` | Platform SaaS Chart of Accounts | None | Admin CRUD | Lines 589–592 |
| `adminJournalEntries/{entryId}` | `isValidId` | Platform SaaS double-entry journals | None | Admin CRUD | Lines 593–598 |
| `adminTaxRates/{rateId}` | `isValidId` | Platform tax rate definitions | None | Admin CRUD | Lines 599–602 |
| `adminCounterparties/{counterpartyId}` | `isValidId` | Platform customers (tenants) & vendors | None | Admin CRUD | Lines 603–606 |
| `adminInvoices/{invoiceId}` | `isValidId` | Platform SaaS invoices | None | Admin CRUD | Lines 607–610 |
| `adminPayments/{paymentId}` | `isValidId` | Platform SaaS payments | None | Admin CRUD | Lines 611–614 |
| `adminAuditLogs/{logId}` | `isValidId` | Platform admin audit trail | None | Admin read/create | Lines 615–629 |

### 3.2 Tenant-Scoped Subcollections (`/users/{userId}/...`)

Defined in `app/src/main/java/com/nexbook/business/data/remote/FirestoreModels.kt` (`FirestoreCollections`) and `firestore.rules` (lines 630–940):

| Subcollection Path | Domain Entity | Sync Operation Notes |
| --- | --- | --- |
| `users/{userId}` | Tenant profile root | Profile & active metadata |
| `users/{userId}/companies/{companyId}` | `Company` | Includes optional `logoBase64` (`<= 750,000` chars), FY dates, currency, taxId |
| `users/{userId}/accounts/{accountId}` | `Account` | Chart of Accounts (`code`, `name`, `accountType`, `openingBalance`, etc.) |
| `users/{userId}/parties/{partyId}` | `Party` | Customers, Suppliers, dual parties |
| `users/{userId}/warehouses/{warehouseId}` | `Warehouse` | Multi-warehouse locations |
| `users/{userId}/items/{itemId}` | `Item` | Products/services, SKU, barcode, reorder point, pricing, taxes |
| `users/{userId}/vouchers/{voucherId}` | `Voucher` | Sales/Purchase invoices, receipts, payments, credit/debit notes, POS sales |
| `users/{userId}/voucherLines/{lineId}` | `VoucherLine` | Line items with qty, rate, discount, tax, totals |
| `users/{userId}/journalEntries/{entryId}` | `JournalEntry` | Double-entry header (`toUpdateMap` handles immutable posting fields) |
| `users/{userId}/journalLines/{lineId}` | `JournalLine` | Debit/credit legs |
| `users/{userId}/stockMovements/{movementId}` | `StockMovement` | Inventory in/out/transfer/adjustment ledger |
| `users/{userId}/teamMembers/{memberId}` | `TeamMember` | Staff members & RBAC roles |
| `users/{userId}/auditLogs/{eventId}` | `AuditLog` | Tenant activity trail |
| `users/{userId}/posRegisters/{registerId}` | `PosRegister` | POS till definitions |
| `users/{userId}/posShifts/{shiftId}` | `PosShift` | Open/close shift floats & variances |
| `users/{userId}/registerCashMovements/{movementId}` | `RegisterCashMovement` | Cash-in / cash-out / safe drops |
| `users/{userId}/suspendedCarts/{cartId}` | `SuspendedCart` | Held POS carts |
| `users/{userId}/whatsappTemplates/{templateId}` | `WhatsappTemplate` | Custom WhatsApp reminder templates |
| `users/{userId}/businessMasters/{masterId}` | `BusinessMaster` | Units, categories, tax presets, payment modes, custom lists |
| `users/{userId}/erpRecords/{recordId}` | `ErpRecord` | Polymorphic JSON envelope for ERP modules (manufacturing, HR, projects, assets, etc.) |
| `users/{userId}/supportNotifications/{notifId}` | `SupportNotification` | Real-time ticket reply/status notifications for `:app` |

**Timestamp convention:** `FirestoreMapper.toCreateMap` sets both `createdAt` and `updatedAt` to `FieldValue.serverTimestamp()`. `firestore.rules` enforces `data.createdAt <= request.time` and `data.updatedAt <= request.time`, and prevents mutating `createdAt` on update (`isValidTimestampsUpdate`).

### 3.3 Support & Helpdesk Collections

Shared by `FirestoreSupportSync` (`:app`) and `AdminSupportRemoteManager` (`:admin`), `firestore.rules` lines 941–1052:

| Path | Purpose | `:app` | `:admin` |
| --- | --- | --- | --- |
| `supportTickets/{ticketId}` | Ticket header (`tkt_*`), status, priority, category, tenant UID | Create/read own tickets, update limited fields | Full read/list/update |
| `supportTickets/{ticketId}/messages/{messageId}` | Conversation thread (`msg_*`) + attachment metadata | Read/create messages | Read/create replies |
| `supportTickets/{ticketId}/internalNotes/{noteId}` | Staff-only private notes | **Denied** | Admin read/create |
| `supportTickets/{ticketId}/history/{eventId}` | Status/assignment audit log | Read own | Read/create |
| `adminNotifications/{notifId}` | Admin alerts for new tickets/tenant replies | Create on ticket event | Read/mark-read/list |

---

## 4. Firebase Cloud Storage Contract (`storage.rules`)

- **Global fallback:** `match /{allPaths=**}` → `allow read, write: if false;`
- **Allowed path pattern:**
  ```
  support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}
  ```
- **Path & payload constraints:**
  - `tenantUid`: `^biz_[a-f0-9]{16}$` or `^[a-zA-Z0-9_\-]{6,128}$`
  - `ticketId`: `^tkt_[a-zA-Z0-9_\-]{6,64}$`
  - `messageId`: `^msg_[a-zA-Z0-9_\-]{6,64}$`
  - `fileName`: length `1..190`; blocks extensions: `exe, dll, msi, bat, cmd, sh, bash, ps1, vbs, js, jar, apk, aab, dex, so, zip, rar, 7z, tar, gz`
  - File size: `0 < size <= 2 * 1024 * 1024` bytes (`2 MB`)
  - Allowed MIME types: `image/jpeg`, `image/png`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`, `text/comma-separated-values`, `application/csv`
- **Access rule caveat:** Current rule permits unauthenticated access when `tenantUid` matches `^biz_[a-f0-9]{16}$` (documented as a high-severity finding in `SECURITY_SPECIFICATION.md`).

---

## 5. Authentication & Authorization Flows

### 5.1 Business App (`:app`) — `BusinessAuthManager.kt`
1. **Username/Email + Password Login:**
   - Resolves email → SHA-256 hash → `businessEmailIndex/{emailHash}` (if email entered) → `usernameLower`.
   - Fetches `businessUsers/{usernameLower}` with bounded timeout (`withTimeout`).
   - Checks `status == "ACTIVE"` and expiry (`expiresAtEpochMs == 0 || expiresAtEpochMs > now`).
   - Verifies password locally using `PasswordSecurity` (`PBKDF2WithHmacSHA256`, 10,000 iterations, 256-bit key, 16-byte random salt, constant-time `MessageDigest.isEqual`).
   - Verifies/caches `tenantDirectory/{tenantUid}` and `subscriptionPlans/{planId}`.
   - Falls back cleanly to cached Room session/plan when `isFirestoreUnavailable`/`isFirestoreUnreachable`.
2. **Offline Demo Mode (`nexbook_demo`):**
   - Uses isolated SQLite DB `nexbook_demo.db` (`NexbookDatabase.DB_DEMO_NAME`).
   - `SyncWorker` explicitly short-circuits when `DemoConstants.isDemoUid(uid)` is true — **zero Firestore reads/writes**.
3. **Google Sign-In (Credential Manager):**
   - Uses `androidx.credentials` (`1.5.0`) + `googleid` (`1.1.1`) + `FirebaseAuth`.
   - Reads `default_web_client_id` generated by Google Services / `firebase_applet_config.xml`.

### 5.2 Admin Console (`:admin`) — `AdminFirestoreManager.kt`
1. **Google Sign-In via Credential Manager + FirebaseAuth:**
   - Requires verified email (`user.isEmailVerified == true`).
   - Primary admin check: `email.equals("aftabhabib.pk@gmail.com", ignoreCase = true)`.
   - Co-admin check: checks `platformAdmins/{uid}` (`active == true`) or `platformAdminInvites/{emailLower}` (`active == true`, auto-provisions `platformAdmins/{uid}`).
   - Protected by `verifyMutex` and bounded timeouts; handles transient network errors via offline Room cache.

---

## 6. Device-Level & External App Integrations

### 6.1 WhatsApp Sharing (`:app`)
- Declared in `app/src/main/AndroidManifest.xml` `<queries>`:
  - `<package android:name="com.whatsapp" />`
  - `<package android:name="com.whatsapp.w4b" />`
- Supports prefilled messages from `whatsappTemplates` (payment reminders, invoice summary, ledger statement) and sharing generated PDFs via `FileProvider`.
- Falls back gracefully to system share sheet (`ACTION_SEND`) if WhatsApp/WhatsApp Business is not installed.

### 6.2 `FileProvider` & Document Export/Viewing
- **Authorities:** `${applicationId}.fileprovider` (`exported="false"`, `grantUriPermissions="true"`).
- **Exposed roots:**
  - `:app` (`app/src/main/res/xml/file_paths.xml`): `shared_cache` (`cache-path /`), `shared_files` (`files-path /`).
  - `:admin` (`admin/src/main/res/xml/admin_file_paths.xml`): `admin_shared_cache` (`cache-path /`), `admin_shared_files` (`files-path /`).
- **Supported MIME intents in `<queries>`:** `application/pdf` (`SEND`/`VIEW`), `image/*` (`VIEW`), `text/plain` (`VIEW`).
- **Generated formats:** PDF (via native `android.graphics.pdf.PdfDocument` in `PdfDocumentGenerator.kt`), CSV, Excel-compatible export, and JSON backup (`BackupRestoreManager.kt`).

### 6.3 CameraX & ML Kit Barcode Scanning (`:app`)
- On-device only — zero cloud API calls.
- Uses `androidx.camera` (`1.5.0`) + `com.google.mlkit:barcode-scanning` (`17.3.0`).
- Manifest declares `<uses-feature android:name="android.hardware.camera" android:required="false" />` so devices without cameras remain supported.

---

## 7. Online vs. Offline Capability Matrix

| Feature | Offline (No Network) | Online (Firestore Connected) |
| --- | --- | --- |
| Demo Mode (`nexbook_demo`) | Full (isolated `nexbook_demo.db`) | Full (never syncs) |
| Voucher/POS/Ledger/Inventory CRUD | Full (writes to Room + `sync_operations` queue) | Immediate push + real-time listeners |
| Double-Entry Reports & PDF/CSV Export | Full (computed locally from Room) | Full |
| Barcode Scanning & Thermal/PDF Print | Full (on-device ML Kit / PdfDocument) | Full |
| First-Time Business Login | Fails cleanly with offline message unless cached session exists | Queries `businessUsers`/`businessEmailIndex` |
| Cached Business Session Unlock (PIN/Biometric) | Full (DataStore + Room) | Re-validates plan/status in background |
| Support Ticket Reply / Attachment Upload | Queued / local preview; attachment upload deferred | Real-time Firestore + Storage (`<= 2 MB`) |
| `:admin` Provisioning & Plan Edits | Queued in `admin_sync_outbox` | Batched atomic writes (`user` + `tenantDirectory` + `emailIndex`) |
| `:admin` Initial Google Sign-In | Requires network + cached session | Credential Manager + Firebase Auth |

---

## 8. Third-Party Retrofit/HTTP Usage Note

Although `gradle/libs.versions.toml` declares `retrofit`, `converter-moshi`, `okhttp`, `logging-interceptor`, `moshi-kotlin`, and `firebase-ai`, **no custom REST API client or Gemini AI call is used in production app workflows**. All cloud transport goes through the official Firebase Android SDKs (`firebase-firestore`, `firebase-auth`, `firebase-storage`). When optimizing APK size for a clean reconstruction, unused dependencies should be audited and commented out or removed.
