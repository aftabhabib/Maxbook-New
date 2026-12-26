# MAXBOOK — Application Security & Rules Audit

> **Redaction Notice:** Zero API keys, `current_key` values, OAuth client IDs/secrets, or keystore credentials are included in this audit.

---

## 1. Security Posture Summary

| Area | Implemented Control | Verified Vulnerability / Gap | Severity |
|---|---|---|---|
| **Tenant Auth & Firestore Isolation** | `tenantUid` random 64-bit (`biz_<16hex>`), PBKDF2-HMAC-SHA256 (`12k` iter, 16-byte salt), `tenantDirectory` status & expiry checks | Unauthenticated (`request.auth == null`) read/write/list to `/users/{biz_...}/**`, `/supportTickets`, and unauthenticated `get` on `/businessUsers/{username}` | **CRITICAL** |
| **Firebase Storage Rules** | Size `<= 2MB`, MIME allowlist, executable extension blocklist, deny-all root fallback | `allow read, write` permits unauthenticated requests (`tenantUid.matches('^biz_[a-f0-9]{16}$')`) AND any `request.auth != null` user without verifying caller-tenant ownership or `ACTIVE` status | **HIGH** |
| **Firestore `canListUserSpace`** | Checks `isValidTenantUid(userId)` for list queries | Does NOT check `tenantDirectory/{userId}.status == 'ACTIVE'` or `expiresAtEpochMs` (unlike `canAccessUserSpace`), allowing list queries on suspended tenants | **MEDIUM** |
| **Android Auto Backup & Device Transfer** | Excludes DataStore (`nexbook_prefs.preferences_pb` / `nexbook_admin_prefs.preferences_pb`) | `android:allowBackup="true"` does **NOT exclude `database/`** — Room SQLite DBs (`nexbook_business.db`, `nexbook_admin.db` w/ cached password hashes, financial ledgers, PII, internal notes) are eligible for cloud/ADB backup | **HIGH** |
| **Release Build Hardening** | ProGuard keep rules defined in both modules | `isMinifyEnabled = false` and `isShrinkResources` absent in both `release` build types; APK code & symbols ship unobfuscated | **HIGH** |
| **Admin Authorization** | Google Sign-In + `platformAdmins` + `platformAdminInvites` verified in `firestore.rules` | Primary Super-Admin email (`aftabhabib.pk@gmail.com`) is hardcoded in `firestore.rules` & `AdminFirestoreManager.kt`; cannot be rotated without an app + rules deploy | **MEDIUM** |
| **Support Internal Notes Isolation** | Dedicated `supportTickets/{id}/internalNotes` subcollection locked to `isAdmin()`; completely omitted from `:app` | Properly isolated in `firestore.rules` & tested in `firestore.test.js` (`Support Tickets` suite) | **PASS** |
| **Support Attachment Malware Defense** | Client magic-byte verification (JPEG/PNG/WEBP/PDF/UTF-8), blocks `MZ`/`ELF`/`PK`/`#!` binaries, path traversal strip | No deployed Cloud Function (`ClamAV`) exists yet; files stay `PENDING_SERVER_SCAN` indefinitely | **MEDIUM** |
| **App Lock & PIN Storage** | `AppPreferencesStore` stores PBKDF2-HMAC-SHA256 salted PIN hash + `BiometricPrompt` | Accepts unsalted `legacySha256("nexbook:$pin")` when stored hash lacks `$` delimiter | **LOW** |

---

## 2. Detailed Vulnerability Findings & Evidence

### [SEC-CRIT-01] Unauthenticated Firestore Access to Tenant Data & Password Hashes (`CRITICAL`)
- **Evidence:**
  - `app/src/main/java/com/nexbook/business/data/prefs/BusinessAuthManager.kt`: Username/password sign-in reads `/businessUsers/{usernameKey}` directly and verifies the PBKDF2 hash locally without calling `Firebase.auth.signInWithCustomToken(...)`.
  - `firestore.rules` (`isBusinessTenantOwner`, `match /businessUsers/{usernameKey}`, `match /businessEmailIndex/{emailHash}`, `match /users/{userId}`):
    - `allow get: if true;` on `/businessUsers/{usernameKey}` (exposes `passwordSalt`, `passwordHash`, `tenantUid`, `contactEmail`, `contactPhone` to anyone who guesses a username) and `/businessEmailIndex/{emailHash}`.
    - `isBusinessTenantOwner(userId)` grants full read/write under `/users/{userId}/**` and `/supportTickets` whenever `userId.matches('^biz_[a-f0-9]{16}$')` and `tenantDirectory/{userId}.status == 'ACTIVE'`, even when **`request.auth == null`**.
- **Impact:** Anyone who discovers or leaks a `biz_<16hex>` `tenantUid` (from a network log, backup, shared device, or support notification reference) can read, modify, and create financial ledgers, inventory, customers, and support tickets for that active tenant directly via the Firestore REST API without authenticating with Firebase Auth.
- **Recommended Fix:** Mint short-lived **Firebase Custom Auth Tokens** via a Cloud Function / HTTPS endpoint upon server-side PBKDF2 verification (removing `passwordSalt`/`passwordHash` from unauthenticated Firestore reads), and change `isBusinessTenantOwner(userId)` to require `request.auth != null && (request.auth.uid == userId || request.auth.token.tenantUid == userId)`.

### [SEC-HIGH-01] Permissive Firebase Storage Rules (`HIGH`)
- **Evidence:** `storage.rules:27–38`:
  ```
  match /support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName} {
    allow read: if request.auth != null || tenantUid.matches('^biz_[a-f0-9]{16}$');
    allow write: if (request.auth != null || tenantUid.matches('^biz_[a-f0-9]{16}$')) && ...
  ```
- **Impact:**
  1. Any unauthenticated client supplying a valid `biz_<16hex>` path can read and write up to 2 MB objects in another tenant's attachment folder (even if that tenant is suspended).
  2. Any authenticated Firebase user (`request.auth != null`) from Tenant A can read/overwrite attachments belonging to Tenant B or CONSOLE admins.
- **Recommended Fix:** Once Firebase Auth Custom Claims (`tenantUid` / `admin`) are issued, restrict reads/writes to matching `request.auth.token.tenantUid == tenantUid` or `request.auth.token.admin == true`.

### [SEC-HIGH-02] Room SQLite Databases Exposed to Android Auto Backup & D2D Transfer (`HIGH`)
- **Evidence:**
  - `app/src/main/AndroidManifest.xml:37–39` (`android:allowBackup="true"`), `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`.
  - `admin/src/main/AndroidManifest.xml:26–28` (`android:allowBackup="true"`), `admin/src/main/res/xml/admin_backup_rules.xml`, `admin/src/main/res/xml/admin_data_extraction_rules.xml`.
- **Impact:** Both XML rule sets exclude `sharedpref` (`nexbook_prefs.preferences_pb` / `nexbook_admin_prefs.preferences_pb`), leaving `<exclude domain="database" path="." />` completely omitted. As a result, `nexbook_business.db` (containing `cached_business_users` PBKDF2 hashes + full company ledgers) and `nexbook_admin.db` (containing all tenants' credential hashes, platform accounting, and private `admin_support_internal_notes`) are eligible for Google Drive cloud backup and unencrypted ADB/device transfers.
- **Recommended Fix:** Exclude `database` domain (`nexbook_business.db`, `nexbook_demo.db`, `nexbook_admin.db` and `-wal`/`-shm` journals) in both `backup_rules` and `data_extraction_rules`, or set `android:allowBackup="false"`.

### [SEC-HIGH-03] Release Obfuscation Disabled (`isMinifyEnabled = false`) (`HIGH`)
- **Evidence:** `app/build.gradle.kts:47` & `admin/build.gradle.kts:45`.
- **Impact:** Release APKs/AABs retain full Kotlin class/method/field names, business logic (`PasswordSecurity`, `PlanCatalog`), and hardcoded super-admin email strings in plain Dalvik bytecode.

### [SEC-MED-01] `canListUserSpace` Missing Active-Tenant Check (`MEDIUM`)
- **Evidence:** `firestore.rules:49–56`: `canAccessUserSpace(userId)` validates `tenantDirectory/{userId}.status == 'ACTIVE'` and expiry, whereas `canListUserSpace(userId)` only checks `isValidTenantUid(userId)`.
- **Impact:** A suspended tenant with `request.auth == null` can still execute collection `list` queries under `/users/{biz_...}/companies`, `vouchers`, `parties`, etc., even though single-document `get` and `create`/`update` fail. (Note: `firestore.test.js:856–870` only tested `.get()` and `.set()` on a suspended tenant, missing `.list()`.)

### [SEC-MED-02] Hardcoded Super-Admin Email & Unrotated Salt Policy (`MEDIUM`)
- **Evidence:** `firestore.rules:16, 476` and `AdminFirestoreManager.kt:54` hardcode `aftabhabib.pk@gmail.com`.
- **Recommendation:** Migrate super-admin governance to Firebase Custom Claims (`admin: true`, `superAdmin: true`) or seed `/platformAdmins/{uid}` cleanly without client source hardcoding.

---

## 3. Verified Positive Security Controls
- **Zero Plaintext Passwords:** `PasswordSecurity.kt` (`:admin`) and `BusinessAuthManager.kt` (`:app`) strictly hash passwords using 16-byte `SecureRandom` salts and `PBKDF2WithHmacSHA256` (`12,000` iterations, constant-time `MessageDigest.isEqual` comparison).
- **Immutable Ledger & Audit Rules:** `firestore.rules` blocks `update`/`delete` (`allow update, delete: if false;`) on `/users/{uid}/journalLines`, `stockMovements`, `auditLogs`, `registerCashMovements`, `/subscriptionHistory`, `/adminAuditLogs`, `/supportTickets/{id}/history`, and `/supportTickets/{id}/internalNotes`.
- **Strict Support Internal Notes Separation:** `:app` contains zero Room tables, Firestore listeners, DTO fields, or UI components for `internalNotes`, and `firestore.rules:120–133` enforces `allow get, list, create: if isAdmin();`.
- **Attachment Safety:** Both `SupportAttachmentValidator` and `AdminSupportAttachmentValidator` inspect file header magic bytes (`FF D8 FF`, `89 50 4E 47`, `RIFF....WEBP`, `%PDF-`), verify strict UTF-8 for `.txt`/`.csv`, strip directory traversal (`../`), block dangerous signatures (`MZ`, `ELF`, `PK`, `#!`, Mach-O), and cap attachments at `2 MB`/file (`5` files, `10 MB`/msg).
- **Play Policy Storage Compliance:** Media selection uses scoped Android Photo Picker / `OpenMultipleDocuments` / `CreateDocument` — zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`) are requested in either manifest.
