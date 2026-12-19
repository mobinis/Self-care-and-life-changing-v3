# Cairn — Next Session Handoff

> **Single source of truth for switching accounts or resuming after context reset.**
> Read all 6 files under `docs/redesign/` + root `AGENTS.md` before taking action.

---

## 1. Project Identity
- **Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3`
- **Primary Branch:** `main` *(unverifiable via shell here — `.git` directory is absent in this container)*
- **Latest Commit:** *Unknown in container (verify via `git log -n 1` on GitHub / local machine)*
- **Working Tree State:** Phase 0 created 6 new checkpoint docs under `docs/redesign/`. **Zero application source files (`native/app/src/` or `src/`) were modified in Phase 0.** Prior session's D-10..D-13 changes are present on disk.

---

## 2. Execution Position
- **Current Phase:** Phase 9 — Final Verification + Deep Redo Hardening (**All phases `1–9` + forensic bug-hunt & skipped-items redo complete in container scope; live Gradle/device checks pending on CI or Android SDK 36 host**)
- **Last Implemented Tasks:** `P9-02` (4 coroutine/monotonic-timer bug fixes, 15 determinate `LinearProgressIndicator` → `CairnProgressTrack` upgrades, 18 unused imports deleted, `uiUnusedImports={}`, `Phase9HardeningAndAuditTest.kt` added)
- **Current Unfinished Task:** Run the live Gradle/Lint/Unit/APK/migration/device verification checklist in `TEST_AND_VERIFICATION_LOG.md` via GitHub Actions CI (`.github/workflows/native.yml`) or a local Android SDK 36 machine.

---

## 3. Exact Next Action
Push/open a PR **only when explicitly authorized**, then execute & record:
1. `cd native && ./gradlew :app:assembleDebug --no-daemon`
2. `cd native && ./gradlew :app:testDebugUnitTest --no-daemon`
3. `cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon`
4. Room migration (`1..5`), `.scb` backup/restore, Direct Boot alarm, and API 34+ device/accessibility checks (see full checklist in `docs/redesign/TEST_AND_VERIFICATION_LOG.md`).

---

## 4. Critical Details the Next Session Must Know
- **Baseline QA compile bug is fixed:** `CairnWorkflowAndIntegrationQaSuiteTest.kt:583` uses `assertTrue(out.assistantMessage.text.isNotBlank())`.
- **Repo-wide static hygiene:** `181` main + `79` test = `260` Kotlin files (`920` `@Test`, 9 new `Phase*Test.kt` suites = `31` tests); `0` syntax traps; **`0` unused imports in `ui/`**; `0` raw colors/`FontWeight.Black` outside `ui/theme/`; `0` banned tokens; `0` dup `fontWeight`; `0` `IconButton(contentDescription=null)`; `0` hardcoded secrets; `0` real `!!` operators; `0` `CairnSectionKicker` UI call sites; `0` audited `< 48.dp` clickable targets; only `1` indeterminate `LinearProgressIndicator` (`SelfTestSection.kt:360`); `1` `rememberInfiniteTransition` (guarded by `reducedMotion`).
- **Protected baseline intact:** `io.github.mobinis.cairn` (`versionCode = 37`, `versionName = "3.6.0"`), Room schemas `2.json`–`5.json` (`v5=5`), `12` routes, `14` hubs, `4` shortcuts, `cairn://auth/callback`, `allowBackup="false"`, `usesCleartextTraffic="false"`, zero `SYSTEM_ALERT_WINDOW` `<uses-permission>`, all 6 protected test contracts.
- **Container blockers:** No `.git`, `java`, `javac`, `kotlinc`, `gradle`, `adb`, or `emulator` in container.

---

## 5. Things the Next Session MUST NOT Change
- `applicationId = "io.github.mobinis.cairn"` or `namespace = "com.selfcarehero.nativeapp"`
- Room schema v5 (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`) or migrations `1..5`
- Keystore cipher, PIN/biometric lock, `.scb` backup encryption
- Direct Boot alarm receivers/service/storage & `AndroidManifest.xml` permissions/exported components
- Existing 12 `SanctuaryRoute` IDs, 14 `GrowthHub` IDs, 4 shortcuts (`res/xml/shortcuts.xml`), `cairn://auth/callback`, MCP `cairn://*` URIs
- Existing `docs/quality/` historical records
- Any unverified task marked as `VERIFIED` without real execution evidence
- Git pushes/commits or APK hosting without explicit authorization

---

## 6. Verification Run in Phase 9 Deep Redo
- `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`0` traps across `260` Kotlin files)
- `python3 .github/scripts/verify_agent_skills.py`: **PASS** (`16` skill files, `4` licenses, `3` workflow docs)
- Deep bug-hunt fixes verified statically: `FeatureTestRegistryEngine_CE`, `AlarmWatchdogWorker_CE`, `NativeAlarmScheduler_CE`, `DirectAiTransportClient_nanoTime` (all `True`)
- UI polish completed: `uiUnusedImports={}` (entire `ui/` tree), only `SelfTestSection.kt:360` indeterminate `LinearProgressIndicator` remains
- Tests inventoried: `920` `@Test` annotations across `79` test files (`Phase1`–`Phase9` = `31` new tests)
- Gradle build/tests/lint/Room migrations/backup/alarms/device/ATF: **BLOCKED** (confirmed no JDK/Android SDK/adb in container).

