# Current Repository Structure — BloomQuest / Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` on 2026-11-29)

---

## 1. Directory Ownership Map

| Path | Ownership & Role | Policy |
|---|---|---|
| `src/` | Maintained **Web PWA & React Preview** (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 23`) | `PRESERVE` (`7` alarm-locked files strictly `PROTECTED`) |
| `native/` | Official **Native Kotlin + Jetpack Compose Android App** (`io.github.mobinis.cairn`, `versionCode = 36`, Room v4, AlarmManager) | `PROTECTED` (`alarms/`, `data/`, `domain/`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`) |
| `tests/` | Web unit & parity tests (`43` files, `315` passing tests) + static reality audit (`tests/audit/expensive-device-reality-audit.test.ts`) | `PRESERVE` / `PROTECTED` |
| `scripts/` | `verify-alarm-lock.mjs` (`PROTECTED`), `build_native_signed_apk.sh` (updated for `.local-signing/` + no auto-regeneration), `generate-icons.js`, disabled `build_real_apk.sh`, updated `package_deliverables.py` (no longer writes to `app/`) | `PRESERVE` |
| `.github/workflows/` | `web.yml` (Node tests/lint/build; `npm ci` now backed by `package-lock.json`), `native.yml` (JDK 17 + SDK 36 debug CI), `build-apk.yml` (disabled guard) | `PRESERVE` / `PROTECTED` |
| `public/` | Active PWA icons, standalone HTML tools, `/public/downloads/` (reconciled `mirrors.json`, active v3.5.0 ZIPs + `.sha256`, Build-36 `.apk.sha256` sidecars), `/public/assets/aistudio/` attachments | `PRESERVE` (legacy duplicate ZIPs removed under `OPEN-005`) |
| `docs/` | Canonical `CURRENT_*` source-of-truth docs, active brand/research/QA specs, `sessions/` append-only logs, `archive/` historical records | Active docs `PRESERVE`/`RECONCILE`; legacy docs under `docs/archive/` |
| `DECISIONS/` & `TASKS/` | Architectural Decision Records (`ADR-001`..`ADR-004`) & historical task specs (`BQ-001`..`BQ-024`, referenced by tests) | `PRESERVE` |
| `firebase*.json`, `firestore.rules` | AI Studio Firebase config imported by `src/services/googleDriveService.ts:11` | `PRESERVE` (`native/` uses zero Firebase) |
| `app/` | Legacy Kotlin/Compose `WebViewAssetLoader` wrapper (`com.aistudio.selfcarehero.kzpvqw`, `v2.5.0`; stale ZIP bloat removed from `assets/web/`; local `google-services.json` retained because `app/build.gradle.kts:6` applies `libs.plugins.google.services`) | Frozen skeleton (`OPEN-002` staged cleanup done; do not remove `app/` yet) |
| `android/` | Legacy Capacitor 8.6 Java wrapper (`com.bloomquest.app`, `v3.4.0`, disabled in `build-apk.yml`) | Frozen legacy (`OPEN-003` — keep frozen, do not delete yet) |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle*`, `capacitor.config.ts` | Legacy root Gradle & Capacitor tooling tied to `:app` and `android/` | Frozen legacy (`OPEN-003` — keep frozen) |
| `package-lock.json` (`bun.lock` removed) | **`package-lock.json`** is the sole canonical lockfile (`npm` / `npm ci`, `OPEN-004`); unused `bun.lock` deleted (`0aef9eaa...` local / `46832a4e...` upstream) | `npm` + `package-lock.json` canonical |
| `.local-signing/` (gitignored, local-only) | Permanent PKCS12 release keystore `cairn-release.keystore` + `.env.release-signing` (`OPEN-001` Option B) | **NEVER COMMIT / NEVER PACKAGE** |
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
