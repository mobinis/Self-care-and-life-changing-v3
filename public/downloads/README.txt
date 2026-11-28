Application: Cairn / BloomQuest — Small stones, steady days. (v3.5.0)
Package ID: io.github.mobinis.cairn (Schema v23)
Target Android SDK: 35 / Min SDK: 24
Architecture: Native Android Compose/WebView (:app) + React 19 / TypeScript / Vite / Tailwind CSS v4 (Ink & Ember)

Fresh Verified Deliverables:
- BloomQuest-v3.5.0-Source-and-AndroidCI.zip (5.06 MB)
  Complete fresh React/TS source (src/), synced Android Gradle project (:app + native/),
  GitHub Actions CI (.github/workflows/build-apk.yml), docs, and test suite.
  SHA-256: 2a39cc7eb989eff7f3b910d52ffdbd2b0e0dbe60203c37db8ce439c9d5f05a68

- BloomQuest-v3.5.0-Web-and-Docs.zip (1.12 MB)
  Production offline-first Web/PWA bundle (dist/) and documentation ready for deployment.
  SHA-256: 98c2ab6c9a72e43a2eed4ad15eae495bb603214618e39e3bac0bbba1e979b66a

Note on APK Compilation:
No fake .apk is synthesized. Compile a signed/debug APK using Android Studio or GitHub Actions
via .github/workflows/build-apk.yml -> ./gradlew :app:assembleRelease.
