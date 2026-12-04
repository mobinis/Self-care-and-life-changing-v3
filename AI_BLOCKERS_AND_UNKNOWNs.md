# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-03 — Time Blocking **Slice 2 — Past-Time Logging (`DEC-020` / Option A)** verified live in current container: `165/165` native unit tests, `lintDebug` `0` errors / `85` warnings, `app-debug.apk` `24,820,356` bytes SHA-256 `47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`, Web `336/336`, alarm-lock `7/7`, reality audit `23/23`; Release Signing & Device QA `BLOCKED`; Time Blocking Slices 3–5 & Batch 8 `DEFERRED`)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED` vs Resolved)

1. **JDK 17 & Android SDK 36 Toolchain (`RESOLVED` in Current Container; `native/local.properties` Kept Absent):**
   - **Current Container Reality (`CONFIRMED`):** OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`), Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `build-tools;34.0.0`, `platform-tools`), and Gradle `8.10.2` were provisioned cleanly via env vars (`JAVA_HOME`, `ANDROID_HOME`) with `native/local.properties` kept absent.
   - **Live Execution (`CONFIRMED`):** `./native/gradlew -p native testDebugUnitTest` (**`165/165 PASS`**, `30` suites), `lintDebug` (**`0` errors, `85` warnings**), and `assembleDebug` (**`native/app/build/outputs/apk/debug/app-debug.apk`**, `24,820,356` bytes, SHA-256 `47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`) all executed and passed live in this container.
2. **Zero Physical Devices, Emulators, KVM, or Android Instrumentation Tests (`BLOCKED`):**
   - `adb devices -l` lists **`0` attached devices**, `/dev/kvm` is **absent** (no hardware emulator), and `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), rotation/process-death device runs, Compose TalkBack runtime verification, runtime Ink & Ember Dark/Light contrast checks, Direct Boot pre-unlock alarms, Doze/DND behavior, OEM battery killing, and R8 release-APK runtime execution remain **`BLOCKED`** (`needs emulator / phone test`).
3. **No `.git` Repository & Absent Prior `/tmp/` Archives in `/app/applet` (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet`; direct `git commit` inside `/app/applet` is unavailable.
4. **Permanent `.local-signing/` Keystore Currently Absent in `/app/applet` (`CONFIRMED` Blocker for Release APK Signing):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B, cert SHA-256 `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`) and `native/.local-signing/` are **not present** in `/app/applet`.
   - Under `AI_CORE_OPERATING_RULES.md` Rule 5 & Rule 9, **never silently generate a replacement keystore**; `./native/gradlew -p native assembleRelease` and release APK signing are **`BLOCKED`** until the owner's permanent keystore is restored offline.

---

## 2. Architectural & Parity Nuances (`CONFIRMED` / `DOCUMENTED-CONFLICT`)

5. **Dual-App Architecture (`src/` Web PWA vs `native/` Kotlin/Compose) Parity Status (`CONFIRMED`):**
   - Web (`src/`) holds Batches 1–3 + Time Blocking Slices 1 & 2 (`COMPLETE` for implemented preview capabilities; live verified in current container).
   - Official Native Android (`native/`):
     - **Time Blocking Redesign Slice 1 (`Now / Plan / Review` Hybrid V2 IA):** **`PARTIAL`** — code complete; `165/165` unit tests, `lintDebug`, and Debug APK `47ad128d...` **verified live** in current container; emulator/device runtime QA remains **`BLOCKED`**.
     - **Time Blocking Redesign Slice 2 (`Past-time logging` — `DEC-020` / Option A):** **`PARTIAL`** — code complete (`Models.kt` + `TimeBlockLifecycleEngine.kt` + `TimeBlockingEngine.kt` + `TimeBlockingAnalytics.kt` + `PinSecurityAndBackupEngine.kt` `v25` + `SanctuaryViewModel.kt` + `TimeBlocking{Modals,ReviewAndWeek,Screen}.kt`); `165/165` unit tests, `lintDebug` (`0` errors, `0` Slice 2 warnings), and Debug APK `47ad128d...` **verified live** in current container; Room `v4` untouched; emulator/device runtime QA remains **`BLOCKED`**.
     - **Time Blocking Redesign Slices 3–5 (`Future planning`, `Live work/rest timer`, `Review/Growth loop`):** **`DEFERRED`** (not started).
     - **Batches 1–7 (`Time Blocking`, `Today & Nav`, `Feynman Recall`, `Mind Map`, `Life Systems`, `Whole-App Polish`, `Integration`):** **`PARTIAL`** — Web verification `COMPLETE`; Release APK signing & device runtime QA **`BLOCKED`**. (`DEC-013` soft-archive `isArchived` remains `DEFERRED`.)
     - **Batch 8 Decision Gates (`Q1–Q10`):** **`COMPLETE`** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`).
     - **Batch 8 (`Transformation`, `Challenge`, `Learning`, `Exploration` & `.bloomplugin`):** **`DEFERRED`** (`OPEN-008` remains `NEEDS_DECISION`; Batch 8 Slice A will bump `STORAGE_VERSION` `25 -> 26` when approved).
6. **`bun.lock` Removed (`CONFIRMED`, `DEC-009`):** Removed `/bun.lock` during initial npm normalization; canonical installs & verification use `npm ci` / `npm test` (`package-lock.json`).
7. **Missing `native/app/schemas/.../1.json` (`CONFIRMED` Schema Gap):** Room `2.json`, `3.json`, `4.json` exist; `1.json` is absent (`RoomMigrationContractTest` `v2 -> v4` vs `v1 -> v2 -> v4` upgrade verification **`BLOCKED`** for `v1 -> v2`).
8. **Preserved Local `app/google-services.json` Nuance (`CONFIRMED` / Frozen with `app/`):** Preserved while `:app` skeleton stays frozen (`OPEN-002`).

---

## 3. Unverified Runtime Items (`BLOCKED`)

- **Native Runtime UI / Canvas / IME / TalkBack / Dark Contrast / Process Death / R8 Release Execution:** Runtime Compose / phone / emulator / R8 release behavior remains **`BLOCKED`** until executed on a physical Android device or emulator with an approved release keystore.

---

## 4. Open `NEEDS_DECISION` Gate (`OPEN-008` — Batch 8 Slice A, Deferred)

- **Gate Finding (`CONFIRMED` from Source):** Batch 8 Slice A requires typed `PracticeRecord` and `TransformationExperiment` entities, persisted `CapacityMode` across `SettingsDataStore` / `AppState`, and `BackupEngine` + Web `STORAGE_VERSION` compatibility (bumping `25 -> 26` atop Slice 2 `v25`).
- **Proposal Location:** [`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`](docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md) (Option A `AppState` in `state_vault` + DataStore + Backup [Recommended] vs Option B Room v5 SQL tables + `MIGRATION_4_5`). Deferred during Dedicated Time Blocking Redesign.

---

## 5. Resolved Gate (`OPEN-009` -> `DEC-020` Option A — Time Blocking Slice 2: Past-Time Logging)

- **Resolved (`2026-12-03`):** User approved **Option A** (`"Option a"`) in [`docs/TIME_BLOCKING_SLICE2_MIGRATION_PROPOSAL.md`](docs/TIME_BLOCKING_SLICE2_MIGRATION_PROPOSAL.md). Implemented additive `PastTimeEditEntry` + extended `UnplannedTimeLog` inside encrypted `state_vault` (`BackupEngine.STORAGE_VERSION = 25` & Web `STORAGE_VERSION = 25`, idempotent `v20..v24 -> v25`), eliminated fabricated `09:00`/`12:00` analytics timestamps for approximate logs, and kept Room `v4` (`data/*`), `alarms/*`, `SettingsDataStore.kt`, and signing untouched.
