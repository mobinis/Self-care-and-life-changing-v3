# Cairn — Session Log (Append-Only)

> Chronological record of sessions. Never rewrite or delete entries; add new entries at the end. Each entry records what was done, the evidence, and the honest verification status.

---

## 2026-12-26 — Phase 0 audit, context-recovery design & initial rebuild fixes

- **Scope:** read-only Phase 0 audit of the prototype repo; context-recovery system design; early native rebuild fixes.
- **Key commits:** `9fb173f` (Phase 0 audit report), `8ffce93` (Quick Add FAB visibility route-correct + pin Robolectric SDK), `36bc1a9` (nav_bar_clipping analyzer semantics), `510c159` (remove unneeded Robolectric SDK 35 prefetch artifact — later superseded by `DEC-007`).
- **Evidence:** `docs/audit/PHASE_0_AUDIT_REPORT.md` (432 lines); local static QA (run-qa.sh, visual_qa_lab self-tests, state_aware_explorer self-tests, check_kotlin_syntax.py 392 files, check_static_quality.py) passed; native Gradle/emulator verification BLOCKED locally (no JDK 17 / Android SDK 36 / adb / KVM).
- **Root-cause lessons:** Espresso version pinning + one test class per instrumentation OS process (`EL-054`); primitive-array `.isNullOrEmpty()` misuse (`EL-056`); Material3 invalid Checkbox args; landscape inset clipping; Quick Add FAB visibility coupling to the wrong signal; duplicate-label analyzer false positives; raw timestamp entity IDs.

## 2026-12-26 — CI Run #87 triage (Robolectric SDK 35 outage + API 34 font 1.6 matrix)

- **Observed:** JVM unit tests: `1044 passed, 217 failed` (all failures: `LocalDependencyResolver.java:50` missing `android-all-instrumented-15-robolectric-12650502-i7.jar`); API 34 · font 1.6 matrix: `82 passed, 11 failed`; lintDebug 0 errors; HTML QA Lab gate fail-by-design (upstream lanes failed).
- **Root cause (proven):** Robolectric 4.14.1 `SandboxManager.getAndroidSandbox()` resolves `sdkCollection.getMaxSupportedSdk()` (API 35) as `compileSdk` even though all tests pin runtime SDK 34 (`SandboxManager.java:65`, `DefaultSdkProvider.java:78`). Fixed by restoring the sdk35 `android-all-instrumented` jar on the `robolectricSdk` configuration (supersedes the `510c159` removal). Fix currently in the working tree (uncommitted).
- **Unresolved (under investigation):** API 34 font 1.6 matrix failures — `insightsAllSixTabsAndDeepAnalyticsSubTabsCycleCleanly` (240 s timeout) with 9 cascading `IllegalStateException: Already interrogating!`, and `inAppCaptureFromQuickActionsAndIdempotentReImport` (timeout waiting for `Review Staged Import`).
- **Lesson:** never assume `@Config(sdk = [34])` makes Robolectric skip the max-supported SDK jar resolution.

## 2026-12-26 — Context-recovery system bootstrap (in progress)

- **Scope:** create the full `docs/context/` recovery package: `START_HERE.md`, `CURRENT_STATE.md`, `MASTER_REQUIREMENTS.md`, `DECISIONS.md`, `ARCHITECTURE.md`, `DATA_AND_MIGRATIONS.md`, `BUGS_AND_QA.md`, `ARTIFACT_INDEX.md`, `RECOVERY_GUIDE.md`, `RECOVERY_ACCEPTANCE.md`, `project-state.json`, `SESSION_LOG.md`, extra top-level `CAIRN_BLUEPRINT/` (Blueprint Bundle originals) and `CAIRN_SOURCE_PROMPT/` (foundational prompt archive).
- **Provenance note:** the foundational prompt was recovered from session history (reconstructed, not byte-identical); the union in `MASTER_REQUIREMENTS.md` is authoritative. Blueprint Bundle originals were extracted verbatim.

---

## 2026-12-26 — 5-tab Vault shell, native playbooks, and Blueprint Prompt 2 preview removal

- **Commits:** `44f3905` (relocate Blueprint/source prompt to `CAIRN_BLUEPRINT/` + `CAIRN_SOURCE_PROMPT/`), `a929185` (5-tab Vault shell + native Playbooks workspace + `LifeSkillsPlaybookParityTest`), plus the Phase 2 cleanup commit to follow.
- **Completed:**
  - Added `BottomNavGroupId.VAULT`, `SanctuaryRoute.VAULT`, 5th bottom tab, Vault NavHost wiring, and exhaustive when/registry/QA-script updates from 14 → 15 routes.
  - Added 8 playbook categories + metadata (`pillarId`, `blockCategory`, `categoryId`, `categoryLabel`) and native `VaultSection.PLAYBOOKS` UI with category chips, steps/scripts/recall expansion, and practise actions backed by `englishPracticeStudio.completedPlaybookIds`.
  - Added `LifeSkillsPlaybookParityTest` (16 guides, 8 categories, unique IDs, complete fields, canonical content spot checks).
  - Executed Blueprint Prompt 2: deleted `src/`, root JS manifests/lockfiles/configs, `run-web-tests.mjs`, Bun setup action, `docs/site/`, `pages.yml`, `walkthrough.md`, and local untracked `dist/`/`node_modules/`; removed web CI/QA assumptions; rewrote README/AGENTS; added `docs/rebuild/{DELETION_LOG,UNIQUE_CONTENT_MIGRATION_LIST,VERIFICATION_LEDGER}.md`.
- **CI finding on `a929185`:** `Repository Checks` PASS; `Native Android APK` + `Cairn QA Lab` FAIL because `VaultSectionViews.kt` referenced nonexistent `style.text1` (3 lines). Fixed to `style.text`; re-run pending push.
- **Local evidence:** static syntax/static quality/inventory checks and QA self-tests PASS; native Gradle/Robolectric/Lint/emulator remain BLOCKED locally (no JDK 17 / Android SDK 36 / adb / KVM).
- **Honest gaps:** `OPEN-001` browser `localStorage` export not performable in container; `SeedDataFactory.createInitialState()` still contains demo-style seeded progress (flagged for Phase 5 honest empty-state cleanup); duplicate AI/plugin/developer panels deferred to Prompt 9.

## 2026-12-26 — Phase 5 Global Capture Inbox & CI stale-contract root-cause fixes (`EL-060`)

- **CI triage on `65a208b`:** `Repository Checks` PASS, APK + androidTest compile PASS (`style.text1` fix verified), but 2 stale test contracts from the 5-tab shell failed: JVM `ComposeNavigationAndDeepLinkRobolectricTest:129` expected `Back to Home` after Learn→Vault (real back target = Learn via `TodayNavigationEngine.resolveBackDestination`), and API 31 `CairnShareAndResourceImportInstrumentationTest#androidShareIntent...` waited for Growth `Courses & Library Studio` after `Open Saved Resources` (canonical 5-tab route = Vault → Resources). Fixed both assertions to match real behavior (`EL-060`, `N-VAULT-BACKLABEL-01`, `N-VAULT-RESOURCES-TEST-01`); zero app routing weakened.
- **Global Capture Inbox (`DEC-011`):** implemented `AppState.captureInbox` (backward-compatible optional; Room stays v5), pure `CaptureInboxEngine`, `UniversalQuickAddDialog` fast `Capture` default with optional labels and "Save to Inbox", `VaultSection.INBOX` + `vaultInboxSection`/`CaptureInboxCard` durable triage (Make Task/Goal/Note, Archive, Trash, Restore, Delete forever, honest empty states), canonical conversion lineage (`convertedKind`/`convertedRecordId`), no parallel task/goal/note models, Global Search capture indexing + `OPEN_VAULT_INBOX` routing with Journal lock isolation intact.
- **Tests added:** `CaptureInboxEngineTest.kt` (7 pure-JVM tests) + `SanctuaryViewModelCoreAndPersistenceTest.globalCaptureInboxPersistsAcrossRestartAndConversionWritesCanonicalTask` (Robolectric Room persistence + trash/restore).
- **Local evidence:** `check_kotlin_syntax.py` (394 files, 0 traps), `check_static_quality.py` (248 main / 131 unit / 15 androidTest, 0 violations), `validate-test-inventory.py` (131 unit / 1,273 `@Test`; 15 androidTest / 93 `@Test`), `agent_guardrails.py --strict`, `verify_agent_skills.py` all PASS.
- **Honest status:** PARTIALLY VERIFIED — native Gradle/Robolectric/Lint/emulator verification BLOCKED locally (no JDK 17 / Android SDK 36 / adb / KVM); CI re-run pending push of this work. Protected invariants untouched.

## 2026-12-26 — Honest first-run seed (EL-064) + commit 8106c55 review

- `SeedDataFactory.createInitialState()` no longer seeds a fake journal entry, fake daily-three streak (cur=4/best=7), or coins=25; first-run state is honest (`jr = emptyList()`, `DailyThreeStreakInfo()` zeroed, `coins = 0`). Added `SeedDataHonestyTest`.
- Reviewed `8106c55` (Today inline Quick Capture → Inbox mode): contract preserved for existing Practice/Task/Horizon modes; static checks re-run and PASS (395 Kotlin files, 0 traps; 0 static violations; 1,275 unit `@Test`; 93 instrumentation `@Test`).

## 2026-12-26 — Visual QA window geometry fix (`EL-065`) + commit 8106c55 review

- **Triage note:** CI on `e8e8be9` still failed only the QA Lab gate: Visual QA Lab reported 68 false HIGH `horizontal_overflow` on `profile_phone_narrow_360` because the UI dump captured at a different density than the screenshot (dump root `[0,0,1080,2274]` vs 720x1600 screenshot). No app regression evidenced; JVM unit tests, APK build, androidTest compilation, emulator instrumentation (API 31) all passed.
- **Root cause & fix:** `scripts/quality/visual_qa_lab.py` `analyze_xml_layout` computed window bounds from all top-level dump nodes; transient off-screen overlays (e.g. `route_today` chips) could set `window_bounds = None`, suppressing the dump/screenshot geometry guard, and multi-root dumps were mis-ged. Window bounds are now the union of only top-level nodes that contain the window origin; when the dump exceeds the screenshot geometry, a MEDIUM `capture_geometry_mismatch` finding is emitted and geometry-dependent overflow/clipping checks are skipped (per `EL-062`).
- **Self-test evidence:** `python3 scripts/quality/visual_qa_lab.py --self-test` PASS; new assertions: `route_multiroot` → `capture_geometry_mismatch` and no `horizontal_overflow`; `route_today` → `horizontal_overflow` (off-screen overlay chips still reported for that route).
- **Honest status:** PARTIALLY VERIFIED — analyzer self-test PASS locally; native Gradle/Robolectric/emulator verification BLOCKED locally; CI re-run pending push of this fix.
