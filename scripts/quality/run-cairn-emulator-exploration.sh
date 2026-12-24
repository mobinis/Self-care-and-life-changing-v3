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

MANIFEST_PATH="${APP_APK}.identity.json"
if [ -n "${EXPECTED_COMMIT_SHA:-}" ] && [ -n "${EXPECTED_RUN_ID:-}" ]; then
  if ! python3 "$SCRIPT_DIR/verify_apk_build_identity.py" verify-download \
    --apk "$APP_APK" \
    --manifest "$MANIFEST_PATH" \
    --expected-sha "$EXPECTED_COMMIT_SHA" \
    --expected-run-id "$EXPECTED_RUN_ID" \
    --expected-marker "${EXPECTED_DEBUG_MARKER:-}" \
    --report-dir "$DIAG_DIR" \
    --job-label "Exploration APK Download"; then
    echo "build_identity_download|IDENTITY_MISMATCH|Downloaded APK failed build identity check" > "$DIAG_DIR/chaos-failures.txt"
    echo "1" > "$DIAG_DIR/chaos.rc"
    exit 1
  fi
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

if [ -n "${EXPECTED_COMMIT_SHA:-}" ] && [ -n "${EXPECTED_RUN_ID:-}" ]; then
  adb shell am force-stop io.github.mobinis.cairn >/dev/null 2>&1 || true
  adb logcat -c >/dev/null 2>&1 || true
  adb shell am start -W -n io.github.mobinis.cairn/com.selfcarehero.nativeapp.MainActivity >/dev/null 2>&1 || true
  for _attempt in $(seq 1 10); do
    adb logcat -d -v threadtime -s CairnBuildIdentity:I > "$DIAG_DIR/build-identity-logcat.txt" 2>/dev/null || true
    if grep -q "CAIRN_BUILD_IDENTITY|" "$DIAG_DIR/build-identity-logcat.txt" 2>/dev/null; then
      break
    fi
    sleep 1
  done
  adb shell dumpsys package io.github.mobinis.cairn > "$DIAG_DIR/build-identity-dumpsys.txt" 2>/dev/null || true
  if ! python3 "$SCRIPT_DIR/verify_apk_build_identity.py" verify-installed \
    --expected-sha "$EXPECTED_COMMIT_SHA" \
    --expected-run-id "$EXPECTED_RUN_ID" \
    --expected-marker "${EXPECTED_DEBUG_MARKER:-}" \
    --manifest "$MANIFEST_PATH" \
    --logcat-file "$DIAG_DIR/build-identity-logcat.txt" \
    --dumpsys-file "$DIAG_DIR/build-identity-dumpsys.txt" \
    --report-dir "$DIAG_DIR" \
    --job-label "Exploration Installed App"; then
    echo "build_identity_installed|IDENTITY_MISMATCH|Running app build identity missing or mismatched" >> "$DIAG_DIR/chaos-failures.txt"
    CHAOS_RC=1
    echo "$CHAOS_RC" > "$DIAG_DIR/chaos.rc"
  fi
fi

exit "$CHAOS_RC"
