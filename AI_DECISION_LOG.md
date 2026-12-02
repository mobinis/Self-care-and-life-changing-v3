# AI Decision Log — BloomQuest / Cairn

Status: **Verified Decisions & Open `NEEDS DECISION` Register** (Updated 2026-12-01 — Post-Batch-2 Final Audit; Next Batch: `Batch 3 — Feynman Recall`)

---

## 1. Confirmed / Active Standing Decisions (`CONFIRMED`)

| ID | Topic | Decision | Source / Authority |
|---|---|---|---|
| `DEC-001` | Base App & Platform Direction | Preserve current BloomQuest/Cairn (`src/` Web PWA + `native/` Kotlin/Compose) as the base; `native/` is the sole maintained Android APK root. | `Cross-Session AI Handoff Protocol`, `docs/BRAND_CAIRN.md` |
| `DEC-002` | Cleanup Scope & Stop Gate | Execute authorized whole-repo cleanup and baseline resolutions (`OPEN-001` Option B, `OPEN-002`–`OPEN-005`), then STOP at clean-baseline checkpoint before Git save review and remodeling. | `Whole Repository Cleanup Master Instruction` + Cleanup Resolution Orders |
| `DEC-003` | Brand & Internal Identifiers | Visible brand is **Cairn** (`Small stones, steady days.`, `io.github.mobinis.cairn`), while locked internal identifiers (`com.selfcarehero.nativeapp`, `selfcare_hero_sanctuary.db`, `selfcare_hero_settings`, `selfcare_hero_journal_aes_v1`) stay unchanged. | `docs/BRAND_CAIRN.md`, `native/app/build.gradle.kts` |
| `DEC-004` | Design System Tokens | Ink & Ember semantic tokens (`ink_ember_default`, `editorial_paper`, `compact_grid`) govern unlocked `src/` and `native/` screens (superseding `DECISIONS/ADR-004` Modern Glass OS visuals). | `docs/DESIGN_TOKENS.md`, `native/.../ui/theme/` |
| `DEC-005` | Plugin Safety Rule | Future `.bloomplugin` packages remain declarative data only; zero arbitrary executable code (Kotlin/Java/JS/DEX/APK/WebView) and zero direct Room/DataStore/AlarmManager/`state.ev` access. | `AI_PROJECT_CONTRACT.md` |
| `DEC-006` (`OPEN-001` Option B) | **Permanent Release Keystore** | Generated **one** permanent PKCS12 keystore outside `/tmp/` (`/app/applet/.local-signing/cairn-release.keystore`, `cairn_release`, cert SHA-256 `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`). Never auto-regenerate; never commit keystore/passwords to Git (`.gitignore` `.local-signing/`). User accepts Build #36 release uninstall/reinstall. | User Directive (`OPEN-001: Option B`) |
| `DEC-007` (`OPEN-002` Staged) | Legacy `app/` Staged Cleanup | Stale ZIP bloat (`12` files in `app/src/main/assets/web`) removed and `scripts/package_deliverables.py` updated so it no longer writes into `app/`; `app/` skeleton and `app/google-services.json` (used by `app/build.gradle.kts:6`) preserved. Full `app/` removal deferred. | User Directive (`OPEN-002`) |
| `DEC-008` (`OPEN-003`) | Legacy `android/` Frozen | Keep `android/` and root Capacitor/Gradle files frozen and documented as legacy for now; do not delete them yet. | User Directive (`OPEN-003`) |
| `DEC-009` (`OPEN-004`) | **Sole Canonical `npm` & `bun.lock` Removed** | `npm` is the sole canonical package manager (`package-lock.json` kept, `npm ci` used in CI & setup docs). Confirmed `bun.lock` had `0` refs in runtime/CI/build/release tooling and deleted `bun.lock` (`179,333` B, `0aef9eaa...` local / `46832a4e...` upstream). | User Directive (`OPEN-004`) |
| `DEC-010` (`OPEN-005`) | Duplicate ZIPs & `mirrors.json` | Removed `5` unreferenced legacy duplicate ZIPs; kept active `v3.5.0` ZIPs (`BloomQuest-v3.5.0-*`, `Cairn-v3.5.0-*`), `.sha256` sidecars, and `README.txt`; reconciled `public/downloads/mirrors.json` with disk. | User Directive (`OPEN-005`) |
| `DEC-011` | **Permanent Core Operating Rules & Parity Discipline** | Created `/AI_CORE_OPERATING_RULES.md` (Rules 1–14) as mandatory #1 pre-read across every session, enforcing vertical completeness, real-app preview parity (`src/` vs `native/`), phone-first design, no silent keystore/feature shortcuts, and full Rule 14 journaling. | User Directive (`2026-12-01`) |
| `DEC-012` | **Batch 2 Scope Guard & Unified Low-Energy/MVD UX** | Enforced strict Batch 2 scope by reverting `src/components/systems/TodaysSystemCard.tsx` to `f97a299` (zero Life Systems edits) and unifying duplicate Low-Energy Mode + Minimum Viable Day menu items (`HeaderBar.tsx`) and status banners (`TodayScreen.tsx`) into a single control & banner. Next batch: `Batch 3 — Feynman Recall`. | Batch 2 Completion Directive (`2026-12-01`) |

---

## 2. Deferred / Post-Baseline Open Decisions (`NEEDS DECISION`)

| ID | Topic | Scope & Why Deferred | Impact |
|---|---|---|---|
| `OPEN-002b` / `OPEN-005b` | **Future Full Retirement of `app/` & Identical Active v3.5.0 ZIP Dedup** | Staged cleanup is complete (`23/23` reality audit passes). Later optional cleanup: full retirement of `app/` (plus `app/google-services.json`) and regenerating v3.5.0 ZIPs without `BloomQuest`/`Cairn` duplication on next release. | Optional size reduction after baseline |
| `OPEN-006` | **Plugin Platform Blocked Questions** | Plugin manifest signing, quota limits, initial Phase 2 UI slot, and host read-selector scope remain `BLOCKED` / `NEEDS DECISION` pending completion of remodeling batches & Phase 0 design sign-off. | Required after remodeling stage before Plugin Phase 0 |
| `OPEN-007` | **Web / Native Android (`native/`) Parity Scope for Remodeling Batches** | Batch 1 (Time Blocking) and Batch 2 (Today & Navigation) are `COMPLETE` on Web (`src/`), while `native/` Kotlin/Compose parity (`TimeBlockingScreen.kt`, `TodayScreen.kt`, `AppShellChrome.kt`, `MainActivity.kt`) is `NOT_STARTED` / `DEFERRED` (and `native/` builds are `BLOCKED` without JDK 17 + Android SDK 36). Decide whether Batch 3 proceeds first on Web before Kotlin parity porting, or whether `native/` parity is ported before Batch 3. | Governs Rule 3 parity across Web PWA and official Android APK |
