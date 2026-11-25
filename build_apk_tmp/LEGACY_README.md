# LEGACY DIRECTORY — DO NOT USE OR PACKAGE APKs FROM `build_apk_tmp/`

`build_apk_tmp/` was a **legacy temporary staging directory** used by the old `scripts/build_real_apk.sh` (`android-23`/`dx`) WebView wrapper script.

- **Status:** Disabled. Legacy scripts exit immediately with an error.
- **Official Android App:** `native/` (built strictly via Gradle: `cd native && ./gradlew testDebugUnitTest lintDebug assembleDebug`).
