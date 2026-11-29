Application: Cairn — Small stones, steady days. (v3.5.0, versionCode 36)
Package ID: io.github.mobinis.cairn
Target Android SDK: 36 / Min SDK: 26
Architecture: Pure Native Kotlin + Jetpack Compose + Room + WorkManager + AlarmManager (zero WebView)

Verified Native Android APKs (compiled and tested here; physical alarm hardware still needs phone test):
- Cairn-v3.5.0-release.apk (3,298,493 bytes / 3.15 MB, R8 minified & resource-shrunk, V2+V3 signed)
  SHA-256: a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4
  Signing Cert SHA-256: 5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df
  Gofile Mirror: https://gofile.io/d/hOSD9Z7w

- Cairn-v3.5.0-debug.apk (22,124,640 bytes / 21.10 MB, debug-signed)
  SHA-256: ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152
  Gofile Mirror: https://gofile.io/d/hOSD9Z7w

Build Verification:
- ./native/gradlew -p native testDebugUnitTest: 122/122 passed (0 failures, 0 ignored)
- ./native/gradlew -p native lintDebug: 0 errors
- aapt2 dump badging: io.github.mobinis.cairn v36 (3.5.0), label 'Cairn', launchable-activity MainActivity
- apksigner verify: V2+V3 verified
- zipalign -c -P 16 -v 4: Verification successful
- Web assets / WebView check: 0 bundled web assets, 0 WebView usage in native/

On-Phone Navigation to Device Self-Test:
  More Utilities -> Settings & Themes -> Device self-test & checklist -> Run everything
