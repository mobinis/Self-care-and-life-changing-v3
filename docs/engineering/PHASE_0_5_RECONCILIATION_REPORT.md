# BloomQuest / Cairn — Phase 0.5 Reconciliation & Repair Report

- **Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3`
- **Base Commit (`main`):** `41a3e631c67caff45c18ceab8ab67852c607c16f`
- **Subsequent `main` Commit (Reconciled):** `3f1864c5804fdc47bbdbf1b68da7441f26ab5b88` (*"feat(app): add backup checksum validation and lazy boundary error handling"*) synced the Phase 0.5 code, doc, test edits and `package-lock.json` deletion onto `main`. However, `public/assets/aistudio/BLOOMPLUGIN_HANDOFF_GEMINI_COMPATIBLE_e2fb5a13.pdf` (34.8 MB / 33.2 MiB) remained present on remote `main`, and `Native Android APK` run `50601183833` still required follow-up verification/repairs. Follow-up branch: `fix/full-repo-bug-elimination`.
- **Android Identity:** `io.github.mobinis.cairn` (`versionCode = 37`, `versionName = 3.6.0`, Room schema v5 unchanged)
- **Historical Phase 0.5 Branch:** `phase-0-5/reconciliation-and-repair` (superseded by `3f1864c5804fdc47bbdbf1b68da7441f26ab5b88` and `fix/full-repo-bug-elimination`)
- **Push Status:** **BLOCKED** — No `GITHUB_TOKEN`, `GH_TOKEN`, `GIT_TOKEN`, `gh` CLI, or `~/.git-credentials` available in this environment. No push to `main` or PR creation occurred from this environment.

---

## 1. Remote vs Local Baseline Reconciliation

- `/app/applet` vs `41a3e631c67caff45c18ceab8ab67852c607c16f`:
  - **439 / 440** files byte-for-byte identical prior to Phase 0.5 edits.
  - **1 local-only:** `.env.example` (322 B, redacted placeholder keys only, ignored by `*.env*`).
  - **1 remote-only:** `public/assets/aistudio/BLOOMPLUGIN_HANDOFF_GEMINI_COMPATIBLE_e2fb5a13.pdf` (34,819,157 B / 33.2 MB) — zero code/CI/test refs (only 2 historical markdown audit notes). Removed via `git rm` on `phase-0-5/reconciliation-and-repair`.
- **Live CI status on `41a3e631c67caff45c18ceab8ab67852c607c16f`:**
  - `Repository Checks` (run `50599125288`): **success**.
  - `Native Android APK` (run `50599125116`, job `156129828522`): **failure** (unit tests, Android Lint, and QA report failed; artifacts `17355500459` and `17355291466` are auth-gated HTTP 401/403). `publish-release` was skipped.

---

## 2. Changes Applied on `phase-0-5/reconciliation-and-repair`

### A. Android Compile Fixes (Phase B)
1. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModelBecoming.kt`
   - Added missing imports: `androidx.lifecycle.viewModelScope`, `kotlinx.coroutines.Dispatchers`, `kotlinx.coroutines.launch`.
2. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`
   - Changed `pushMindMapUndo` visibility from `private` to `internal` so `SanctuaryViewModelGrowth.kt:1415` compiles cleanly.

### B. Data Integrity Fixes — `BQ-DATA-004`, `BQ-DATA-005`, `BQ-PERF-001` (Phase C)
3. `native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryRepository.kt`
   - Added `checksumVerified: Boolean? = null` parameter to `replaceVaultWithSafeguard`; rejects `checksumVerified == false` before touching the vault.
   - Forwarded `checksumVerified = validation.checksumVerified` from `commitValidatedImport` (defense in depth).
   - Extracted streaming 8,192-byte SHA-256 verification helper `internal fun verifyPreservedFileMatchesBytes(...)` on `SanctuaryRepository.Companion` for direct unit testing.
4. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`
   - Enforced `checksumVerified == false` rejection in `commitPendingImport`, `restoreLastPreImportSnapshot`, and `restoreLocalSnapshot`, and passed `checksumVerified` into `replaceStateWithSafeguard`.
   - Kept `BackupEngine.validateAndPrepareImport` returning `valid = true, checksumVerified = false` to preserve existing contract assertions (`ProtectedSubsystemsBugFixTest`, `CairnPersistenceAndMigrationQaSuiteTest`).
   - Preserved sibling manual checkpoints in `restoreLocalSnapshot` via `parsed.copy(snapshots = currentPersisted.snapshots)`.
5. `native/app/src/test/java/com/selfcarehero/nativeapp/Phase05IntegrityAndStreamingTest.kt`
   - Added Robolectric/Room/JUnit 4 regression tests covering streaming SHA-256 verification (small, multi-chunk > 8 KB, mismatch, oversize, truncated, empty, wrong SHA, missing/directory), `checksumVerified == false` rejection at repository & ViewModel boundaries, and snapshot non-recursion + sibling preservation.
   - **Status: Written, NOT executed locally** (no JDK / Gradle / Android SDK installed in container).

### C. Security & Backup Hygiene — `BQ-SEC-005`, `BQ-WEB-SEC-001/002` (Phases D & E)
6. `native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt`
   - Cleared `hubPassphrase = ""` immediately inside `createEncryptedBackupLauncher` and `openEncryptedBackupLauncher`, as well as on Backup Hub dialog dismiss and Close button click.
   - Existing 6-character minimum for `.scb` export/import kept unchanged for compatibility.
7. `src/engines/agentHarnessEngine.ts`
   - Hardened `isSafeServerBaseUrl`: rejects shorthand/partial numeric IPv4 (`127.1`, `10.1`, `192.168.1`), hex/decimal integer hosts, leading-zero octets in any octet (`127.0.0.01`, `0177.0.0.1`), RFC 6598 CGNAT (`100.64.0.0/10`), multicast (`224–239.*`), reserved (`240–255.*`), and IPv6 multicast (`ff*`). Loopback (`127.0.0.1`, `localhost`, `::1`) and HTTPS `*.ts.net` remain allowed.
   - Added `generateOAuthState()` (Web Crypto CSPRNG), `constantTimeEqual()`, and optional `state` binding/verification in `buildOpenRouterAuthUrl` and `parseOAuthCallbackCode`.
8. `src/views/AiHubView.tsx`
   - Generates and binds an OAuth `state` nonce per PKCE session, validates it on callback, and clears the active PKCE preview on accepted callback to prevent replay.
9. `src/engines/__tests__/agentHarnessEngine.test.ts`
   - Added tests for shorthand/partial/leading-zero IPv4, CGNAT, multicast, reserved IPv4/IPv6, OAuth `state` valid/missing/mismatch, and `generateCodeVerifier`/`generateOAuthState` throwing when `crypto.getRandomValues` is unavailable.

### D. Resilience & Repository Cleanup (Phases F & G)
10. `src/App.tsx`
    - Wrapped lazy-loaded route and modal `<Suspense>` trees in a minimal `LazyBoundary` React error boundary with reset-on-navigation and Retry action.
11. Deleted stale `package-lock.json` (still referenced 11 removed packages and incompatible major versions; `bun.lock` is authoritative in CI).
12. `git rm public/assets/aistudio/BLOOMPLUGIN_HANDOFF_GEMINI_COMPATIBLE_e2fb5a13.pdf` on the reconciliation branch (33.2 MB unused PDF).
13. Retained `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/TimeBlockingWaveAndDial.kt` (`LIKELY_UNUSED` in runtime code, but still read by filename in `TimeBlockLifecycleParityTest.kt` and `WellnessAndNutritionAndWholeAppUiTest.kt`; cannot verify removal without Gradle).

---

## 3. Verification Executed vs Blocked

### Passed Locally
- `npx --yes tsx --test src/engines/__tests__/*.test.ts` — **49 / 49 passed** (1.84s)
- `bun install --frozen-lockfile --dry-run` — **exit 0**
- `npm run lint` (`tsc --noEmit`) — **0 errors**
- `npm run build` (`vite build`) — **succeeded in 1.01s**; entry JS `673.45 kB` (`198.69 kB` gzip); `dist/` ~`1.7 MB`
- `python3 .github/scripts/verify_agent_skills.py` — **OK** (16 skill files, 4 license files, 3 workflow docs)
- `python3 native/scripts/check_kotlin_syntax.py native/app/src` — **OK** (0 traps across 274 Kotlin files)
- `python3 native/scripts/check_static_quality.py` — **OK** (0 violations across 180 main, 92 unit test, 2 androidTest files)
- `grep -rn '\.readBytes(' native/app/src/main/java/` — **ZERO_readBytes_IN_MAIN**
- Browser smoke test (`playwright-cli`, `1440x900`, `http://localhost:3000`): `Today`, `Time Block`, `Growth`, `Insights`, `Reflect`, `AI Hub`, `Command Palette` loaded with **0 console errors / 0 warnings**; live PKCE URL included `state=`, mismatched `state` rejected, matching `state` accepted and cleared session preview.

### Blocked Locally (Requires JDK 17 / Android SDK 36 / Device / GitHub Token)
- `./gradlew :app:testDebugUnitTest --no-daemon` (including `Phase05IntegrityAndStreamingTest`)
- `./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon`
- `./gradlew :app:assembleDebug --no-daemon` / `:app:assembleRelease --no-daemon`
- Android device/emulator verification (`android` CLI)
- Download of auth-gated GitHub Actions artifacts (`17355500459`, `17355291466`)
- Pushing `phase-0-5/reconciliation-and-repair` and opening a PR to `main` (no GitHub credentials in container)

---

## 4. Next Steps for Maintainer
1. Apply `/tmp/bq_phase05_reconciliation.patch` (or push `/tmp/bq_repo` branch `phase-0-5/reconciliation-and-repair`) to a non-`main` branch on GitHub and open a PR targeting `main`.
2. Wait for `Repository Checks` and `Native Android APK` CI workflows to run on the PR — inspect the unit test and Android Lint outputs (especially any remaining failures from run `50599125116` that required the auth-gated artifacts).
3. Run the Android verification commands locally or in CI with JDK 17 + Android SDK 36 before merging.
