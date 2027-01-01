# MAXBOOK Support, Live Chat & Attachment Security Setup Guide

This document describes the Firebase Storage rules, Firestore rules, server-side malware scanning architecture, and push notification configuration for the shared **MAXBOOK Business** and **MAXBOOK CONSOLE** support system.

## 1. Security Rules Included in Repository

- `firestore.rules`:
  - `supportTickets/{ticketId}`: Scoped to owning Business tenant (`tenantUid`) and verified MAXBOOK CONSOLE Admins (`isAdmin()`). Validates status transitions, ticket number format (`TKT-[A-Z0-9]{6}`), field sizes, and prevents ticket deletion.
  - `supportTickets/{ticketId}/messages/{messageId}`: Bidirectional live chat messages enforcing role-matched `senderRole` (`BUSINESS` vs `ADMIN`) and immutable message history.
  - `supportTickets/{ticketId}/internalNotes/{noteId}`: **Strictly Admin-only (`allow get, list, create: if isAdmin();`)**. MAXBOOK Business never queries, stores, or displays internal notes, and Firestore rules reject any non-admin read or write.
  - `supportTickets/{ticketId}/history/{eventId}`: Append-only ticket lifecycle audit timeline.
  - `users/{userId}/supportNotifications/{notifId}` and `adminNotifications/{notifId}`: Scoped real-time alert streams with `read` / `readAtEpochMs` acknowledgement tracking.
- `storage.rules`:
  - Path: `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}`
  - Max file size: `2 MB` (`2 * 1024 * 1024` bytes)
  - Allowed MIME types: `image/jpeg`, `image/png`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`, `text/comma-separated-values`, `application/csv`
  - Blocks executables, scripts, and archives (`exe`, `dll`, `bat`, `sh`, `js`, `jar`, `apk`, `aab`, `dex`, `zip`, `rar`, `7z`, etc.) and denies public directory listing.

## 2. Client-Side Attachment Safety Controls

Implemented identically in `SupportAttachmentValidator` (`:app`) and `AdminSupportAttachmentValidator` (`:admin`):
1. Filename path traversal stripping, control-character removal, and truncation to `<= 150` characters.
2. Strict per-file limit (`2 MB`), max `5` attachments per ticket/message, and `10 MB` combined total limit per message.
3. Magic-byte signature inspection (JPEG `FF D8 FF`, PNG `89 50 4E 47`, WEBP `RIFF....WEBP`, PDF `%PDF-`) and strict UTF-8 validation for `.txt`/`.csv`.
4. Rejects disguised executables/archives (`MZ`, `ELF`, `PK` ZIP/APK/JAR, Mach-O/Java class, `#!` script shebangs) regardless of file extension.
5. Marks newly uploaded files as `PENDING_SERVER_SCAN` (`Client Verified • Pending Server Scan`) until server-side scanning updates the metadata to `CLEAN` or `QUARANTINED`.

## 3. Deploying Rules to Firebase

Ensure `firebase.json` is configured with both `firestore.rules` and `storage.rules`, then run:

```bash
firebase deploy --only firestore:rules,storage
```

Verify rules using the Firebase Emulator Suite (`node --test firestore.test.js`):

```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

## 4. Recommended Server-Side Virus / Malware Scanning (Cloud Functions v2 + ClamAV)

Client-side magic-byte checks cannot replace server-side antivirus scanning. Deploy an `onObjectFinalized` Cloud Function in your Firebase project:

1. Listen to `support_attachments/{tenantUid}/{ticketId}/{messageId}/{fileName}`.
2. Stream the uploaded object into an ephemeral Cloud Run / Cloud Function container running `clamscan` (ClamAV).
3. If clean:
   - Update Storage custom metadata `scanStatus = "CLEAN"`.
   - Optionally update matching `SupportAttachment` status inside Firestore `/supportTickets/{ticketId}/messages/{messageId}` (`attachmentsJson`) to `CLEAN`.
4. If infected:
   - Move/quarantine or delete the object from Firebase Storage immediately.
   - Update attachment status to `QUARANTINED` so clients hide download/open actions and alert admins.

## 5. Recommended Background Push Notifications (FCM)

Real-time in-app alerts + Android `NotificationCompat` local notifications (`SupportLocalNotifier` in Business, `AdminLocalNotifier` in CONSOLE) work immediately when listeners are active, with tap deep-linking straight to the ticket conversation (`SupportTicketDetail` / `AdminSupportTicketDetailRoute`).

To wake devices when the app is terminated:
1. Store each device's FCM registration token under `/users/{userId}/fcmTokens/{token}` (Business) and `/platformAdmins/{uid}` (Admin).
2. Add a Firestore `onDocumentCreated` Cloud Function on `/users/{userId}/supportNotifications/{notifId}` and `/adminNotifications/{notifId}` that dispatches an FCM data message containing `ticket_id`, `ticket_number`, and `subject`.
3. Note: Named non-default Firestore database ID `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` should be passed explicitly to the Cloud Functions `database` trigger parameter.
