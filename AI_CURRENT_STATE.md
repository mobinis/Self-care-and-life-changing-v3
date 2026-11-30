# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-11-29 (Final Clean-Baseline Checkpoint — `OPEN-001` Option B & `OPEN-004` Resolved)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Prior Intermediate Upstream Commit** | `1feaf9062557009e694567e3ac72534200c5f70c` (`2026-11-29`, `143` files changed vs `4acb002`) | `CONFIRMED` |
| **Current Upstream `origin/main`** | `cdbb6f9579cf13aa34808f44ed1269fa2454cf0d` (`2026-11-30 10:08:51 +0600`, `docs: add reconciliation notices to documentation` — includes Parts 1 & 2 cleanup synced by owner) | `CONFIRMED` |
| **Local Workspace `.git`** | **Absent** (`git status` fails: `fatal: not a git repository`). Diffs verified against external clone `/tmp/repo-verify` at `cdbb6f95`. | `CONFIRMED` |
| **Uncommitted / Unpushed Final Delta vs `cdbb6f95`** | **Committed/pushed to `origin/main`:** Parts 1 & 2 cleanup (`cdbb6f95`). **Remaining unpushed delta in `/app/applet`:** modified `.gitignore`, `scripts/build_native_signed_apk.sh`, `README.md`, `docs/CURRENT_{TESTING,ANDROID_RELEASE,REPOSITORY_STRUCTURE,KNOWN_LIMITATIONS}.md`, `AI_*.md`; added `AI_SESSION_LOGS/2026-11-29_2015_final-clean-baseline-checkpoint.md`; deleted `bun.lock`; local-only gitignored `.local-signing/` (keystore + signing env); pre-existing local `app/google-services.json` & 3 absent upstream ZIPs. | `CONFIRMED` |
| **Current Task Stage** | **Final Clean-Baseline Checkpoint Ready -> STOP GATE** before Git save & Remodeling | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + DataStore |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 23`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; `12` stale `assets/web` bloat files removed; skeleton + `google-services.json` kept frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED`):**
  - Generated **one** permanent PKCS12 keystore outside `/tmp/`: `/app/applet/.local-signing/cairn-release.keystore` (`2,734` B, `keyAlias = cairn_release`, RSA-2048, valid `2026-11-30` to `2054-04-17`, file SHA-256 `baca88eaeefbc2e9bf8f4b11ff31b8025214c3b548b7c5583e1599171807f9c8`).
  - **Certificate SHA-256 Fingerprint:** `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72` (`d9159d33c6c0a63b00225b5b1c7840cec441c608fadaeab137232f9c984ce972`).
  - Passwords live **only** in `/app/applet/.local-signing/.env.release-signing` (`chmod 600`); `.local-signing/`, `*.keystore`, and `.env*` are ignored by `.gitignore` and excluded from `package_deliverables.py`.
  - `scripts/build_native_signed_apk.sh` updated to load `.local-signing/` / env vars and **refuses** auto-regeneration. Build #36 release installations may require one-time uninstall/reinstall (accepted). Actual APK signing remains **`BLOCKED`** here without JDK 17 & Android SDK 36.
- **Local APKs & Download Manifest (`OPEN-005`):** **`0` `.apk` files exist locally**. `public/downloads/mirrors.json` is reconciled (`localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`). Build #36 `.apk.sha256` sidecars remain in `public/downloads/`.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` is the sole canonical package manager.** `package-lock.json` (`176,897` B) kept and verified with `npm ci`. **`bun.lock` (`179,333` B) removed** after confirming `0` references in runtime, CI, build scripts, and release tooling.
- **Verification Gate (`npm` / Web):** `npm ci` PASS, `verify:alarm-lock` **7/7**, `npm test` **315/315**, `npm run lint` **0 errors**, `npm run build` **PASS**, `expensive-device-reality-audit.test.ts` **23/23 PASS**. Native Gradle/device/signing execution remains **`BLOCKED`**.
- **Plugin Platform:** **Zero plugin code exists** (`CONFIRMED`). Static `APP_VARIANTS` in `src/config.ts` are boolean feature-flag presets, not plugins.

---

## 4. Next Action (`STOP GATE`)

- **Next action:** Owner preserves the final delta (`cdbb6f95` -> `/app/applet`) to GitHub (via AI Studio Sync or clean-clone commit after reviewing diff; `.local-signing/` stays out of Git), backs up `/app/applet/.local-signing/` offline, and then authorizes Remodeling Requirements & IA.
- **Prohibited now:** Pushing before diff review, remodeling edits, `.bloomplugin` work, alarm/data/migration edits, `src/`/`native/`/`tests/` edits, or overwriting `/app/applet`.
