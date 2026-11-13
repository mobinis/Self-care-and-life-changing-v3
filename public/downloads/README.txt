Application: BloomQuest (Self-Care & Life Sanctuary)
Package ID: com.aistudio.selfcarehero.kzpvqw (versionCode 2, versionName 1.7-v5, Schema v22)
Target Android SDK: 35 / Min SDK: 24
Architecture: Native Android Compose/WebView (:app) + React 19 / TypeScript / Vite / Tailwind CSS v4

Included Verified Deliverables:
- BloomQuest-Restored-Checkpoint-Android.zip (10.00 MB)
  Complete Android Studio / Gradle (:app) project with synced app/src/main/assets/web/ bundle
  and GitHub Actions CI workflow (.github/workflows/build-apk.yml).
  SHA-256: 758f5693611554a204ea7da503826f11cf607e366e9e9b505e1f0701090885e1

- bloomquest-release.zip (0.91 MB)
  Production offline-first Web/PWA bundle.
  SHA-256: edf24ff9f21c795c47fd51c75079779d0ee059eb2686d6670345bdfd074089fc

Note on APK Compilation:
No binary .apk file is synthesized or mocked in this package. Compile a signed/debug APK using
Android Studio or GitHub Actions (.github/workflows/build-apk.yml -> ./gradlew :app:assembleRelease).
