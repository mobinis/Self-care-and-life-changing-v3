# BloomQuest — Source Snapshot Audit & Release Blockers

**Inspection date:** 2026-11-08  
**Artifact inspected:** `Self-care-and-life-changing-v3-main (2).zip` from the user's Library  
**Archive size:** 50,244,873 bytes  
**Archive SHA-256:** `97a8015a494f717494cd02e3ecf78d3deeaa3552d409c39a02ca923be25b9d8f`  
**ZIP comment / snapshot identifier:** `afd6a3d6ed402cfeb9d00a59fddb411ce0a27a0c`  
**Important:** this is a 2026-11-04 snapshot, not proof of the live connected repository on 2026-11-08. It contains no `.git` directory.

## Executive result

The source archive passes `unzip -t`, but it does not contain an APK. It contains prebuilt web ZIPs and a checksum text file that refers to an APK binary which is absent. The present environment does not contain Gradle, Android SDK/build-tools, `adb`, or installed Node dependencies, so an Android build or runtime verification could not be performed here. No code was changed in the app source and no APK was built or uploaded in this audit.

## Concrete reminder findings in this snapshot

1. `app/src/main/java/com/example/selfcarehero/MainActivity.kt` launches the React web app in a native `WebView` using `WebViewAssetLoader` and loads `https://appassets.androidplatform.net/assets/web/index.html`.
2. `src/utils/timeBlockingEngine.ts` sends checkpoint notifications through the browser `Notification` API. `src/utils/adaptiveReminderEngine.ts` also relies on browser notifications. These paths alone cannot provide reliable background alarms after the web app/process is stopped.
3. Native `app/src/main/java/com/example/selfcarehero/utils/ReminderScheduler.kt` does contain `AlarmManager` scheduling and high-importance notification channels, but it is written around a legacy native `AlertItem`/`SelfCareRepository` model.
4. In the inspected source, `MainActivity` does not instantiate that legacy repository/UI path, and no WebView-to-native reminder bridge (`addJavascriptInterface` or `WebViewCompat.addWebMessageListener`) was found. Therefore the active React reminder records do not appear to be connected to the native `AlarmManager` scheduler in this snapshot.
5. `ReminderScheduler.kt` only builds normal notifications; no dedicated full-screen alarm activity or `setFullScreenIntent(...)` path was found.
6. `app/src/main/AndroidManifest.xml` declares `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`, and `VIBRATE`, but does not declare `USE_FULL_SCREEN_INTENT`. The receiver is exported while it also has app-private reminder action filters; review and make internal actions non-exported unless a documented system contract requires otherwise.
7. The hard-reminder requirement cannot be satisfied by adding `SYSTEM_ALERT_WINDOW` as a blanket workaround. Implement explicit alarm-mode notifications and the Android full-screen-intent API with correct permission checks and fallback.

## Android project / release-path conflicts

- Root `settings.gradle.kts` includes `:app`; the root `app/build.gradle.kts` defines application ID `com.aistudio.selfcarehero.kzpvqw`, target SDK 35, versionName 1.6 and a Kotlin/Compose/WebView Android host.
- A separate nested `android/` Capacitor project is also present and has a different package identity (`com.selfcare.hero.core` in this snapshot).
- `README_RELEASE.md` says GitHub Actions and CI workflows were removed, while `RELEASE_CHECKLIST.md` refers to `.github/workflows/build-apk.yml`; `.github/` was absent from the archive and is ignored by `.gitignore`.
- The root release build disables minification and falls back to the debug signing config when a custom keystore is not available. No `.jks`, `.keystore`, or `debug.keystore` file was present in the extracted snapshot. Preserve the real signing identity from the live project; do not replace it casually.
- `BloomQuest-Restored-Checkpoint.apk.sha256` refers to `BloomQuest-Restored-Checkpoint.apk`, but no `.apk` or `.aab` was present anywhere in the source ZIP.
- `bloomquest-release.zip` and `bloomquest-dist-web.zip` are web deliverables, not native APK installers.

## Security findings to validate and fix in the live project

- `ReminderReceiver` is `android:exported="true"` and its manifest includes custom reminder actions. Treat this as a possible broadcast-spoofing path; make private receivers non-exported and validate actions/IDs.
- `app/src/main/AndroidManifest.xml` has `android:allowBackup="true"` and the snapshot has no explicit app data-extraction/backup rules. Review private journal, reminder, and account data for accidental backup exposure; keep data recoverable using protected/encrypted backups.
- `MainActivity` enables JavaScript and DOM storage (expected for the web app) and keeps file/content access disabled (good). Add a strict top-level navigation allowlist and use origin-restricted messaging if native bridge functionality is added. Avoid a broad JavaScript interface.
- `server.js` binds to `0.0.0.0`, sets `Access-Control-Allow-Origin: *`, and serves from the project root with SPA fallback. If reachable beyond a trusted development environment, it could expose repository files. It also returns absolute filesystem candidate paths from the APK status endpoint. Restrict development binding/origins, serve only allowlisted public assets, remove path disclosure, and ensure the server never ships in the APK.
- `firestore.rules` in the snapshot uses authenticated UID ownership checks for `/users/{userId}` and declared subcollections. This is a useful baseline, but it still needs cross-user and unauthenticated negative tests for every collection/path.
- A Firebase web API key is present in public client configuration/assets. This type of key is not automatically a private secret, but it must be restricted to intended APIs/projects and backed by strict Firebase rules. No service-account private key was identified in this limited pattern scan.
- `package.json` has no `package-lock.json` in the snapshot; dependencies are semver-ranged. Create and maintain a reproducible lockfile using the project's actual package manager.

## Build environment status in this inspection

| Requirement | Result | Evidence |
|---|---|---|
| ZIP integrity | PASS | `unzip -t` completed without errors |
| Git metadata | NOT AVAILABLE | No `.git` directory in archive |
| Existing APK | NOT FOUND | No `.apk` or `.aab` inside archive |
| Gradle executable | NOT AVAILABLE | `gradle` not found; wrapper distribution/cache not present |
| Android SDK | NOT AVAILABLE | `ANDROID_HOME` and `ANDROID_SDK_ROOT` unset; standard SDK paths absent |
| `adb` / `sdkmanager` | NOT AVAILABLE | Commands not found |
| Node runtime | AVAILABLE | Node v22.16.0, npm 10.9.2 |
| Node dependencies | NOT INSTALLED | No `node_modules` in archive/workspace |
| Web typecheck/build/test | NOT RUN | Dependencies not installed; no lockfile to reproduce install |
| Android build / APK install | NOT RUN | SDK/build-tools unavailable |
| Real-device hard-alarm test | NOT RUN | No Android device/emulator attached |
| Catbox / mirror upload | NOT PERFORMED | No built APK; no external upload action available in this environment |

## Required next action

Use the **live connected repository in Google AI Studio Build Mode** rather than treating this older archive as current. Paste `BloomQuest_AI_Studio_Execution_Prompt_v5.md` and upload `BloomQuest_COMPLETE_Master_Specification_and_Execution_Prompt_v5.md`. Require the agent to trace and fix the actual React-to-native reminder integration, implement full-screen hard alarms with Android's correct permission/eligibility checks, complete the bug/security/performance work, perform final integrated QA, build the correct existing package, and upload the verified APK to Catbox plus two independent mirrors.
