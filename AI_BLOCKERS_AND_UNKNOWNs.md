# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-05 — Container JDK 17 + Android SDK 35/36 provisioned; native `:app:testDebugUnitTest` (`176/176` PASS, `32` suites), `:app:lintDebug` (`0` errors), `:app:assembleDebug` (`Cairn-v3.5.0-debug.apk` signed/verified/hosted), `:app:assembleRelease` R8 compilation (`app-release-unsigned.apk`), Web `348/348`, `7/7` alarm-lock, `0` TS errors, Vite build, and Chromium QA ALL **`COMPLETE`**; **Signed Release APK** remains **`BLOCKED`** pending `.local-signing/cairn-release.keystore` (`DEC-006`), **Physical Device QA** remains **`BLOCKED` (`needs phone test`)**, and `OPEN-008` remains **`NEEDS_DECISION`**)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Signing Blockers

1. **Permanent `.local-signing/` Keystore Absent in `/app/applet` (`BLOCKED` Release Signing):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B / `DEC-006`) and `native/.local-signing/` are **not present** in `/app/applet`. Never regenerate a replacement keystore automatically (`AI_CORE_OPERATING_RULES.md` Rules 5 & 9).
   - **Impact:** `:app:assembleRelease` compiled & shrank with R8 cleanly (`app-release-unsigned.apk`), **but** a Release-signed APK (`Cairn-v3.5.0-release.apk`) cannot be signed here (`localApkAvailable` remains `false`). Only the Debug-keystore-signed APK (`Cairn-v3.5.0-debug.apk`, `native/debug-only.keystore`) is signed and distributed.
2. **Zero Physical Devices, Emulators, KVM, or Android Instrumentation Tests (`BLOCKED` `needs phone test`):**
   - No `adb` attached device, no `/dev/kvm`, and `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), rotation/process-death device verification, TalkBack screen reader audit, Ink & Ember Dark/Light contrast checks on Android hardware, Direct Boot pre-unlock alarms, Doze/DND, OEM battery killing, and R8 release-APK runtime execution remain **`BLOCKED` (`needs phone test`)**.
3. **Volatile Container SDK/JDK State (`CONFIRMED` Operational Note):**
   - OpenJDK 17 (`/opt/jdk-17`) and Android SDK 35/36 (`/opt/android-sdk`) were installed for this session (`native/local.properties` kept absent); future container resets may require re-provisioning before invoking Gradle.
4. **No `.git` Repository (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet` (`GIT=NO`); exact pre-container diff history beyond `f97a299e` is tracked via `/AI_CHANGE_LEDGER.md` and `/docs/BATCH8_IMPLEMENTATION_RECORD.md`.

---

## 2. Architectural & Test Coverage Notes (`COMPLETE` / `NEEDS_DECISION`)

5. **Native & Web Parity (`compiled and tested here`):**
   - Web (`src/`) and Native Kotlin (`native/`) both verified cleanly (`348/348` web tests; `176/176` native unit tests across `32` suites; `lintDebug` `0` errors; R8 release compile PASS; signed Debug APK `aapt2`/`zipalign`/`apksigner`/zero-WebView verified). Physical-phone UI/alarm execution remains `needs phone test`.
6. **Missing `native/app/schemas/.../1.json` (`BLOCKED` Partial Schema Test):** Room `2.json`, `3.json`, `4.json` exist (`2->3->4` pass in `RoomMigrationContractTest`); `1.json` is absent (`v1 -> v2` migration test verification blocked).
7. **Untouched Legacy `app/src/main/assets/web` Zip Bloat Audit (`CONFIRMED` Frozen Exception):** `tests/audit/expensive-device-reality-audit.test.ts` fails `1 / 23` specifically on frozen legacy `app/src/main/assets/web` containing pre-existing zip bloat (`app/` is strictly protected against edits under workspace boundary rules).
8. **Gofile Guest Upload Expiration (`CONFIRMED` Hosting Constraint):** `https://gofile.io/d/lTIjvjqJ` is an unauthenticated temporary guest upload that expires after Gofile's inactivity window; local `/downloads/Cairn-v3.5.0-debug.apk` on the applet server and reproducible source/Gradle wrapper remain canonical.

---

## 3. Open `NEEDS_DECISION` & Protected Boundaries

- **`OPEN-008` (`NEEDS_DECISION` / `DEFERRED`):** Dedicated relational schema / persistent `PracticeRecord` / `TransformationExperiment` / `CapacityMode` models (`v25 -> v26` or Room `v4 -> v5`) remain **unapproved and untouched** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`).
- **Protected Subsystems Unchanged:** Room `v4`, JSON `STORAGE_VERSION = 25`, all 7 alarm-lock files (`7/7` OK), `native/.../alarms/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, and signing keystores remain completely untouched.
