# AI File Ownership Map — BloomQuest / Cairn

Updated: 2026-11-29 (Post-Cleanup Baseline)

---

## 1. Protected Application Roots (`PROTECTED` — Zero Cleanup Modifications)

| Path | Role | Owner / Authority |
|---|---|---|
| `src/` (incl. 7 alarm-locked files, `types/index.ts`, `services/storagePersistence.ts`, `config.ts`, `context/AppContext.tsx`) | Maintained Web PWA (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 23`) | Web Maintainer / Alarm Lock |
| `native/` (incl. `alarms/`, `data/`, `domain/`, `ui/`, `widget/`, `importexport/`, `schemas/{2,3,4}.json`, `src/test/`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`) | Official Native Android App (`io.github.mobinis.cairn`, `versionCode = 36`, `versionName = "3.5.0"`) | Native Android Maintainer |
| `tests/` (`*.test.ts` x43, `tests/audit/expensive-device-reality-audit.test.ts`) | Web unit/parity suites (`315` tests) & static device audit (`23` assertions) | Verification Suite |
| `.github/workflows/` (`web.yml`, `native.yml`, `build-apk.yml`) | CI definitions (`web.yml` runs `npm ci`, now backed by `package-lock.json`; `build-apk.yml` disabled) | CI / Release Owner |
| `scripts/` (`verify-alarm-lock.mjs`, `build_native_signed_apk.sh`, `build_real_apk.sh`, `generate-icons.js`, `package_deliverables.py`) | Build & verification scripts (`package_deliverables.py` updated to stop writing into `app/`) | Build / Release Owner |
| `package.json`, `package-lock.json`, `tsconfig.json`, `vite.config.ts`, `server.js`, `index.html`, `metadata.json`, `.env.example`, `.gitignore` | Web manifests, canonical npm lockfile, PWA build config, download server | Web Build & Server |
| `firebase.json`, `firebase-applet-config.json`, `firebase-blueprint.json`, `firestore.rules` | AI Studio Firebase Web config imported by `src/services/googleDriveService.ts:11` | Web Cloud Backup |
| `public/` PWA icons, standalone HTMLs, `public/downloads/` (`mirrors.json`, `README.txt`, active `v3.5.0` ZIPs + `.sha256`, Build-36 `.apk.sha256`), `public/assets/aistudio/**` | Active PWA runtime assets, reconciled download metadata (`OPEN-005`), AI Studio prompt attachments | Web Assets / User Attachments |
| `DECISIONS/` (`ADR-001`..`ADR-004`) & `TASKS/` (`BQ-001`..`BQ-024`) | Historical ADRs & milestone specs (`TASKS/BQ-001.md` referenced by tests) | Architectural History |
| `docs/sessions/*.md` (19 files) | Append-only chronological session logs (Nov 14 – Nov 27) | Historical Audit Trail |
| `THIRD_PARTY_NOTICES.md` | Legal notices incl. AOSP DeskClock (`Apache-2.0`) & Fossify Clock (`GPL-3.0`) | Release Compliance |

---

## 2. Canonical Documentation & Continuity Layer (Active Source of Truth)

| Path | Purpose |
|---|---|
| `docs/README.md` | Canonical documentation index |
| `docs/CURRENT_ARCHITECTURE.md` | Current Web & Native architecture (`CONFIRMED` absent plugin runtime) |
| `docs/CURRENT_TESTING.md` | Verified web checks (`315/315`, `7/7`, `23/23` reality audit) & `BLOCKED` native/device matrix |
| `docs/CURRENT_ANDROID_RELEASE.md` | Build #36 release identity, keystore risk (`OPEN-001`), missing local APKs, reconciled `mirrors.json` |
| `docs/CURRENT_ALARM_SAFETY.md` | Protected alarm/Direct Boot/FGS/Watchdog boundaries |
| `docs/CURRENT_DATA_AND_MIGRATIONS.md` | Web `v23`, Room `v4`, DataStore, Keystore AES-GCM, `.scb` 600k PBKDF2, `state.ev` |
| `docs/CURRENT_REPOSITORY_STRUCTURE.md` | Ownership map of maintained vs frozen/legacy/archived areas |
| `docs/CURRENT_KNOWN_LIMITATIONS.md` | Verified blockers, resolved conflicts, and remaining `NEEDS DECISION` items |
| `docs/BRAND_CAIRN.md`, `docs/brand/cairn-mark.svg`, `docs/DESIGN_TOKENS.md`, `docs/research/RESEARCH_REGISTER.md` | Active brand, Ink & Ember token spec (w/ `native/` note), and clinical science register |
| `docs/SELFTEST_SPEC.md`, `docs/PHONE_TEST_CHECKLIST.md`, `docs/PHONE_TEST_LIST.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/SESSION_HANDOFF_TEMPLATE.md` | Active self-test & physical-device QA checklists |
| `docs/FUTURE_AI_PLAYBOOK.md`, `docs/SESSION_HANDOFF.md`, `docs/COHESION_PROGRESS.md`, `docs/FEATURE_AND_IDEA_LEDGER.md`, `docs/ANDROID_COMPLETENESS.md`, `docs/CHUNK_4_REFERENCE.md`, `docs/HARDENING.md` | Reconciled working ledgers carrying explicit top `DOCUMENTED-CONFLICT` / `UNVERIFIED` / `HISTORICAL` banners |
| `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_PROTECTED_BOUNDARIES.md`, `AI_FILE_OWNERSHIP_MAP.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_CLEANUP_START_STATE.md`, `AI_CLEANUP_INVENTORY.md`, `AI_CLEANUP_FINAL_REPORT.md`, `AI_SESSION_LOGS/` | Cross-session AI continuity system (`Cross-Session AI Handoff Protocol`) |

---

## 3. Frozen Legacy / Temporarily Retained Roots (`NEEDS DECISION` / Staged)

| Path | Description | Why Preserved |
|---|---|---|
| `app/` (skeleton + web runtime assets + local-only `app/google-services.json`; `12` stale `assets/web` bloat files removed under `OPEN-002`) | Legacy Kotlin/Compose `WebViewAssetLoader` shell (`com.aistudio.selfcarehero.kzpvqw`, `v2.5.0`) | Skeleton preserved (`OPEN-002`); `app/google-services.json` applied by `app/build.gradle.kts:6`; read by tests |
| `android/` (`51 MB`) | Legacy Capacitor 8.6 Java wrapper (`com.bloomquest.app`, `v3.4.0`, disabled in `build-apk.yml`) | Frozen legacy (`OPEN-003` — keep frozen, do not delete yet) |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew*`, `gradle/`, `capacitor.config.ts` | Legacy root Gradle & Capacitor configuration for `:app` / `android/` | Frozen legacy (`OPEN-003` — keep frozen) |
| `bun.lock` (`179,333` B, differs locally from `1feaf906`) | Secondary lockfile (`package-lock.json` is now canonical for `npm ci`) | Temporarily retained until owner reviews references and diff vs `1feaf906` (`OPEN-004`) |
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

## 5. Removed Reproducible Clutter & Approved Bloat (Logged in `AI_CHANGE_LEDGER.md`)

- `dev-dist/` (`3` files, `132,468` B — Vite dev Workbox cache)
- `build_apk_tmp/` (`26` files, `9,101,497` B — explicitly disabled legacy WebView staging directory)
- `native/.kotlin/` (`1` file, `0` B — Kotlin compiler daemon `.salive` lock file)
- `app/src/main/assets/web/` stale bloat (`12` files under `OPEN-002`)
- Unreferenced legacy duplicate ZIPs (`5` files across `/` and `public/` under `OPEN-005`)
