# LEGACY DIRECTORY — DO NOT BUILD OR SHIP APKs FROM `app/`

`app/` is the **legacy Kotlin WebView host** (`com.aistudio.selfcarehero.kzpvqw`) that wrapped the React/Vite bundle inside `app/src/main/assets/web/`.

- **Status:** Frozen legacy reference only. Do NOT edit or build APKs from here.
- **Official Android App:** `native/` (Kotlin + Jetpack Compose + Material 3, zero WebView).
- **CI Workflow:** `.github/workflows/native.yml` (`cd native && ./gradlew testDebugUnitTest lintDebug assembleDebug`).
