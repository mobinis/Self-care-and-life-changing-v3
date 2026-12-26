# Cairn — Current Project State (Maintained Snapshot)

> **This file is the live snapshot. Chronological history belongs in `docs/context/SESSION_LOG.md` (append-only).**

- **Last Updated:** `2026-12-26`
- **Branch:** `main`
- **Base Commit Before This Session:** `9fb173fef3` (`docs(audit): add Phase 0 repository audit and context-recovery design`)
- **Current Phase:** **Foundation & Context Recovery + CI Blocker Fix + 5-Tab Shell Alignment** (owner authorized on `2026-12-26` to establish full core memory/recovery system, fix root causes, apply cozy UI/UX, and advance Cairn safely)
- **Sync Status:** Updated during active session; verify `git status` and `origin/main` SHA after push (`PENDING_OWNER_SYNC` until pushed and confirmed)
- **Local Toolchain Reality:** Python `3.12.3`, Node `v24.23.0`, npm `11.21.3` present. **JDK 17, Android SDK 36, `adb`, `android` CLI, and `/dev/kvm` are ABSENT locally.** All Android Gradle/Robolectric/Lint/Emulator verification must run via GitHub Actions CI.

## 1. Completed in Current Session (`2026-12-26`)

1. **Canonical Context-Recovery System (`docs/context/`):** Created complete recovery suite (`START_HERE.md`, `CURRENT_STATE.md`, `MASTER_REQUIREMENTS.md`, `DECISIONS.md`, `SESSION_LOG.md`, `ARCHITECTURE.md`, `DATA_AND_MIGRATIONS.md`, `BUGS_AND_QA.md`, `ARTIFACT_INDEX.md`, `RECOVERY_GUIDE.md`, `RECOVERY_ACCEPTANCE.md`, `project-state.json`, and `CAIRN_BLUEPRINT/`). Includes the original foundational prompt (archived in `CAIRN_SOURCE_PROMPT/` with a provenance note; recovered, not guaranteed byte-identical) **and** the complete Blueprint Bundle + explicit **Prompt-vs-Blueprint Gap & Nuance Matrix**.
2. **Root-Cause Fix — Robolectric 217-Test CI Outage (`native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`):** Proven via Robolectric `4.14.1` primary source (`SandboxManager.java:65`, `DefaultSdkProvider.java:78`): `SandboxManager.getAndroidSandbox()` **always** resolves `sdkCollection.getMaxSupportedSdk()` (API 35: `15-robolectric-12650502-i7.jar`) as `compileSdk` even when every test specifies `@Config(sdk = [34])` and `robolectric.properties` pins `sdk=34`. Confirmed Maven Central returns `HTTP/2 200` (`199,527,464` bytes). Restored `robolectric-android-all-sdk35` alongside `sdk34` in `robolectricSdk`. *(CI re-run pending push.)*
3. **In-Progress / Queued Next:** See subagent findings for (a) wiring `VaultHubScreen.kt` as the approved 5th root tab (`Today · Plan · Learn · Vault · You`), (b) fixing API 34 `font 1.6` failures (`insightsAllSixTabs...` timeout + `inAppCaptureFromQuickActions...`), (c) porting unique `src/data/lifeSkillsPlaybook.ts` entries into native Cairn before preview deletion, (d) cozy UI/UX refinements guided by `ui-ux-pro-max` + Blueprint `04_VISUAL_REFERENCE_PROMPTS.md`.

## 2. Live CI Truth (Latest Observed Run Before Current Push — Commit `8ffce93`)

| Workflow / Job | Status | Notes |
|---|---|---|
| `Repository Checks` #123 (`51774259165`) | **PASS** | `verify-static-and-ts` + `verify-agent-skills` passed |
| `Cairn Visual QA Lab & Emulator CI` #87 (`51778974974`) — Build App Debug APK | **PASS** | |
| Build Instrumentation Test APK | **PASS** | |
| Change-Impact Plan & AI Guardrails | **PASS** | |
| Visual QA Lab & Chaos Exploration (API 31) | **PASS** | |
| Emulator Instrumentation Tests (API 31) | **PASS** | Quick Add FAB fix verified on API 31 |
| Nightly Compatibility Matrix (API 35 · font 0.85) | **PASS** | |
| **Android JVM Unit Tests, Coverage & Lint** | **FAIL** | `1044 passed, 217 failed` — ALL 217 failures are `LocalDependencyResolver.java:50` missing `android-all-instrumented-15-robolectric-12650502-i7.jar`. `lintDebug` reported `lint_errors=0`. |
| **Nightly Compatibility Matrix (API 34 · font 1.6)** | **FAIL** | `82 passed, 11 failed`: 1 timeout (`insightsAllSixTabsAndDeepAnalyticsSubTabsCycleCleanly`, 240s) → 9 cascading `IllegalStateException: Already interrogating!`, plus 1 `inAppCaptureFromQuickActionsAndIdempotentReimport` timeout waiting for `Review Staged Import`. |
| Publish HTML QA Lab & Quality Gate | **FAIL** | Intentionally failed because required upstream lanes failed. |
| Deploy HTML QA Lab to GitHub Pages | **PASS** | |
| `Native Android APK` #146 (`51774259161`) — `build-native-apk` | **FAIL** | Same 217 Robolectric SDK 35 failures (`LocalDependencyResolver.java:50`). |
| `Verify Instrumentation Test Compilation` | **PASS** | |

## 3. Open Blockers & Owner-Gated Actions

1. **Browser `localStorage` export (`BLOCKED / OWNER ACTION REQUIRED`):** Before deleting `src/`, owner must inspect and export `cairn_unified_state_v28`, `cairn_unified_state_v27`, and any `*_corrupt_backup_*` keys from every browser/device where the web preview was used.
2. **Golden Room v5 backup fixture (`P3-GATE-04`):** Needed before any Room `v5 → v6` destructive/schema cutover.
3. **Release signing keystore (`TD-02` / `P3-GATE-03`):** Owner-held canonical release keystore must stay outside Git.
4. **Device verification (`BLOCKED` locally):** Real TalkBack, hardware biometrics, Direct Boot reboot, exact alarms, Doze, SAF round-trips, and real microphone/voice checks require physical/emulator hardware.
5. **Decision reconciliation (`docs/context/DECISIONS.md`):** Confirm `docs/site/` retention vs retirement separately from React `src/`; confirm voice recording manifest permission (`RECORD_AUDIO`) timing; confirm `.cxext`/plugin IDE retirement timing after exporting user plugin data.

## 4. Exact Next Authorized Action

1. Finish wiring the approved **5-tab navigation shell (`Today · Plan · Learn · Vault · You`)** and fixing the **API 34 `font 1.6` test/app root causes** once explore subagents report back.
2. Run all runnable local static/syntax/inventory/QA/web checks.
3. Commit and push to `origin/main` so GitHub Actions verifies **JVM Robolectric (SDK 34 + SDK 35)**, **API 31**, **API 34**, and **API 35**.
4. Continue incrementally: port unique `src/data/lifeSkillsPlaybook.ts` content into native Vault/Playbooks, apply cozy UI/UX refinements, and run the clean-clone context-recovery acceptance check (`docs/context/RECOVERY_ACCEPTANCE.md`).
