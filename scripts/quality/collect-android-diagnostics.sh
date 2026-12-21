#!/usr/bin/env bash
set -uo pipefail

# Collects Android emulator/device evidence WHILE the emulator is still running.
# Usage: bash scripts/quality/collect-android-diagnostics.sh <output_dir> [gradle_exit_code]

OUT_DIR="${1:-native/app/build/reports/cairn-emulator}"
GRADLE_RC="${2:-unknown}"
mkdir -p "$OUT_DIR"

echo "gradle_exit_code=${GRADLE_RC}" > "$OUT_DIR/run-meta.txt"
echo "collected_utc=$(date -u +%Y-%m-%dT%H:%M:%SZ)" >> "$OUT_DIR/run-meta.txt"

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
adb shell getprop ro.build.version.release >> "$OUT_DIR/run-meta.txt" 2>&1 || true
adb shell getprop ro.build.version.sdk >> "$OUT_DIR/run-meta.txt" 2>&1 || true
adb shell getprop ro.product.model >> "$OUT_DIR/run-meta.txt" 2>&1 || true

adb logcat -d -v threadtime > "$OUT_DIR/logcat.txt" 2>&1 || true
adb shell dumpsys activity activities > "$OUT_DIR/activities.txt" 2>&1 || true
adb shell dumpsys alarm > "$OUT_DIR/alarms.txt" 2>&1 || true
adb shell dumpsys notification > "$OUT_DIR/notifications.txt" 2>&1 || true
adb shell dumpsys meminfo io.github.mobinis.cairn > "$OUT_DIR/meminfo.txt" 2>&1 || true

echo "cairn_pid=$(adb shell pidof -s io.github.mobinis.cairn 2>/dev/null || true)" >> "$OUT_DIR/run-meta.txt"

# Capture final screen state (useful on UI assertion failures)
adb exec-out screencap -p > "$OUT_DIR/final-screen.png" 2>/dev/null || rm -f "$OUT_DIR/final-screen.png"

# Extract quick Cairn-relevant crash / ANR triage lines
grep -nE "FATAL EXCEPTION|ANR in io\.github\.mobinis\.cairn|Process: io\.github\.mobinis\.cairn|com\.selfcarehero\.nativeapp|OutOfMemoryError" \
  "$OUT_DIR/logcat.txt" > "$OUT_DIR/crash-triage.txt" 2>/dev/null || true

echo "Collected Android diagnostics into $OUT_DIR (gradle_rc=$GRADLE_RC)"
