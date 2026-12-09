Application: Cairn (BloomQuest) — Small stones, steady days. (v3.5.0)
Package ID: io.github.mobinis.cairn (versionCode 36)
Target Android SDK: 36 / Min SDK: 26 (Pure Native Kotlin/Compose in native/)
Web Architecture: React 19 / TypeScript / Vite / Tailwind CSS v4 (Ink & Ember)

Verified Local Deliverables on Disk:
- BloomQuest-v3.5.0-Source-and-AndroidCI.zip (5,310,940 bytes / 5.06 MB)
  Complete React/TS source (src/), official native/ Kotlin Compose project (build.gradle.kts),
  GitHub Actions CI (.github/workflows/native.yml), docs, and test suite.
  SHA-256: 2a39cc7eb989eff7f3b910d52ffdbd2b0e0dbe60203c37db8ce439c9d5f05a68
  Alias archive (identical SHA-256): Cairn-v3.5.0-Complete-Release.zip

- BloomQuest-v3.5.0-Web-and-Docs.zip (3,647,906 bytes / 3.48 MB)
  Production offline-first Web/PWA bundle (dist/) and documentation ready for deployment.
  SHA-256: f765274d3bf995c926fa933089953426c0529cb1a3605086cf80c4d863a9a978
  Alias archive (identical SHA-256): Cairn-v3.5.0-Offline-Web.zip

Android APK Status:
- No compiled .apk binaries (Cairn-v3.5.0-debug.apk or Cairn-v3.5.0-release.apk) are
  currently present on local disk; JDK 17 and Android SDK are unavailable in this container.
- Build a Debug APK locally or via GitHub Actions CI (.github/workflows/native.yml);
  release APK signing remains BLOCKED until .local-signing/cairn-release.keystore is
  provided (DEC-006 / Rule 5).
