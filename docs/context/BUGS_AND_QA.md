# Cairn — Bugs & QA (Truthful CI Baseline)

> **Truth policy:** Every claim below is backed by an observed CI run, a verified root cause, or an explicitly marked "under investigation". Nothing is marked `VERIFIED` without real evidence.

---

## 1. Environment Reality (This Container)

- **JDK 17, Android SDK 36, `adb`, `android` CLI, and `/dev/kvm` are ABSENT.** Local `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and emulator runs did not execute here. All Android runtime verification must run via GitHub Actions CI.
- Python `3.12.3`, Node `v24.23.0`, npm `11.21.3` are present (static QA tools only).

## 2. Latest Observed CI Baseline (Run on commit `8ffce93ef86aa34bcb112d8f73ca6d3e448e9083`)

| Workflow / Job | Status | Notes |
|---|---|---|
| `Repository Checks` (#123) | **PASS** | `verify-static-and-ts` + `verify-agent-skills` |
| `Cairn Visual QA Lab & Emulator CI` — Build App Debug APK | **PASS** | |
| `Cairn Visual QA Lab & Emulator CI` — Build Instrumentation Test APK | **PASS** | |
| `Cairn Visual QA Lab & Emulator CI` — Change-Impact Plan & AI Guardrails | **PASS** | |
| `Cairn Visual QA Lab & Emulator CI` — Visual QA Lab & Chaos Exploration (API 31) | **PASS** | |
| `Cairn Visual QA Lab & Emulator CI` — Emulator Instrumentation Tests (API 31) | **PASS** | Quick Add FAB fix verified on API 31 |
| `Cairn Visual QA Lab & Emulator CI` — Nightly Compatibility Matrix (API 35 · font 0.85) | **PASS** | |
| `Cairn Visual QA Lab & Emulator CI` — **Android JVM Unit Tests, Coverage & Lint** | **FAIL** | `1044 passed, 217 failed` — all 217 failures are `LocalDependencyResolver.java:50` missing `android-all-instrumented-15-robolectric-12650502-i7.jar` |
| `Cairn Visual QA Lab & Emulator CI` — **Nightly Compatibility Matrix (API 34 · font 1.6)** | **FAIL** | `82 passed, 11 failed` (see §3.2) |
| `Cairn Visual QA Lab & Emulator CI` — Publish HTML QA Lab | **FAIL** | Intentionally failed because required upstream lanes failed |
| `Cairn Visual QA Lab & Emulator CI` — Deploy HTML QA Lab to GitHub Pages | **PASS** | |
| `Native Android APK` (#146) — `build-native-apk` | **FAIL** | Same 217 Robolectric SDK 35 jar failures |
| `Verify Instrumentation Test Compilation` | **PASS** | |

Total JVM unit suite at that commit: 1,261 `@Test` methods (129 unit test files). API 34 font 1.6 matrix: 93 tests (82 passed / 11 failed).

## 3. Root Causes

### 3.1 JVM Robolectric outage (217 failures) — root-caused, fix in working tree

- **Observed:** Every Robolectric JVM test failed with `IllegalArgumentException: Path is not a file: .../robolectric-deps/android-all-instrumented-15-robolectric-12650502-i7.jar` (`LocalDependencyResolver.java:50`), so all 217 Robolectric-based tests failed while the 827 non-Robolectric tests passed.
- **Root cause (proven from Robolectric `4.14.1` primary source):** `SandboxManager.getAndroidSandbox()` always resolves `sdkCollection.getMaxSupportedSdk()` (API 35) as the `compileSdk`, even though every test class pins `@Config(sdk = [34])` / `robolectric.properties` `sdk=34`. The SDK 35 `android-all-instrumented` jar must therefore be present on the Gradle `robolectricSdk` configuration.
- **Fix (applied, uncommitted):** restore `robolectric-android-all-sdk35` (`15-robolectric-12650502-i7`) in `native/gradle/libs.versions.toml` and `native/app/build.gradle.kts` (added `add(robolectricSdk.name, libs.robolectric.android.all.sdk35)`). SDK 34 remains the runtime SDK. Verified against Robolectric `4.14.1` sources (`SandboxManager.java:65`, `DefaultSdkProvider.java:78`); Maven Central returns `HTTP/2 200`.
- **Verification status:** fix is in the working tree only; JVM suite re-run on CI is **pending push**.

### 3.2 API 34 · font 1.6 matrix (11 failures) — under investigation

Observed failures (82 passed / 11 failed of 93):

1. `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#insightsAllSixTabsAndDeepAnalyticsSubTabsCycleCleanly` — timed out (240 s), after which 9 sibling tests failed with cascading `IllegalStateException: Already interrogating!`.
2. `CairnShareAndResourceImportInstrumentationTest#inAppCaptureFromQuickActionsAndIdempotentReImport` — timed out waiting for the `Review Staged Import (...)` text (6 s wait window).

- The `Already interrogating!` signature matches the Espresso `Interrogator` thread-local poisoning class of defects (see `EL-054`: Espresso version pinning + one test class per instrumentation OS process). It may share that root cause; it is **not yet root-caused for this run**.
- The capture-flow timeout may be the known Quick Add FAB visibility/flow contract issue (`quickAddSpeedDialAndMoreOptionsSheetRouteToAiCopilot`, `inAppCaptureFromQuickActionsAndIdempotentReImport`) rather than a font-scale issue. Root cause **not yet determined**.
- Font scale 1.6 itself did not produce a distinct font-specific failure mode in the passing 82 tests; the failures cluster in the Insights sub-tab cycling and the Quick Actions capture flow.

## 4. Open Defects / Owner-Gated Items

Owner-gated (do not touch without explicit approval; see `docs/context/DECISIONS.md` OPEN-001..OPEN-007):

- OPEN-001: owner-side browser `localStorage` export (`cairn_unified_state_v28`, `v27`, `*_corrupt_backup_*`) from any original browser profile if real data exists; preview source already deleted per owner Prompt 2 instruction.
- OPEN-002: **RESOLVED 2026-12-26** — `docs/site/` and `pages.yml` removed under owner-directed Phase 2 (obsolete prototype showcase; QA Lab now uses downloadable artifacts).
- OPEN-003: golden Room v5 `.scb` backup fixture before any schema cutover.
- OPEN-004: `RECORD_AUDIO` manifest permission timing.
- OPEN-005: `.cxext` / legacy plugin IDE & export format.
- OPEN-006: `F-06` (`SanctuaryRepository` fail-closed corrupt vault UX), `F-07` (`AndroidKeystoreJournalCipher`), `F-09` (Gemini model IDs).
- OPEN-007: canonical release keystore continuity.

Product-phase gaps still open in code (not bugs, tracked as phases):

- 5-tab shell + Vault route implemented in `a929185`; compile fix (`style.text1` → `style.text`) awaiting CI verification.
- API 34 font 1.6 matrix failures (§3.2).
- Cozy UI/UX pass (`ui-ux-pro-max` direction: warm paper/evening palettes, calm editorial daily screens, subtle game-like learning progression).
- Unique `src/data/lifeSkillsPlaybook.ts` content (8 categories / 16 playbooks) ported into native Vault/Playbooks with `LifeSkillsPlaybookParityTest`; web preview deleted in Phase 2.
- Blueprint Prompt 2 cleanup executed (`docs/rebuild/DELETION_LOG.md`); remaining honest empty-state/seed cleanup, duplicate AI/plugin panel retirement deferred to Phase 5/9.

## 5. Honest Verification Status

- **Tests genuinely passed:** none of the Android runtime targets (JDK 17 Gradle, Robolectric JVM, lint, emulator) have genuinely passed in this container (they are BLOCKED locally).
- **Tests genuinely failed:** the observed CI runs listed in §2 (JVM unit 217 failures; API 34 font 1.6 11 failures; HTML QA Lab fail-by-design).
- **Tests not executed (blocker):** all native Gradle/Robolectric/lint/emulator targets in this container (no JDK 17 / Android SDK 36 / adb / KVM).
- **Tests skipped/quarantined:** none by design in the recorded runs (no `@Ignore`/`@Disabled` added for this work).
- **Known unresolved defects:** §3.2 (API 34 font 1.6 matrix) and the owner-gated OPEN-001..OPEN-007 items above.
- **Remaining risks:** the sdk35 Robolectric restoration is unverified until a CI run; API 34 font 1.6 and capture-flow failures are unroot-caused; the foundational prompt archive is a recovery reconstruction (see `PROMPT-SRC-001` provenance note).
