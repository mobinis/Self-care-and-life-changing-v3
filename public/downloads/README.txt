Application: BloomQuest (Self-Care & Life Sanctuary)
Package ID: com.aistudio.selfcarehero.kzpvqw (versionCode 2, versionName 1.7-v5, Schema v22)
Target Android SDK: 35 / Min SDK: 24
Architecture: Native Android Compose/WebView (:app) + React 19 / TypeScript / Vite / Tailwind CSS v4

Included Verified Deliverables:
- BloomQuest-Restored-Checkpoint-Android.zip (2.53 MB)
  Complete Android Studio / Gradle (:app) project with synced app/src/main/assets/web/ bundle
  and GitHub Actions CI workflow (.github/workflows/build-apk.yml).
  SHA-256: 5fa3136164726cb0fbd3f0a6e60451ca121bf5489855faee55097ed62a91ea67

- bloomquest-release.zip (1.01 MB)
  Production offline-first Web/PWA bundle.
  SHA-256: cc57f31f998bb9d301320a3463ad61a83516903807cb43c2819954d70e67176d

Note on APK Compilation:
No binary .apk file is synthesized or mocked in this package. Compile a signed/debug APK using
Android Studio or GitHub Actions (.github/workflows/build-apk.yml -> ./gradlew :app:assembleRelease).
