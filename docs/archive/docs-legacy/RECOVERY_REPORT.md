# RECOVERY_REPORT.md — Step 0 Triage & Wrong-APK Root Cause

Date: 2026-11-25  
Target Project: `/native/` (`com.aistudio.selfcarehero.kzpvqw.native`, Kotlin + Jetpack Compose + Material 3)

---

## 1. Step 0 Merge-Damage & File Inventory Triage

Checked `/docs/` and `/native/` against Step 0's required files:

| Expected File | Actual Workspace State | Status |
|---|---|---|
| `docs/HARDENING.md` | Exists (144 lines) | Intact |
| `native/.../alarms/AlarmWatchdogWorker.kt` | Exists (1,905 B) | Intact |
| `native/.../alarms/DeviceProtectedAlarmStore.kt` | Exists (7,636 B, contains `object DirectBootAlarmCodec`) | Intact |
| `native/.../alarms/AlarmRingingService.kt` | Exists (19,872 B) | Intact |
| `native/.../alarms/NativeAlarmScheduler.kt` | Exists (44,592 B) | Intact |
| `native/.../alarms/AlarmReceiver.kt` | Exists (21,094 B) | Intact |
| `native/.../alarms/BootReceiver.kt` | Exists (4,496 B) | Intact |
| `native/.../alarms/HardAlarmActivity.kt` | Exists (23,607 B) | Intact |
| `native/.../data/AlarmInstanceMapper.kt` | Exists (1,601 B) | Intact |
| `native/.../domain/AlarmStateMachine.kt` | Exists under consolidated name `AlarmInstanceStateMachine.kt` (16,315 B) | Intact (consolidated name) |
| `native/.../domain/AlarmRingingPolicy.kt` | Exists (3,763 B) | Intact |
| `native/.../domain/AlarmPermissionPolicy.kt` | Exists (9,361 B) | Intact |
| `native/.../domain/AlarmWatchdogEvaluator.kt` | Exists under consolidated name `AlarmWatchdogPolicy.kt` (3,937 B) | Intact (consolidated name) |
| `native/.../domain/DirectBootAlarmCodec.kt` | Exists inside `alarms/DeviceProtectedAlarmStore.kt` (`object DirectBootAlarmCodec`) | Intact (consolidated location) |
| Alarm & Domain Tests (`native/.../test/...`) | 19 JUnit 4 test files present (`AlarmInstanceStateMachineTest`, `AlarmRingingPolicyTest`, `AlarmPermissionPolicyTest`, `AlarmWatchdogPolicyTest`, `DeviceProtectedAlarmStoreTest`, `AdaptiveReminderAndAlarmMathTest`, `AlarmEventAndDiagnosticTest`, `SelfTestEngineAndReportTest`, etc.) | Intact |

**Environment / Build Verification Boundary:**  
This workspace container has **no JDK (`java`/`javac`), no `kotlinc`, no Gradle runtime, and no Android SDK (`ANDROID_HOME`)**. Therefore `testDebugUnitTest` and `assembleDebug` cannot execute in this sandbox (`"written, not compiled"` here) and must run on GitHub Actions (`.github/workflows/native.yml`) or a local machine with JDK 17 + Android SDK 36.

---

## 2. Root Cause: How the Wrong WebView-Wrapper APK Happened

This repository historically accumulated **three separate Android subprojects**, two of which packaged the React/Vite `dist/` bundle inside a WebView:

1. **`app/` (`com.aistudio.selfcarehero.kzpvqw`)** — Legacy Kotlin WebView host bundling `app/src/main/assets/web/`.
2. **`android/` (`com.bloomquest.app`)** — Capacitor WebView wrapper bundling `android/app/src/main/assets/public/` (built on every push to `main` by `.github/workflows/build-apk.yml` via `npm run cap:sync`).
3. **`scripts/build_real_apk.sh` / `tmp/build_real_apk.sh` -> `build_apk_tmp/`** — Legacy shell script that compiled a single `MainActivity.java` WebView shell (`com.bloomquest.sanctuary`) over `dist/` using `android-23/android.jar` + `dx` and copied it to `public/downloads/BloomQuest-v2.5.0.apk`.

Whenever Capacitor (`build-apk.yml` / `cap:sync`) or `scripts/build_real_apk.sh` was used instead of `.github/workflows/native.yml` (`native/`), the resulting APK shipped the WebView shell (`dist/`) instead of the true Kotlin/Compose app in `native/`.

---

## 3. Gaps Observed in `native/` Against `docs/ANDROID_COMPLETENESS_CHECKLIST.md`

1. **Step 2 (Identity Proof & Contract Tests):**
   - `SettingsScreen.kt` currently has sub-tabs `profile | themes | security | rewards | backup | selftest` — lacks a dedicated **About** section displaying `name`, `"Native build"`, `versionName (versionCode)`, compile-time `BUILD_TIME`, and compile-time `SOURCE_HASH`.
   - `native/app/build.gradle.kts` does not yet inject `BUILD_TIME_UTC` / `SOURCE_HASH` into `BuildConfig`, and no contract test currently fails if `WebView` / web assets appear in `native/` or if Settings lacks the self-test entry.
2. **Step 3 (Full Section 2 Device Self-Test):**
   - `SelfTestEngine.kt` + `DeviceSelfTestRunner.kt` currently implement `A01–A13`, `B1–B6`, `C01–C12`, plus trigger drift (`driftMs`), `EXTRA_PREVIEW_ONLY`, and JSON/Markdown export.
   - Missing vs. Checklist Section 2: full **AD1–AD20** deep alarm suite (specifically missing AD11 Bluetooth/wired audio route check, AD12 standalone vibrator check, AD13 FSI + keyguard read, AD14 1-second silent `AlarmRingingService` FGS probe, AD15 wake-lock acquire/release verification, AD16 snooze persistence round-trip, AD17 same-minute collision check, AD19 battery standby bucket + Doze check, AD20 clear+restore simulation), **Feature Test Registry** across every `docs/PARITY.md` feature with `"X of Y features covered"` meter + red `NOT COVERED` flags, **Programmatic Screen Tour** with crash-recovery persistence, full **GD1–GD20** guided suite + extended **My Checklist**, and identity-prefixed plain-text **Copy / Share report**.
3. **Step 4–6 (APK Identity Gate & 160-Item Audit):**
   - Must pass Gradle + `aapt2` / `unzip` / `apkanalyzer` / `apksigner` / `zipalign` gate on CI/SDK before any tester APK is handed out, followed by full `docs/ANDROID_COMPLETENESS.md` 160-item ledger and P0 -> P1 -> P2 batches.
