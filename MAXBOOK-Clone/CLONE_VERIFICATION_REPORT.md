# MAXBOOK-Clone — Original vs. Duplicate Verification Report

Generated for the independent native Kotlin + Jetpack Compose project clone at `MAXBOOK-Clone/` (packaged as `MAXBOOK-Clone.zip`).

> **Honest Verification Status:** File replication, asset/schema parity, credential sanitization, XML/JSON syntax checks, and ZIP integrity are **100% verified**. Direct Gradle compilation/APK/AAB generation and Robolectric execution **inside `MAXBOOK-Clone/`** were **not completed** in this cloud container because the platform's background `gradlew assembleDebug` daemon continuously saturated CPU and timed out command execution (`HTTP 504`). See **Section 4** for exact limitations and local verification commands.

---

## 1. Original vs. Duplicate Configuration Matrix

| Component | Original Project (Root — Untouched) | Independent Duplicate (`MAXBOOK-Clone/`) | Remaining Differences |
|---|---|---|---|
| **Gradle Root Name** | `MAXBOOK` | `MAXBOOK-Clone` | Intentional (`settings.gradle.kts`) |
| **`:app` Application ID** | `com.nexbook.business.gaxnon` | `com.maxbook.clone.business` | Intentional (`app/build.gradle.kts`) |
| **`:admin` Application ID** | `com.nexbook.admin.hubxzk` | `com.maxbook.clone.admin` | Intentional (`admin/build.gradle.kts`) |
| **`:app` / `:admin` Namespace** | `com.example` / `com.nexbook.admin` | `com.example` / `com.nexbook.admin` | None (preserved for exact compatibility) |
| **SDK & Version Codes** | `min 24`, `target 36`, `compile 36.1`, `v2.0 (2)` | `min 24`, `target 36`, `compile 36.1`, `v2.0 (2)` | None |
| **Debug Signing** | `${rootDir}/debug.keystore` (`debugConfig`) | Default Android debug keystore | Intentional (no private key copied) |
| **Release Signing** | Env vars (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) | Env vars (+ optional `KEY_ALIAS`) | Minor improvement (alias configurable) |
| **`google-services.json`** | Live config (`gen-lang-client-0082926323`) | Excluded; sanitized `google-services.json.example` provided | Intentional (zero original credentials exposed) |
| **`firebase_applet_config.xml`** | Live named DB ID | `(default)` + compile-safe empty `default_web_client_id` | Intentional (see README step 5 when adding real JSON) |
| **`firebase.json`** | Original named DB ID | `(default)` placeholder | Intentional |

---

## 2. Byte-for-Byte Component Comparison

Automated SHA-256 parity scan across `app/`, `admin/`, and `gradle/`:
- **Files checked:** `236`
- **Byte-for-byte identical:** `232`
- **Intentional configuration diffs:** `4` (`app/build.gradle.kts`, `admin/build.gradle.kts`, `app/src/main/res/values/firebase_applet_config.xml`, `admin/src/main/res/values/firebase_applet_config.xml`)
- **Missing files:** `0`
- **Unexpected diffs:** `0`

| Original Component | Original Found | Duplicate Completed | Static / Parity Verified | Functional / Visual Test Status | Remaining Differences |
|---|---|---|---|---|---|
| `:app` Kotlin sources (`79` files, `150` `@Composable`, `34` screens, `46` dialogs/sheets) | Yes | Yes | Identical SHA-256 | Not re-run on clone; original passed `77` tests earlier | None |
| `:admin` Kotlin sources (`44` files, `60` `@Composable`, `13` screens, `18` dialogs/sheets) | Yes | Yes | Identical SHA-256 | Not re-run on clone; original passed `23` tests earlier | None |
| Navigation (`33` `:app` + `12` `:admin` `@Serializable` routes) | Yes | Yes | Identical SHA-256 | Not re-run on physical device | None |
| ViewModels, Repositories, StateFlow, Workers (`SyncWorker`, `AdminSyncWorker`) | Yes | Yes | Identical SHA-256 | Not re-run on clone | None |
| Design System (`Color.kt`, `Type.kt`, `Theme.kt`, `AdminTheme.kt`) | Yes | Yes | Identical SHA-256 | Visual emulator/device QA pending | None |
| Branding, Adaptive Icons, Splash Layers & Assets (`14` images/module) | Yes | Yes | Identical SHA-256 | Visual emulator/device QA pending | None |
| Local Bundled Fonts (`inter.ttf`, `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf`) | Yes | Yes | Identical SHA-256 | Visual emulator/device QA pending | None |
| Localization (12 in-app languages + 6 Android locale XML packs, RTL) | Yes | Yes | Identical SHA-256; XML valid | Visual RTL device QA pending | None |
| Room Databases (`NexbookDatabase` v7 / 34 entities; `AdminDatabase` v4 / 18 entities) | Yes | Yes | Identical SHA-256; all exported schemas JSON valid | Migration tests passed on original earlier; not re-run on clone | None |
| DataStore Preferences (`AppPreferencesStore`, `AdminPreferencesStore`) | Yes | Yes | Identical SHA-256 | Not re-run on clone | None |
| Export/Import/Backup/Restore/WhatsApp/PDF/CSV/Excel/Thermal Tools | Yes | Yes | Identical SHA-256 | Device QA pending | None |
| Security (`firestore.rules`, `storage.rules`, `proguard-rules.pro`, Biometrics, Credential Manager) | Yes | Yes | Identical SHA-256; rules unchanged | Live Firebase project & rules deployment required for clone | Update `PRIMARY_ADMIN_EMAIL` / `isPrimaryAdmin()` for clone |
| Gradle Wrapper (`9.3.1`), Version Catalog (`libs.versions.toml`), `gradle.properties` | Yes | Yes | Identical SHA-256 | Not executed in container due to CPU lock | `settings.gradle.kts` renamed to `MAXBOOK-Clone` |
| Unit / Robolectric / Android Tests (`15+1` `:app`, `8` `:admin`, `firestore.test.js`) | Yes | Yes | Identical SHA-256 | Original passed `77` + `23` earlier; clone not executed in container | None |

---

## 3. Static Validation & Security Audit (Executed on `MAXBOOK-Clone/`)

- **XML parsing:** `40` files validated, **`0` errors**
- **JSON parsing (`.json` + `.json.example`):** `11` files validated, **`0` errors**
- **Sensitive / keystore / artifact scan:** **`0` leaks** (no `debug.keystore`, `debug.keystore.base64`, `google-services.json`, `.env`, `local.properties`, `*.jks`, `*.keystore`, `*.apk`, or `*.aab` inside `MAXBOOK-Clone/`)
- **Old ID / DB / key string scan:**
  - `com.nexbook.business.gaxnon`: **0 occurrences**
  - `com.nexbook.admin.hubxzk`: **0 occurrences**
  - `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa`: **0 occurrences**
  - `debugConfig`: **0 occurrences**
  - `AIzaSy`: **3 test-only placeholder strings** in Robolectric unit tests (`AIzaSyTestKeyForRobolectric123456789`, `AIzaSyTestKeyForRobolectric12345`, `AIzaSyTestKeyForAdminRobolectric123456`) — no real API keys.
- **Original root project preserved:** Zero files modified, deleted, or overwritten in the original `:app` / `:admin` project.

---

## 4. Known Limitations & Required Next Steps

1. **Container Build Contention (Why Clone APK/AAB Were Not Generated Here):**
   - The cloud container's background `gradlew assembleDebug` daemon remained active on the root project (`~227%` CPU), causing our `MAXBOOK-Clone` build command to exceed the container's 5-minute stream timeout (`HTTP 504`).
   - Run these commands locally after extracting `MAXBOOK-Clone.zip` (macOS/Linux `./gradlew`, Windows `gradlew.bat`):
     ```bash
     ./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest
     ./gradlew :app:assembleDebug :admin:assembleDebug
     ```
2. **Release APK / AAB Signing:** Not generated because no production upload keystore is stored in this workspace. Supply `KEYSTORE_PATH`, `KEY_ALIAS`, `STORE_PASSWORD`, and `KEY_PASSWORD` locally and run `./gradlew :app:bundleRelease :admin:bundleRelease`.
3. **Firebase Project & Google Sign-In:** The clone intentionally excludes live Firebase credentials. Create a dedicated Firebase project for `com.maxbook.clone.business` and `com.maxbook.clone.admin`, follow `MAXBOOK-Clone/README.md` Section 3 (including removing the placeholder `default_web_client_id` line once real `google-services.json` files are added), and deploy `firestore.rules` + `storage.rules`.
4. **Physical-Device Visual & Functional QA:** Because this environment has no Android emulator/ADB access, visual comparisons, CameraX/ML Kit barcode scanning, biometric prompt, thermal printing, WhatsApp intents, Google Sign-In, and Urdu/Arabic RTL layouts must be verified on real Android devices before release.
