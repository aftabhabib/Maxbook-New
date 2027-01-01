# Original vs. Reconstructed Comparison — MAXBOOK Dual-App Suite

> **Comparison Baseline:**
> - **Original Project:** `app/`, `admin/`, `gradle/`, `settings.gradle.kts`, `build.gradle.kts`, `firestore.rules`, `storage.rules` (untouched).
> - **Reconstructed / Cloned Project:** `MAXBOOK-Clone/` (packaged as `MAXBOOK-Clone.zip`, `258` files, `4.28 MB`, verified in `CLONE_VERIFICATION_REPORT.md`).

---

## 1. Parity Summary Matrix

| Dimension | Original Project | `MAXBOOK-Clone/` | Status / Parity |
| --- | --- | --- | --- |
| Total files audited (`app/`, `admin/`, `gradle/`) | `236` | `236` | `232` byte-for-byte identical, `4` intentional diffs, `0` missing, `0` unexpected |
| `:app` Kotlin source files | `79` (`39,421` lines) | `79` (`39,421` lines) | **100% identical** |
| `:admin` Kotlin source files | `44` (`16,639` lines) | `44` (`16,639` lines) | **100% identical** |
| `@Composable` functions | `210` (`150` + `60`) | `210` (`150` + `60`) | **100% identical** |
| Screens & Dialogs/Sheets | `47` screens, `64` dialogs/sheets | `47` screens, `64` dialogs/sheets | **100% identical** |
| Navigation routes (`@Serializable`) | `33` (`:app`) + `12` (`:admin`) | `33` (`:app`) + `12` (`:admin`) | **100% identical** |
| Design system (colors, fonts, shapes, themes) | Exact red/maroon M3 + local `.ttf` | Exact red/maroon M3 + local `.ttf` | **100% identical** |
| Localization & RTL (`EN`/`UR`/`AR`) | `supportsRtl="true"` | `supportsRtl="true"` | **100% identical** |
| Room DB schemas & migrations | `:app` v7 (`34` ent / `15` DAO), `:admin` v4 (`18` ent / `14` DAO) | Identical schemas `2/4/6/7.json` & `1/2/4.json` | **100% identical** |
| Business logic (accounting, POS, ERP, SKU, plans) | Exact | Exact | **100% identical** |
| Automated test files | `23` JVM/Robolectric (`100` `@Test`) + `1` androidTest | `23` JVM/Robolectric (`100` `@Test`) + `1` androidTest | **100% identical files** |
| XML validation | Valid | `40/40` valid | **Verified** |
| JSON validation | Valid | `11/11` valid | **Verified** |
| ZIP archive integrity | N/A | `MAXBOOK-Clone.zip` (`corrupt=None`) | **Verified** |

---

## 2. Exact Intentional Differences (4 Files + Sanitized Assets)

Only **4 intentional configuration differences** and credential sanitization exist between the Original and `MAXBOOK-Clone/`:

| # | File | Original | `MAXBOOK-Clone/` | Reason |
| --- | --- | --- | --- | --- |
| 1 | `app/build.gradle.kts` | `applicationId = "com.nexbook.business.gaxnon"` | `applicationId = "com.maxbook.clone.business"` | Allows side-by-side installation and independent Play Store identity (namespace `com.example` preserved) |
| 2 | `admin/build.gradle.kts` | `applicationId = "com.nexbook.admin.hubxzk"` | `applicationId = "com.maxbook.clone.admin"` | Allows side-by-side installation and independent Play Store identity (namespace `com.nexbook.admin` preserved) |
| 3 | `app/src/main/res/values/firebase_applet_config.xml` | Bound to original Firebase DB & Web Client ID | Placeholder values | Prevents accidental writes to live production DB & eliminates hardcoded environment config |
| 4 | `admin/src/main/res/values/firebase_applet_config.xml` | Bound to original Firebase DB & Web Client ID | Placeholder values | Same as above |
| 5 | `google-services.json` (both modules) | Present (includes legacy package entries) | Replaced with `google-services.json.example` templates | Zero credential leakage; clean onboarding to target Firebase project |
| 6 | `debug.keystore` / `debug.keystore.base64` | Present in root for debug signing | **Excluded** | Never distribute signing keystores inside extracted/cloned archives |

---

## 3. Root APK Artifacts Status (Original Build)

| APK File | Package ID | Version | Size | Signing |
| --- | --- | --- | --- | --- |
| `MAXBOOK-Business.apk` *(also `.build-outputs/app-debug.apk`)* | `com.nexbook.business.gaxnon` | `2.0` | `~52 MB` | V2-signed (`debug.keystore`, SHA-1 matches Firebase config) |
| `MAXBOOK-Console.apk` | `com.nexbook.admin.hubxzk` | `2.0` | `~28 MB` | V2-signed (`debug.keystore`, SHA-1 matches Firebase config) |

> **Container persistence note:** `MAXBOOK-Business.apk` at root has been observed to reset on container restarts while `.build-outputs/app-debug.apk` and `MAXBOOK-Console.apk` persist. Always verify APK presence/checksum before distribution.

---

## 4. Verification Gaps & Honest Discrepancy Register

| # | Area | Current Gap | Required Action |
| --- | --- | --- | --- |
| **GAP-01** | `MAXBOOK-Clone/` Gradle build | Not executed inside cloud container due to background platform `gradlew assembleDebug` holding CPU/daemon lock (`HTTP 504` timeout) | Extract `MAXBOOK-Clone.zip` locally and run `./gradlew :app:assembleDebug :admin:assembleDebug` |
| **GAP-02** | `MAXBOOK-Clone/` unit/Robolectric tests | Not executed inside cloud container (same reason) | Run `./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest` locally |
| **GAP-03** | Physical-device & Emulator QA | No ADB/emulator access in agent environment | Execute the `40`-item QA matrix (`TESTING_AND_QA_SPECIFICATION.md`) on physical Android devices (incl. CameraX, Biometrics, WhatsApp, PDF, RTL) |
| **GAP-04** | Firebase Backend Security Rules | `SEC-01`, `SEC-02`, `SEC-03` allow unauthenticated access patterns for custom business login | Migrate business auth to server-minted Firebase Custom Tokens (or Firebase Auth Email/Password) and enforce strict `request.auth.uid` rules |
| **GAP-05** | Release Signing & R8 | `isMinifyEnabled = false`; only `debug.keystore` exists | Create dedicated upload keystore, enable R8 minification & resource shrinking, enable Play Integrity App Check |
| **GAP-06** | Backup Exclusion | Room SQLite DBs are not excluded from Android Auto Backup | Exclude Room DB files (`nexbook_business.db`, `nexbook_demo.db`, `nexbook_admin.db`) or set `android:allowBackup="false"` |
| **GAP-07** | Hardcoded Primary Admin Email | `aftabhabib.pk@gmail.com` in `AdminFirestoreManager.kt` & `firestore.rules` | Move super-admin check to Firebase Auth custom claims |
| **GAP-08** | Unused Gradle Dependencies | `retrofit`, `okhttp`, `moshi`, `firebase-ai`, `play-services-location` declared in TOML | Audit and remove unused deps before Play Store submission to reduce APK size |
| **GAP-09** | `FileProvider` Path Scope | `cache-path /` and `files-path /` expose full internal directories | Restrict to `exports/` and `attachments/` subdirectories |
| **GAP-10** | Live Firestore List Probe | Unauthenticated REST `GET /documents/subscriptionPlans` returned `HTTP 403` while `GET /LITE|PRO|MAX` and `:runQuery` returned `HTTP 200` | Verify SDK list query behavior against your deployed Firebase project and emulator |

---

## 5. Final Verdict

- **Structural & functional clone parity:** **Verified (`232/236` identical + `4` intentional isolation diffs, `0` missing, `0` unexpected, `0` leaked secrets).**
- **Production readiness:** **NOT yet production-ready** until **GAP-01** through **GAP-07** (local Gradle build/test run, real Firebase project wiring, security rule hardening `SEC-01`..`SEC-03`, R8 release signing, backup rules, and physical-device QA) are completed.
