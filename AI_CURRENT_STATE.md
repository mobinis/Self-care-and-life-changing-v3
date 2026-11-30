# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-11-29 (Post-Cleanup Decisions `OPEN-001`–`OPEN-005` Clean Baseline)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Current Upstream `origin/main`** | `1feaf9062557009e694567e3ac72534200c5f70c` (`2026-11-29`, `143` files changed vs `4acb002`) | `CONFIRMED` |
| **Local Workspace `.git`** | Absent (`git status` fails: `fatal: not a git repository`). Diffs verified against external clone `/tmp/repo-4acb002`. | `CONFIRMED` |
| **Local Non-Cleanup Diffs vs `1feaf906`** | `bun.lock` differs (`425` unified diff lines, `@babel/*` entries); `/app/applet/app/google-services.json` is local-only (retained because `app/build.gradle.kts:6` applies `libs.plugins.google.services`); `3` large upstream ZIPs remain absent (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `public/downloads/BloomQuest-App-Release.zip`). | `CONFIRMED` |
| **Current Task Stage** | **Cleanup Decisions (`OPEN-002`–`OPEN-005`) Applied -> STOP GATE: Clean-Baseline Review** (`OPEN-001` still `NEEDS DECISION`) | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + DataStore |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 23`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; `12` stale `assets/web` ZIP bloat files removed; skeleton + `google-services.json` kept frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles & Plugin Status

- **Release Signing (`OPEN-001` `NEEDS DECISION` / `BLOCKED`):** `native/app/build.gradle.kts:52-80` requires `RELEASE_KEYSTORE_PATH`; `scripts/build_native_signed_apk.sh:38` uses ephemeral `/tmp/cairn-release.keystore` (absent locally; only `native/debug-only.keystore` exists). Prompt left `[CHOOSE ONE: A. / B. / C.]` unselected, so no keystore was created or altered.
- **Local APKs & Download Manifest (`OPEN-005`):** **`0` `.apk` files exist locally**. `public/downloads/mirrors.json` is reconciled (`localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`, unverified Gofile/APK URLs removed), leaving `GET /api/apk-status` consistent with disk (`apkAvailable: false`, `debugApkAvailable: false`, `zipAvailable: true`). Build #36 `.apk.sha256` sidecars remain in `public/downloads/`.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` is canonical.** `package-lock.json` (`176,897` B, `6,799` lines) generated and verified with `npm ci --no-audit --no-fund` (`added 560 packages`, exit `0`). `bun.lock` (`179,333` B) is preserved pending owner review of references and diff vs `1feaf906`.
- **Verification Gate (`npm` / Web):** `verify:alarm-lock` **7/7**, `npm test` **315/315**, `npm run lint` **0 errors**, `npm run build` **PASS**, `expensive-device-reality-audit.test.ts` **23/23 PASS** (`0` fail). Native Gradle/device checks remain **`BLOCKED`**.
- **Plugin Platform:** **Zero plugin code exists** (`CONFIRMED`). Static `APP_VARIANTS` in `src/config.ts` are boolean feature-flag presets, not plugins.

---

## 4. Next Action (`STOP GATE`)

- **Next action:** Owner/user review of updated `AI_CLEANUP_FINAL_REPORT.md`, `AI_DECISION_LOG.md` (select `OPEN-001` option A/B/C and review `bun.lock` diff before removal), and clean-baseline authorization before any Remodeling or Phase 0 `.bloomplugin` work.
- **Prohibited now:** Remodeling edits, `.bloomplugin` implementation, visual builder, alarm/data/migration edits, `native/`/`src/`/`tests/` edits, git commit/push/sync, or unapproved APK builds.
