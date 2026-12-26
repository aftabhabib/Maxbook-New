# MAXBOOK — Specification Reconciliation & Gap Analysis

This audit reconciles historical requirements (`NEXBOOK_APPLICATION_SPEC.md`, `MAXBOOK_APPLICATION_PROMPT.md`, user rebranding/support directives, and `SUPPORT_SETUP_AND_SECURITY.md`) against the verified source code on disk.

---

## 1. Specification vs. Implementation Conflict Matrix

| Topic | Historical / User Prompt Spec | Verified Implementation on Disk | Status & Impact |
|---|---|---|---|
| **Application IDs** | Rebrand prompt specified `ai.maxbook..pk` (`:app`) and `ai.maxadmin..pk` (`:admin`) — note invalid double-dot `..` syntax | `:app` = `com.nexbook.business.kwicup`; `:admin` = `com.nexbook.admin.hubxzk` (matching `google-services.json`) | **Divergent (Intentional Validity Guard).** Re-IDing requires valid syntax (e.g., `ai.maxbook.business.pk`) + Firebase Console registration |
| **CONSOLE Launcher Label** | Earlier prompt contained typo `"MAX COMSOLE"` | `admin/src/main/res/values/strings.xml` sets **`MAXBOOK CONSOLE`** | **Resolved cleanly** in favor of correct spelling |
| **Business vs. Free Copy** | `NEXBOOK_APPLICATION_SPEC.md` and `ManagementScreens.kt:857` state *"100% Free Business Accounting"* and *"Schema v3"* | Full SaaS tier & quota engine (`LITE`, `PRO`, `MAX`, custom plans) active; `:app` Room DB is **v6 (33 tables)** | **Verified Stale UI Bug (`GAP-UX-01`).** Users on Help screen see wrong DB version and wrong pricing claim |
| **Document Scope (`MAXBOOK_APPLICATION_PROMPT.md`)** | Claims `:app` is Room v5 (`29` tables, `25` routes) and `:admin` is Room v2 (`13` tables, `9` routes) | **Code evolved significantly afterward:** Support & Live Chat update upgraded `:app` to **v6 (`33` tables, `27` routes)** and `:admin` to **v3 (`18` tables, `11` routes)** + Firebase Storage | **Superseded** by this audit's `/docs/audit/` package |
| **Support Server Malware Scan & FCM Push** | `SUPPORT_SETUP_AND_SECURITY.md` specifies Cloud Functions v2 (`ClamAV` `onObjectFinalized` + `FCM` `onDocumentCreated`) | Client tags uploads `PENDING_SERVER_SCAN` and wires local `NotificationCompat`; **zero Cloud Functions source exists in repository** | **Partially Implemented (`GAP-SEC-01` / `GAP-SUP-01`)** — client ready, backend Cloud Functions missing |

---

## 2. Prioritized Technical & Functional Gap Register

| Gap ID | Category | Description & Verified Evidence | Severity | Recommended Action |
|---|---|---|---|---|
| `GAP-SEC-01` | **Security / Auth** | `:app` username/password login verifies PBKDF2 client-side with `request.auth == null`, forcing `firestore.rules` and `storage.rules` to accept unauthenticated `biz_<16hex>` operations | **Critical** | Deploy a Firebase Auth Custom Token minting endpoint; require `request.auth != null` in all tenant Firestore & Storage rules |
| `GAP-SEC-02` | **Security / Backup** | `android:allowBackup="true"` lacks `<exclude domain="database" path="." />` in `backup_rules.xml` & `admin_backup_rules.xml` | **High** | Add `<exclude domain="database" .../>` to both `backup_rules` & `data_extraction_rules` (or set `allowBackup="false"`) |
| `GAP-SEC-03` | **Security / Storage** | `storage.rules` permits any `request.auth != null` OR unauthenticated `biz_<16hex>` caller to read/write any tenant's support attachments without ownership or active-status verification | **High** | Scope Storage read/write to `request.auth.token.tenantUid == tenantUid` or `request.auth.token.admin == true` once custom auth is active |
| `GAP-SEC-04` | **Security / Rules** | `canListUserSpace(userId)` (`firestore.rules:54–56`) omits `isActiveTenant(userId)`, permitting list queries on suspended tenants | **Medium** | Update `canListUserSpace` to enforce `tenantDirectory/{userId}.status == 'ACTIVE'` and add `.list()` assertions to `firestore.test.js` |
| `GAP-BLD-01` | **Release Hardening** | `isMinifyEnabled = false` and `isCrunchPngs = false` in both `:app` and `:admin` `release` build types | **High** | Enable `isMinifyEnabled = true` + `isShrinkResources = true` in release and verify ProGuard rules against release builds |
| `GAP-SUP-01` | **Support Infra** | `PENDING_SERVER_SCAN` badge never turns `CLEAN` and killed-app push notifications do not fire because Cloud Functions (`ClamAV` + `FCM` triggers) are not present | **Medium** | Deploy Firebase Cloud Functions v2 (`firebase-functions`) targeting named DB `ai-studio-android-nexbook-...` and Storage bucket |
| `GAP-FIN-01` | **Console Math** | `AdminUiState` sums `monthlyPricePkr ?: priceAmount` and multi-currency `AdminInvoice` totals without currency normalization | **Medium** | Group KPI totals by currency code (`Map<String, BigDecimal>`) or apply configured base FX rates |
| `GAP-DATA-01` | **Doc Numbering** | `AdminRepository` (`1001 + size`) and `NexbookRepository` (`max + 1`) sequential counters are vulnerable to collision on deletions or multi-device concurrent writes | **Medium** | Maintain monotonic counter documents or append short unique suffixes on client-created offline records |
| `GAP-UX-01` | **UI / Copy / A11y** | Stale Help text (`ManagementScreens.kt:857, 865`), hardcoded `TourPalette` (`ProductTourScreen.kt`), `40dp`/`44dp` touch targets (`HubDirectoryTabs.kt`, `AdminOverviewScreen.kt`), deprecated `TabRow` | **Low–Med** | Update copy to MAXBOOK / Room v6 / tiered plans; bind Tour to `MaterialTheme`; raise touch targets to `>= 48.dp`; migrate to `PrimaryTabRow` |
| `GAP-ARCH-01` | **Maintainability** | God files >1,000 lines (`NexbookRepository` 1,584L, `RoomEntities` 1,353L, `NexbookViewModel` 1,180L, `AdminSupportScreens` 1,290L) & duplicated money/phone/validator helpers across `:app`/`:admin` | **Low** | Extract a shared `:core-domain` Kotlin module and split repositories/screens by bounded feature context |
