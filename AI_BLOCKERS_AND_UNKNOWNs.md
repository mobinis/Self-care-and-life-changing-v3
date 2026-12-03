# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-02 — Batch 7 `PARTIAL`: Native Compile, `158/158` Unit Tests, `lintDebug` `0` Errors & Debug APK Verified; Release Signing & Device QA Remain `BLOCKED`)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED` vs Resolved)

1. **JDK 17 & Android SDK 36 Toolchain (`RESOLVED` inside current container session):**
   - Installed OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`), Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `35.0.0`, `34.0.0`, `platform-tools`), and Gradle `8.10.2` (passed via env vars; `native/local.properties` intentionally NOT created).
   - **Verified Live:** `:app:compileDebugKotlin` (`PASS`), `./native/gradlew -p native testDebugUnitTest` (`158/158 PASS` across `30` suites), `./native/gradlew -p native lintDebug` (`0` errors, `85` warnings), and `./native/gradlew -p native assembleDebug` (`native/app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `7cda45d6b4fadf5d5c503ef7b91e3e0f338d437d39ad048f8efe9f5988bd731b`, `apksigner` & `aapt2` PASS). Note container restarts clear `/usr/lib/jvm`, `/opt/android-sdk`, and `native/app/build/` unless re-provisioned.
2. **Zero Physical Devices, Emulators, KVM, or Android Instrumentation Tests (`BLOCKED`):**
   - `adb devices -l` lists `0` attached devices, `/dev/kvm` is absent (no hardware emulator), and `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), rotation/process-death device runs, Compose TalkBack runtime verification, runtime Ink & Ember Dark/Light contrast checks, Direct Boot pre-unlock alarms, Doze/DND behavior, OEM battery killing, and R8 release-APK runtime execution remain **`BLOCKED`** (`needs emulator / phone test`).
3. **No `.git` Repository & Absent Prior `/tmp/` Archives in `/app/applet` (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet`; direct `git commit` inside `/app/applet` is unavailable.
4. **Permanent `.local-signing/` Keystore Currently Absent in `/app/applet` (`CONFIRMED` Blocker for Release APK Signing):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B, cert SHA-256 `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`) and `native/.local-signing/` are **not present** in `/app/applet`.
   - Under `AI_CORE_OPERATING_RULES.md` Rule 5 & Rule 9, **never silently generate a replacement keystore**; `./native/gradlew -p native assembleRelease` and release APK signing are **`BLOCKED`** until the owner's permanent keystore is restored offline.

---

## 2. Architectural & Parity Nuances (`CONFIRMED` / `DOCUMENTED-CONFLICT`)

5. **Dual-App Architecture (`src/` Web PWA vs `native/` Kotlin/Compose) Parity Status (`CONFIRMED`):**
   - Web (`src/`) holds Batches 1–3 (`COMPLETE`, frozen during Batches 4–7).
   - Official Native Android (`native/`):
     - **Batches 1–6 (`Time Blocking`, `Today & Nav`, `Feynman Recall`, `Mind Map`, `Life Systems`, `Whole-App Polish`):** **`PARTIAL`** — compiled, unit-tested (`158/158`), linted (`0` errors), and packaged into verified Debug APK `app-debug.apk`; emulator/device runtime QA remains **`BLOCKED`**. (`DEC-013` soft-archive `isArchived` remains `DEFERRED`.)
     - **Batch 7 (`Native Integration, Build & Regression`):** **`PARTIAL`** — non-device native & web verification `COMPLETE`; Release APK signing & device runtime QA **`BLOCKED`**.
     - **Next Proposed Feature Batch:** **`Batch 8 — Native Work/Rest Timer and Visual/Feature Debt Review`** (`.bloomplugin` and visual drag-and-drop builder remain `DEFERRED`).
6. **`bun.lock` Present on Disk (`CONFIRMED` Environment Delta vs `DEC-009`):** Canonical installs & verification use `npm ci` / `npm test` (`package-lock.json`).
7. **Missing `native/app/schemas/.../1.json` (`CONFIRMED` Schema Gap):** Room `2.json`, `3.json`, `4.json` exist; `1.json` is absent (`RoomMigrationContractTest` `2/2` passes on `v2 -> v4`, while `v1 -> v2 -> v4` upgrade verification remains **`BLOCKED`**).
8. **Preserved Local `app/google-services.json` Nuance (`CONFIRMED` / Frozen with `app/`):** Preserved while `:app` skeleton stays frozen (`OPEN-002`).

---

## 3. Unverified Runtime Items (`BLOCKED`)

- **Native Runtime UI / Canvas / IME / TalkBack / Dark Contrast / Process Death / R8 Release Execution for Batches 1–7:** Compiled, JVM-unit-tested, linted, and packaged into a verified Debug APK (`CONFIRMED`), **but runtime Compose / phone / emulator / R8 release behavior remains `BLOCKED`** until executed on a physical Android device or emulator with an approved release keystore.
