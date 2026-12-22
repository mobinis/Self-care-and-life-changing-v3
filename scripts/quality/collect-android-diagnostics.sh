#!/usr/bin/env bash
set -uo pipefail

# Collects Android emulator/device evidence WHILE the emulator is still running.
# Logs every failed diagnostic command explicitly to diagnostics-errors.txt instead
# of silently hiding missing evidence with `|| true`.
#
# Usage: bash scripts/quality/collect-android-diagnostics.sh <output_dir> [run_exit_code]

OUT_DIR="${1:-native/app/build/reports/cairn-emulator}"
RUN_RC="${2:-unknown}"
PKG="io.github.mobinis.cairn"
REMOTE_DUMP="/data/local/tmp/cairn-final-dump.xml"
ERRORS_FILE="$OUT_DIR/diagnostics-errors.txt"

mkdir -p "$OUT_DIR"
: > "$ERRORS_FILE"

echo "gradle_exit_code=${RUN_RC}" > "$OUT_DIR/run-meta.txt"
echo "collected_utc=$(date -u +%Y-%m-%dT%H:%M:%SZ)" >> "$OUT_DIR/run-meta.txt"
echo "commit_sha=${GITHUB_SHA:-unknown}" >> "$OUT_DIR/run-meta.txt"

log_diag_error() {
  local label="$1" rc="$2"
  echo "DIAG_FAILED:${label}:rc=${rc}" >> "$ERRORS_FILE"
  echo "WARN: diagnostic command failed (${label}, rc=${rc})" >&2
}

capture_to_file() {
  local label="$1" dest="$2"
  shift 2
  if ! "$@" > "$dest" 2>&1; then
    local rc=$?
    log_diag_error "$label" "$rc"
  fi
}

if ! command -v adb >/dev/null 2>&1; then
  echo "SKIP_ENVIRONMENT: adb not installed" >> "$OUT_DIR/run-meta.txt"
  exit 0
fi

DEVICE_LINE="$(adb devices 2>/dev/null | awk 'NR>1 && $2=="device" {print $1; exit}')"
if [ -z "$DEVICE_LINE" ]; then
  echo "SKIP_ENVIRONMENT: no online adb device/emulator found" >> "$OUT_DIR/run-meta.txt"
  exit 0
fi

echo "device_serial=${DEVICE_LINE}" >> "$OUT_DIR/run-meta.txt"

for prop in ro.build.version.release ro.build.version.sdk ro.product.model; do
  val="$(adb shell getprop "$prop" 2>/dev/null | tr -d '\r' | head -n1)"
  if [ -n "$val" ]; then
    echo "${prop}=${val}" >> "$OUT_DIR/run-meta.txt"
  else
    log_diag_error "getprop:${prop}" "1"
  fi
done

capture_to_file "logcat" "$OUT_DIR/logcat.txt" adb logcat -d -v threadtime
capture_to_file "dumpsys_activities" "$OUT_DIR/activities.txt" adb shell dumpsys activity activities
capture_to_file "dumpsys_activity_top" "$OUT_DIR/activity-top.txt" adb shell dumpsys activity top
capture_to_file "dumpsys_windows" "$OUT_DIR/windows.txt" adb shell dumpsys window windows
capture_to_file "process_list" "$OUT_DIR/processes.txt" adb shell ps -A
capture_to_file "dumpsys_alarms" "$OUT_DIR/alarms.txt" adb shell dumpsys alarm
capture_to_file "dumpsys_notifications" "$OUT_DIR/notifications.txt" adb shell dumpsys notification
capture_to_file "dumpsys_meminfo" "$OUT_DIR/meminfo.txt" adb shell dumpsys meminfo "$PKG"
capture_to_file "dumpsys_gfxinfo" "$OUT_DIR/gfxinfo.txt" adb shell dumpsys gfxinfo "$PKG"

PID_OUT="$(adb shell pidof -s "$PKG" 2>/dev/null | tr -d '\r' || true)"
echo "cairn_pid=${PID_OUT:-none}" >> "$OUT_DIR/run-meta.txt"

# Capture final screenshot & UI XML hierarchy
if ! adb exec-out screencap -p > "$OUT_DIR/final-screen.png" 2> "$OUT_DIR/.screencap.err"; then
  rc=$?
  rm -f "$OUT_DIR/final-screen.png"
  log_diag_error "screencap_final" "$rc"
elif [ ! -s "$OUT_DIR/final-screen.png" ]; then
  rm -f "$OUT_DIR/final-screen.png"
  log_diag_error "screencap_final_empty" "1"
fi
rm -f "$OUT_DIR/.screencap.err"

if adb shell uiautomator dump "$REMOTE_DUMP" >/dev/null 2>&1; then
  if ! adb pull "$REMOTE_DUMP" "$OUT_DIR/ui-dump-final.xml" >/dev/null 2>&1; then
    log_diag_error "uiautomator_pull_final" "$?"
  fi
  adb shell rm -f "$REMOTE_DUMP" >/dev/null 2>&1 || log_diag_error "uiautomator_rm_final" "$?"
else
  log_diag_error "uiautomator_dump_final" "$?"
fi

# Extract quick Cairn-relevant crash / ANR / launcher / StrictMode triage lines
if [ -s "$OUT_DIR/logcat.txt" ]; then
  grep -nE "FATAL EXCEPTION|ANR in |Process: io\.github\.mobinis\.cairn|com\.selfcarehero\.nativeapp|com\.google\.android\.apps\.nexuslauncher|Pixel Launcher|StrictMode|OutOfMemoryError|SecurityException" \
    "$OUT_DIR/logcat.txt" > "$OUT_DIR/crash-triage.txt" 2>/dev/null
  GREP_RC=$?
  if [ "$GREP_RC" -gt 1 ]; then
    log_diag_error "grep_crash_triage" "$GREP_RC"
  fi
fi

ERR_COUNT="$(wc -l < "$ERRORS_FILE" | tr -d ' ')"
echo "Collected Android diagnostics into $OUT_DIR (run_rc=$RUN_RC, diag_errors=$ERR_COUNT)"
