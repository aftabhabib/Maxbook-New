# MAXBOOK v2.0 — Testing & Quality Assurance Documentation

> **Verification Execution Note:** On the v2.0 baseline prior to this documentation pass, `:app` (`12` suites / `67` tests) and `:admin` (`6` suites / `17` tests) passed with `0` failures. **No Gradle, Robolectric, or emulator commands were executed during the documentation-only reverse-engineering pass.**

---

## 1. Automated Test Inventory

### 1.1 `:app` Module (`app/src/test/java/` — 12 Test Files + 1 Test Shadow)
| File | Scope |
|---|---|
| `com/nexbook/business/AccountingAndReportUnitTest.kt` | Double-entry `Dr == Cr` checks, reversals, `BigDecimal` math, 21 report outputs |
| `com/nexbook/business/BusinessAuthAndPlanTest.kt` | PBKDF2 hashing/verification, plan quota & expiry gates |
| `com/nexbook/business/ErpDomainAndAnalyticsUnitTest.kt` | 12 ERP modules, 16 profiles, `ErpEntitlementEvaluator`, `ErpAnalyticsEngine` |
| `com/nexbook/business/NexbookDatabaseRobolectricTest.kt` | Room CRUD & database constraints under Robolectric JVM |
| `com/nexbook/business/NexbookUiSmokeTest.kt` | Compose UI smoke checks across primary screens |
| `com/nexbook/business/PdfValidationAndAssetTest.kt` | PDF generation validity & asset checks (uses `TestShadowPdfDocument.kt`) |
| `com/nexbook/business/PosAndTemplatesTest.kt` | POS cart/split tenders, shift variance, WhatsApp `{token}` rendering |
| `com/nexbook/business/SupportAttachmentValidatorTest.kt` | Attachment MIME, size (`<= 2MB`), count (`<= 5`), magic-byte & blocklist checks |
| `com/nexbook/business/SupportDatabaseAndRepositoryTest.kt` | Support Desk Room persistence & ticket lifecycle |
| `com/nexbook/business/SupportUiAndTopBarTest.kt` | Support ticket list/detail UI & unread badge |
| `com/example/ExampleUnitTest.kt` | Baseline JVM unit test |
| `com/example/ExampleRobolectricTest.kt` | Baseline Robolectric test |

### 1.2 `:admin` Module (`admin/src/test/java/com/nexbook/admin/` — 6 Test Files)
| File | Scope |
|---|---|
| `AdminDatabaseRobolectricTest.kt` | `AdminDatabase` Room CRUD & entity mapping |
| `AdminErpEntitlementsUnitTest.kt` | Plan ERP 2.0 feature toggle propagation & entitlement matrix |
| `AdminSecurityAndPlanUnitTest.kt` | PBKDF2 salt/hash, plan ID regex, system plan delete protection |
| `AdminSupportUiTest.kt` | Support queue filters, detail tabs, internal note visibility |
| `AdminSupportValidatorAndFlowTest.kt` | `AdminSupportAttachmentManager` validation & triage state changes |
| `AdminUiSmokeTest.kt` | Compose UI smoke checks for `:admin` screens |

### 1.3 Cloud Security Rules Suite
- `/firestore.test.js` — `@firebase/rules-unit-testing` verification suite (requires local Firebase Firestore Emulator).

---

## 2. Standard Verification Commands

```bash
# 1. Run all JVM unit & Robolectric tests
./gradlew :app:testDebugUnitTest
./gradlew :admin:testDebugUnitTest

# 2. Run Firestore security rules tests in emulator
firebase emulators:exec --only firestore --project demo-no-project \
  "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"

# 3. Verify compiled APK metadata & signing certs
"$ANDROID_SDK_ROOT/build-tools/36.0.0/aapt2" dump badging MAXBOOK-Console.apk
"$ANDROID_SDK_ROOT/build-tools/36.0.0/apksigner" verify --print-certs MAXBOOK-Console.apk
```

---

## 3. Identified Test Coverage Gaps
1. **Sequential Room Migrations (`GAP-DB-01`):** Missing schema JSONs (`1, 3, 5` in `:app`; `3` in `:admin`) prevent full `MigrationTestHelper` replay from v1 → latest.
2. **Firestore Rules Gaps:** `firestore.test.js` needs assertions for `erpRecords` immutability (`userId`/`companyId`/`recordKind`) and suspended-tenant `.list()` denial (`SEC-04`).
3. **OOXML Spreadsheet Export:** Add unit test unzipping `AdminSpreadsheetExporter` `.xlsx` output and validating XML worksheet structure & totals.
4. **POS Policy Guards (`GAP-POS-01`):** Add unit tests once credit-limit, negative-stock, and batch/expiry checkout guards are implemented.
5. **Multi-Currency Admin BI (`GAP-FIN-01`):** Add tests verifying MRR never sums mixed currencies (e.g., PKR + USD) without explicit FX conversion.
6. **Instrumented / Physical Device Matrix:** No emulator/ADB access exists in the cloud build container; run signed release smoke tests on physical Android 12–16 phones and tablets covering 3-button nav bar insets (`GAP-UX-02`), CameraX barcode scanning, BiometricPrompt, and WorkManager sync recovery.
