# MAXBOOK v2.0 — Application Verification Report

> **Report Date:** `2026-12-22`  
> **Scope:** Verification report per Reverse Engineering Master Prompt §19D. Reflects **only verified facts** inspected directly on disk; unexecuted runtime/emulator checks are explicitly flagged.

---

## 1. Build & APK Artifact Status
| Artifact | Location | Size | SHA-256 | Build Type / Signer | Status |
|---|---|---:|---|---|---|
| **MAXBOOK CONSOLE (`:admin`)** | `./MAXBOOK-Console.apk` | `29,151,033` bytes (`28M`) | `3abff4241a5faf818a0380b65eefcd79d47ef260b1fac325305bf5472891e2b1` | **`debuggable=true`**, `CN=Android Debug` (APK Sig v2/v3), 17 unminified DEX, 4 ABIs | **Not production-ready (`GAP-BLD-02`)** |
| **MAXBOOK (`:app`)** | `./.build-outputs/app-debug.apk` *(absent from root)* | `54,405,984` bytes (`52M`) | `7e7bb0f9516d127b66fba1acf0a5c65dc02a0adb311aeb0538ff4d66b47a27a3` | **`debuggable=true`**, `CN=Android Debug` (APK Sig v2/v3), 17 unminified DEX, 4 ABIs, 3 ML Kit TFLite assets | **Debug build only; not copied to root** |
| **Signed Release APKs / AABs** | *(none)* | — | — | Requires `/app/applet/my-upload-key.jks` + env vars | **Blocked** (keystore absent in container; `isMinifyEnabled = false`) |
| **External Reference APK (`Vyapar`)** | *(none)* | — | — | — | **Unverified** (not supplied in workspace) |

---

## 2. Static Binary Inspection Summary (`aapt2` / `apksigner` / ZIP)
- **Verified Packages:** `com.nexbook.admin.hubxzk` (`v2.0`, code `2`, SDK `24`–`36`) and `com.nexbook.business.gaxnon` (`v2.0`, code `2`, SDK `24`–`36`).
- **Debug-Only Exported Components Present (`GAP-BLD-02`):** Both APKs export `androidx.activity.ComponentActivity` and `androidx.compose.ui.tooling.PreviewActivity` due to debug builds.
- **Native Libs:** `:admin` bundles 8 `.so` libs (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`); `:app` bundles 20 `.so` libs adding `libbarhopper_v3.so`, `libimage_processing_util_jni.so`, and `libsurface_util_jni.so` across 4 ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`).
- **Bundled ML Kit Models (`:app`):** `barcode_ssd_mobilenet_v1_dmp25_quant.tflite`, `oned_auto_regressor_mobile.tflite`, `oned_feature_extractor_mobile.tflite`.

---

## 3. Device Installation & Dynamic Screenshot Evidence
- **Live Emulator / ADB Verification:** **Not Available** in cloud build container (no ADB or Android emulator attached during this turn).
- **Pre-Existing Runtime Screenshot Analysis (`6` files in `/public/assets/aistudio/`):**
  1. `:app` Home (`15-21-58`, earlier ID `cofxui`): Legacy `NEXBOOK` brand header, truncated FY range (`"FY 2026-07-01 → 2027-06..."`), **live sync error toast `"Sync retry needed: PERMISSION_DENIED: Missing or insufficient permissions."` (`GAP-SEC-06`)**.
  2. `:app` Trial Balance PDF Preview (`12-22-43`): Crisp PDF rendering with legacy `"NEXBOOK • Next-generation business software"` footer; **bottom button row clipped behind Android 3-button nav bar (`GAP-UX-02`)**.
  3. `:app` New Party (`12-15-40`) & Edit Party (`15-55-22`) Modals: **Red bottom CTA clipped behind Android 3-button nav bar (`GAP-UX-02`)**.
  4. `:admin` Sign-In (`12-15-17`): Rebranded `MAXBOOK CONSOLE` UI; displays `"Sign-in cancelled."` feedback banner cleanly.
  5. `:admin` Provision Tenant Modal (`12-16-14`): **`"30..."` expiry chip horizontally clipped** + **red bottom CTA clipped behind 3-button nav bar (`GAP-UX-02`)**.

---

## 4. Automated Test Status
- **Baseline v2.0 Runs (Prior Turn):** `:app` (`12` suites / `67` tests) and `:admin` (`6` suites / `17` tests) reported passing (`0` failures).
- **Current Documentation Pass:** **Not re-run** (zero code/config changes made).
- **Firestore Emulator Rules Suite (`firestore.test.js`):** Present; requires emulator run after fixing `SEC-01`–`SEC-04`.

---

## 5. Remaining Critical & High Blockers Before Production Release
1. **`GAP-SEC-01` (Critical):** Replace sessionless PBKDF2 Firestore/Storage access with Firebase Auth Custom Tokens minted server-side.
2. **`GAP-SEC-06` (High):** Resolve live `PERMISSION_DENIED` Firestore sync error observed on `:app` Home screenshot.
3. **`GAP-SEC-02` (High):** Exclude Room databases in all 4 OS backup/data-extraction XML files (or set `allowBackup="false"`).
4. **`GAP-SEC-03` (High):** Replace hardcoded `PRIMARY_ADMIN_EMAIL` with Firebase Auth Custom Claims (`admin == true`).
5. **`GAP-SEC-04` (High):** Require active/unexpired tenant check inside `canListUserSpace(userId)`.
6. **`GAP-BLD-01` & `GAP-BLD-02` (High):** Enable R8 shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`), configure release signing keystore via CI, and replace debuggable root APK with signed release outputs.
7. **`GAP-SUP-01` (High):** Deploy Cloud Functions v2 for ClamAV attachment scanning and killed-app FCM pushes.
8. **`GAP-UX-02` (Medium):** Add `navigationBarsPadding()` / `imePadding()` to modal/PDF footers and wrap pill chip rows with `FlowRow`.
