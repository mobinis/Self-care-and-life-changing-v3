# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-08 (Post Step 7 Verification & APK Closeout)

---

## 1. Environment Reality (Observed `2026-12-08`)

- **Workspace:** `/app/applet` (`.git` absent; `native/local.properties` absent).
- **Java / Android Toolchain:** OpenJDK 17 (`17.0.21.1` at `/usr/lib/jvm/java-17-openjdk-amd64`) and Android SDK (`/opt/android-sdk`: `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`) provisioned in container.
- **Native Debug APK:** `native/app/build/outputs/apk/debug/app-debug.apk` (`24M`), freshly assembled after all Steps 1–7 Ink & Ember edits and signature-verified with `apksigner verify --verbose`.

---

## 2. Verified Checks (`2026-12-08`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `JAVA_HOME=... ANDROID_HOME=... ./gradlew -p /app/applet/native :app:compileDebugKotlin --no-daemon --console=plain` | All native Kotlin sources | `BUILD SUCCESSFUL` | Clean 0 errors across all UI, theme, and domain files |
| `JAVA_HOME=... ANDROID_HOME=... ./gradlew -p /app/applet/native :app:lintDebug --no-daemon --console=plain` | Native Android lint | `BUILD SUCCESSFUL` | Exited `0` |
| `JAVA_HOME=... ANDROID_HOME=... ./gradlew -p /app/applet/native :app:assembleDebug --no-daemon --console=plain` | Native Debug APK (`io.github.mobinis.cairn`) | `BUILD SUCCESSFUL` | Built `native/app/build/outputs/apk/debug/app-debug.apk` (`24M`) |
| `/opt/android-sdk/build-tools/36.0.0/apksigner verify --verbose native/app/build/outputs/apk/debug/app-debug.apk` | Debug APK signature | `Verifies` (exit `0`) | v2 & v3 schemes `true`; `Number of signers: 1` |
| `./gradlew -p /app/applet/native :app:testDebugUnitTest --tests WholeAppPolishContractTest --tests NativeIdentityContractTest` | Native UI polish & identity contracts | `15/15 PASSED` | `WholeAppPolishContractTest` (`5/5`) + `NativeIdentityContractTest` (`10/10`) |
| `./gradlew -p /app/applet/native :app:testDebugUnitTest --no-daemon --console=plain` | Full native unit test suite (`32` suites) | `230/248 PASSED` (`30/32` suites green) | `18` pre-existing Phase-4 plugin-platform drift failures isolated to `PluginPlatformContractTest` (`16/73`) and `PluginHostRobolectricTest` (`2/4`); all alarm, DirectBoot, Room migration, security, Today, TimeBlocking, Growth, SelfTest, and UI polish suites passed `100%` |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media Web files | `EXIT 0` | Intact |
| `npx tsc --noEmit` | Web TypeScript typecheck | `EXIT 0` | 0 errors |
| `npm test` | Web Node test suite | `348/348 PASSED` (`47/47` suites) | 0 failed, 0 skipped |

---

## 3. Protected Boundaries & Contract Cleanliness

- Verified `native/local.properties` does not exist (`test ! -e native/local.properties`).
- Verified `WholeAppPolishContractTest.noRawHardcodedWhiteBlackHexOrBlackWeightOutsideTheme` passed (`0` forbidden `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` tokens outside `ui/theme/`).
- Protected files (`alarms/*`, `DirectBootAlarmCodec.kt`, `data/*`, `schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `src/types/index.ts`, and all 7 `verify:alarm-lock` Web files) remained untouched.
