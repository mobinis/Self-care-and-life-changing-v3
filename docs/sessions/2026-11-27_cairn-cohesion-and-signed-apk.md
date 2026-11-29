# Session Log: 2026-11-27 — Cairn Cohesion Completion & Signed Release APK (Build 36)

Status rule applied strictly: `"written, not compiled"` / `"compiled and tested here"` / `"needs phone test"`.

---

## 1. Exact Summary & Identity

- **Exact Build Info Line (Release BuildConfig)**: `Cairn Native · v3.5.0 (36) · 2026-11-28T05:01:44Z · 55845be6c356`
- **Package ID (`applicationId`)**: `io.github.mobinis.cairn` (Kotlin namespace `com.selfcarehero.nativeapp`)
- **Signed Release APK**: `public/downloads/Cairn-v3.5.0-release.apk`
  - **Size**: `3,298,493` bytes (`3.15 MiB`, R8 minified & resource-shrunk)
  - **SHA-256**: `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`
  - **MD5**: `60e78c822e526885d9e3156a31775be8`
  - **Signing Certificate SHA-256 (`CN=Cairn`)**: `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df` (`V2+V3` verified)
- **Debug APK**: `public/downloads/Cairn-v3.5.0-debug.apk`
  - **Size**: `22,124,640` bytes (`21.10 MiB`)
  - **SHA-256**: `ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152`
  - **Signing Certificate SHA-256 (`androiddebugkey`)**: `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48` (`V2+V3` verified)
- **Gofile Download Folder**: `https://gofile.io/d/hOSD9Z7w` (contains `Cairn-v3.5.0-release.apk`, `Cairn-v3.5.0-release.apk.sha256`, and `Cairn-v3.5.0-debug.apk`)
- **Exact 3 Taps to Reach Device Self-Test in Native App**: `More Utilities -> Settings & Themes -> Device self-test & checklist` (then tap `Run everything`)

---

## 2. Commands & Results Recorded

1. `npm run verify:alarm-lock` -> `compiled and tested here`: `7/7` alarm-locked files match baseline SHA-256.
2. `npm test` -> `compiled and tested here`: `315/315` passing across `42` test files.
3. `npm run lint` (`npx tsc --noEmit`) & `npm run build` -> `compiled and tested here`: `0` TS errors, `dist/` PWA built cleanly.
4. `./native/gradlew -p native testDebugUnitTest --no-daemon --console=plain` -> `compiled and tested here`: **122/122** passed (`0` failures, `0` ignored, `26.537s`), including updated `SkeletonSanityTest` and `NativeIdentityContractTest`.
5. `./native/gradlew -p native lintDebug --no-daemon --console=plain` -> `compiled and tested here`: **0 errors**, 81 warnings.
6. `./native/gradlew -p native assembleRelease assembleDebug` -> `compiled and tested here`: built `app-release.apk` (R8 minified, `versionCode=36`, `versionName="3.5.0"`) and `app-debug.apk`.
7. **APK Identity Gate**:
   - `aapt2 dump badging`: `package: name='io.github.mobinis.cairn' versionCode='36' versionName='3.5.0' targetSdkVersion:'36' application-label:'Cairn' launchable-activity: com.selfcarehero.nativeapp.MainActivity`
   - `apksigner verify --verbose --print-certs`: `Verified using v2 scheme: true`, `v3 scheme: true`
   - `zipalign -c -P 16 -v 4 public/downloads/Cairn-v3.5.0-release.apk`: `Verification successful`
   - Web assets / WebView scan: `0` bundled web assets (`index.html`, `sw.js`, `assets/web`, `capacitor`), `0` `WebView` references in `native/app/src/main` or release `.dex`.
   - `./native/gradlew -p native --stop`: verified no running daemons and `native/local.properties` absent.

---

## 3. What Still `needs phone test`
- Physical install of `Cairn-v3.5.0-release.apk` (and upgrade check over Build 35 if installed).
- Visual check of launcher adaptive mask, Android 13+ monochrome tint, SplashScreen handoff, and white-only notification icon (`ic_stat_cairn`).
- Live on-phone execution of **Device self-test & checklist** (`Run everything`: `A1–A13`, `AD1–AD20`, `FEAT_*`, 8-route Screen Tour) and guided hardware tests **`GD1–GD20` / `C1–C18`** (screen locked, Doze, DND, Direct Boot reboot, Bluetooth, 2.0x font scale).
