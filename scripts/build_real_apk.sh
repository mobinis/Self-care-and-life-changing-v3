#!/usr/bin/env bash
set -euo pipefail

echo "=====================================================================" >&2
echo "ERROR: Legacy web-preview APK packaging is PERMANENTLY DISABLED." >&2
echo "=====================================================================" >&2
echo "This script previously packed dist/ (Vite web preview) or Capacitor" >&2
echo "WebView wrappers into an APK. That path is forbidden." >&2
echo "" >&2
echo "Build ONLY the genuine native Kotlin/Compose app in native/:" >&2
echo "  cd native && ./gradlew testDebugUnitTest lintDebug assembleDebug" >&2
echo "Or via GitHub Actions: .github/workflows/native.yml" >&2
exit 1
