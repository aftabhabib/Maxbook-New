# MAXBOOK — Build, Configuration & Deployment Specification

---

## 1. Gradle Toolchain & Version Catalog

Defined in `/gradle/libs.versions.toml`, `/build.gradle.kts`, `/settings.gradle.kts`, `/gradle.properties`:

| Component | Version / Value | Notes |
|---|---|---|
| **Root Project Name** | `MAXBOOK` | Modules: `:app`, `:admin` |
| **Android Gradle Plugin (AGP)** | `9.1.1` | Built-in Kotlin support (`kotlin.android` omitted cleanly) |
| **Kotlin** | `2.4.21` | `kotlin.compose`, `kotlin.serialization`, `kotlin.code.style=official` |
| **KSP** | `2.3.14` | Generates Room DAOs + exports Room schema JSONs to `$projectDir/schemas` |
| **Compose BOM** | `2024.09.00` | Material 3, UI, Graphics, Icons Core & Extended |
| **Navigation Compose** | `2.8.9` | Type-safe `@Serializable` route destinations |
| **Room** | `2.7.0` | `runtime`, `ktx`, `compiler` (KSP) |
| **Firebase BOM** | `35.1.0` | `firebase-firestore`, `firebase-auth`, `firebase-storage` (`firebase-ai` & `appcheck` commented out) |
| **Google Services Plugin** | `4.5.0` | `MissingGoogleServicesStrategy.WARN` + `googleServices.missing.passthrough=true` |
| **Secrets Gradle Plugin** | `2.0.1` | Reads `.env` with default `.env.example` (`FIREBASE_APPCHECK_DEBUG_TOKEN` ignored) |
| **Credential Manager / GoogleID** | `1.5.0` / `1.1.1` | Google Sign-In bottom sheet & one-tap |
| **SDK Targets (`:app` & `:admin`)** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36 (minorApiLevel = 1)` | Java 11 source/target compatibility |
| **Gradle Daemon Settings** | `-Xmx4g`, `parallel=true`, `caching=true`, `configuration-cache=true`, `nonTransitiveRClass=true`, `maxWorkers=4`, in-process Kotlin compiler | Declared in `/gradle.properties` |

---

## 2. Module Build & Signing Configurations

| Setting | `:app` (`app/build.gradle.kts`) | `:admin` (`admin/build.gradle.kts`) |
|---|---|---|
| **Namespace** | `com.example` | `com.nexbook.admin` |
| **Application ID** | `com.nexbook.business.kwicup` | `com.nexbook.admin.hubxzk` |
| **Version** | `versionCode = 1`, `versionName = "1.0"` | `versionCode = 1`, `versionName = "1.0"` |
| **Debug Signing** | `debugConfig` (`${rootDir}/debug.keystore`, default debug alias) | `debugConfig` (`${rootDir}/debug.keystore`) |
| **Release Signing** | Env `KEYSTORE_PATH` (fallback `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, alias `upload`, `KEY_PASSWORD` | Identical env-driven release signing block |
| **Release Minify / PNG Crunch** | `isMinifyEnabled = false`, `isCrunchPngs = false` | `isMinifyEnabled = false`, `isCrunchPngs = false` |
| **ProGuard Files** | `proguard-android-optimize.txt` + `app/proguard-rules.pro` | `proguard-android-optimize.txt` + `admin/proguard-rules.pro` |
| **Bundle Metadata** | `dependenciesInfo { includeInApk = false; includeInBundle = true }` | `dependenciesInfo { includeInApk = false; includeInBundle = true }` |

### Pre-Built Root APK Artifacts (Verified on Disk)
- `/MAXBOOK-Business.apk` (`53,832,485` bytes)
- `/MAXBOOK-Console.apk` (`29,118,265` bytes)

---

## 3. Build, Test & Release Commands

### Build Debug APKs
```bash
./gradlew :app:assembleDebug :admin:assembleDebug
```
Outputs:
- `app/build/outputs/apk/debug/app-debug.apk`
- `admin/build/outputs/apk/debug/admin-debug.apk`

### Build Signed Release APKs / Play Store AABs
```bash
export KEYSTORE_PATH="/path/to/upload-keystore.jks"
export STORE_PASSWORD="<store_password>"
export KEY_PASSWORD="<key_password>"

./gradlew :app:assembleRelease :admin:assembleRelease
./gradlew :app:bundleRelease :admin:bundleRelease
```

### Run Local Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest :admin:testDebugUnitTest
```

### Verify & Deploy Firebase Rules (Named Database + Storage)
Configured in `/firebase.json` targeting named database `ai-studio-android-nexbook-0b4a976e-96c4-43ff-9281-84a1311061aa` and local Firestore emulator port `8085`:
```bash
# Local rules emulator verification
firebase emulators:exec --only firestore --project demo-no-project \
  "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"

# Deploy production Firestore & Storage rules
firebase deploy --only firestore:rules,storage
```

---

## 4. Production Deployment Checklist
1. **SHA Fingerprints:** Register debug & upload-key SHA-1 / SHA-256 certificates in Firebase Console for both `com.nexbook.business.kwicup` and `com.nexbook.admin.hubxzk` (mandatory for Google Sign-In via Credential Manager).
2. **Release Shrinking:** Enable `isMinifyEnabled = true` and `isShrinkResources = true` in both `build.gradle.kts` `release` blocks and smoke-test release APKs to verify `@Keep` / `@Serializable` rules.
3. **Database Backup Hardening:** Exclude Room databases from Auto Backup XML rules prior to store publication.
4. **Companion Cloud Functions (Optional/Recommended for Full Support Suite):** Deploy `onObjectFinalized` (ClamAV attachment scanning -> updating `scanStatus` to `CLEAN`/`QUARANTINED`) and `onDocumentCreated` (FCM background push for `/supportNotifications` & `/adminNotifications`) targeting the named Firestore database ID.
