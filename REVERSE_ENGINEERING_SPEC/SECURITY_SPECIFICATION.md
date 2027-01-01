# Security & Compliance Specification — MAXBOOK Dual-App Suite

> **Source of truth:** `firestore.rules`, `storage.rules`, `app/src/main/AndroidManifest.xml`, `admin/src/main/AndroidManifest.xml`, `app/proguard-rules.pro`, `admin/proguard-rules.pro`, `app/build.gradle.kts`, `admin/build.gradle.kts`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `admin/src/main/res/xml/admin_backup_rules.xml`, `PasswordSecurity`, `AppPreferencesStore`, `BusinessAuthManager`, `AdminFirestoreManager`.
> **Secret policy:** Zero API keys, OAuth tokens, passwords, or private signing keys appear in this document.

---

## 1. Security Posture Overview

Both apps apply solid client-side cryptographic and Android platform defaults (PBKDF2 password hashing, constant-time comparisons, DataStore exclusion from backup, non-exported `FileProvider`, least-privilege manifests, zero hardcoded API keys in `src/main`). However, the **reverse-engineering audit identified concrete backend and release-build gaps**—most notably unauthenticated Firestore/Storage access paths introduced to support custom username/password login without Firebase Auth—that **must be remediated before public production launch**.

---

## 2. Authentication & Credential Security

### 2.1 Password Hashing (`PasswordSecurity`)
- **Algorithm:** `PBKDF2WithHmacSHA256`
- **Iterations:** `10,000` (consider raising to `>= 210,000` or Argon2id for new accounts in production)
- **Derived Key Length:** `256 bits` (32 bytes)
- **Salt:** `16 bytes` cryptographically random salt per user/credential
- **Verification:** Constant-time comparison using `MessageDigest.isEqual(...)` to prevent timing side-channel attacks.
- **Email Lookup Privacy:** Emails are normalized and hashed with `SHA-256` before indexing in `businessEmailIndex/{emailHash}` (no raw email strings in document IDs).

### 2.2 Local App Lock (PIN & Biometrics)
- **PIN Storage:** Salted hash stored inside Jetpack DataStore (`nexbook_prefs.preferences_pb` / `nexbook_admin_prefs.preferences_pb`). Plaintext PIN is never persisted.
- **Biometric Authentication:** `androidx.biometric:biometric:1.1.0` (`BiometricPrompt`) gated by `<uses-permission android:name="android.permission.USE_BIOMETRIC" />`.
- **Backup Exclusion:** Both `nexbook_prefs.preferences_pb` / `nexbook_admin_prefs.preferences_pb` and the `datastore/` directory are excluded from Android Auto Backup and device-to-device transfer via `backup_rules.xml`, `data_extraction_rules.xml`, and `admin_backup_rules.xml`.

### 2.3 Admin Authorization Model (`:admin`)
- Enforced both client-side (`AdminFirestoreManager.kt`) and server-side (`firestore.rules`):
  - `isSignedIn()`: requires non-null `request.auth`.
  - `isPrimaryAdmin()`: requires `request.auth.token.email == 'aftabhabib.pk@gmail.com'` AND `request.auth.token.email_verified == true`.
  - `isInvitedCoAdmin()`: requires verified email present and `active == true` in `platformAdminInvites/{emailLower}`.
  - `isAdmin()`: `isPrimaryAdmin()` OR document `platformAdmins/{request.auth.uid}` exists with `active == true`.
- **Note:** Business tenants (`biz_*` accounts) have **zero** access to admin collections (`adminAccounts`, `adminInvoices`, `adminAuditLogs`, `platformAdmins`, `internalNotes`, etc.).

---

## 3. Android Manifest & Permission Audit

### 3.1 `:app` (`app/src/main/AndroidManifest.xml`)
| Declaration | Classification | Justification | Play Policy Status |
| --- | --- | --- | --- |
| `INTERNET` | Normal (install-time) | Firestore, Auth, Storage | Compliant |
| `ACCESS_NETWORK_STATE` | Normal (install-time) | `ConnectivityObserver` offline/online sync | Compliant |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Low-stock & support reply alerts | Requested via Compose runtime launcher |
| `USE_BIOMETRIC` | Normal | `BiometricPrompt` app lock | Compliant |
| `CAMERA` | Runtime | CameraX + ML Kit barcode scanner (`required="false"`) | Requested at runtime when opening scanner |
| Broad storage (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, etc.) | **NOT declared** | Uses zero-permission Photo Picker / SAF | Compliant |
| `MainActivity` (`exported="true"`) | Launcher | Entry point | Required |
| `FileProvider` (`exported="false"`, `grantUriPermissions="true"`) | Secure provider | Scoped sharing for PDF/CSV/attachments | Compliant |
| `android:allowBackup="true"` | Backup | DataStore excluded; **Room DBs NOT excluded** (see §6.6) | Needs hardening |
| `android:supportsRtl="true"` | Localization | Urdu / Arabic RTL layout support | Compliant |

### 3.2 `:admin` (`admin/src/main/AndroidManifest.xml`)
- Declares **only**: `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC` (no `CAMERA`, no WhatsApp queries).
- `AdminMainActivity` (`exported="true"`), `FileProvider` (`exported="false"`, `grantUriPermissions="true"`).
- `android:allowBackup="true"` with `admin_backup_rules.xml` / `admin_data_extraction_rules.xml`.

---

## 4. Source-Code Secrets Audit

- **`app/src/main/` & `admin/src/main/`:** **0 hardcoded API keys, secrets, bearer tokens, or private keys.**
- **`src/test/`:** Contains 3 synthetic placeholder test API key strings used exclusively inside unit/Robolectric test fixtures.
- **Signing files:** `debug.keystore` / `debug.keystore.base64` exist for local/CI debug signing only and **must not** be used for Play Store production signing. Excluded from `MAXBOOK-Clone/` and `MAXBOOK-Clone.zip`.
- **Google Services config:** `app/google-services.json` and `admin/google-services.json` contain Firebase client configuration and **must** be replaced per environment; sanitized templates (`google-services.json.example`) are used in clones.

---

## 5. Build Hardening & Obfuscation (ProGuard / R8)

- **Current state in both `app/build.gradle.kts` (line 47) and `admin/build.gradle.kts` (line 45):**
  - `isMinifyEnabled = false` on `release` buildType.
  - `sourceCompatibility = JavaVersion.VERSION_11`, `targetCompatibility = JavaVersion.VERSION_11`.
  - `compileSdk = 36 (minorApiLevel = 1)`, `targetSdk = 36`, `minSdk = 24`.
- **Existing keep rules:**
  - `app/proguard-rules.pro` (27 lines) preserves `@Keep` Firestore models, `kotlinx.serialization` serializers/companions in `com.nexbook.business.**`, `RoomDatabase` subclasses, `androidx.credentials.**`, `com.google.android.libraries.identity.googleid.**`, and suppresses `com.google.mlkit.**` warnings.
  - `admin/proguard-rules.pro` (24 lines) mirrors the above for `com.nexbook.admin.**` (without ML Kit).
- **Production recommendation:** Enable `isMinifyEnabled = true` and `isShrinkResources = true` for release builds, upload `mapping.txt` to Crashlytics/Play Console, and smoke-test serialization/Firestore deserialization/Credential Manager after shrinking.

---

## 6. Verified Security Findings & Remediation Register

Every finding below was verified directly in the repository source files:

| # | Severity | Location | Finding | Production Remediation |
| --- | --- | --- | --- | --- |
| **SEC-01** | **HIGH** | `storage.rules` lines 28–29 | `allow read, write: if request.auth != null \|\| tenantUid.matches('^biz_[a-f0-9]{16}$')` permits **unauthenticated** clients who know or guess a `biz_<16-hex>` UID to read or overwrite any attachment matching the path/MIME rules (and any signed-in user to read another tenant's attachments). | Authenticate every business user with Firebase Auth (e.g., Custom Token minted by Cloud Function or Firebase Email/Password Auth) and enforce `request.auth != null && (request.auth.uid == tenantUid \|\| isAdmin())`. |
| **SEC-02** | **HIGH** | `firestore.rules` lines 39–56 | `isBusinessTenantOwner(userId)` validates only that `userId` matches `^biz_[a-f0-9]{16}$` and `/tenantDirectory/{userId}` is `ACTIVE` and unexpired — it **does not verify `request.auth` matches that tenant**. `canListUserSpace(userId)` similarly allows `list` for any valid `biz_*` format string. | Require `request.auth != null` and bind `request.auth.uid == userId` (or custom claim `request.auth.token.tenantUid == userId`). Never allow unauthenticated list/read/write on tenant accounting records. |
| **SEC-03** | **MEDIUM-HIGH** | `firestore.rules` lines 536–575 | `/businessUsers/{usernameKey}`, `/businessEmailIndex/{emailHash}`, and `/tenantDirectory/{tenantUid}` allow unauthenticated `get` to enable custom username/password login without Firebase Auth. Anyone who knows a username can fetch that user's PBKDF2 `passwordSalt`, `passwordHash`, `planId`, `status`, and `tenantUid`. | Replace client-side hash verification with a **Cloud Function / backend auth endpoint** that verifies passwords server-side and returns a signed **Firebase Custom Auth Token** (or migrate directly to Firebase Auth Email/Password). Disable unauthenticated reads on `/businessUsers`. |
| **SEC-04** | **MEDIUM** | `AdminFirestoreManager.kt:58`, `firestore.rules:16` | Hardcoded primary admin email `aftabhabib.pk@gmail.com` in source code and security rules. | Migrate primary/super-admin privilege to **Firebase Auth Custom Claims** (e.g., `role: "super_admin"`) or a protected server-managed allowlist in `platformAdmins`. |
| **SEC-05** | **MEDIUM** | `app/google-services.json`, `admin/google-services.json` | Files contain **unrelated legacy Android package client entries** alongside `com.nexbook.business.gaxnon` and `com.nexbook.admin.hubxzk`. | Provision a clean, dedicated production Firebase project containing only the official production `:app` and `:admin` package names and SHA-1/SHA-256 release signing fingerprints. |
| **SEC-06** | **MEDIUM** | `backup_rules.xml`, `data_extraction_rules.xml`, `admin_backup_rules.xml`, `admin_data_extraction_rules.xml` | Backup rules exclude DataStore prefs (`nexbook_prefs.preferences_pb`, `datastore/`), **but do NOT exclude Room SQLite databases** (`nexbook_business.db`, `nexbook_demo.db`, `nexbook_admin.db`). Sensitive accounting records may be included in unencrypted/OS-managed cloud backups or device transfers. | Either set `android:allowBackup="false"` or explicitly add `<exclude domain="database" path="nexbook_business.db" />` (plus `-wal`/`-shm` sidecars) and handle backup solely via explicit user-initiated encrypted backup/restore or Firestore sync. |
| **SEC-07** | **MEDIUM** | `app/build.gradle.kts:47`, `admin/build.gradle.kts:45` | `isMinifyEnabled = false` on release builds; no resource shrinking. | Enable R8 minification & resource shrinking for release; verify keep rules with a release APK smoke test. |
| **SEC-08** | **LOW-MEDIUM** | `PasswordSecurity` | PBKDF2 iteration count is `10,000` (below OWASP 2023 recommendation of `600,000` for HMAC-SHA256). | Gradually upgrade iteration count with versioned hash format (e.g., `pbkdf2_sha256$210000$...`) on next login/password reset. |
| **SEC-09** | **LOW** | `gradle/libs.versions.toml` | `firebase-appcheck-debug` / `firebase-appcheck-recaptcha` declared in version catalog, but **Firebase App Check is not initialized** in `NexbookApp.kt` or `AdminApp.kt`. | Enable Play Integrity App Check in production for both `:app` and `:admin` to block unauthorized API clients. |
| **SEC-10** | **LOW** | `file_paths.xml`, `admin_file_paths.xml` | `<cache-path path="/" />` and `<files-path path="/" />` expose the entire internal cache and files directories to `FileProvider` URI grants. | Narrow paths to dedicated subdirectories (e.g., `path="exports/"` and `path="attachments/"`) so unrelated app files (including DataStore or internal state) can never be shared even accidentally. |

---

## 7. Security Strengths Already Present

- Global `allow read, write: if false;` deny-all fallback at the top of both `firestore.rules` (lines 6–8) and `storage.rules` (lines 6–8).
- Strict schema validation helper functions across `firestore.rules` (`isValidCompany`, `isValidAccount`, `isValidPlanDefinition`, `isValidTimestampsCreate`, `isValidTimestampsUpdate`, `isOptStr` length caps, `logoBase64 <= 750,000`).
- Immutable `subscriptionHistory` (`allow update, delete: if false;`) and `createdAt` immutability checks.
- Support attachment hardening: `2 MB` size limit, MIME allowlist, executable/archive extension denylist, regex-validated IDs.
- Internal admin notes (`supportTickets/{id}/internalNotes`) strictly isolated from business users.
- Zero `WebView` arbitrary JS injection, zero Dynamic Code Loading (DCL), zero broad storage permissions, and zero plaintext PIN/password storage.
- `android:exported="false"` on both `FileProvider` declarations.

---

## 8. Pre-Release Security Verification Checklist

- [ ] Remediate **SEC-01**, **SEC-02**, **SEC-03** by binding all Firestore/Storage rules to verified `request.auth.uid`.
- [ ] Run automated Firebase Emulator security tests (`firestore.test.js`) verifying cross-tenant denial and unauthenticated denial.
- [ ] Enable Firebase App Check with **Play Integrity** for production release builds.
- [ ] Rotate/clean `google-services.json` in a dedicated production Firebase project with Play App Signing SHA-256 fingerprints.
- [ ] Exclude Room databases from Auto Backup or disable `android:allowBackup`.
- [ ] Narrow `file_paths.xml` / `admin_file_paths.xml` to `exports/` and `attachments/`.
- [ ] Enable R8 `isMinifyEnabled = true` and `isShrinkResources = true` and verify release build end-to-end.
- [ ] Verify `POST_NOTIFICATIONS` and `CAMERA` denied-state UX gracefully degrades without crashes.
