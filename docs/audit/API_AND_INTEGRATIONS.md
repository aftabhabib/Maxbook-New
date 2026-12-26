# MAXBOOK — APIs, Firebase & Device Integrations

---

## 1. Firebase Ecosystem Integrations

Both `:app` and `:admin` bind to the same Firebase project configured via `app/google-services.json`, `admin/google-services.json`, and `res/values/firebase_applet_config.xml`.

### 1.1 Named Cloud Firestore Instance
- **Target Database:** Non-default named database ID `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` (resolved at runtime via `R.string.firestore_database_id` in both `FirestoreSyncManager` and `AdminFirestoreManager` via `Firebase.firestore(databaseId)`).
- **Offline Persistence:** Firestore SDK local cache enabled alongside Room SQLite source-of-truth.
- **Realtime Listeners:**
  - `:app` (`FirestoreSyncManager`): Attaches **18** snapshot listeners under `/users/{tenantUid}/...` + root listeners for `/subscriptionPlans`, `/businessUsers/{usernameKey}`, and `/tenantDirectory/{tenantUid}`.
  - `:app` (`FirestoreSupportSync`): Attaches listeners on `/supportTickets` (`whereEqualTo("tenantUid", uid)`), `/users/{uid}/supportNotifications`, and active ticket `messages` + `history`.
  - `:admin` (`AdminFirestoreManager`): Attaches **12** root collection listeners (`subscriptionPlans`, `businessUsers`, `platformAdmins`, `platformAdminInvites`, `subscriptionHistory`, `adminAuditLogs`, `adminAccounts`, `adminJournalEntries`, `adminTaxRates`, `adminCounterparties`, `adminInvoices`, `adminPayments`).
  - `:admin` (`AdminSupportRemoteManager`): Attaches listeners on `/supportTickets`, `/adminNotifications`, and active ticket `messages`, `internalNotes`, and `history`.

### 1.2 Firebase Authentication & Jetpack Credential Manager
- **Library Stack:** `firebase-auth` (BOM `35.1.0`) + `androidx.credentials:credentials:1.5.0` + `credentials-play-services-auth:1.5.0` + `com.google.android.libraries.identity.googleid:1.1.1`.
- **Flow (`AdminAuthHelper` & `BusinessAuthManager`):**
  1. Requests `GetSignInWithGoogleOption` (and automatic `GetGoogleIdOption` one-tap in `:admin`) using `@string/default_web_client_id` generated from `google-services.json`.
  2. Exchanges returned `GoogleIdTokenCredential.idToken` via `GoogleAuthProvider.getCredential(idToken, null)` with `Firebase.auth.signInWithCredential()`.
  3. **`:app` Divergence:** Business tenants logging in with Console-issued Username/Email + Password **do NOT obtain a Firebase Auth token** (no anonymous auth or Custom Auth Token minting exists). Those sessions authenticate locally against `/businessUsers/{usernameKey}` PBKDF2 hashes and interact with Firestore while `request.auth == null`.

### 1.3 Firebase Storage (`storage.rules`)
- **Library:** `firebase-storage` (BOM `35.1.0`).
- **Bucket Path Schema:** `support_attachments/{tenantUid}/{ticketId}/{messageId}/{attachmentId}_{sanitizedFileName}`.
- **Usage (`SupportAttachmentManager` & `AdminSupportAttachmentManager`):**
  - Streams validated `Uri` bytes, computes SHA-256 checksum, sets `StorageMetadata` (`contentType`, `attachmentId`, `sha256`), uploads via `.putFile().await()`, fetches `.downloadUrl.await()`, and embeds serialized `SupportAttachment` metadata JSON in the chat message / ticket.
  - Enforces client-side limits (`2 MB`/file, max `5` files, `10 MB`/message) mirrored in `storage.rules` (`size <= 2 * 1024 * 1024`, MIME allowlist, extension blocklist).

---

## 2. Device Hardware & Android System API Integrations

| Integration | Module(s) | Library / Android API | Permissions Required | Behavior |
|---|---|---|---|---|
| **Camera Barcode Scanner** | `:app` | CameraX `1.5.0` (`core`, `camera2`, `lifecycle`, `view`) + ML Kit `barcode-scanning:17.3.0` | `CAMERA` (runtime `RequestPermission`) | Live viewfinder `PosBarcodeScannerSheet` scans EAN-13/UPC/QR codes to add POS cart items or match inventory SKUs |
| **Biometric App Lock** | `:app` (`:admin` declares permission only) | `androidx.biometric:biometric:1.1.0` (`BiometricPrompt`) | `USE_BIOMETRIC` (normal install-time) | Unlocks `AppLockGateScreen` via hardware fingerprint/face or device credential fallback (`FragmentActivity` host) |
| **Local System Notifications** | `:app`, `:admin` | `NotificationManagerCompat`, `NotificationChannel` | `POST_NOTIFICATIONS` (runtime on Android 13+) | `:app` channels `nexbook_alerts` + `maxbook_support_alerts`; `:admin` channel `maxbook_admin_support_alerts`. Tapping opens `SupportTicketDetail` / `AdminSupportTicketDetailRoute` via `EXTRA_TICKET_ID` intent extra |
| **PDF Generation & Preview** | `:app`, `:admin` | `android.graphics.pdf.PdfDocument`, `android.graphics.pdf.PdfRenderer` | None (app-private cache + `FileProvider`) | `:app` generates A4, 58mm, & 80mm thermal PDFs; `:admin` generates A4 Portrait/Landscape invoices, receipts, & statements; both render live bitmap page previews via `PdfRenderer` |
| **System Print Spooler** | `:app`, `:admin` | `android.print.PrintManager` + custom `PrintDocumentAdapter` | None | Prints generated PDFs directly from `PdfPreviewDialog` / `AdminPdfPreviewDialog` |
| **Document Export / Import (SAF & FileProvider)** | `:app`, `:admin` | `ActivityResultContracts.CreateDocument`, `OpenDocument`, `GetContent`, `FileProvider` | Zero storage permissions (`READ_EXTERNAL_STORAGE` omitted cleanly) | Saves/opens `.pdf`, `.csv`, `.xlsx`, `.json` backup, and support attachments via scoped Android Photo Picker / SAF |
| **OOXML Excel Export** | `:admin` | Pure Kotlin `java.util.zip.ZipOutputStream` + XML builder | None (SAF `CreateDocument`) | Produces valid multi-tab/styled `.xlsx` spreadsheets (`[Content_Types].xml`, `_rels/.rels`, `xl/workbook.xml`, `xl/styles.xml`, `xl/worksheets/sheet1.xml`) |
| **WhatsApp Business / Standard Launch** | `:app` | `Intent.ACTION_VIEW` (`https://wa.me/{e164}?text=...`), `Intent.ACTION_SEND`, `<queries>` `com.whatsapp` & `com.whatsapp.w4b` | None | Sends pre-filled statement/receipt summaries or attaches generated PDFs to normalized customer WhatsApp numbers |
| **International Phone Parsing** | `:app`, `:admin` | `com.googlecode.libphonenumber:libphonenumber:8.13.52` | None | Parses, validates, and normalizes phone inputs to E.164 with 45+ curated country dial codes |
| **Background Work & Network Monitor** | `:app`, `:admin` | `androidx.work:work-runtime-ktx:2.10.0`, `ConnectivityManager.NetworkCallback` | `INTERNET`, `ACCESS_NETWORK_STATE` | Periodic 15-min & expedited outbox flush constrained by `NetworkType.CONNECTED` |

---

## 3. Third-Party REST APIs & Build-Time Secrets

- **No External HTTP Client in Runtime APK:** `retrofit`, `okhttp`, `moshi`, `play-services-location`, `accompanist-permissions`, and `firebase-ai` remain commented out in `app/build.gradle.kts` (`admin/build.gradle.kts` omits them completely).
- **Secrets Gradle Plugin (`2.0.1`):** Configured in both `:app` and `:admin` reading `.env` with `.env.example` fallback (contains commented `# GEMINI_API_KEY=MY_GEMINI_API_KEY`; zero active API keys are packaged via `BuildConfig`).
