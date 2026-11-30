# AI Decision Log — BloomQuest / Cairn

Status: **Verified Decisions & Open `NEEDS DECISION` Register** (Updated 2026-11-29 — Part 2)

---

## 1. Confirmed / Active Standing Decisions (`CONFIRMED`)

| ID | Topic | Decision | Source / Authority |
|---|---|---|---|
| `DEC-001` | Base App & Platform Direction | Preserve current BloomQuest/Cairn (`src/` Web PWA + `native/` Kotlin/Compose) as the base; `native/` is the sole maintained Android APK root. | `Cross-Session AI Handoff Protocol`, `docs/BRAND_CAIRN.md` |
| `DEC-002` | Cleanup Scope & Stop Gate | Execute authorized whole-repo cleanup (reconcile docs, archive historical files, delete `dev-dist/`/`build_apk_tmp/`/`native/.kotlin/`, apply approved `OPEN-002`–`OPEN-005` resolutions), then STOP for clean-baseline review before remodeling or plugin work. | `Whole Repository Cleanup Master Instruction` + Cleanup Resolution Order |
| `DEC-003` | Brand & Internal Identifiers | Visible brand is **Cairn** (`Small stones, steady days.`, `io.github.mobinis.cairn`), while locked internal identifiers (`com.selfcarehero.nativeapp`, `selfcare_hero_sanctuary.db`, `selfcare_hero_settings`, `selfcare_hero_journal_aes_v1`) stay unchanged. | `docs/BRAND_CAIRN.md`, `native/app/build.gradle.kts` |
| `DEC-004` | Design System Tokens | Ink & Ember semantic tokens (`ink_ember_default`, `editorial_paper`, `compact_grid`) govern unlocked `src/` and `native/` screens (superseding `DECISIONS/ADR-004` Modern Glass OS visuals). | `docs/DESIGN_TOKENS.md`, `native/.../ui/theme/` |
| `DEC-005` | Plugin Safety Rule | Future `.bloomplugin` packages remain declarative data only; zero arbitrary executable code (Kotlin/Java/JS/DEX/APK/WebView) and zero direct Room/DataStore/AlarmManager/`state.ev` access. | `AI_PROJECT_CONTRACT.md` |
| `DEC-006` (`OPEN-002` Staged) | Legacy `app/` Staged Cleanup | Stale ZIP bloat (`12` files in `app/src/main/assets/web`) removed and `scripts/package_deliverables.py` updated so it no longer writes into `app/`; `app/` skeleton preserved; `app/google-services.json` preserved because `app/build.gradle.kts:6` applies `libs.plugins.google.services`. Full `app/` removal deferred. | Cleanup Resolution Order (`OPEN-002`) |
| `DEC-007` (`OPEN-003`) | Legacy `android/` Frozen | Keep `android/` and root Capacitor/Gradle files frozen and documented as legacy for now; do not delete them yet. | Cleanup Resolution Order (`OPEN-003`) |
| `DEC-008` (`OPEN-004` Lockfile) | Canonical `npm` Lockfile | `npm` is canonical (`CI` runs `npm ci`). Generated `package-lock.json` (`176,897` B) and verified `npm ci`; `bun.lock` (`179,333` B) kept on disk until owner reviews references and diff vs `1feaf906` before authorizing deletion. | Cleanup Resolution Order (`OPEN-004`) |
| `DEC-009` (`OPEN-005`) | Duplicate ZIPs & `mirrors.json` | Removed `5` unreferenced legacy duplicate ZIPs (`bloomquest-dist-web.zip`, `public/bloomquest-release.zip`, `public/downloads/bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `android_fix_patch.zip`); kept active `v3.5.0` ZIPs (`BloomQuest-v3.5.0-*`, `Cairn-v3.5.0-*`), `.sha256` sidecars, and `README.txt`; reconciled `public/downloads/mirrors.json` with disk reality. | Cleanup Resolution Order (`OPEN-005`) |

---

## 2. Open Decisions Requiring User / Owner Approval (`NEEDS DECISION`)

| ID | Topic | Why Blocked / Options | Impact |
|---|---|---|---|
| `OPEN-001` | **Persistent Release Keystore (`RELEASE_KEYSTORE_PATH`)** | Prompt left `[CHOOSE ONE: A. / B. / C.]` unselected. `scripts/build_native_signed_apk.sh:38` uses ephemeral `/tmp/cairn-release.keystore` (absent locally; only `native/debug-only.keystore` exists). Choose: **A** locate/preserve Build #36 keystore, **B** generate a new permanent keystore (Build #36 users uninstall/reinstall once), or **C** defer release signing and use debug builds only. | Prevents `INSTALL_FAILED_UPDATE_INCOMPATIBLE` on future release APKs |
| `OPEN-004b` | **`bun.lock` Final Removal Authorization** | `package-lock.json` is generated and `npm ci` passes, while `bun.lock` remains retained (`425` unified diff lines / `@babel/*` changes vs `1feaf906`) pending user review of references and diff. | Completes single-lockfile cleanup once approved |
| `OPEN-002b` / `OPEN-005b` | **Future Full Retirement of `app/` & Identical `BloomQuest`/`Cairn` v3.5.0 ZIP Dedup** | Staged cleanup is complete (`23/23` reality audit passes). Later optional cleanup: full retirement of `app/` (plus `app/google-services.json`) and regenerating v3.5.0 ZIPs without `BloomQuest-v3.5.0-*` / `Cairn-v3.5.0-*` duplication when next build ships. | Optional further size reduction (`~64 MB` + duplicate active ZIPs) |
| `OPEN-006` | **Remodeling Scope & Plugin Platform Blocked Questions** | Plugin manifest signing, quota limits, initial Phase 2 UI slot, and host read-selector scope remain `BLOCKED` pending clean-baseline review and Phase 0 design sign-off. | Required after remodeling stage before Plugin Phase 0 |
