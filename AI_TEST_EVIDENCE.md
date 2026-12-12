# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-11 (Chunked OpenJDK 17 + `kotlinc 2.0.21` Native JVM Verification + Full Web/Parity Audit)

---

## 1. Environment Reality (Observed `2026-12-11`)

- **Workspace & Container Hardware:** `/app/applet` (`.git` absent; `native/local.properties` absent). Cloud Run sandbox has `4,096 MiB` RAM / `0` swap on an in-RAM `overlay` `/` filesystem (`~2,623 MiB` free) and NO external cloud/Git CLI tools (`gh`, `gcloud`, `aws`, `az`, `ssh`, `docker`, `podman` absent).
- **Toolchain Installed (Per User Authorization):** Installed lightweight **OpenJDK `17.0.21.1`** (`openjdk-17-jdk-headless`) + **`kotlinc 2.0.21`** (`/opt/kotlin-cli`, `90 MiB`) + Maven Central JARs (`/tmp/kotlinc_deps`, `2.5 MiB`: `junit-4.13.2`, `hamcrest-core-1.3`, `kotlinx-serialization-{core,json}-jvm-1.7.3`, `kotlinx-coroutines-core-jvm-1.9.0`) inside safe `< 100 MiB` RAM-overlay bounds. Full Android SDK 36 + AGP + KSP Gradle daemon (`1.5 GiB+` disk cache + heap) still cannot run inside `4,096 MiB / 0 swap` without container OOM, and must execute on GitHub Actions (`.github/workflows/native.yml`) or an external `>= 8 GiB` host.
- **Static Kotlin Integrity Verification:** Python lexical brace checker passed across all **`135/135` `.kt` files** (`0` unbalanced braces or unclosed strings), `0` raw `Color.White`/`Color.Black`/`Color(0x`/`FontWeight.Black` violations outside `ui/theme/` and test sources. Note unused `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` (`19,635` B, 0 imports) sits untouched on disk.

---

## 2. Verified Checks (`2026-12-11`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `kotlinc 2.0.21` (`-Xplugin=kotlinx-serialization-compiler-plugin.jar`, stubbed `android.media.*` & theme UI types) | `33/34` `domain/*.kt` (excl. Android-Context `LocalCrashReporter.kt`), `9/9` `plugins/*.kt`, `ui/theme/{Color,Type,ThemePresets}.kt` | **`COMPILE PASS` (`0` errors)** | Verified zero Kotlin/serialization compile errors across Phases 1–8 domain, plugin & theme config modules |
| `org.junit.runner.JUnitCore` (`PluginPlatformContractTest`, JVM 17, `CWD = native/app`) | Tests `#01–#90` (`87` `@Test` methods) | **`PASS` (`87 / 87`)** | Caught & fixed 4 compiler errors (`#35`, `#48`, `#77`, `#88`), 6 stale `docs/plugin-context/` files, and stale Phase 1–4 assertions (`#01`, `#46`, `#47`, `#59`, `#63`, `#74`, `#75`, `#77`) |
| `org.junit.runner.JUnitCore` (`22` Domain, Time Blocking, Alarm Policy, Self-Test & Parity suites, JVM 17) | `WholeAppPolishContractTest`, `EncryptedBackupAndGrowthLabTest`, `DirectBootAlarmStoreTest`, `TodayAndNavigationParityTest`, `TimeBlockLifecycleParityTest`, `TimeBlocking*` (`4` suites), `DateTimeAndHorizonTest`, `LifeSystems*`, `Feynman*`, `MindMap*`, `ScienceEngines*`, `RelationshipAndAnalyticsTest`, `XpStreakAndSm2Test`, `CalendarGridAndShutdownSyncTest`, `Alarm*PolicyTest` (`3`), `MediaAndSoundPolicyTest`, `SelfTestEngineAndReportTest` | **`PASS` (`121 / 121`)** | `0` failures (`3.294s`) — **Total live JVM 17 verified: `208 / 208` across `23` suites** |
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge/media files | **`PASS` (`7 / 7`)** | Exact baseline SHA-256 match |
| `npx tsc --noEmit` | Web TypeScript typecheck | **`PASS` (`0` errors)** | Zero compilation errors across `src/` & `tests/` |
| `npm test` | Full Web Node test suite (`52` files / `50` suites) | **`PASS` (`375 / 375`)** | Includes `pluginPlatformParity.test.ts` through `pluginPhase8Parity.test.ts` (`5/5`), `0` failed, `0` skipped |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Claim vs Reality + Asset Bundle Hygiene (`4` suites) | **`PASS` (`23 / 23`)** | Clean pass across all 4 audit suites; `app/src/main/assets/web/` contains no retained ZIP bloat |
| `npm run build`, `compile_applet` & `lint_applet` | Production Vite + Workbox PWA build (`26` precache entries) & lint | **`PASS`** | Re-run cleanly after all Phase 8 & test/context updates |
| `playwright-cli` (`1440x900` & `390x844`) | Live headless Chromium runtime audit on `http://localhost:3000` | **`PASS` (`0` errors / `0` warnings)** | `hOverflow: 0`, `bodyBg: rgb(246, 245, 242)` Ink & Ember paper |
| Full AGP / Android SDK 36 (`10` Android/Room/Robolectric/`BuildConfig` suites, Compose UI screens, `:app:lintDebug`, `:app:assembleDebug` / `Release`) | `AdaptiveReminderAndAlarmMathTest`, `AlarmEventAndDiagnosticTest`, `AlarmInstanceStateMachineTest`, `DeviceProtectedAlarmStoreTest`, `PinSecurityBackupMigrationTest`, `Chunk3UiAndWidgetContractTest`, `PluginHostRobolectricTest`, `RoomMigrationContractTest`, `NativeIdentityContractTest`, `SkeletonSanityTest`, APK packaging & signing | **`BLOCKED` (CI / External `>= 8 GiB` Host)** | Sandbox `4 GiB / 0 swap` RAM-overlay OOMs at `:app:kspDebugKotlin`; zero remote cloud/Git CLI tools; `.local-signing/` keystore absent |
| Physical Device / Emulator / TalkBack / `GD1–GD20` | Real Android hardware & accessibility | **`NOT_RUN`** | Requires emulator or physical Android phone |

---

## 3. Protected Boundaries Verified Intact (`2026-12-11`)

- Confirmed `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`12` files), `data/*`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `native/app/build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `3.5.0`), `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), `app/` Java/Gradle sources, and all `7` `verify:alarm-lock` Web files remain untouched.
