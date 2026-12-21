# Cairn — Quality, Acceptance, and Verification Strategy

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** Phase 0 `TEST_TRUST_AUDIT.md` + `OD-01`–`OD-11`  
**Date:** 2026-12-21  
**Baseline Facts (`PHASE_0_BASELINE.md`):** `86/1,034` JVM tests inspected source text rather than behavior; Run `#13` failed `:app:compileDebugAndroidTestKotlin`; `0` UI-driven process-death tests existed; local JDK/SDK/emulator unavailable.  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Anti-Vanity Verification Constitution

1. **Zero Test-Count Inflation:** Reject arbitrary targets like *"1,000 tests"*. Every check must protect a real user invariant, data contract, security boundary, or failure recovery path.
2. **Zero Source-Scanning Placebos:** Permanently ban tests that read `.kt` files with regex/string search and call `assertTrue` (`TEST_TRUST_AUDIT.md`).
3. **Two-Tier Honest Reporting:** Always distinguish **JVM Unit/Contract Tests** from **Real Android Instrumentation / Emulator Tests**—never claim runtime UI, Room, Keystore, Alarm, or Mic behavior is verified from JVM mocks alone.

---

## 2. Observable Acceptance Criteria & Adversarial Charters by Subsystem

| Subsystem | Observable User Acceptance Criteria | Adversarial & Edge-Case Test Charter |
|---|---|---|
| **Daily Execution (`Today`) & Energy Modes** | User toggles *Low-Energy Mode*, checks off 1 essential + 1 due recall item, restarts app via process kill -> state persists identically. | Double-tap spam on completions; timezone/midnight rollover during active session; empty/first-run state with zero sample clutter. |
| **Planning & Time Blocking (`Plan` — `OD-09`)** | Create Goal -> Project -> Task -> TimeBlock (`EST 30m`); finish (`ACTUAL 45m`); tap *Missed Block Recovery* to split/move tomorrow -> survives process death. | Overlapping blocks; `0m` / negative duration input; `23:55` cross-midnight block; switching `Day`/`Week`/`Horizon` without dropping edits. |
| **Universal Learning (`.clx`) & Video (`OD-04`, `OD-06`)** | Import valid `.clx`; watch/open external video URL; add clickable timestamp note; complete SM-2 recall & Feynman drill; re-import `.clx` `v1.1` -> user notes & SM-2 history preserved. | Zip-slip path traversal (`../../evil`); `150 MB` zip bomb; missing/404 video offline fallback (must keep offline study usable); duplicate `packageId` downgrade attempt. |
| **Competence & Integrity (`OD-08`)** | Completing passive reading caps stage at `Consumed (1)`; delayed retention requires elapsed `>= 14` days; Rest Day preserves weekly rhythm. | Repeated button tapping cannot advance beyond Stage 1; clock rollback backward does not forge delayed retention; coins/XP spam endpoints absent. |
| **Merged Vault (`Fieldbook`+`Life Atlas` — `OD-10`)** | Create Playbook, pin cue to `Today`, run step rehearsal, add Life Commitment renewal due date -> surfaces in `Plan -> Horizon` and survives v5->v6 migration. | Corrupt/legacy `fieldbook` link ID; empty tags; long multi-paragraph reflection under `2.0×` font scaling; locked `Journal` excluded from Global Search. |
| **Extension Platform (`OD-02`)** | Install template or AI-scaffolded `.cxext` extension; grant `storage.extension_kv`; interact on `Today` -> isolated state persists; broken extension quarantined without app crash. | Extension requesting `journal.read` or `network` rejected at manifest gate; infinite loop AST hits step budget (`2,000` ops) cleanly; `257`-node UI rejected. |
| **AI Gateway (`OD-03`)** | With zero key, user runs Offline Prompt Packager; with BYOK key, generates structured `.clx` cards -> invalid AI JSON fails gracefully to editable draft; `Cancel` stops in-flight call. | Prompt injection attempting mutation without user preview; Journal entry excluded unless explicit per-item opt-in; API key absent from logs & `.scb`. |
| **Voice Practice (`OD-11`)** | Tap Record -> grant `RECORD_AUDIO` -> record 15s -> view objective duration/pause/RMS metrics + replay A/B -> delete recording -> physical file removed from disk. | Deny mic permission permanently -> silent drill works; incoming audio focus loss saves valid file cleanly; `< 50 MB` storage aborts cleanly; `SpeechRecognizer` missing offline handled. |
| **Backup, Alarms & Sideload Safety (`OD-07`)** | Export password `.scb` -> corrupt a copy and attempt restore -> corrupt copy rejected cleanly; valid restore recovers exact state & reschedules enabled alarms. | Wrong password `.scb` must not wipe active DB; Direct Boot locked device fires alarm safely without exposing journal text; DB migration test from real exported Room `5.json` fixture! |

---

## 3. Mandatory Physical / Emulator Verification Gate (Before Any Release)

In Phase 3, no feature is marked `VERIFIED` unless the following pass on a real Android emulator / physical device (API 26 minimum + API 34/35/36 target):
1. **Clean Gradle & Lint:** `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, plus `:app:assembleRelease` R8 smoke build (verifying `@Serializable` `.clx`/`.cxext` reflection safety!).
2. **Real Process Death Verification:** Instrumentation test navigates into active edit/practice state, kills process (`am kill` / `ActivityScenario` recreation boundary), relaunches, and asserts Room/DataStore survival.
3. **Room Schema Migration Chain (`5 -> 6`):** `MigrationTestHelper` loading real `native/app/schemas/.../5.json` seeded with legacy `Fieldbook`, `Life Atlas`, `state_vault`, `companion_stores`, and `Alarms` rows.
4. **Accessibility & Edge-to-Edge Audit:** Visual/UI-automator inspection at `1.0×` and `2.0×` font scale, Dark + Light themes, TalkBack traversal on all 5 root tabs, and IME keyboard over forms (`Plan` modal / `Vault` editor).
5. **Security & Static Verification:** Automated check confirming `0` `WebView`, `0` `DexClassLoader`, `0` unredacted secrets in logs, and `backup_rules.xml` exclusion coverage.
