# AI File Ownership Map — BloomQuest / Cairn

Updated: 2026-12-02 (Post-Native Android Feynman Recall Recovery & Parity Completion)

---

## 1. Protected Application Roots (`PROTECTED` — Zero Cleanup Modifications)

| Path | Role | Owner / Authority |
|---|---|---|
| `src/` (incl. 7 alarm-locked files, `types/index.ts`, `services/storagePersistence.ts`, `config.ts`) + Batch 1 Time Blocking (`src/utils/timeBlockLifecycle.ts`, `src/components/timeblocking/{TimeBlockEditSheet,BetaTimeBlockAgenda,TimeBlockingView}.tsx`) + Batch 2 Today & Navigation (`src/utils/todayNavigation.ts`, `src/App.tsx`, `src/components/{HeaderBar,BottomNav,ActionSheet}.tsx`, `src/screens/TodayScreen.tsx`) + Batch 3 Feynman Recall (`src/utils/feynmanEngine.ts`, `src/context/AppContext.tsx` `recordRecallAttempt`, `src/components/recall/BetaFeynmanLoop.tsx`, `src/screens/LearnScreen.tsx`) | Maintained Web PWA (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 23`) | Web Maintainer / Alarm Lock |
| `native/` (incl. protected `alarms/`, `data/`, `widget/`, `importexport/`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`, plus Native Time Blocking `domain/TimeBlockLifecycleEngine.kt`, `TimeBlockLifecycleParityTest.kt`, `SanctuaryViewModel.kt`, `TimeBlocking{Modals,ReviewAndWeek,Screen}.kt`, Native Today/Nav `domain/TodayNavigationEngine.kt`, `TodayAndNavigationParityTest.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayScreen.kt`, and Native Feynman Recall `domain/FeynmanEngine.kt`, `FeynmanRecallParityTest.kt`, `ui/screens/FeynmanRecallSection.kt`, `GrowthScreen.kt`) | Official Native Android App (`io.github.mobinis.cairn`, `versionCode = 36`, `versionName = "3.5.0"`) | Native Android Maintainer |
| `tests/` (`*.test.ts` x46 incl. `tests/timeblocking-remodel-batch1.test.ts`, `tests/today-nav-remodel-batch2.test.ts`, `tests/feynman-recall-remodel-batch3.test.ts`, `tests/audit/expensive-device-reality-audit.test.ts`) | Web unit/parity suites (`334` tests) & static device audit (`23` assertions) | Verification Suite |
| `.github/workflows/` (`web.yml`, `native.yml`, `build-apk.yml`) | CI definitions (`web.yml` runs `npm ci`, backed by `package-lock.json`; `build-apk.yml` disabled) | CI / Release Owner |
| `scripts/` (`verify-alarm-lock.mjs`, `build_native_signed_apk.sh`, `build_real_apk.sh`, `generate-icons.js`, `package_deliverables.py`) | Build & verification scripts (`package_deliverables.py` stopped writing to `app/`; `build_native_signed_apk.sh` enforces `.local-signing/` without auto-regeneration) | Build / Release Owner |
| `package.json`, `package-lock.json`, `tsconfig.json`, `vite.config.ts`, `server.js`, `index.html`, `metadata.json`, `.env.example`, `.gitignore` | Web manifests, canonical npm lockfile (`package-lock.json`), PWA build config, download server, gitignore (incl. `.local-signing/`) | Web Build & Server |
| `firebase.json`, `firebase-applet-config.json`, `firebase-blueprint.json`, `firestore.rules` | AI Studio Firebase Web config imported by `src/services/googleDriveService.ts:11` | Web Cloud Backup |
| `public/` PWA icons, standalone HTMLs, `public/downloads/` (`mirrors.json`, `README.txt`, active `v3.5.0` ZIPs + `.sha256`, Build-36 `.apk.sha256`), `public/assets/aistudio/**` | Active PWA runtime assets, reconciled download metadata (`OPEN-005`), AI Studio prompt attachments | Web Assets / User Attachments |
| `DECISIONS/` (`ADR-001`..`ADR-004`) & `TASKS/` (`BQ-001`..`BQ-024`) | Historical ADRs & milestone specs (`TASKS/BQ-001.md` referenced by tests) | Architectural History |
| `docs/sessions/*.md` (19 files) | Append-only chronological session logs (Nov 14 – Nov 27) | Historical Audit Trail |
| `THIRD_PARTY_NOTICES.md` | Legal notices incl. AOSP DeskClock (`Apache-2.0`) & Fossify Clock (`GPL-3.0`) | Release Compliance |

---

## 2. Canonical Documentation & Continuity Layer (Active Source of Truth)

| Path | Purpose |
|---|---|
| `AI_CORE_OPERATING_RULES.md` | **Mandatory #1 Permanent Operating Rules** (read FIRST before every session, code inspection, edit, or APK build; enforces vertical completeness, real-app parity, phone-first UX, honest reporting, and Rule 14 journaling) |
| `docs/README.md` | Canonical documentation index |
| `docs/CURRENT_ARCHITECTURE.md` | Current Web & Native architecture (`CONFIRMED` absent plugin runtime) |
| `docs/CURRENT_TESTING.md` | Verified web checks & `BLOCKED` native/device matrix |
| `docs/CURRENT_ANDROID_RELEASE.md` | Build #36 identity, permanent `OPEN-001` Option B keystore fingerprint, missing local APKs, reconciled `mirrors.json` |
| `docs/CURRENT_ALARM_SAFETY.md` | Protected alarm/Direct Boot/FGS/Watchdog boundaries |
| `docs/CURRENT_DATA_AND_MIGRATIONS.md` | Web `v23`, Room `v4`, DataStore, Keystore AES-GCM, `.scb` 600k PBKDF2, `state.ev` |
| `docs/CURRENT_REPOSITORY_STRUCTURE.md` | Ownership map of maintained vs frozen/legacy/archived areas |
| `docs/CURRENT_KNOWN_LIMITATIONS.md` | Verified blockers, resolved conflicts, and remaining `NEEDS DECISION` items |
| `docs/BRAND_CAIRN.md`, `docs/brand/cairn-mark.svg`, `docs/DESIGN_TOKENS.md`, `docs/research/RESEARCH_REGISTER.md` | Active brand, Ink & Ember token spec (w/ `native/` note), and clinical science register |
| `docs/SELFTEST_SPEC.md`, `docs/PHONE_TEST_CHECKLIST.md`, `docs/PHONE_TEST_LIST.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/SESSION_HANDOFF_TEMPLATE.md` | Active self-test & physical-device QA checklists |
| `docs/FUTURE_AI_PLAYBOOK.md`, `docs/SESSION_HANDOFF.md`, `docs/COHESION_PROGRESS.md`, `docs/FEATURE_AND_IDEA_LEDGER.md`, `docs/ANDROID_COMPLETENESS.md`, `docs/CHUNK_4_REFERENCE.md`, `docs/HARDENING.md` | Reconciled working ledgers carrying explicit top `DOCUMENTED-CONFLICT` / `UNVERIFIED` / `HISTORICAL` banners |
| `AI_CORE_OPERATING_RULES.md`, `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_PROTECTED_BOUNDARIES.md`, `AI_FILE_OWNERSHIP_MAP.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_CLEANUP_START_STATE.md`, `AI_CLEANUP_INVENTORY.md`, `AI_CLEANUP_FINAL_REPORT.md`, `AI_SESSION_LOGS/` | Cross-session AI continuity & mandatory Rule 14 journal system |

---

## 3. Frozen Legacy & Local-Only Sensitive Paths

| Path | Description | Policy / Status |
|---|---|---|
| `.local-signing/` (`cairn-release.keystore`, `.env.release-signing`) | Permanent PKCS12 release keystore & local env credentials (`OPEN-001` Option B) | **LOCAL-ONLY (`NEVER` in Git, `chmod 700`/`600`, gitignored). Currently `ABSENT` in `/app/applet` — must NOT be regenerated silently; restore from offline backup for release signing.** |
| `app/` (skeleton + web runtime assets + local-only `app/google-services.json`; `12` stale `assets/web` bloat files removed under `OPEN-002`) | Legacy Kotlin/Compose `WebViewAssetLoader` shell (`com.aistudio.selfcarehero.kzpvqw`, `v2.5.0`) | Skeleton preserved (`OPEN-002`); `app/google-services.json` applied by `app/build.gradle.kts:6` |
| `android/` (`51 MB`) | Legacy Capacitor 8.6 Java wrapper (`com.bloomquest.app`, `v3.4.0`, disabled in `build-apk.yml`) | Frozen legacy (`OPEN-003` — keep frozen, do not delete yet) |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew*`, `gradle/`, `capacitor.config.ts` | Legacy root Gradle & Capacitor configuration for `:app` / `android/` | Frozen legacy (`OPEN-003` — keep frozen) |
| `tmp/build_real_apk.sh` | Tiny (`343 B`) disabled guard stub | Prevents old packaging command from running |

---

## 4. Historical Archive (`docs/archive/` — 56 Files Preserved Byte-Identical)

- `docs/archive/INDEX.md` (complete path + SHA-256 catalog)
- `docs/archive/root-docs/` (29 files)
- `docs/archive/docs-legacy/` (9 files)
- `docs/archive/v5_specs/` (3 files)
- `docs/archive/prompts/` (2 files)
- `docs/archive/screenshots/` (6 files)
- `docs/archive/release-checksums/` (7 files)

---

## 5. Removed Clutter, Bloat & Lockfile Reality Note

- `dev-dist/` (`3` files, `132,468` B — Vite dev Workbox cache)
- `build_apk_tmp/` (`26` files, `9,101,497` B — explicitly disabled legacy WebView staging directory)
- `native/.kotlin/` (`1` file, `0` B — Kotlin compiler daemon `.salive` lock file)
- `app/src/main/assets/web/` stale bloat (`12` files, `23,618,067` B under `OPEN-002`)
- Unreferenced legacy duplicate ZIPs (`5` files, `15,843,184` B under `OPEN-005`)
- `bun.lock`: Previously deleted under `OPEN-004` (`DEC-009`), currently present again on disk (`103,268` B, container/remote state — `npm` + `package-lock.json` remains sole canonical).
