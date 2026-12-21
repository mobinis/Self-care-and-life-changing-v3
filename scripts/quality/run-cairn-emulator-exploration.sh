#!/usr/bin/env bash
set -uo pipefail

# Single-process emulator exploration entrypoint for GitHub Actions.
# Runs outside reactivecircus/android-emulator-runner's line-by-line sh -c splitter
# so shell variables, exit codes, and diagnostics stay intact.
#
# Usage: bash scripts/quality/run-cairn-emulator-exploration.sh <diag_dir> <monkey_events> <apk_search_dir>

DIAG_DIR="${1:-native/app/build/reports/cairn-exploration}"
MONKEY_EVENTS="${2:-2500}"
APK_SEARCH_DIR="${3:-prebuilt-app-apk}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

mkdir -p "$DIAG_DIR"
: > "$DIAG_DIR/chaos-failures.txt"

APP_APK="$(find "$APK_SEARCH_DIR" -name 'app-debug.apk' 2>/dev/null | head -n1)"
echo "APP_APK=$APP_APK"
if [ -z "$APP_APK" ] || [ ! -s "$APP_APK" ]; then
  echo "app_apk_missing|MISSING|app-debug.apk not found or empty in $APK_SEARCH_DIR" > "$DIAG_DIR/chaos-failures.txt"
  echo "1" > "$DIAG_DIR/chaos.rc"
  echo "ERROR: app-debug.apk not found or empty in $APK_SEARCH_DIR" >&2
  exit 1
fi

if ! bash "$SCRIPT_DIR/wait-for-android-emulator.sh" 180; then
  echo "emulator_not_ready|INFRA|Android emulator failed to reach booted package-manager ready state" > "$DIAG_DIR/chaos-failures.txt"
  echo "1" > "$DIAG_DIR/chaos.rc"
  bash "$SCRIPT_DIR/collect-android-diagnostics.sh" "$DIAG_DIR" "1" || true
  exit 1
fi

adb shell input keyevent 82 >/dev/null 2>&1 || echo "WARN: wake keyevent failed"
adb shell svc power stayon true >/dev/null 2>&1 || echo "WARN: stayon failed"

REQUIRE_DEVICE=1 bash "$SCRIPT_DIR/run-aggressive-emulator-chaos.sh" "$DIAG_DIR" "$MONKEY_EVENTS" "$APP_APK"
CHAOS_RC=$?
echo "$CHAOS_RC" > "$DIAG_DIR/chaos.rc"

bash "$SCRIPT_DIR/collect-android-diagnostics.sh" "$DIAG_DIR" "$CHAOS_RC"
DIAG_RC=$?
echo "$DIAG_RC" > "$DIAG_DIR/diagnostics.rc"

exit "$CHAOS_RC"
