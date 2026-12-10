# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-09 06:50 PST (Phase 5 Area 3 Parity & Full Native + Web Closeout)

---

## 1. Environment Reality (Observed `2026-12-09`)

- **Workspace:** `/app/applet` (`.git` absent; `native/local.properties` absent — `test ! -e native/local.properties` confirmed).
- **Java / Android Toolchain:** OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`), Android SDK (`/opt/android-sdk`: `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`, `build-tools;34.0.0`), Gradle `8.10.2`.
- **Native Debug APK:** `native/app/build/outputs/apk/debug/app-debug.apk` (`26M`), freshly compiled, packaged, signature-verified with `apksigner`, and badged with `aapt2`.

---

## 2. Verified Checks (`2026-12-09`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `./gradlew -p native :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --no-daemon --max-workers=2 --console=plain` | All native main & test Kotlin sources | `BUILD SUCCESSFUL` | Zero compiler errors (`3m 16s`) |
| `./gradlew -p native :app:testDebugUnitTest --no-daemon --max-workers=2 --console=plain` | Full native JUnit & Robolectric suite (`33` files) | `247 / 247 PASSED` | `0` failed, `0` errors, `0` skipped (`PluginPlatformContractTest 73/73`, `PluginHostRobolectricTest 4/4`, `NativeIdentityContractTest 10/10`, `WholeAppPolishContractTest 6/6`, `RelationshipAndAnalyticsTest 4/4`, `TimeBlockLifecycleParityTest 12/12`, plus all alarm/DirectBoot/Room/self-test suites) |
| `./gradlew -p native :app:assembleDebug --no-daemon --max-workers=2 --console=plain` | Debug APK (`io.github.mobinis.cairn`) | `BUILD SUCCESSFUL` | Produces `native/app/build/outputs/apk/debug/app-debug.apk` (`26M`) |
| `apksigner verify --print-certs --verbose native/app/build/outputs/apk/debug/app-debug.apk` | APK v2/v3 signing certificate | `Verifies` (exit `0`) | v2 `true`, v3 `true`, 1 signer (`CN=SelfCareHero Debug`), SHA-256 `1d7d2ecb97...` |
| `aapt2 dump badging native/app/build/outputs/apk/debug/app-debug.apk \| head -n 20` | Package metadata & label | `EXIT 0` | `io.github.mobinis.cairn`, `versionCode='36'`, `versionName='3.5.0'`, `compileSdkVersion='36'`, `minSdkVersion='26'`, `targetSdkVersion='36'`, `application-label:'Cairn'` |
| `./gradlew -p native :app:lintDebug -Pandroid.lint.checkTestSources=false -x lintAnalyzeDebugUnitTest -x lintAnalyzeDebugAndroidTest` | Android Lint on `native/app` main sources (`lint-results-debug.xml`) | `0` Errors / `0` Fatal | `58` Warnings, `1` Information (HTTP exec stream exceeded 6m during `:app:lintAnalyzeDebug`, then finished cleanly writing `lint-results-debug.xml` inspected via Python) |
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge/media files | `EXIT 0` | Intact |
| `npx tsc --noEmit` & `lint_applet` | Web TypeScript typecheck | `EXIT 0` | `0` errors |
| `npm test` | Web Node test suite (`47` suites) | `354 / 354 PASSED` | `0` failed, `0` skipped |
| `compile_applet` | Web Vite production bundle | `Build succeeded` | Clean |
| `playwright-cli` (`--browser=chromium`, desktop `1440x900` & mobile `390x844`) | Today, Stats (`Radar Balance`, `Deep Analytics`), Settings Dark Mode + Mobile reflow | `PASS` | `0` console errors, `0` console warnings across `r1-today-desktop.png`, `r1-stats-radar-desktop.png`, `r1-settings-dark-desktop.png`, `r1-mobile.png` |

---

## 3. Protected Boundaries & Contract Cleanliness

- Confirmed `test ! -e native/local.properties` passes cleanly (`NO_LOCAL_PROPS_OK`).
- Confirmed `WholeAppPolishContractTest` (`6/6` passed): zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`, plus full Area 3 contracts (`dashPathEffect`, `"70% benchmark"`, `"Max: $maxLabel"`, `Unified14WeekHeatmapCard`, `Role.Checkbox`, `countPlaceholderItems`, `"Open Life Systems Guide"`, `"UX-01 ExactAlarm"`, `"UX-02 Schema"`, `"100% On-Device"`).
- Confirmed protected modules (`alarms/*`, `DirectBootAlarmCodec.kt`, `data/*`, `schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `.local-signing/`, `src/types/index.ts`, and all 7 `verify:alarm-lock` Web files) remained untouched.
