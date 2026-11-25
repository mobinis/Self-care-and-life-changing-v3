#!/usr/bin/env bash
set -euo pipefail

echo "ERROR: tmp/build_real_apk.sh is DISABLED." >&2
echo "Packaging the web preview (dist/) or WebView wrappers into an APK is forbidden." >&2
echo "Build ONLY the native Kotlin/Compose app via Gradle in native/:" >&2
echo "  cd native && ./gradlew testDebugUnitTest lintDebug assembleDebug" >&2
exit 1
