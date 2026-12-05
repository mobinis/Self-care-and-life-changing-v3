# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-04 — Batch 8 Expanded Scope Web parity, shared `v25` contract fixture, and Chromium QA **`COMPLETE`** (`341/341` tests, `0` TS errors, Vite build PASS, `7/7` alarm-lock, `23/23` reality audit); Native Kotlin hardened on disk but ALL native compilation, Gradle unit tests, Android Lint, APK builds, and Android device QA **`BLOCKED`** in container due to missing JDK 17 / Android SDK 36 / Gradle / ADB / apksigner / APK artifacts; `OPEN-008` remains **`NEEDS_DECISION`**)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED` in Current Container)

1. **JDK 17, Android SDK 36, Gradle Binaries & Build Outputs Missing (`BLOCKED`):**
   - **Live Container Observation (`2026-12-04`):** `command -v java javac gradle adb aapt2 apksigner` -> ALL **`MISSING`**; `/opt/android-sdk` -> **`MISSING`**; `native/app/build/outputs/apk/debug/app-debug.apk` -> **`MISSING`**. `native/local.properties` remains absent.
   - **Impact:** `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `:app:assembleRelease` could NOT be executed locally against the Phase 2 Kotlin edits and must be reported strictly as **`BLOCKED`**.
   - **Historical Conflict Resolved:** Prior session logs (`2026-12-03`) claimed container execution of JDK 17 / Android SDK 36 / `app-debug.apk`; those binaries/artifacts do not exist in the current workspace container mount (`UNKNOWN` prior transient provisioning vs current container reset).
2. **Zero Physical Devices, Emulators, KVM, or Android Instrumentation Tests (`BLOCKED`):**
   - No `adb`, no `/dev/kvm`, and `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), rotation/process-death device verification, TalkBack screen reader audit, Ink & Ember Dark/Light contrast checks on Android hardware, Direct Boot pre-unlock alarms, Doze/DND, OEM battery killing, and R8 release-APK runtime execution remain **`BLOCKED`**.
3. **No `.git` Repository & Uncertain File-Level Provenance Pre-Batch-8 (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet` (`GIT=NO`); exact pre-container diff history is `UNKNOWN` outside hashes recorded in `/docs/BATCH8_IMPLEMENTATION_RECORD.md`.
4. **Permanent `.local-signing/` Keystore Absent in `/app/applet` (`CONFIRMED` Release Signing Blocker):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B) and `native/.local-signing/` are **not present** in `/app/applet`. Never regenerate a replacement keystore automatically (`AI_CORE_OPERATING_RULES.md` Rules 5 & 9).

---

## 2. Architectural & Parity Status (`COMPLETE` Web / `PARTIAL` Native / `DEFERRED` Scope)

5. **Dual-App Architecture (`src/` Web PWA vs `native/` Kotlin/Compose):**
   - **Web Preview (`src/`):** **`COMPLETE`** and live verified (`2026-12-04`) across `Now / Plan / Review`, `Wave Horizon` + `24h Radial Dial` + `Grid (Secondary)`, Future Horizon (`Today`..`+3d` + `Copy Day -> Next`), Epoch-persisted Work/Rest Timer (`AppState.activeTimeBlockTimer`), Scope Variants (`min`/`std`/`stretch`), Buffers + explicit meaning labels, Non-destructive Recovery Adaptation, Pause/Retire, Past-Time Logging, Review Insights Summary, and Energy Check-Ins.
   - **Official Native Android (`native/`):** **`PARTIAL`** — Phase 2 Kotlin domain/UI/test hardening written on disk (`FocusSessionEngine.kt`, `TimeBlockLifecycleEngine.kt`, `TimeBlockingAnalytics.kt`, `TimeBlockingWaveAndDial.kt`, `TimeBlockingReviewAndWeek.kt`, `GlobalModals.kt`, `TimeBlockingModals.kt`, `SanctuaryViewModel.kt`, `MainActivity.kt`, `TimeBlockLifecycleParityTest.kt`, `TimeBlockTimerAndWaveParityTest.kt`), but Kotlin compile / Gradle JUnit / Android Lint / Debug APK / Device QA remain **`BLOCKED`** here.
6. **Missing `native/app/schemas/.../1.json` (`BLOCKED` Schema Test):** Room `2.json`, `3.json`, `4.json` exist; `1.json` is absent (`v1 -> v2` migration test verification blocked).
7. **Package Manager Note:** Both `package-lock.json` (`npm` canonical per `DEC-009`) and `bun.lock` are present on disk; `lint_applet` executes `bun x tsc --noEmit` while canonical CI/tests run `npm test` and `vite build`.

---

## 3. Open `NEEDS_DECISION` & Excluded Scope

- **`OPEN-008` (`NEEDS_DECISION` / `DEFERRED`):** Dedicated relational schema / persistent `PracticeRecord` / `TransformationExperiment` / `CapacityMode` models (`v25 -> v26` or Room `v4 -> v5`) remain **unapproved and untouched** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`).
- **Explicitly Excluded (`DEFERRED`):** `.bloomplugin` runtime/execution, visual drag-and-drop block builder, and alarm/Direct Boot/Room architecture redesigns.
