# AI File Ownership Map — BloomQuest / Cairn

Updated: 2026-12-03 (Time Blocking Redesign Slice 1 Hybrid Direction Verified Live — `163/163` Unit Tests, `lintDebug` `0` Errors, Debug APK `2ef632fb...`, `335/335` Web Tests)

---

## 1. Protected Application Roots (`PROTECTED` — Zero Cleanup Modifications)

| Path | Role | Owner / Authority |
|---|---|---|
| `src/` (incl. 7 alarm-locked files, `types/index.ts`, `services/storagePersistence.ts`, `config.ts`) + Web Batches 1–3 + Time Blocking Slice 1 (`TimeBlockingView.tsx`, `BetaTimeBlockAgenda.tsx`) | Reference Web PWA (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 23`; Slice 1 aligns tabs/labels only) | Web Maintainer / Alarm Lock |
| `native/` — Protected Core (`alarms/`, `data/`, `domain/Models.kt`, `domain/PinSecurityAndBackupEngine.kt`, `ui/components/PinLockScreen.kt`, `ui/screens/{SettingsScreen,SelfTestSection,AlarmHealthCheckSection,OemBatteryGuideDialog}.kt`, `widget/`, `importexport/`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`) | Protected Native Android core infrastructure & identity anchors | Native Android Maintainer / Alarm Lock |
| `native/` — Remodeling Batches 1–3 & Time Blocking Slice 1 (`TimeBlockLifecycleEngine.kt`, `TimeBlockLifecycleParityTest.kt`, `TimeBlocking{Modals,ReviewAndWeek,Screen}.kt`, `TodayNavigationEngine.kt`, `TodayAndNavigationParityTest.kt`, `FeynmanEngine.kt`, `FeynmanRecallSection.kt`, `FeynmanRecallParityTest.kt`) | Native Android Batches 1–3 + Slice 1 (`PARTIAL` — compiled, unit-tested, linted, Debug APK verified; device runtime `BLOCKED`) | Native Android Maintainer |
| `native/` — Batch 4 Mind Map (`domain/MindMapEngine.kt`, `ui/screens/MindMapSection.kt`, `MindMapParityTest.kt`, `GrowthHubBodyAndMindMap.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Native Android Batch 4 Mind Map (`PARTIAL` — compiled, unit-tested, linted, Debug APK verified; device runtime `BLOCKED`) | Native Android Maintainer |
| `native/` — Batch 5 Life Systems (`domain/LifeSystemEngine.kt`, `ui/screens/LifeSystemsSection.kt`, `LifeSystemsParityTest.kt`, `TodayScreen.kt`, `SanctuaryViewModel.kt`) | Native Android Batch 5 Life Systems (`PARTIAL` — compiled, unit-tested, linted, Debug APK verified; device runtime `BLOCKED`) | Native Android Maintainer |
| `native/` — Batch 6 Whole-App Polish (`MainActivity.kt`, `ui/components/{AppShellChrome,GlobalModals}.kt`, `ui/screens/{TimeBlockingScreen,InsightsScreen,UrgeSurfingScreen,GrowthHubBodyAndMindMap,GrowthScreen,ReflectScreen,RemindersScreen,TodayModals}.kt`, `WholeAppPolishContractTest.kt`) | Native Android Batch 6 Phone/Accessibility/Visual Polish (`PARTIAL` — compiled, unit-tested, linted, Debug APK verified; device runtime `BLOCKED`) | Native Android Maintainer |
| `native/app/build/outputs/apk/debug/app-debug.apk` (gitignored build output) | Verified Debug APK (`io.github.mobinis.cairn` v3.5.0 build `36`, `24,767,847` bytes, SHA-256 `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300`) | Time Blocking Slice 1 Build Artifact |
| `tests/` (`*.test.ts` x46 + `tests/audit/expensive-device-reality-audit.test.ts`) | Web unit/parity suites (`335` tests) & static device audit (`23` assertions) | Verification Suite |
| `.github/workflows/` (`web.yml`, `native.yml`, `build-apk.yml`) | CI definitions (`web.yml` runs `npm ci`, backed by `package-lock.json`; `build-apk.yml` disabled) | CI / Release Owner |
| `scripts/` (`verify-alarm-lock.mjs`, `build_native_signed_apk.sh`, `build_real_apk.sh`, `generate-icons.js`, `package_deliverables.py`) | Build & verification scripts | Build / Release Owner |
| `package.json`, `package-lock.json`, `tsconfig.json`, `vite.config.ts`, `server.js`, `index.html`, `metadata.json`, `.env.example`, `.gitignore` | Web manifests, canonical npm lockfile (`package-lock.json`), PWA build config, download server | Web Build & Server |
| `firebase.json`, `firebase-applet-config.json`, `firebase-blueprint.json`, `firestore.rules` | AI Studio Firebase Web config | Web Cloud Backup |
| `public/` PWA icons, standalone HTMLs, `public/downloads/` (`mirrors.json`, `README.txt`, active `v3.5.0` ZIPs + `.sha256`, Build-36 `.apk.sha256`), `public/assets/aistudio/**` | Active PWA runtime assets, reconciled download metadata (`OPEN-005`), AI Studio prompt attachments | Web Assets / User Attachments |
| `DECISIONS/` (`ADR-001`..`ADR-004`) & `TASKS/` (`BQ-001`..`BQ-024`) | Historical ADRs & milestone specs | Architectural History |
| `docs/sessions/*.md` (19 files) | Append-only chronological session logs (Nov 14 – Nov 27) | Historical Audit Trail |
| `THIRD_PARTY_NOTICES.md` | Legal notices incl. AOSP DeskClock (`Apache-2.0`) & Fossify Clock (`GPL-3.0`) | Release Compliance |

---

## 2. Canonical Documentation & Continuity Layer (Active Source of Truth)

| Path | Purpose |
|---|---|
| `AI_CORE_OPERATING_RULES.md` | **Mandatory #1 Permanent Operating Rules** |
| `docs/README.md` | Canonical documentation index |
| `docs/CURRENT_ARCHITECTURE.md`, `CURRENT_TESTING.md`, `CURRENT_ANDROID_RELEASE.md`, `CURRENT_ALARM_SAFETY.md`, `CURRENT_DATA_AND_MIGRATIONS.md`, `CURRENT_REPOSITORY_STRUCTURE.md`, `CURRENT_KNOWN_LIMITATIONS.md`, `CURRENT_NATIVE_PARITY_MAP.md` | Current technical & parity sources of truth |
| `docs/BRAND_CAIRN.md`, `docs/brand/cairn-mark.svg`, `docs/DESIGN_TOKENS.md`, `docs/research/RESEARCH_REGISTER.md` | Active brand, Ink & Ember token spec, and clinical science register |
| `docs/SELFTEST_SPEC.md`, `docs/PHONE_TEST_CHECKLIST.md`, `docs/PHONE_TEST_LIST.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/SESSION_HANDOFF_TEMPLATE.md` | Active self-test & physical-device QA checklists |
| `docs/TIME_BLOCKING_INSPECTION.md` | Time Blocking Redesign inspection (`Q1–Q10`) & `NO_MIGRATION_REQUIRED` scope verification for Slice 1 |
| `docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` | Batch 8 Decision Gates `Q1–Q10` & `OPEN-008` (`NEEDS_DECISION`) Compatibility & Migration Proposal (`DEFERRED`) |
| `AI_CORE_OPERATING_RULES.md`, `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_PROTECTED_BOUNDARIES.md`, `AI_FILE_OWNERSHIP_MAP.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_CLEANUP_START_STATE.md`, `AI_CLEANUP_INVENTORY.md`, `AI_CLEANUP_FINAL_REPORT.md`, `AI_SESSION_LOGS/` | Cross-session AI continuity & mandatory Rule 14 journal system |

---

## 3. Frozen Legacy & Local-Only Sensitive Paths

| Path | Description | Policy / Status |
|---|---|---|
| `.local-signing/` (`cairn-release.keystore`, `.env.release-signing`) | Permanent PKCS12 release keystore & local env credentials (`OPEN-001` Option B) | **LOCAL-ONLY (`NEVER` in Git, gitignored). Currently `ABSENT` in `/app/applet` — must NOT be regenerated silently.** |
| `app/` (skeleton + web runtime assets + local-only `app/google-services.json`) | Legacy Kotlin/Compose `WebViewAssetLoader` shell (`com.aistudio.selfcarehero.kzpvqw`, `v2.5.0`) | Skeleton preserved (`OPEN-002`) |
| `android/` (`51 MB`) | Legacy Capacitor 8.6 Java wrapper (`com.bloomquest.app`, `v3.4.0`, disabled in `build-apk.yml`) | Frozen legacy (`OPEN-003`) |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew*`, `gradle/`, `capacitor.config.ts` | Legacy root Gradle & Capacitor configuration | Frozen legacy (`OPEN-003`) |
| `tmp/build_real_apk.sh` | Tiny (`343 B`) disabled guard stub | Prevents old packaging command from running |

---

## 4. Historical Archive (`docs/archive/` — 56 Files Preserved Byte-Identical)

- `docs/archive/INDEX.md`, `root-docs/` (29), `docs-legacy/` (9), `v5_specs/` (3), `prompts/` (2), `screenshots/` (6), `release-checksums/` (7).
