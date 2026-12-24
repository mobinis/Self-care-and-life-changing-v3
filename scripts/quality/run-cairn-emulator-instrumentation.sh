#!/usr/bin/env bash
set -uo pipefail

# Single-process emulator instrumentation entrypoint for GitHub Actions.
# Runs outside reactivecircus/android-emulator-runner's line-by-line sh -c splitter
# so shell variables, exit codes, and diagnostics stay intact.
#
# Usage: bash scripts/quality/run-cairn-emulator-instrumentation.sh <diag_dir> <xml_dir> <app_apk_dir> <test_apk_dir> [timeout_seconds] [shuffle_seed] [font_scale]

DIAG_DIR="${1:-native/app/build/reports/cairn-emulator}"
XML_DIR="${2:-native/app/build/outputs/androidTest-results/connected}"
APP_APK_DIR="${3:-prebuilt-apks/app}"
TEST_APK_DIR="${4:-prebuilt-apks/test}"
TIMEOUT_SECONDS="${5:-900}"
SHUFFLE_SEED="${6:-${CAIRN_SHUFFLE_SEED:-}}"
FONT_SCALE="${7:-${CAIRN_FONT_SCALE:-1.0}}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

mkdir -p "$DIAG_DIR" "$XML_DIR"

APP_APK="$(find "$APP_APK_DIR" -name 'app-debug.apk' 2>/dev/null | head -n1)"
TEST_APK="$(find "$TEST_APK_DIR" -name 'app-debug-androidTest.apk' 2>/dev/null | head -n1)"
echo "APP_APK=$APP_APK"
echo "TEST_APK=$TEST_APK"

if [ -z "$APP_APK" ] || [ ! -s "$APP_APK" ]; then
  echo "ERROR: app-debug.apk not found or empty in $APP_APK_DIR" >&2
  echo "1" > "$DIAG_DIR/instrumentation.rc"
  exit 1
fi

if [ -z "$TEST_APK" ] || [ ! -s "$TEST_APK" ]; then
  echo "ERROR: app-debug-androidTest.apk not found or empty in $TEST_APK_DIR" >&2
  echo "1" > "$DIAG_DIR/instrumentation.rc"
  exit 1
fi

APP_MANIFEST="${APP_APK}.identity.json"
TEST_MANIFEST="${TEST_APK}.identity.json"
if [ -n "${EXPECTED_COMMIT_SHA:-}" ] && [ -n "${EXPECTED_RUN_ID:-}" ]; then
  if ! python3 "$SCRIPT_DIR/verify_apk_build_identity.py" verify-download \
    --apk "$APP_APK" \
    --manifest "$APP_MANIFEST" \
    --expected-sha "$EXPECTED_COMMIT_SHA" \
    --expected-run-id "$EXPECTED_RUN_ID" \
    --expected-marker "${EXPECTED_DEBUG_MARKER:-}" \
    --report-dir "$DIAG_DIR" \
    --job-label "Instrumentation App APK Download"; then
    echo "1" > "$DIAG_DIR/instrumentation.rc"
    exit 1
  fi
  if ! python3 "$SCRIPT_DIR/verify_apk_build_identity.py" verify-download \
    --apk "$TEST_APK" \
    --manifest "$TEST_MANIFEST" \
    --expected-sha "$EXPECTED_COMMIT_SHA" \
    --expected-run-id "$EXPECTED_RUN_ID" \
    --expected-marker "${EXPECTED_DEBUG_MARKER:-}" \
    --job-label "Instrumentation Test APK Download"; then
    echo "1" > "$DIAG_DIR/instrumentation.rc"
    exit 1
  fi
fi

if ! bash "$SCRIPT_DIR/wait-for-android-emulator.sh" 180; then
  echo "ERROR: Android emulator failed to reach booted package-manager ready state." >&2
  echo "1" > "$DIAG_DIR/instrumentation.rc"
  bash "$SCRIPT_DIR/collect-android-diagnostics.sh" "$DIAG_DIR" "1" || true
  exit 1
fi

cleanup_font_scale() {
  adb shell settings put system font_scale 1.0 >/dev/null 2>&1 || true
}
trap cleanup_font_scale EXIT

if [ "$FONT_SCALE" != "1.0" ]; then
  echo "Applying Android 12 test variation font_scale=$FONT_SCALE"
  adb shell settings put system font_scale "$FONT_SCALE" >/dev/null 2>&1 || echo "WARN: failed to set font_scale=$FONT_SCALE"
fi

adb shell input keyevent 82 >/dev/null 2>&1 || echo "WARN: wake keyevent failed"
adb shell svc power stayon true >/dev/null 2>&1 || echo "WARN: stayon failed"
adb logcat -c >/dev/null 2>&1 || echo "WARN: logcat clear failed"

RUNNER_ARGS=(
  --app-apk "$APP_APK"
  --test-apk "$TEST_APK"
  --xml-out-dir "$XML_DIR"
  --report-dir "$DIAG_DIR"
  --timeout-seconds "$TIMEOUT_SECONDS"
  --per-test-timeout-ms 240000
)
if [ -n "$SHUFFLE_SEED" ]; then
  RUNNER_ARGS+=(--shuffle-seed "$SHUFFLE_SEED")
fi

python3 "$SCRIPT_DIR/run-android-instrumentation-fast.py" "${RUNNER_ARGS[@]}"
INSTR_RC=$?
echo "$INSTR_RC" > "$DIAG_DIR/instrumentation.rc"

bash "$SCRIPT_DIR/collect-android-diagnostics.sh" "$DIAG_DIR" "$INSTR_RC"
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
    --manifest "$APP_MANIFEST" \
    --logcat-file "$DIAG_DIR/build-identity-logcat.txt" \
    --dumpsys-file "$DIAG_DIR/build-identity-dumpsys.txt" \
    --report-dir "$DIAG_DIR" \
    --job-label "Instrumentation Installed App"; then
    INSTR_RC=1
    echo "$INSTR_RC" > "$DIAG_DIR/instrumentation.rc"
  fi
fi

exit "$INSTR_RC"
