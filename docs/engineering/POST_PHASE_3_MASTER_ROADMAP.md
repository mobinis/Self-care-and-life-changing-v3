# Cairn — Authoritative Post-Phase-3 Master Roadmap & Product Excellence Programme

**Document Role:** Single canonical execution roadmap superseding outdated execution instructions while **preserving all historical records intact**.  
**Last Updated:** 2026-12-22  
**Machine-Readable Companion:** [`POST_PHASE_3_TASK_REGISTRY.json`](POST_PHASE_3_TASK_REGISTRY.json)  
**Starting Green Baseline Commit (`main`):** `3f57e83b3e7c6a4e90685df3c1aacdded609ab93` (`2026-12-22T05:25:17Z`)  
**Verified Green CI Runs at Checkpoint:**
- `Repository Checks` (`50980784874`): **`success`**
- `Deploy GitHub Pages` (`50980784837`): **`success`** (`https://mobinis.github.io/Self-care-and-life-changing-v3/`, `HTTP/2 200`)
- `Cairn Android Emulator QA Lab` (`50980784781`): **`success` — 9/9 jobs passed** (`Android Static QA & JVM Verification`, `Build App Debug APK`, `Static QA & Web Companion Verification`, `Build Instrumentation Test APK`, `Android Compatibility Matrix (API 34)`, `Emulator Instrumentation Tests (API 35)`, `Android Compatibility Matrix (API 26)`, `Emulator App Exploration & Chaos (API 35)`, `Final Honest Quality Gate`)

---

## 1. Baseline Delta & Synchronization Reconciliation

Comparing the previous audit state (`5f278f4f1f`) against the live green baseline (`3f57e83b3e`):
- **All 16 synchronized files verified on `3f57e83b3e`:** `PinLockScreen.kt`, `SettingsScreen.kt`, `AuditRootFixRegressionTest.kt`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`, `docs/site/{index.html,styles.css,app.js}`, `README.md`, and 8 engineering/governance/quality docs.
- **PIN Lock (`#74`):** Confirmed **`CLEAN`** on `3f57e83b3e` (CI `50980784781`, API 35 `CLEAN` comment at `2026-12-22T05:37:38Z`; API 34 & API 26 jobs passed).
- **Chaos Exploration (`#101`):** Confirmed **`CLEAN`** (`50971666463` & `50980784781`).
- **Stale Open GitHub Issues (`#63`–`#102`):** `40` `cairn-auto-qa` issues remain `state=open` on GitHub because `sync-bugs-to-github-issues.js` posts `CLEAN` comments without auto-closing issues. **Do not reopen resolved defects based on stale issue state**; track hygiene separately (`P3-QA-01`).
- **Sandbox Limitation:** `.git` directory is absent in this container; `JAVA_HOME`, JDK 17, `ANDROID_HOME`, `adb`, `emulator`, and `/dev/kvm` are absent. Local verification runs static/syntax/policy/inventory/Bun/Vite/Playwright checks; Kotlin compilation and emulator runs execute in GitHub Actions CI after owner push.

---

## 2. Historical Reconciliation & Superseded Instructions

| Historical Source | Preserved Value | Superseded Instruction / Contradiction | Authoritative Resolution |
|---|---|---|---|
| `docs/redesign/*` (Pre-Phase-0) | Feature preservation matrix (`12` routes, `14` hubs, contracts) & warm visual intent | Locked keeping all legacy plugins/MCP/OAuth stacks unchanged | **Superseded** by `OD-02`/`OD-03` (`docs/governance/DECISION_REGISTER.md`); kept read-only for history. |
| `docs/product/PHASE_1_*.md` & `PHASE_2_*.md` | User outcomes, non-clinical ethics, `OD-01`–`OD-11` approvals | Phase 2 provisional 4-tab draft (`Today / Learn / Journal / Progress`) | **Superseded** by Phase 2.5 5-tab target architecture (`AD-01`) **only after explicit owner authorization** for shell migration. |
| `docs/governance/CURRENT_PROJECT_STATE.md` (2026-12-21) | Architecture snapshot, dual-truth Room v5 evidence, LOC facts | Stated *"Phase 3 Implementation NOT AUTHORIZED"* and `P3-GATE-02 FAIL` | **Hold lifted** by owner directive on 2026-12-22; `P3-GATE-02` is now **`PASS` on `3f57e83b3e`**. Historical snapshot preserved. |
| `docs/quality/UNVERIFIED_FEATURES.md` | 28-feature test-coverage taxonomy | Still marked `P-02`, `N-BUG-22`, `#74` broken/blocked | **Updated context:** `P-02`, `N-BUG-22`, and `#74` pass in CI `50980784781`; real-device, Reboot/Doze, `BiometricPrompt`, TalkBack ATF, and Release signing remain **unverified** (missing evidence, not proven defects). |
| **Owner Directive (2026-12-22)** | **Keep ALL existing features & user data**; warm cream/peach/butter-yellow × comfortable charcoal dark × Modern Glass OS × Minimal Premium; **no** destructive DB changes, major redesigns, or production APKs without explicit approval | Any aggressive deletion/merge proposal in older specs (`OD-02`, `OD-03`, `OD-08`, `OD-10`) that removes user-visible capability | **Binding Constraint:** Refactor internals only via feature-parity preservation and explicit owner gates. Never delete, hide, or downgrade an existing workflow. |

---

## 3. Complete Feature-Preservation Inventory (Codebase Verified)

All existing capabilities remain **PRESERVE** (zero deletions/downgrades permitted without explicit owner authorization):
1. **Shell & Navigation (`12` `SanctuaryRoute`s):** `today`, `timeblocking`, `growth`, `insights`, `reflect`, `urge`, `reminders`, `settings`, `ai_hub`, `plugins`, `plugin_editor`, `plugin_detail` + 4 App Shortcuts + `cairn://` / `plugin://` links.
2. **Time Blocking (Core Priority):** Chronological timeline default, `Square24HourDayGrid` (`24h Grid` toggle), exact AM/PM & overnight entry, planned vs. actual tracking, consecutive sub-blocks, mandatory check-in, actual minutes, notes, reminders/hard alarms, Journal linkage, unplanned logs, split range, day shutdown, circadian bands, and Almanac (`TODAY / WEEK / MONTH / INBOX / REVIEW`).
3. **Reminders, Alarms & Direct Boot:** Normal reminders + high-priority hard alarms (`HardAlarmActivity`, `AlarmRingingService`, `AlarmKlaxonPlayer`, `BootReceiver`, `DeviceProtectedAlarmStore`, `AlarmWatchdogWorker`, `NudgeAlarmWorker`, `OemBatteryGuideDialog`), snooze, quiet hours, permission diagnostics, reboot recovery, and safe fallbacks.
4. **Tasks, Notes, Journal & PKM:** Archiving, timestamps, tags, due dates, time limits, linked entries, task↔goal conversion, `ReflectScreen`, `JournalHubEngine`, `UrgeSurfingScreen`, `Fieldbook` (`8.8k` LOC), `Life Atlas` (`3.6k` LOC, 12 realms).
5. **Goals, Growth & 14 `GrowthHub`s:** `domains`, `systems`, `things_learned`, `roadmap` (nested prerequisites/subskills/schedules/tags/notes), `mindmap` (Outline + Hierarchy + Constellation), `body` (workouts, sets, timers, nutrition/fuel), `studio` (Becoming Studio), `lab` (Progression Lab), `recall` (Feynman + SM-2), `library` (reading/books/videos/courses), `exploration` (*Things I Want To Do* — distinct from tasks/learning), `compounding`, `virtues`, and `life_atlas`.
6. **Analytics & Low-Energy Mode:** Screen-time categories, useful activities, heatmaps, multi-axis radar, weekly/monthly reviews, Low-Energy / MVD mode, Breath Pacer, Pocket Wins, Thought Reframe, Quick Actions Speed Dial (`+`), Home Screen Widget (`SelfCareHeroWidgetProvider`).
7. **Security, Privacy, Backup & Extensibility:** Android Keystore AES-256-GCM vault, PBKDF2 PIN lock (`LEGACY_SALT` kept for v1 compat), BiometricPrompt, `.scb` encrypted backup + `.json` export/import (`BackupSafManager`, `AtomicFile`), `allowBackup="false"`, `usesCleartextTraffic="false"`, Plugins/Studio v3, AI Hub (BYOK/local/offline handoff/redaction), and React/Vite Web Companion (`src/`, `64/64` engine tests).

---

## 4. Strict Evidence Classification (Do Not Conflate Categories)

### A. Confirmed Defects (Evidence in Live Source)
- **`N-BUG-40` (Fixing in Batch 1 — `P3-BATCH-01`):** **11 empty `catch (_: Exception) { }` blocks** across `AlarmKlaxonPlayer.kt` (`7`), `AlarmRingingService.kt` (`1`), `BootReceiver.kt` (`2`), and `SelfCareHeroWidgetProvider.kt` (`1`) silently hide alarm audio, emergency fallback, vibration, WakeLock release, boot reschedule, and widget failures.
- **`CONTENT-SAMPLE-VIDEO-01` (Needs Owner Approval — `P3-CONTENT-01`):** **All 7** seeded Library videos in `PinSecurityAndBackupEngine.kt:970-978` point to Google's cartoon sample bucket (`BigBuckBunny.mp4`, `ForBiggerBlazes.mp4`, `ElephantsDream.mp4`, `TearsOfSteel.mp4`) while presenting titles on Active Listening, Breathwork, Boundaries, Conflict, Presence, Friendship, and Yale RULER.
- **`P3-QA-01` (Confirmed QA Hygiene Defect):** `40` `cairn-auto-qa` GitHub issues (`#63`–`#102`) stay `open` even after `CLEAN` comments post (`#74`, `#101`).

### B. Suspected Risks Requiring Investigation (Not Proven Broken)
- **`R-DUAL-TRUTH` (`TD-01`):** Room v5 dual-writes `state_vault.fullStateJson` alongside 12 mirrored tables (`SanctuaryRepository.kt`); divergence on long-lived real devices has not been measured yet.
- **`R-CATCH-NONALARM`:** Audit remaining non-empty silent `runCatching { }` sites across `alarms/` and `data/` that drop error telemetry silently.
- **`R-FIRST-LAST`:** Prior audit flagged `111` `.first()`/`.last()` sites in legacy code; verify each dynamic collection call site for `NoSuchElementException` safety (`EL-002`).
- **`R-PIN-TIMING`:** Even though `#74` passed `3f57e83b3e`, track intermittent recreate/PBKDF2 race across future runs using the new `entryTrace`/`vm` logs without loosening assertions.
- **`R-DEP-NODE20` (`BUILD-ACT-NODE20-01`):** GitHub Actions deprecation warnings on selected Node 20 action tags; verify upstream Node 24 releases before upgrading.
- **`R-LEGACY-BRAND` (`BRAND-02`):** `metadata.json` `"name": "BloomQuest"` retained per platform rule; GitHub repo About description (`"Google gemini "`), homepage URL, and missing `LICENSE` require owner update.

### C. Missing Verification Evidence (NOT Proof of Defects)
- Real-device **`LOCKED_BOOT_COMPLETED` Direct Boot reboot** & OEM Doze/battery-killer immunity (One UI / MIUI / ColorOS / Pixel).
- Hardware **`BiometricPrompt`** enrollment/cancel/lockout/fallback flows.
- Real **`DocumentsUI` SAF picker** export/restore round-trip & custom icon picker on Android 12–16.
- Real-device **Compose Accessibility Test Framework (API 34+)** & TalkBack traversal (`Robolectric ATF` is inconclusive).
- **Signed Release APK** (`:app:assembleRelease`, R8 shrinking/keep rules, `verifyReleaseSigning`, `apksigner`) — requires owner `RELEASE_KEYSTORE_*` secrets & explicit authorization.
- **Real golden Room v5 `.scb`/DB snapshot** from owner device for `MigrationTestHelper` stress testing (`P3-GATE-04`).
- **Long-session endurance** (battery, memory leaks, 10,000+ events, 2+ years of TimeBlocks/Journal entries) & **Web Companion Playwright CI lane**.

### D. Reliability & Performance Improvements
- **Batch 1 (`P3-BATCH-01`):** Eliminate 11 silent catches + add sanitized `EVENT_ERROR` logs + static policy Rule #8 + JVM regression test.
- **Batch 2 (`P3-TB-01`):** Time-Blocking planned-vs-actual boundary audit (midnight rollover, DST spring-forward/fall-back, consecutive sub-blocks, rapid check-in/note/Journal link recovery, alarm resync on split/edit/delete).
- **Batch 3 (`P3-DATA-01`):** Long-lived backup/restore integrity harness (corrupt ZIP, truncated `.scb`, wrong passphrase, version skew, pre-import restore point rollback, dual-truth drift detector *without* altering Room `5.json`).
- **Batch 4 (`P3-PERF-01`):** Startup StrictMode zero-disk verification in CI, large-dataset rendering benchmark (365 days of blocks/habits/journals), `LazyColumn` key stability & bitmap/avatar memory caps, WorkManager/WakeLock battery audit.

### E. Whole-Product UX & Accessibility Improvements (Warm Cream · Peach · Butter Yellow · Charcoal Dark · Glass OS)
- **Batch 5 (`P3-UX-01`):** Design-token coherence audit across `ui/theme/` (`Color.kt`, `Type.kt`, `Theme.kt`, `ThemePresets.kt`) ensuring cohesive warm cream/peach/butter-yellow light mode, restful charcoal dark mode, subtle glass surfaces without neon/excess gradients/walls of stats, consistent spacing/typography, and WCAG AA contrast.
- **Batch 6 (`P3-A11Y-01`):** Whole-app accessibility pass (`48dp` minimum touch targets, TalkBack labels/order, `2.0×` font-scale layout integrity, reduced-motion compliance, IME padding, focus navigation, clear permission/error recovery copy for alarms/backups/lock).
- **Batch 7 (`P3-UX-FLOW-01`):** Calm journey polish across first launch/onboarding, Today (3-second clarity), Time Blocking, Learning Roadmap, *Things I Want To Do*, Workouts/Fuel, Reflect/Journal, Reminders health check, Settings, and Backup/Restore — keeping 100% of features accessible one deliberate layer deeper.

### F. Capability Upgrades (Owner Sign-Off Required Before Starting)
- **`P3-CONTENT-01`:** Replace the 7 sample cartoon MP4 URLs with honest curated links or offline study guides (`OD-04`).
- **`P3-ARCH-01`:** Modularize giant screens (`GrowthScreen.kt`, `TodayScreen.kt`, `SanctuaryViewModel.kt`) & decouple `Theme.kt` from `plugins/` (`P3-GATE-05`) with zero behavior loss.
- **`P3-AI-01` / `P3-EXT-01` / `P3-VOICE-01`:** Scoped AI Gateway hardening (`OD-03`), Declarative Extension authoring upgrades (`OD-02`), and optional local-first Voice Practice (`OD-11`, `TD-05` spike first).

### G. Optional Future Ideas (Deferred)
- Encrypted multi-device sync protocol (conflict-free CRDT/snapshot merge).
- Stateless Web Companion authoring studio for `.clx`/`.cxext` packs (`TD-07`).
- Visual screenshot goldens for `Square24HourDayGrid` and `MindMapSection`.

---

## 5. Blind Spots & Challenge Review (What Prior Plans Missed)

1. **DST & Timezone Jump Integrity:** Prior Time-Blocking and alarm tests covered static clocks and `00:00` clamping, not spring-forward/fall-back DST hours, airplane-mode travel timezone shifts, or device wall-clock rollback.
2. **Stale Open Issue Flood (`#63`–`#102`):** Leaving 40 resolved auto-QA issues open hides genuine new regressions from humans scanning GitHub.
3. **Sample Media Dishonesty:** Prior docs focused on 2 `BigBuckBunny.mp4` rows, missing that **all 7** seeded videos point to unrelated cartoon sample MP4s.
4. **Silent Failure Swallowing in Critical Alarm Code:** Static policy rules #1–#7 checked colors, secrets, `!!`, timestamps, and test skips—never empty `catch` blocks in `alarms/` or `widget/`!
5. **Dual-Truth Drift Measurement Before Migration:** Before proposing any Room v5→v6 cutover (`TD-01`), Cairn needs a **read-only drift detector** comparing `state_vault` vs. mirrored tables in diagnostics so real divergence is measured safely before touching schema.
6. **Multi-Year Storage & UI Scaling:** Tests verify dozens of records, not 2–5 years (~5,000+ Journal entries, ~15,000 TimeBlocks, hundreds of backup exports).
7. **Owner Approval Discipline & Anti-Loop Rule:** Every architectural/schema/feature-altering change pauses for owner sign-off; any repeated failure stops after root-cause diagnosis instead of entering an endless repair loop.

---

## 6. Programme Phases, Release Engineering & Stop Gates

| Stage | Tasks | Entry Prerequisite | Requires Owner Approval? |
|---|---|---|---|
| **Batch 1 (`IN_PROGRESS` — Now)** | `P3-BATCH-01` (11 empty catches + static Rule #8 + JVM test + `EL-024`) | Green baseline `3f57e83b3e` | **No** (strictly behavior-preserving) |
| **Batch 2** | `P3-QA-01` (stale issue auto-close design/hygiene) + `P3-TB-01` (Time-Blocking DST/sub-block/actuals/alarm-link audit & tests) | Batch 1 CI green | **No** (additive fixes & tests) |
| **Batch 3** | `P3-DATA-01` (backup/restore fuzz, dual-truth *read-only* drift detector, `.first()`/`.last()` guard sweep) | Batch 2 green | **No** (Room `5.json` untouched) |
| **Batch 4** | `P3-PERF-01` (large-dataset scaling, StrictMode CI assertion, memory/battery audit) | Batch 3 green | **No** |
| **Batch 5–6** | `P3-UX-01` (warm cream/peach/butter-yellow token coherence) + `P3-A11Y-01` (`48dp`, TalkBack, `2.0×` font, IME, error copy) | Batch 4 green | **Yes** before broad visual changes |
| **Batch 7+** | `P3-CONTENT-01` (7 video seeds), `P3-ARCH-01` (Theme decouple / modularization / Room v6 spike), `P3-VOICE-01` | Explicit owner review | **YES (Mandatory Gate)** |
| **Release Readiness (`P3-REL-01`)** | Real-device matrix (Android 8/12/14/15/16, Samsung/Pixel/Xiaomi), signed Release APK (`RELEASE_KEYSTORE_*`), R8 runtime smoke, rollback drill, runbook | All required evidence collected | **YES (Explicit Authorization Required)** |

### Mandatory Pause / Approval Triggers
Pause immediately before: (1) any change risking existing user data or Room schema `5.json`, (2) major architecture/navigation migrations or deleting/merging modules, (3) replacing/removing user-visible content (including the 7 seeded video entries), (4) any irreversible action or GitHub issue bulk-close, or (5) building/distributing any production/release APK.

---

## 7. Real-Device Android Matrix & Operational Readiness Targets

- **Target Hardware Classes:** API 26 (Android 8 baseline), API 31/32 (Samsung Galaxy M31s / One UI `360×800 dp` primary owner class), API 34 (Android 14 foreground-service/FSI tightening), API 35/36 (Pixel / latest edge-to-edge & mic rules), plus 1 aggressive OEM battery killer (Xiaomi/MIUI or Oppo/ColorOS).
- **Mandatory Real-Device Checks:** Reboot under lock (`LOCKED_BOOT_COMPLETED`), exact alarm under Doze, audio focus interruption (incoming call), Bluetooth/headset routing, `BiometricPrompt` cancel/fail/PIN fallback, SAF export/import across DocumentsUI, `2.0×` font scale + TalkBack ATF, 48-hour battery drain (`dumpsys batterystats`).
- **Release & Operations:** Reproducible Gradle build with pinned versions, fail-closed `verifyReleaseSigning`, `apksigner` cert fingerprint continuity check, pre-upgrade `.scb` backup prompt, documented rollback/downgrade notice (Room non-destructive guarantee), privacy-clean `LocalCrashReporter` (zero secrets/PII).
