# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-03 — Time Blocking Redesign **Slice 1** Hybrid Direction verified live; Release Signing & Device QA `BLOCKED`; Time Blocking Slices 2–5 & Batch 8 `DEFERRED`)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED` vs Resolved)

1. **JDK 17 & Android SDK 36 Toolchain (`RESOLVED` inside current container session):**
   - OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`), Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `35.0.0`, `34.0.0`, `platform-tools`), and Gradle `8.10.2` (passed via env vars; `native/local.properties` intentionally NOT created).
   - **Verified Live (`2026-12-03`):** `./native/gradlew -p native testDebugUnitTest --no-daemon --max-workers=2 --console=plain` (`163/163 PASS` across `30` suites), `./native/gradlew -p native lintDebug --no-daemon --max-workers=1 --console=plain` (`0` errors, `85` warnings), and `./native/gradlew -p native assembleDebug --no-daemon --max-workers=2 --console=plain` (`native/app/build/outputs/apk/debug/app-debug.apk`, `24,767,847` bytes, SHA-256 `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300`, `apksigner` & `aapt2` verified live). Note container restarts clear `/usr/lib/jvm`, `/opt/android-sdk`, and `native/app/build/` unless re-provisioned.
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
   - Web (`src/`) holds Batches 1–3 + Time Blocking Slice 1 (`COMPLETE` for implemented preview capabilities).
   - Official Native Android (`native/`):
     - **Time Blocking Redesign Slice 1 (`Now / Plan / Review` Hybrid IA):** **`PARTIAL`** — compiled, unit-tested (`10/10` in `TimeBlockLifecycleParityTest`, `163/163` total), linted (`0` errors / `85` warnings), and packaged into verified Debug APK `app-debug.apk` (`2ef632fb...`); emulator/device runtime QA remains **`BLOCKED`**.
     - **Time Blocking Redesign Slices 2–5 (`Past-time logging`, `Future planning`, `Live work/rest timer`, `Review/Growth loop`):** **`DEFERRED`** (not started).
     - **Batches 1–7 (`Time Blocking`, `Today & Nav`, `Feynman Recall`, `Mind Map`, `Life Systems`, `Whole-App Polish`, `Integration`):** **`PARTIAL`** — non-device native & web verification `COMPLETE`; Release APK signing & device runtime QA **`BLOCKED`**. (`DEC-013` soft-archive `isArchived` remains `DEFERRED`.)
     - **Batch 8 Decision Gates (`Q1–Q10`):** **`COMPLETE`** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`).
     - **Batch 8 (`Transformation`, `Challenge`, `Learning`, `Exploration` & `.bloomplugin`):** **`DEFERRED`** (`OPEN-008` remains `NEEDS_DECISION`).
6. **`bun.lock` Removed (`CONFIRMED`, `DEC-009`):** Removed `/bun.lock` during initial npm normalization; canonical installs & verification use `npm ci` / `npm test` (`package-lock.json`).
7. **Missing `native/app/schemas/.../1.json` (`CONFIRMED` Schema Gap):** Room `2.json`, `3.json`, `4.json` exist; `1.json` is absent (`RoomMigrationContractTest` `2/2` passes on `v2 -> v4`, while `v1 -> v2 -> v4` upgrade verification remains **`BLOCKED`**).
8. **Preserved Local `app/google-services.json` Nuance (`CONFIRMED` / Frozen with `app/`):** Preserved while `:app` skeleton stays frozen (`OPEN-002`).

---

## 3. Unverified Runtime Items (`BLOCKED`)

- **Native Runtime UI / Canvas / IME / TalkBack / Dark Contrast / Process Death / R8 Release Execution for Batches 1–7 + Time Blocking Slice 1:** Compiled, JVM-unit-tested, linted, and packaged into a verified Debug APK (`CONFIRMED`), **but runtime Compose / phone / emulator / R8 release behavior remains `BLOCKED`** until executed on a physical Android device or emulator with an approved release keystore.

---

## 4. Open `NEEDS_DECISION` Gate (`OPEN-008` — Batch 8 Slice A, Deferred)

- **Gate Finding (`CONFIRMED` from Source):** Batch 8 Slice A requires typed `PracticeRecord` and `TransformationExperiment` entities, persisted `CapacityMode` across `SettingsDataStore` / `AppState`, and `BackupEngine` (`v25`) + Web `STORAGE_VERSION` (`v25`) compatibility.
- **Proposal Location:** [`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`](docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md) (Option A `AppState` v25 in `state_vault` + DataStore + Backup v25 [Recommended] vs Option B Room v5 SQL tables + `MIGRATION_4_5`). Deferred during Dedicated Time Blocking Redesign.
