# LEGACY DIRECTORY — DO NOT BUILD OR SHIP APKs FROM `android/`

`android/` is the **legacy Capacitor WebView wrapper** (`com.bloomquest.app`) that bundled the Vite web app in `android/app/src/main/assets/public/`.

- **Status:** Frozen legacy reference only. Do NOT edit or package APKs from here.
- **Official Android App:** `native/` (Kotlin + Jetpack Compose + Material 3, zero WebView).
- **CI Workflow:** `.github/workflows/native.yml` (`cd native && ./gradlew testDebugUnitTest lintDebug assembleDebug`).
