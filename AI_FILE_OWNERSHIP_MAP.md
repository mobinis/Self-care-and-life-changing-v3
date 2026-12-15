# AI File Ownership Map — BloomQuest / Cairn

Updated: 2026-12-05 (Batch 8 Plugin Platform, Visual Drag-and-Drop Builder & Time Blocking Parity: Web Preview + Shared Contract Fixtures `COMPLETE` & Live Verified (`348/348` tests, `0` TS errors, Vite build PASS, `7/7` alarm-lock, `23/23` reality audit, Chromium QA PASS); Native Kotlin sources implemented on disk (`PARTIAL`) while Native Compile / Gradle Tests / Lint / APK / Device QA **`BLOCKED`** in container)

---

## 1. Protected Application Roots (`PROTECTED` — Zero Cleanup Modifications)

| Path | Role | Owner / Authority |
|---|---|---|
| `src/` (incl. 7 alarm-locked files, `types/index.ts`, `data/seedData.ts`, `services/storagePersistence.ts`, `config.ts`) + Batch 8 Time Blocking Web Parity (`timeBlockTimerEngine.ts`, `timeBlockLifecycle.ts`, `timeBlockingEngine.ts`, `timeBlockingAnalytics.ts`, `betaViewModels.ts`, `TimeBlockingWaveAndDial.tsx`, `FocusSessionModal.tsx`, `BetaTimeBlockAgenda.tsx`, `TimeBlockingReviewAndWeek.tsx`, `TimeBlockEditSheet.tsx`, `TimeBlockingView.tsx`) + Batch 8 Plugin Platform & Visual Builder (`src/plugins/*`, `src/components/plugins/*`, routing/slot wiring in `AppContext.tsx`, `todayNavigation.ts`, `App.tsx`, `TodayScreen.tsx`, `ActionSheet.tsx`, `SettingsScreen.tsx`) | Reference Web PWA (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`; `COMPLETE` & live verified) | Web Maintainer / Alarm Lock |
| `native/` — Protected Core (`alarms/`, `data/`, `SettingsDataStore.kt`, `PinLockScreen.kt`, `ui/screens/{SelfTestSection,AlarmHealthCheckSection,OemBatteryGuideDialog}.kt`, `widget/`, `importexport/`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`) | Protected Native Android core infrastructure & identity anchors (Room `v4`, alarms, PIN, manifest untouched across Batch 8) | Native Android Maintainer / Alarm Lock |
| `native/` — Time Blocking + Plugin Platform Parity + `state_vault` `v25` (`Models.kt`, `PinSecurityAndBackupEngine.kt`, `PinSecurityBackupMigrationTest.kt`, `FocusSessionEngine.kt`, `TimeBlockLifecycleEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingAnalytics.kt`, `TodayNavigationEngine.kt`, `plugins/PluginSchemaAndProfile.kt`, `SanctuaryViewModel.kt`, `MainActivity.kt`, `GlobalModals.kt`, `TimeBlocking{WaveAndDial,Modals,ReviewAndWeek,Screen}.kt`, `PluginsScreens.kt`, `TodayScreen.kt`, `SettingsScreen.kt`, `TimeBlockLifecycleParityTest.kt`, `TimeBlockTimerAndWaveParityTest.kt`, `PluginPlatformContractTest.kt`, `assets/sample_plugins/daily-calm-checkin.bloomplugin`) | Native Android Batches 1–8 implementation on disk (`PARTIAL` — Kotlin compile, Gradle unit tests, Android Lint, APK & device runtime **`BLOCKED`** in container) | Native Android Maintainer |
| `native/` — Batch 4 Mind Map (`domain/MindMapEngine.kt`, `ui/screens/MindMapSection.kt`, `MindMapParityTest.kt`, `GrowthHubBodyAndMindMap.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Native Android Batch 4 Mind Map (`PARTIAL` — compile & device runtime `BLOCKED` in container) | Native Android Maintainer |
| `native/` — Batch 5 Life Systems (`domain/LifeSystemEngine.kt`, `ui/screens/LifeSystemsSection.kt`, `LifeSystemsParityTest.kt`, `TodayScreen.kt`, `SanctuaryViewModel.kt`) | Native Android Batch 5 Life Systems (`PARTIAL` — compile & device runtime `BLOCKED` in container) | Native Android Maintainer |
| `native/` — Batch 6 Whole-App Polish (`MainActivity.kt`, `ui/components/{AppShellChrome,GlobalModals}.kt`, `ui/screens/{TimeBlockingScreen,InsightsScreen,UrgeSurfingScreen,GrowthHubBodyAndMindMap,GrowthScreen,ReflectScreen,RemindersScreen,TodayModals}.kt`, `WholeAppPolishContractTest.kt`) | Native Android Batch 6 Phone/Accessibility/Visual Polish (`PARTIAL` — compile & device runtime `BLOCKED` in container) | Native Android Maintainer |
| `native/app/build/outputs/apk/debug/app-debug.apk` (gitignored, not present in container) | Debug APK target (`BLOCKED` in container — missing JDK 17 / Android SDK 36 / Gradle) | Build Artifact (`BLOCKED`) |
| `tests/` (`*.test.ts` x47 incl. `pluginPlatformParity.test.ts` & `timeBlockTimerAndWaveParity.test.ts` + `fixtures/{plugin-contract-v1.json,timeblocking-contract-v25.json}` + `tests/audit/expensive-device-reality-audit.test.ts`) + `samples/plugins/` | Web/contract unit & parity suites (`348` tests PASS) + static device audit (`23` PASS) + canonical `.bloomplugin` sample artifacts | Verification Suite |
| `.github/workflows/` (`native.yml`, `web.yml`) | Active CI definitions (`native.yml` builds/tests/lints/verifies `native/` APK & publishes direct APK; `web.yml` runs `bun install --frozen-lockfile`, `verify:alarm-lock`, `npm test`, `lint`, `build`; obsolete `build-apk.yml` removed) | CI / Release Owner |
| `scripts/` (`verify-alarm-lock.mjs`, `build_native_signed_apk.sh`, `generate-icons.js`, `package_deliverables.py`) | Build & verification scripts | Build / Release Owner |
| `package.json`, `package-lock.json`, `bun.lock`, `tsconfig.json`, `vite.config.ts`, `server.js`, `index.html`, `metadata.json`, `.env.example`, `.gitignore` | Web manifests, lockfiles, PWA build config, download & gateway server | Web Build & Server |
| `firebase.json`, `firebase-applet-config.json`, `firebase-blueprint.json`, `firestore.rules` | AI Studio Firebase Web config | Web Cloud Backup |
| `public/` (`public/downloads/`, `public/assets/sample_plugins/`, `public/assets/aistudio/**`) | Active PWA runtime assets, sample `.bloomplugin`, reconciled downloads (legacy stale archives purged), AI Studio attachments | Web Assets / User Attachments |
| `DECISIONS/` (`ADR-001`..`ADR-004`) & `TASKS/` (`BQ-001`..`BQ-024`) | Historical ADRs & milestone specs | Architectural History |
| `docs/sessions/*.md` (19 files) | Append-only chronological session logs | Historical Audit Trail |
| `THIRD_PARTY_NOTICES.md` | Legal notices incl. AOSP DeskClock (`Apache-2.0`) & Fossify Clock (`GPL-3.0`) | Release Compliance |

---

## 2. Canonical Documentation & Continuity Layer (Active Source of Truth)

| Path | Purpose |
|---|---|
| `AI_CORE_OPERATING_RULES.md` | **Mandatory #1 Permanent Operating Rules + Section 15 GitHub APK Build & CI Playbook** |
| `docs/README.md` | Canonical documentation index |
| `docs/CURRENT_ARCHITECTURE.md`, `CURRENT_TESTING.md`, `CURRENT_ANDROID_RELEASE.md`, `CURRENT_ALARM_SAFETY.md`, `CURRENT_DATA_AND_MIGRATIONS.md`, `CURRENT_REPOSITORY_STRUCTURE.md`, `CURRENT_KNOWN_LIMITATIONS.md`, `CURRENT_NATIVE_PARITY_MAP.md`, `COHESION_PROGRESS.md`, `SESSION_HANDOFF.md` | Current technical, parity, and reconciled working ledgers |
| `docs/BRAND_CAIRN.md`, `docs/brand/cairn-mark.svg`, `docs/DESIGN_TOKENS.md`, `docs/research/RESEARCH_REGISTER.md` | Active brand, Ink & Ember token spec, and clinical science register |
| `docs/SELFTEST_SPEC.md`, `docs/PHONE_TEST_CHECKLIST.md`, `docs/PHONE_TEST_LIST.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/SESSION_HANDOFF_TEMPLATE.md` | Active self-test & physical-device QA checklists |
| `docs/TIME_BLOCKING_INSPECTION.md` | Time Blocking Redesign inspection (`Q1–Q10`) & `NO_MIGRATION_REQUIRED` scope verification for Slice 1 |
| `docs/TIME_BLOCKING_SLICE2_MIGRATION_PROPOSAL.md` | **Slice 2 Past-Time Logging Data & Migration Specification (`DEC-020` / Option A `APPROVED & Implemented`)** |
| `docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` | Batch 8 Decision Gates `Q1–Q10` & `OPEN-008` Compatibility Proposal |
| `docs/BATCH8_IMPLEMENTATION_RECORD.md` | Batch 8 file inventory, checksums, and verification record |
| `AI_CORE_OPERATING_RULES.md`, `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_PROTECTED_BOUNDARIES.md`, `AI_FILE_OWNERSHIP_MAP.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_CLEANUP_START_STATE.md`, `AI_CLEANUP_INVENTORY.md`, `AI_CLEANUP_FINAL_REPORT.md`, `AI_SESSION_LOGS/` | Cross-session AI continuity & mandatory Rule 14 journal system |

---

## 3. Frozen Legacy & Local-Only Sensitive Paths

| Path | Description | Policy / Status |
|---|---|---|
| `.local-signing/` (`cairn-release.keystore`, `.env.release-signing`) | Permanent PKCS12 release keystore & local env credentials (`OPEN-001` Option B) | **LOCAL-ONLY (`NEVER` in Git, gitignored).** Release CI uses GitHub Secrets when configured. |
| `app/` (`6.4 MB` minimal audit contract root + local-only `app/google-services.json`) | Legacy Kotlin skeleton kept ONLY for `tests/audit/expensive-device-reality-audit.test.ts` (41 MB dead duplicate assets removed `2026-12-15`) | Kept minimal (`CONFIRMED`) |
| `android/`, `capacitor.config.ts`, `.github/workflows/build-apk.yml`, root `dev-dist/`, root screenshots | Obsolete Capacitor wrapper, disabled workflow, and stray build/screenshot artifacts | **Permanently removed (`2026-12-15`)** |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew*`, `gradle/` | Legacy root Gradle files referencing `:app` | Kept minimal (`package_deliverables.py` parity) |

---

## 4. Historical Archive (`docs/archive/` — 56 Files Preserved Byte-Identical)

- `docs/archive/INDEX.md`, `root-docs/` (29), `docs-legacy/` (9), `v5_specs/` (3), `prompts/` (2), `screenshots/` (6), `release-checksums/` (7).
