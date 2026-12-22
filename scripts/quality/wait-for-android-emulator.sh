#!/usr/bin/env bash
set -uo pipefail

# Waits for an Android emulator/device to finish booting and report a healthy package manager.
# Handles transient offline/device-not-found states while bounded by WAIT_TIMEOUT_SECONDS.
#
# Usage: bash scripts/quality/wait-for-android-emulator.sh [timeout_seconds]

TIMEOUT_SECONDS="${1:-180}"
DEADLINE=$(( $(date +%s) + TIMEOUT_SECONDS ))

if ! command -v adb >/dev/null 2>&1; then
  echo "ERROR: adb is not installed on PATH." >&2
  exit 1
fi

echo "Waiting for Android emulator/device readiness (timeout=${TIMEOUT_SECONDS}s)..."
while true; do
  NOW="$(date +%s)"
  if [ "$NOW" -ge "$DEADLINE" ]; then
    echo "ERROR: Timed out after ${TIMEOUT_SECONDS}s waiting for Android emulator readiness." >&2
    adb devices -l 2>&1 || true
    exit 1
  fi

  STATE="$(adb get-state 2>/dev/null | tr -d '\r\n' || true)"
  if [ "$STATE" != "device" ]; then
    adb wait-for-device >/dev/null 2>&1 || true
    sleep 2
    continue
  fi

  BOOT_COMPLETED="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r\n' || true)"
  if [ "$BOOT_COMPLETED" != "1" ]; then
    sleep 2
    continue
  fi

  if adb shell pm path android 2>/dev/null | grep -q "package:" && adb shell dumpsys window displays >/dev/null 2>&1; then
    sleep 3
    echo "Emulator is online, booted, package manager and window manager are ready."
    exit 0
  fi

  sleep 2
done
