# MAXBOOK v2.0 — API, Cloud & Sync Documentation

> **Backend Architecture Note:** MAXBOOK does **not** use a custom REST/Retrofit API server (Retrofit/OkHttp/Moshi dependencies are commented out in `app/build.gradle.kts`). All cloud persistence, authentication, real-time sync, and file storage run directly against **Firebase** (Auth, Named Cloud Firestore, Cloud Storage).

---

## 1. Firebase Project & Endpoints
- **Named Firestore Database:** `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` (configured in `app/src/main/res/values/firebase_applet_config.xml`).
- **Firestore Security Rules:** `/firestore.rules` (`1,052` lines, global deny-all fallback).
- **Storage Security Rules:** `/storage.rules` (`41` lines, global deny-all fallback).
- **Firestore Persistence:** `PersistentCacheSettings` enabled in both `FirestoreSyncManager` and `AdminFirestoreManager`.

---

## 2. Authentication Flows
| Flow | Module | Mechanism | Notes / Security Status |
|---|---|---|---|
| **Tenant Username/Email + Password** | `:app` | Looks up `businessUsers/{usernameKey}` (or `businessEmailIndex/{sha256}`), verifies `PBKDF2WithHmacSHA256` (`10,000` iter, `16`-byte salt), checks `status == ACTIVE` & `expiresAtEpochMs`. | **Critical `SEC-01`:** Sessionless (`request.auth == null`). Migrate to server-side Cloud Function minting Firebase Auth **Custom Tokens**. |
| **Tenant Google Sign-In** | `:app` | Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) → Firebase Auth → SHA-256 lookup in `businessEmailIndex`. | Requires SHA-1/SHA-256 registered in Firebase Console. |
| **Demo Mode** | `:app` | Isolated local `nexbook_demo.db`; zero Firestore writes (`DemoConstants.isDemoUid`). | Always available offline. |
| **Admin Google Sign-In** | `:admin` | Jetpack `CredentialManager` → verified email matched against `PRIMARY_ADMIN_EMAIL` (`SEC-03`) or active `platformAdmins/{uid}` / claimed `platformAdminInvites/{emailLower}`. | Migrate primary check to Firebase Auth Custom Claims (`admin == true`). |

---

## 3. Cloud Firestore Collections Contract

### 3.1 Platform Collections (`AdminFirestoreCollections`)
| Collection Path | Key Operations | Access Summary |
|---|---|---|
| `/platformAdmins/{uid}` | Read/claim/manage operators | Self/`isAdmin()`; Primary Admin non-deletable |
| `/platformAdminInvites/{emailLower}` | Create/revoke/claim co-admin invites | `isAdmin()` or verified matching email |
| `/subscriptionPlans/{planId}` | Publish live plans (`LITE`/`PRO`/`MAX` + custom) | Public `get/list`; `isAdmin()` write; `LITE`/`PRO`/`MAX` non-deletable |
| `/businessUsers/{usernameKey}` | Provision/update/suspend tenants | `isAdmin()` write/list; unauth `get` (**`SEC-01`**) |
| `/businessEmailIndex/{emailHash}` | O(1) SHA-256 email → username/tenant lookup | `isAdmin()` write/list; 64-hex `get` |
| `/tenantDirectory/{tenantUid}` | Live status & expiry gate source | `isAdmin()` write/list; valid `biz_*` `get` |
| `/subscriptionHistory/{recordId}` | Immutable subscription lifecycle log | `isAdmin()` read + create (**append-only**) |
| `/adminAccounts`, `/adminTaxRates`, `/adminCounterparties`, `/adminInvoices`, `/adminPayments` | Internal SaaS accounting & billing | `isAdmin()` read/write |
| `/adminJournalEntries/{entryId}` | Double-entry platform journals | `isAdmin()` read/create/update (**no delete**) |
| `/adminAuditLogs/{logId}` | Operator audit trail | `isAdmin()` read + create (`actorUid == auth.uid`, **append-only**) |
| `/adminNotifications/{notifId}` | New ticket / tenant reply alerts | `isAdmin()` read/update; tenant/admin create |

### 3.2 Tenant Subcollections (`/users/{userId}/*`)
- **Mutable (CRUD):** `parties`, `warehouses`, `items`, `voucherLines`, `teamMembers`, `posRegisters`, `suspendedCarts`, `whatsappTemplates`, `businessMasters`, `erpRecords` *(locks `userId`, `companyId`, `recordKind` on update)*.
- **No Delete:** `companies`, `journalEntries`, `posShifts`; `accounts` (if `systemAccount == true`); `vouchers` (if `status != 'DRAFT'`).
- **Immutable Append-Only:** `journalLines`, `stockMovements`, `auditLogs`, `registerCashMovements`.
- **Read-Receipt Scoped:** `supportNotifications` (`isAdmin()` create; tenant updates `read`/`readAtEpochMs` only).
- **Known Rules Gap (`SEC-04`):** `canListUserSpace(userId)` currently checks `isValidTenantUid(userId)` without checking active status/expiry.

### 3.3 Bidirectional Support Desk (`/supportTickets/{ticketId}`)
- Ticket IDs match `^TKT-[A-Z0-9]{6}$`; status values: `OPEN`, `IN_PROGRESS`, `AWAITING_RESPONSE`, `RESOLVED`, `CLOSED`.
- Subcollections:
  - `messages/{messageId}` (`body <= 4000`, `attachmentsJson <= 32KB`, `senderRole` `BUSINESS`|`ADMIN`, no delete).
  - `internalNotes/{noteId}` (**`isAdmin()` only**, append-only).
  - `history/{eventId}` (append-only audit timeline).

---

## 4. Firebase Storage Attachment Contract
- **Path:** `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}`
- **Constraints (`storage.rules` + `SupportAttachmentValidator` / `AdminSupportAttachmentManager`):**
  - Max `5` files per message/ticket, `0 < size <= 2 MB` per file.
  - MIME allowlist: `image/jpeg`, `image/png`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`, `application/csv`, `text/comma-separated-values`.
  - Extension blocklist: `exe`, `dll`, `msi`, `bat`, `cmd`, `sh`, `bash`, `ps1`, `vbs`, `js`, `jar`, `apk`, `aab`, `dex`, `so`, `zip`, `rar`, `7z`, `tar`, `gz`.
  - Client validates header magic bytes and computes SHA-256 digest before upload.
  - **Gap (`GAP-SUP-01`):** No Cloud Functions v2 ClamAV scanning or killed-app FCM push trigger deployed yet.

---

## 5. Offline Outbox Sync Protocol
1. Every domain mutation commits local rows + `sync_operations` / `admin_sync_outbox` (`status = PENDING`) inside one Room `@Transaction`.
2. `ConnectivityObserver` + `WorkManager` (`NetworkType.CONNECTED`, 15m periodic + expedited one-time) serialize flushes via a `Mutex`.
3. Errors increment `retryCount`, record `lastError`, and surface status banner (`SyncStatus.ERROR` — see runtime `PERMISSION_DENIED` observation in `VERIFICATION_REPORT.md` / `GAP-SEC-06`).
4. Snapshot listeners merge remote documents via `updatedAtEpochMs` last-write-wins (watermark delta queries tracked in `GAP-DATA-01`).

---

## 6. External / Unconnected Integrations
The following are **not implemented** and are honestly marked *Not Connected* in `:admin` `PlatformOpsScreen.kt`:
- Payment gateway webhooks (Stripe / JazzCash / EasyPaisa)
- Live bank feed aggregation
- Government e-invoicing portals (FBR / ZATCA / GST)
- Cloud Functions v2 (Custom Token auth, ClamAV malware scanning, FCM server pushes)
- Cloud LLM / AI API endpoints
