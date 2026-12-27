# Cairn — Rebuild Verification Ledger

> Truthful per-phase record of **PASS**, **FAIL**, **NOT RUN**, and **BLOCKED** checks.
> Local host has **no JDK 17, Android SDK 36, `adb`, `android` CLI, or `/dev/kvm`**; all Gradle/Robolectric/Lint/emulator verification runs on GitHub Actions CI.

## Toolchain Boundary

| Capability | Local host | Where verified |
|---|---|---|
| Python 3 static QA / self-tests | Available | Local shell + CI `Repository Checks` |
| Node 22 QA-script self-tests | Available | Local shell + CI `Repository Checks` |
| Kotlin syntax/static-quality/inventory checks | Available (static only) | Local shell + CI `Repository Checks` |
| JDK 17 / Gradle compile / JUnit / Robolectric / Lint / APK | **BLOCKED locally** | GitHub Actions (`Native Android APK`, `Cairn Visual QA Lab & Emulator CI`) |
| API 31 / 34 / 35 emulator instrumentation & chaos exploration | **BLOCKED locally** | GitHub Actions (`Cairn Visual QA Lab & Emulator CI`) |
| Physical-device biometrics, Direct Boot reboot, OEM Doze, SAF picker | **BLOCKED** | Owner device manual verification |

## Phase 2 — Preview Removal and Repository Cleanup (`2026-12-26`)

### Removed / migrated

- Removed `src/`, `package.json`, `bun.lock`, `index.html`, `metadata.json`, `tsconfig.json`, `vite.config.ts`, `scripts/quality/run-web-tests.mjs`, `.github/actions/setup-cairn-bun/`, `.github/workflows/pages.yml`, `docs/site/`, `walkthrough.md`, and local untracked `dist/`/`node_modules/`.
- Ported/verified the 8 playbook categories and 16 playbooks in native `EnglishFlagshipCurriculumCatalog.kt`, wired `VaultSection.PLAYBOOKS` into `VaultHubScreen`/`VaultSectionViews`, and added `LifeSkillsPlaybookParityTest`.
- Removed web build/test/Pages steps and Bun assumptions from workflows and `scripts/quality/`.

### Local verification (run in this container)

| Check | Result | Evidence |
|---|---|---|
| `python3 native/scripts/check_kotlin_syntax.py native/app/src` | **PASS** | 0 traps across 392 Kotlin files |
| `python3 native/scripts/check_static_quality.py` | **PASS** | 0 violations across 247 main / 130 unit / 15 androidTest files |
| `python3 scripts/quality/validate-test-inventory.py` | **PASS** | 130 unit files / 1,265 `@Test`; 15 androidTest files / 93 `@Test` discovered |
| `python3 scripts/quality/change_impact_planner.py --self-test` | **PASS** | Native lane routing + untested-change detection |
| `python3 scripts/quality/agent_guardrails.py --self-test` | **PASS** | Workflow anti-cheat / test-suppression / invariants |
| `python3 scripts/quality/agent_guardrails.py --strict` | **PASS** | 0 blocking, 0 review-required |
| `python3 .github/scripts/verify_agent_skills.py` | **PASS** | 16 skill files, 4 license files, workflow docs/links |
| `node --test scripts/quality/sync-bugs-to-github-issues.test.js scripts/quality/upsert-pr-comment.test.js` | **PASS** | QA issue/comment tooling tests |
| `bash scripts/quality/run-qa.sh --tier 1` | **PASS** | Full Tier 1 runner (see latest local run; includes mock-adb chaos tests) |
| `git ls-files` deletion/reference audit | **PASS** | Zero tracked preview/web config/site paths; zero live imports/references |

### CI verification (GitHub Actions)

| Commit / Workflow | Result | Notes |
|---|---|---|
| `194c131` — `Repository Checks` | **PASS** | Pre-Phase-2 baseline |
| `194c131` — `Cairn Visual QA Lab & Emulator CI` | **PASS** | Robolectric SDK 34+35 fix verified on prior baseline |
| `a929185` — `Repository Checks` | **PASS** | Static checks passed |
| `a929185` — `Native Android APK` / `Cairn QA Lab` | **FAIL** | Compile error: `VaultSectionViews.kt` used nonexistent `style.text1` (fixed to `style.text`; re-run pending push) |
| `65a208b` — `Repository Checks` | **PASS** | Static QA + agent skills verification |
| `65a208b` — `Native Android APK` | **FAIL** | Stale `ComposeNavigationAndDeepLinkRobolectricTest:129` asserted `Back to Home` after Learn→Vault; real back target is Learn (`EL-060`). APK + androidTest compile PASS; JVM 1,264/1,265 PASS |
| `65a208b` — `Cairn Visual QA Lab & Emulator CI` | **FAIL** | Stale share-intent instrumentation expected Growth `Courses & Library Studio`; 5-tab shell routes to Vault → Resources (`EL-060`). API 31 instrumentation 92/93 PASS; Visual QA Lab PASS |
| Post-`EL-060` + Phase 5 Capture Inbox changes | **NOT RUN YET** | Pending push; both stale contracts fixed locally, new capture inbox tests added |

### Blocked / deferred

| Item | Status | Reason / next step |
|---|---|---|
| `OPEN-001` browser `localStorage` export (`v28`, `v27`, `*_corrupt_backup_*`) | **BLOCKED (owner action)** | No browser profile/device accessible from container; owner must export any real preview data from original browser before discarding it |
| Native Gradle compile / JVM / Robolectric / Lint / APK | **NOT RUN locally** | No JDK 17 / Android SDK 36 locally; verified on CI only |
| API 31/34/35 emulator instrumentation & chaos | **NOT RUN locally** | No adb / KVM locally; verified on CI only |
| Phase 2 fake MP4 sample resources | **PASS (already absent)** | Native repo has zero `.mp4`/sample-bucket URLs; `SeedDefaultsAndVideoHonestyTest` enforces approved YouTube links and rejects `gtv-videos-bucket`/`BigBuckBunny` |
| Phase 2 misleading demo seed cleanup | **DONE (2026-12-26, commit `7554c51`)** | First-run seed no longer seeds fake journal entries, streak, or currency (`PinSecurityAndBackupEngine.createInitialState`); known remaining: default node/timeblock/quiet-hour scaffolding and other demo-style values (belongs with Phase 5/3) |
| Duplicate AI/plugin/developer panels | **DEFERRED to Prompt 9** | Requires dependency/caller mapping and safe user plugin data export; not deleted blindly here |
| `docs/site/` + `pages.yml` retirement | **DONE (owner Prompt 2 instruction)** | Removed obsolete showcase/Pages deploy; QA Lab now uploads downloadable artifacts; `OPEN-002` closed by owner-directed Phase 2 execution |

## Phase 5 — Shared Life OS Foundations: Global Capture Inbox (in progress, `2026-12-26`)

### Implemented

- `AppState.captureInbox: List<CaptureRecord>?` backward-compatible optional field (Room stays v5; no schema migration), owned solely by pure `CaptureInboxEngine` (`DEC-011`).
- `UniversalQuickAddDialog` now defaults to fast `Capture` with optional type labels and "Save to Inbox"; `submitQuickAdd("inbox", ...)` delegates to `submitCapture(...)`.
- Vault `Inbox` section (`VaultSection.INBOX`, `vaultInboxSection`, `CaptureInboxCard`) provides durable triage: Make Task / Goal / Note (canonical conversions with original-text lineage), Archive, Trash, Restore, Delete forever, plus honest empty states per filter.
- Global Search indexes non-trashed captures under Notes & Atlas with `OPEN_VAULT_INBOX` routing to the Vault Inbox section; Journal lock isolation remains unchanged.
- New tests: `CaptureInboxEngineTest.kt` (7 tests), one Robolectric VM persistence/conversion test in `SanctuaryViewModelCoreAndPersistenceTest.kt`; fixed two stale 5-tab test contracts (`EL-060`).

### Local vs CI Truth

| Check | Result | Evidence |
|---|---|---|
| Kotlin syntax / static quality / test inventory / agent guardrails / skills | **PASS** | 394 Kotlin files, 0 traps; 248 main / 131 unit / 15 androidTest, 0 violations; 1,274 `@Test` unit + 93 instrumentation; 0 blocking guardrails |
| `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, emulator suites | **NOT RUN locally — BLOCKED** | No JDK 17 / Android SDK 36 / adb / KVM; CI re-run pending push of these changes |

### `9df59fe` — Visual QA window geometry fix (EL-065) — `2026-12-26`

- **Observed:** CI on `e8e8be9`: Visual QA Lab & Chaos Exploration (API 31) failed with 68 false HIGH `horizontal_overflow` on `profile_phone_narrow_360`; JVM unit tests, APK build, androidTest compilation, and API 31 emulator instrumentation all passed.
- **Root cause:** `scripts/quality/visual_qa_lab.py` `analyze_xml_layout` derived window bounds from all top-level dump nodes; multi-root dumps / transient off-screen overlays produced a wrong or missing window, so the dump/screenshot geometry guard was skipped and geometry-dependent overflow checks ran against mismatched bounds.
- **Fix:** Window bounds are now the union of only top-level nodes that contain the window origin; a dump/screenshot size mismatch emits `MEDIUM capture_geometry_mismatch` instead of false HIGH overflows. `route_today` still reports off-screen overlay chips as `horizontal_overflow`; `route_multiroot` self-test asserts the geometry guard.
- **Verification:** `python3 scripts/quality/visual_qa_lab.py --self-test` PASS locally. Native runtime verification BLOCKED locally; CI re-run pending push.

### `6bd27ca` CI failure (compile shadow) — `2026-12-26`

- CI `6bd27ca`: `:app:compileDebugKotlin` FAILED on `CaptureInboxEngine.kt:250/264` duplicate `task` declaration; downstream build/unit/lint/instrumentation failed or skipped. Fixed locally (`rawTask` binding + `runCaptureMutation` no-op toast fix); CI re-run pending. Recorded as `EL-063` / `N-CAPTURE-SHADOW-01` (PARTIALLY VERIFIED pending CI).

## Phase 3 — Security Hardening of Formerly Protected Subsystems (`2026-12-26`)

### Implemented (commit `75bd775`, pushed to `main`)

- **F-06 Vault fail-closed:** `mapVaultLoadStateToAppState` no longer substitutes seed/stale state on corrupt vault; `CancellationException` rethrown, never mislabeled as `LockedOrCorrupt`.
- **F-07 Keystore fail-closed:** `AndroidKeystoreJournalCipher` throws `SecurityException` on any Keystore failure on production Android; plaintext pass-through only behind explicit `isHostUnitTestEnvironment()` guard.
- **F-09 Production Gemini model IDs:** Replaced fictional `gemini-4-hydrogen`/`gemini-helium`/`gemini-3.5-flash-lite`/`gemini-4-neon`/`gemini-4-carbon` with `gemini-2.5-flash` (default), `gemini-2.5-flash-lite` + `gemini-2.0-flash` (free), `gemini-2.5-pro` (paid).
- **Backup portability:** `sanitizePortableState()` strips device PIN/lock material from every export; imports preserve local PIN via `withDeviceSecurity`; sync-token state sanitized of lock config.
- **PIN rate-limit mutex:** `verifyPinWithRateLimit()` serialized via `pinVerificationMutex` with fresh DataStore snapshot inside lock.
- **OAuth:** `MainActivity` parses `cairn://auth/callback` → `handleOpenRouterOAuthCallback`.
- **Share boundary:** `file://` URIs rejected in `ShareIntentResourceExtractor`.
- **Theme:** System dark mode not overridden by default `isDarkMode=false` on first run.
- **Widget:** Habit/streak/coin stats withheld when PIN lock enabled.
- **Manifest/BootReceiver:** Obsolete `QUICKBOOT_POWERON` custom actions removed; SelfTest treats them as optional.
- **Honest first-run seed:** No fabricated learned cards, explorations, or demo book/video library; `coins`/`restDayTokens` default 0.

### Local verification (run in this container)

| Check | Result | Evidence |
|---|---|---|
| `python3 native/scripts/check_kotlin_syntax.py native/app/src` | **PASS** | 0 traps across 395 Kotlin files |
| `python3 native/scripts/check_static_quality.py` | **PASS** | 0 violations across 248 main / 132 unit / 15 androidTest files |
| `python3 scripts/quality/validate-test-inventory.py` | **PASS** | 132 unit files / 1,278 `@Test`; 15 androidTest files / 93 `@Test` discovered |
| `python3 .github/scripts/verify_agent_skills.py` | **PASS** | 16 skill files, 4 license files, 3 workflow docs |

### CI verification (GitHub Actions)

| Commit / Workflow | Result | Notes |
|---|---|---|
| `a08dbf6` — `Repository Checks` | **PASS** (`52047923225`) | Static QA + agent skills verification on `main` |
| `a08dbf6` — `Native Android APK` | **PASS** (`52047923245`) | `:app:testDebugUnitTest` `1,278/1,278`, `:app:lintDebug` `0` errors, `:app:assembleDebug` + APK verification, `androidTest` compilation all passed; `publish-release` skipped |
| `a08dbf6` — `Cairn Visual QA Lab & Emulator CI` | **PASS** (`52047923252`) | JVM/coverage/lint `1,278/1,278`, Visual QA/Chaos API 31 passed, API 31 instrumentation `93/93`, Publish HTML QA Lab & quality gate passed; Nightly Compatibility Matrix skipped |
| `75bd775` / `530bac9` / `20cb2a2` — intermediate CI runs | **FAILED then repaired** | Exposed test-compile errors, 6 runtime test-contract regressions, and 1 source-scanning guard mismatch; all fixed in `530bac9`, `20cb2a2`, `a08dbf6` and confirmed green (see `EL-071`–`EL-073`) |

### Blocked / deferred

| Item | Status | Reason / next step |
|---|---|---|
| Native Gradle compile / JVM / Robolectric / Lint / APK | **PASS ON CI** (`a08dbf6`, runs `52047923245` / `52047923252`) | Not runnable locally (no JDK 17 / SDK 36); verified on GitHub Actions |
| API 31 emulator instrumentation & Visual QA/Chaos | **PASS ON CI** (`a08dbf6`: `93/93` instrumentation; Visual QA/Chaos `success`) | Not runnable locally (no adb / KVM); verified on GitHub Actions |
| API 34/35 / font-scale Nightly Compatibility Matrix, signed release APK | **NOT RUN / SKIPPED** | Matrix job skipped in run `52047923252`; `publish-release` skipped (no keystore secrets exercised) |
| Physical-device biometrics, Direct Boot reboot, OEM Doze, SAF picker, live AI endpoints | **BLOCKED / UNVERIFIED** | Owner device/manual verification |

## Prompt 9 Verification (2026-12-27)

**Status**: COMPLETED (static-only verification; device/live AI/release APK blocked/unverified)

**Checks performed**:
- Kotlin syntax check: 0 issues across 371 files
- Static quality check: 0 violations
- Test inventory: 1204 unit @Test / 81 android @Test (gates: 1000/80 passed)
- QA catalogue: 398 entries, zero missing/skipped
- Tier 1 QA lab: all 20 checks PASS
- Git commit: 67 files changed (Prompt 9 refactoring)
- Git push: origin main successful

**Blocked/UNVERIFIED**:
- Physical device: No JDK 17 / Android SDK / Gradle available
- Live AI endpoints: No production Gemini API keys or network access
- Signed release APK: No signing configuration available
- Emulator instrumentation: No cloud Android emulator available locally

