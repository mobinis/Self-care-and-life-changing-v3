# Continuation Prompt — Cairn / BloomQuest v3.5.0 (Post-Phase 8 -> Milestone 24)

Use this exact prompt in your next running session or CI/build environment after syncing `/app/applet`:

```text
Continue Cairn / BloomQuest (io.github.mobinis.cairn, namespace com.selfcarehero.nativeapp, version 3.5.0, versionCode 36) in /app/applet from verified Phase 8 completion into Milestone 24 (Native Android Verification, Release Signing & Physical Device QA).

Before editing anything, read:
- AI_CURRENT_STATE.md
- PROJECT_STATUS.md
- AI_TEST_EVIDENCE.md
- AI_BLOCKERS_AND_UNKNOWNs.md
- docs/PHASE_8_REPORT.md
- AI_SESSION_LOGS/2026-12-11_1856_snapshot-reconciliation-and-verification.md

Verified Ground Truth on Disk (as of 2026-12-11):
1. All core features, Time Blocking Slices 1–2, Native Ink & Ember Overhaul (Areas 1–3), and BloomPlugin Platform Phases 0–8 are COMPLETE on Web and COMPLETE_ON_DISK on Native:
   - Web checks pass: `npm run verify:alarm-lock` (7/7), `npx tsc --noEmit` (0 errors), `npm test` (375/375 across 50 suites / 52 files), `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` (23/23 across 4 suites), `npm run build`, `compile_applet`, `lint_applet`, and headless Chromium (`playwright-cli`, 0 console errors/warnings, 0px overflow).
   - Native Kotlin (`135/135` `.kt` files) passes lexical brace & Ink & Ember token hygiene checks on disk, including `ThemePresets.kt`, `Theme.kt`, `Type.kt`, `MainActivity.kt`, and `PluginPlatformContractTest.kt` (#01–#90).
   - Note: `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` (`19,635` B, unused duplicate with 0 imports) sits untouched on disk; confirm before deleting if Gradle flags anything.
2. Protected Boundaries (NEVER MODIFY):
   - `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (all 12 files) & `DirectBootAlarmCodec.kt`
   - `native/app/src/main/java/com/selfcarehero/nativeapp/data/*` & `native/app/schemas/*` (Room v4)
   - `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/gradle.properties`
   - `.local-signing/` (never auto-generate a fake release keystore), `native/debug-only.keystore`
   - `src/types/index.ts`, `src/services/storagePersistence.ts` (`STORAGE_VERSION = 25`), `metadata.json` (`"name": "BloomQuest"`), and all 7 Web `verify:alarm-lock` files.
   - Never create `native/local.properties` inside committed workspace; ensure `test ! -e native/local.properties`.

Toolchain Rule:
- Do NOT install JDK 17, Android SDK 36, Gradle, or adb automatically unless I explicitly authorize it, AND do NOT run full AGP/KSP Gradle daemon builds on a 4 GiB RAM / 0-swap container (OOMs at `:app:kspDebugKotlin`).

Execute Milestone 24 (when in CI `.github/workflows/native.yml` or an authorized >= 8 GiB RAM workstation with JDK 17 + Android SDK 36):
1. Native Build, Unit/Robolectric Tests (#01–#90+), & Lint:
   - Run `./gradlew -p native :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`.
   - Fix any real compiler, test, or lint errors cleanly without breaking protected subsystems or Ink & Ember rules.
2. Signed APK Verification (`DEC-006`):
   - Only if offline `.local-signing/cairn-release.keystore` is mounted, run `./scripts/build_native_signed_apk.sh` and verify with `apksigner verify --print-certs --verbose` and `aapt2 dump badging`.
3. S9.8 Fresh-AI External Benchmark & Physical Device QA (`needs phone test`):
   - Test exported `cairn-ai-context_v3.5.0_*.md` round-trip in an external AI session (Tier-1 sample + unsupported capability fail-closed check).
   - Run physical device checklists (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `docs/PHONE_TEST_LIST.md`) covering Direct Boot alarms, Doze/DND, TalkBack, 2.0x text scaling, Dark Mode, and process-death recovery.
4. Closeout:
   - Re-run `npm run verify:alarm-lock`, `npm test`, `compile_applet`, and `lint_applet`, and update `AI_CURRENT_STATE.md`, `AI_TEST_EVIDENCE.md`, `PROJECT_STATUS.md`, `AI_CHANGE_LEDGER.md`, and `AI_SESSION_LOGS/`.
```
