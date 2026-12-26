# Cairn Whole-App Audit & Safe-Fix Handoff (2026-12-16)

## 1. Workspace Identity & Baseline
- **Workspace Root:** `/app/applet` (mirrored to upstream `https://github.com/mobinis/Self-care-and-life-changing-v3` `main` commit `20812d9`; `.git` directory not present in container).
- **Protected Files Baseline (13/13 Verified Unchanged Before & After Edits):**
  - `native/app/src/main/AndroidManifest.xml` (`781003ed...`)
  - `native/app/build.gradle.kts` (`ba4325d3...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt` (`2ae18716...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/Entities.kt` (`2280cc76...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryDao.kt` (`10d74985...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryRepository.kt` (`2fd6b4e5...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/SettingsDataStore.kt` (`46904e15...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt` (`31146964...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/AlarmInstanceMapper.kt` (`25387eb9...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/DirectBootAlarmCodec.kt` (`42cdc87b...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/PinSecurityAndBackupEngine.kt` (`f14730b6...`)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/EncryptedBackupAndCopilotEngine.kt` (`c9b27269...`)
  - `metadata.json` (`a800f6dc...`)
- **Documented Conflicts (`DOCUMENTED-CONFLICT`):**
  1. `AndroidManifest.xml:16-17` declares `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE`, superseding older 2026-12-13 overhaul notes.
  2. `docs/quality/catalog/` (10 JSONL files / 1,450 records), root `AI_*.md`, `scripts/`, `app/`, and `android/` were deleted upstream in commit `c4042e5`. They are `NOT PRESENT` and were not regenerated.

## 2. Skill Inventory & Application
- **`ultra-mode`** (`APPLIED`): Enforced unit tests, pure-logic isolation, browser verification via Playwright, and defect-driven fix loop.
- **`computer-use`** (`APPLIED`): Verified live Web PWA on `http://localhost:3000` with headless Chromium (`0` console errors, `0` warnings).
- **`securecoder-persona`** (`APPLIED` — Tier 3 Security Audit & PoC): Audited storage encryption, SSRF/redirect boundaries, manifest/component exports, backup sanitization, and updated `walkthrough.md` with `# Security Summary` and `## PoC Verification`.
- **Other Skills (`NOT APPLICABLE` for this audit):** `firebase-integration-rpc`, `cloudsql-setup`, `gemini-api`, `google-maps-platform`, `workspace-integration`, `oauth-integration`, `figma-import`, `threejs`, `shadcn-ui`.

## 3. Platform Map
| Surface | Location | Role | Stack / Identity | Status |
|---|---|---|---|---|
| Official Native Android | `native/` | Primary offline-first mobile app | `io.github.mobinis.cairn`, `v3.6.0` (`versionCode=37`), Room v5, Kotlin 2.0.21, Compose BOM `2024.12.01`, 40 test files | Active; static-checked; Gradle `BLOCKED` (no JDK/SDK) |
| Web Preview / PWA | `src/` | Separate browser preview/companion | `cairn-native-android@3.6.0`, React 19, Vite 8, Tailwind 4, `localStorage`, 14 unit tests | Active; built, tested, Playwright-verified |
| Legacy WebView / Old Android | `app/`, `android/` | Superseded wrappers | Removed upstream (`c4042e5`) | `NOT PRESENT` |
| C# / .NET | N/A | None in repository | None | `NOT APPLICABLE` |

## 4. Product & Feature Status Matrix
| Product Area | Primary Native Owner(s) | Status | Key Observation / Action |
|---|---|---|---|
| 1. Navigation & Shell | `MainActivity.kt`, `AppShellChrome.kt`, `GlobalModals.kt` | `CONFIRMED` | Clean 5-tab + sheet routing, TalkBack headings, `imePadding()`, `48.dp` targets. |
| 2. Today & Daily Habits | `TodayScreen.kt`, `TodayModals.kt`, `XpAndStreakEngine.kt`, `SelfCareHeroWidgetProvider.kt` | `CONFIRMED` (Fixed) | Widget habit count fixed to sum `ev.c >= h.g.coerceAtLeast(1)` matching `TodayScreen`. |
| 3. Time Blocking & Focus | `TimeBlockingScreen.kt`, `TimeBlockTimerEngine.kt` | `CONFIRMED` | Persisted timer recovery on app open; circadian windows and shutdown notes intact. |
| 4. Growth & Learning Hubs | `GrowthScreen.kt`, `FeynmanRecallSection.kt`, `LifeSystemsSection.kt`, `MindMapSection.kt` | `CONFIRMED` | Plain-language UI, collision-free Mind Map, SM-2 + Feynman recall wired. |
| 5. Urge Surfing & Recovery | `UrgeSurfingScreen.kt`, `BreathProtocolEngine.kt` | `CONFIRMED` (Fixed) | Idle & `reducedMotion` infinite wave loop fixed; PIN gate + Breath Pacer XP intact. |
| 6. Reflect & Private Journal | `ReflectScreen.kt`, `JournalHubEngine.kt`, `SanctuaryViewModel.kt` | `CONFIRMED` (Fixed) | Drafts, metadata & pre-rewrite originals migrated from plaintext `SharedPreferences` to encrypted Room `companion_stores`. |
| 7. Insights & Reviews | `InsightsScreen.kt`, `AnalyticsAndReviewEngine.kt` | `CONFIRMED` | Review PIN lock (`appState.lockReviews`), 14-week heatmap, reused `Path()` charts verified. |
| 8. Alarms & Reminders | `RemindersScreen.kt`, `alarms/*`, `BootReceiver.kt` | `CONFIRMED` (Protected) | Unexported receivers, allowlisted boot actions, Direct Boot codec untouched (`13/13` hashes match). |
| 9. Cloud AI Hub & Copilot | `CloudAiHubEngine.kt`, `SanctuaryViewModelCloudAi.kt`, `CloudAiHubDialogContent.kt` | `CONFIRMED` (Fixed) | Duplicate `CopilotRoutingAndBreathEngine.kt` removed; SSRF IPv6/obfuscated IP + redirect blocking hardened; transcripts encrypted in Room; stale `(DEF-NAT-001)` removed. |
| 10. Plugins & Visual Editor | `plugins/*`, `PluginsScreens.kt`, `PluginVisualEditorScreen.kt` | `CONFIRMED` | Redacted host projections (zero journal/PIN/alarm leakage), rate-limited command broker. |
| 11. Settings, Backup & Privacy | `SettingsScreen.kt`, `SanctuaryRepository.kt`, `AndroidKeystoreJournalCipher.kt` | `CONFIRMED` (2 Protected Items Gated) | `FLAG_SECURE` on Data tab, PBKDF2 PIN + lockout, `.scb` encrypted backups; 2 protected-file error-handling risks documented below for approval. |

## 5. Ranked Confirmed Findings (12-Field Schema)

### F-01 [P0 / CONFIRMED / FIXED] Duplicate Kotlin Top-Level Declarations Break Native Compilation
- **Area:** Native Domain (`CopilotRoutingAndBreathEngine.kt` vs `EncryptedBackupAndCopilotEngine.kt` & `PinSecurityAndBackupEngine.kt`)
- **Evidence:** All 6 top-level types (`CopilotBriefingTarget`, `CopilotBriefingActionPlan`, `CopilotRoutingEngine`, `CompanionStorageContract`, `ExtractedCompanionStores`, `CompanionStateBackupBridge`) were declared twice in package `com.selfcarehero.nativeapp.domain`.
- **Impact:** Fatal Kotlin redeclaration compile failure (`./gradlew assembleDebug` / `testDebugUnitTest`).
- **Root Cause:** Leftover standalone file after types were consolidated into protected engines.
- **Fix Applied:** Deleted non-protected `native/app/src/main/java/com/selfcarehero/nativeapp/domain/CopilotRoutingAndBreathEngine.kt`; added regression check in `WholeAppOverhaulAndRoutingTest.kt`.
- **Verification:** Static Python AST/regex scan across all `654` Kotlin types now reports `0` duplicates. Native Gradle compile `BLOCKED` (no JDK).
- **Rollback:** Restore file from commit `20812d9` if ever needed (not recommended as it breaks compile).

### F-02 [P1 / CONFIRMED / FIXED] Private Journal Drafts & AI Transcripts Stored in Plaintext SharedPreferences
- **Area:** Native Security & Privacy (`SanctuaryViewModel.kt`, `SanctuaryViewModelCloudAi.kt`, `SanctuaryRepository.kt:263-285`)
- **Evidence:** Room v5 `companion_stores` AES-256-GCM methods had `0` callers; `SanctuaryViewModel` wrote `journal_hub_json` (including `rewriteOriginalBody` private journal text), `video_progress_json`, and `cloud_ai_hub_json` in plaintext to `SharedPreferences("cairn_companion_hub_v1")`. `performFactoryReset()` also never cleared Room `companion_stores`.
- **Impact:** Private journal drafts, pre-rewrite diary text, and AI conversations were persisted unencrypted on disk despite Room v5 at-rest encryption existing in `SanctuaryRepository`.
- **Root Cause:** Companion store persistence was wired to `SharedPreferences` prior to Room v5 `companion_stores` table completion and never switched over.
- **Fix Applied:** Wired `persistJournalStore()`, `persistVideoProgressMap()`, `applyRestoredCloudSession()`, `updateCloudSession()`, `hydrateAndMigrateEncryptedCompanionStores()`, and `performFactoryReset()` to Room encrypted `companion_stores` with mutex serialization, one-time legacy migration, and plaintext key purging.
- **Verification:** Static contract tests pass (`repository.loadEncryptedCompanionStore`, `saveEncryptedCompanionStore`, `deleteCompanionStore` verified in `SanctuaryViewModel.kt`). Device runtime test `NOT RUN`.
- **Rollback:** Revert `SanctuaryViewModel.kt` and `SanctuaryViewModelCloudAi.kt` hunks.

### F-03 [P1 / CONFIRMED / FIXED] Cloud AI Gateway SSRF IPv6/Obfuscated IP & HTTP Redirect Bypass + Stale Internal ID
- **Area:** Native Security (`CloudAiHubEngine.kt:531-566, 1454-1615`)
- **Evidence:** `isPrivateOrMetadataHost()` missed IPv4-mapped hex IPv6 (`::ffff:7f00:1`, `::ffff:a9fe:a9fe`), uncompressed loopback (`0:0:0:0:0:0:0:1`), IPv4-compatible `::127.0.0.1`, obfuscated numeric IPv4 (`2130706433`, `0177.0.0.1`, `127.1`), and trailing-dot `localhost.`. Both `HttpURLConnection` requests left `instanceFollowRedirects` at default `true`. Error strings leaked `(DEF-NAT-001)` and falsely claimed `INTERNET` was missing.
- **Impact:** Malicious gateway or crafted URL could bypass SSRF allowlisting via alternate IP notation or `302` redirect to internal/cleartext hosts; confusing error messages shown to users.
- **Fix Applied:** Hardened `isPrivateOrMetadataHost()` (IPv6 literal parsing via `InetAddress` only when `:` is present so zero DNS lookups occur on hostnames; strict numeric IPv4 parsing), set `instanceFollowRedirects = false` and rejected `3xx` responses, removed `(DEF-NAT-001)`, and added 8 regression assertions in `CloudAiHubEngineTest.kt`.
- **Verification:** Static contract checks pass; JUnit execution `BLOCKED` (no JDK).
- **Rollback:** Revert `CloudAiHubEngine.kt` and `CloudAiHubEngineTest.kt` hunks.

### F-04 [P1 / CONFIRMED / FIXED] Home-Screen Widget Inflates Multi-Count & Undone Habit Totals
- **Area:** Native Widget (`SelfCareHeroWidgetProvider.kt:44`)
- **Evidence:** Used `state.ev.any { it.n == h.id && it.d == today }`, marking partial multi-count habits (`h.g > 1`) and decremented/undone habits (`sum(c) <= 0`) as completed, diverging from `TodayScreen.kt:205-211`.
- **Fix Applied:** Summed `ev.c` per habit ID for `today` and checked `(habitCountsToday[h.id] ?: 0) >= h.g.coerceAtLeast(1)`.
- **Verification:** Static check passed; Android widget runtime `NOT RUN`.
- **Rollback:** Revert `SelfCareHeroWidgetProvider.kt:44-52`.

### F-05 [P1 / CONFIRMED / FIXED] Urge Surfing Wave Runs Unbounded Animation Loop While Idle or Under Reduced Motion
- **Area:** Native Performance / Accessibility (`UrgeSurfingScreen.kt:121-126`)
- **Evidence:** `LaunchedEffect(style.reducedMotion)` ran `while (true)` forever even when `running == false` and even when `style.reducedMotion == true`.
- **Impact:** Continuous CPU/GPU redraws and battery drain on Galaxy M31s while reading urge logs or using Reduced Motion.
- **Fix Applied:** Changed to `LaunchedEffect(running, style.reducedMotion)` executing the loop only when `running && !style.reducedMotion`.
- **Verification:** Static check passed; Compose runtime/device check `NOT RUN`.
- **Rollback:** Revert `UrgeSurfingScreen.kt:121-128`.

### F-06 [P1 / CONFIRMED / APPROVAL-GATED — DO NOT EDIT] Silent Data Reset on Vault Decrypt/Decode Error
- **Area:** Protected Native Data (`SanctuaryRepository.kt:33-61` — PROTECTED)
- **Evidence:** `ensureInitialized()` catches any `Exception` during `atRestCipher.decrypt()` or JSON decoding and calls `persistFullState(SeedDataFactory.createInitialState())`, overwriting the user's vault permanently.
- **Proposed Repair (Requires Approval):** Quarantine the corrupt/unreadable payload into a recovery table or surface a blocking recovery state (`_stateLoadError` with retry / encrypted backup restore) instead of overwriting the primary vault row.

### F-07 [P2 / CONFIRMED / APPROVAL-GATED — DO NOT EDIT] Silent Plaintext Fallback on Keystore Encrypt Error
- **Area:** Protected Native Crypto (`AndroidKeystoreJournalCipher.kt:59-62` — PROTECTED)
- **Evidence:** `encrypt()` catches all `Throwable` and silently returns unencrypted `plainText`.
- **Proposed Repair (Requires Approval):** Fail closed or surface an explicit encryption-degraded state and avoid silently storing sensitive journals/companion stores in plaintext.

### F-08 [P2 / CONFIRMED / NEEDS DECISION] ~106 MB of Tracked Binary Archives Still on GitHub `main`
- **Area:** Repository Hygiene
- **Evidence:** `bloomquest-release.zip` (24 MB), `BloomQuest-Restored-Checkpoint-Android.zip` (24 MB), `public/downloads/BloomQuest-App-Release.zip` (24 MB), `public/assets/aistudio/BLOOMPLUGIN_HANDOFF_GEMINI_COMPATIBLE_e2fb5a13.pdf` (34.8 MB).
- **Proposed Action:** Requires explicit owner decision before deleting tracked artifacts; prefer GitHub Releases for APKs/ZIPs.

### F-09 [P2 / CONFIRMED / RESOLVED] Cloud AI Default Gemini Model IDs (`gemini-2.5-flash`)
- **Area:** Cloud AI Hub (`CloudAiHubEngine.kt:264`, `SanctuaryViewModelCloudAi.kt:141`, `CloudAiHubEngineTest.kt:76`)
- **Evidence:** Fictional IDs (`gemini-4-hydrogen`, `gemini-helium`, `gemini-3.5-flash-lite`, `gemini-4-neon`, `gemini-4-carbon`) replaced with production catalog: default `gemini-2.5-flash`, free `gemini-2.5-flash-lite` + `gemini-2.0-flash`, paid `gemini-2.5-pro` labeled `(Paid Key)`. All test assertions updated (commit `75bd775`).
- **Proposed Action:** None — resolved; CI re-run pending on `main`.

## 6. Verification Matrix (Post-Last-Edit)
| Check | Scope | Result | Notes |
|---|---|---|---|
| Protected SHA-256 Hashes (13 files) | Native + `metadata.json` | **PASS** | 13/13 byte-for-byte match |
| Static Kotlin Duplicate-Type & Color Scan | `native/app/src/main/java` | **PASS** | 654 types, 0 duplicates, 0 raw colors outside `ui/theme/` |
| Static Source Contract Verification | `WholeAppOverhaulAndRoutingTest` + `WholeAppPolishContractTest` | **PASS** | All key symbols & deleted duplicates confirmed |
| `npm test` | Web domain & sanitizer engines | **PASS** | 14/14 tests passing |
| `npm audit --omit=dev --audit-level=moderate` | Web runtime dependencies | **PASS** | 0 vulnerabilities |
| `tsc --noEmit` + `vite build` (`compile_applet` + `lint_applet`) | Web TypeScript & bundle | **PASS** | Verified cleanly |
| Playwright Headless Chromium (`http://localhost:3000`) | Web live UI | **PASS** | 0 console errors, 0 warnings |
| `./gradlew testDebugUnitTest assembleDebug lintDebug` | Native Android JVM/APK | **BLOCKED** | No JDK or Android SDK in container |
| Android Emulator / Galaxy M31s On-Device Tests | Native Runtime, Alarms, Direct Boot, Widget | **NOT RUN** | Requires GitHub Actions / local workstation + Galaxy M31s |

## 7. Next Actions for Owner
1. **Run Native CI / Gradle Build:** Sync these changes to GitHub `main` and trigger `.github/workflows/native.yml` to run `./gradlew testDebugUnitTest assembleDebug` and verify all 40 JUnit test files + APK build pass.
2. **Approve Protected-File Hardening (Optional Follow-Up):** Confirm if you want F-06 (`SanctuaryRepository.kt`) and F-07 (`AndroidKeystoreJournalCipher.kt`) hardened against silent vault wipe and plaintext fallback.
3. **Decide Binary Bloat & Model IDs (Optional Follow-Up):** Confirm deletion of the ~106 MB tracked ZIPs/PDF (F-08) and whether to update Cloud AI default model IDs (F-09).
