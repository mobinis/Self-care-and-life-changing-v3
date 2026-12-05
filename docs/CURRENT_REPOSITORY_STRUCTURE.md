# Current Repository Structure — BloomQuest / Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` on 2026-12-05)

---

## 1. Directory Ownership Map

| Path | Ownership & Role | Policy |
|---|---|---|
| `src/` | Maintained **Web PWA & React Preview** (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`, Batch 8 Time Blocking + Plugin Platform & Visual Drag-and-Drop Builder) | `PRESERVE` (`7` alarm-locked files strictly `PROTECTED`) |
| `native/` | Official **Native Kotlin + Jetpack Compose Android App** (`io.github.mobinis.cairn`, `versionCode = 36`, Room v4, `state_vault` `v25`, `filesDir/cairn_plugins_v1`, AlarmManager; build/APK **`BLOCKED`** here) | `PROTECTED` (`alarms/`, `data/`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`) |
| `samples/` | Canonical offline plugin samples (`samples/plugins/daily-calm-checkin/` + `daily-calm-checkin.bloomplugin`) | `PRESERVE` |
| `tests/` | Web unit & parity tests (`47` files, `348` passing tests, shared contract fixtures `timeblocking-contract-v25.json` & `plugin-contract-v1.json`) + static reality audit (`tests/audit/expensive-device-reality-audit.test.ts`, `23/23`) | `PRESERVE` / `PROTECTED` |
| `scripts/` | `verify-alarm-lock.mjs` (`PROTECTED`), `build_native_signed_apk.sh`, `generate-icons.js`, disabled `build_real_apk.sh`, `package_deliverables.py` (packages `samples/`, writes `versionCode 36`, syncs `public/downloads/` -> `dist/downloads/`) | `PRESERVE` |
| `.github/workflows/` | `web.yml` (Node tests/lint/build; `npm ci` backed by `package-lock.json`), `native.yml` (JDK 17 + SDK 36 debug CI), `build-apk.yml` (disabled guard) | `PRESERVE` / `PROTECTED` |
| `public/` | Active PWA icons, `assets/sample_plugins/daily-calm-checkin.bloomplugin`, standalone HTML tools, `/public/downloads/` (reconciled `mirrors.json`, freshly packaged `v3.5.0` ZIPs + `.sha256` + `README.txt`, preserved Build-36 `.apk.sha256` sidecars), `/public/assets/aistudio/` attachments | `PRESERVE` |
| `docs/` | Canonical `CURRENT_*` source-of-truth docs, active brand/research/QA/migration/batch specs, `sessions/` append-only logs, `archive/` historical records | Active docs `PRESERVE`/`RECONCILE`; legacy docs under `docs/archive/` |
| `DECISIONS/` & `TASKS/` | Architectural Decision Records (`ADR-001`..`ADR-004`) & historical task specs (`BQ-001`..`BQ-024`, referenced by tests) | `PRESERVE` |
| `firebase*.json`, `firestore.rules` | AI Studio Firebase config imported by `src/services/googleDriveService.ts:11` | `PRESERVE` (`native/` uses zero Firebase) |
| `app/` | Legacy Kotlin/Compose `WebViewAssetLoader` wrapper (`com.aistudio.selfcarehero.kzpvqw`, `v2.5.0`; stale ZIP bloat removed; `google-services.json` retained for `app/build.gradle.kts:6`) | Frozen skeleton (`OPEN-002` staged cleanup done; do not remove `app/` yet) |
| `android/` | Legacy Capacitor 8.6 Java wrapper (`com.bloomquest.app`, `v3.4.0`, disabled in `build-apk.yml`) | Frozen legacy (`OPEN-003` — keep frozen, do not delete yet) |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle*`, `capacitor.config.ts` | Legacy root Gradle & Capacitor tooling tied to `:app` and `android/` | Frozen legacy (`OPEN-003` — keep frozen) |
| `package-lock.json` | Canonical `npm` lockfile (`npm test`, `npm run build`, CI) | `npm` + `package-lock.json` canonical (`OPEN-004`) |
| `.local-signing/` (gitignored, absent locally on `2026-12-05`) | Offline permanent PKCS12 release keystore `cairn-release.keystore` + `.env.release-signing` (`OPEN-001` Option B) | **NEVER COMMIT / NEVER PACKAGE / NEVER AUTO-REGENERATE** |
| `AI_*` & `AI_SESSION_LOGS/` | Cross-session continuity contract, state snapshot, ownership map, test evidence, change ledger, decision log, blockers, cleanup report | Canonical continuity layer (`Cross-Session AI Handoff Protocol`) |

---

## 2. Historical & Removed Clutter Summary

- **Archived under `docs/archive/` (content & SHA-256 preserved identically, indexed in `docs/archive/INDEX.md`):**
  - `docs/archive/root-docs/` — 29 pre-v3.5.0 historical markdown/text plans, audits, checkpoints, and changelogs previously cluttering `/`
  - `docs/archive/docs-legacy/` — 9 superseded architecture/parity/recovery docs from `docs/` & `docs/engineering/`
  - `docs/archive/v5_specs/` — historical v5 master spec & audit logs from `docs/v5_specs/`
  - `docs/archive/prompts/` — historical prompt & mockup from `extracted_prompt/`
  - `docs/archive/screenshots/` — 6 historical root QA `.png` screenshots
  - `docs/archive/release-checksums/` — orphan historical `.apk.sha256` sidecars whose binaries are absent
- **Removed reproducible generated clutter (full sizes & hashes logged in `AI_CHANGE_LEDGER.md`):**
  - `dev-dist/` (Vite dev Workbox output)
  - `build_apk_tmp/` (explicitly disabled legacy APK staging folder)
  - `native/.kotlin/` (0-byte Kotlin compiler daemon `.salive` lock file)
  - Stale ZIP bloat inside `app/src/main/assets/web/` (`bloomquest-release.zip`, `downloads/`, `assets/aistudio/*.zip`) under `OPEN-002`
  - Unreferenced legacy duplicate ZIPs (`bloomquest-dist-web.zip`, `public/bloomquest-release.zip`, `public/downloads/bloomquest-release.zip`, `public/downloads/BloomQuest-Restored-Checkpoint-Android.zip`, `public/downloads/android_fix_patch.zip`) under `OPEN-005`
