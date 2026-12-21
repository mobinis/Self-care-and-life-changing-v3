#!/usr/bin/env bash
set -uo pipefail

# High-speed aggressive emulator stress & chaos harness for Cairn (io.github.mobinis.cairn).
# Covers all 12 SanctuaryRoutes, all 14 GrowthHubs, adversarial deep-link payloads,
# font scales (0.85..2.0), portrait/landscape/reverse-landscape rotation, dark/light UI modes,
# low-memory trim pressure, background process-death survival, gfxinfo jank capture,
# and fast deterministic Monkey fuzzing (--throttle 5).
#
# Usage: bash scripts/quality/run-aggressive-emulator-chaos.sh <output_dir> [monkey_events] [app_apk_path]

OUT_DIR="${1:-native/app/build/reports/cairn-emulator}"
MONKEY_EVENTS="${2:-2500}"
APP_APK="${3:-native/app/build/outputs/apk/debug/app-debug.apk}"
PKG="io.github.mobinis.cairn"
ACTIVITY="$PKG/com.selfcarehero.nativeapp.MainActivity"
EVENTS_FILE="$OUT_DIR/chaos-events.jsonl"
FAILURES_FILE="$OUT_DIR/chaos-failures.txt"
SUMMARY_FILE="$OUT_DIR/chaos-summary.txt"

mkdir -p "$OUT_DIR"
: > "$EVENTS_FILE"
: > "$FAILURES_FILE"

if ! command -v adb >/dev/null 2>&1; then
  echo "SKIP_ENVIRONMENT: adb not installed" > "$SUMMARY_FILE"
  exit 0
fi

CHAOS_RC=0
STEP_COUNT=0
FAIL_COUNT=0

# Restore device display settings cleanly on exit
cleanup_device_settings() {
  adb shell settings put system font_scale 1.0 >/dev/null 2>&1 || true
  adb shell settings put system user_rotation 0 >/dev/null 2>&1 || true
  adb shell cmd uimode night no >/dev/null 2>&1 || true
}
trap cleanup_device_settings EXIT

now_ms() {
  date +%s%3N 2>/dev/null || echo "$(( $(date +%s) * 1000 ))"
}

json_escape() {
  local s="${1//\\/\\\\}"
  s="${s//\"/\\\"}"
  s="${s//$'\n'/ }"
  s="${s//$'\r'/ }"
  printf '%s' "$s"
}

record_event() {
  local step="$1" status="$2" dur_ms="$3" pid="$4" detail="$5"
  local esc_step esc_detail
  esc_step="$(json_escape "$step")"
  esc_detail="$(json_escape "$detail")"
  printf '{"step":"%s","status":"%s","duration_ms":%s,"pid":"%s","detail":"%s"}\n' \
    "$esc_step" "$status" "$dur_ms" "$pid" "$esc_detail" >> "$EVENTS_FILE"
}

capture_failure_screenshot() {
  local tag="$1"
  local safe_tag
  safe_tag="$(printf '%s' "$tag" | tr -c 'A-Za-z0-9._-' '_')"
  if [ "$FAIL_COUNT" -le 8 ]; then
    adb exec-out screencap -p > "$OUT_DIR/fail-${safe_tag}.png" 2>/dev/null || true
  fi
}

check_step_alive() {
  local step="$1" t0="$2"
  # Short adaptive settle instead of blind sleep 1
  sleep 0.2
  local pid=""
  pid="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}')"
  if [ -z "$pid" ]; then
    sleep 0.25
    pid="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}')"
  fi
  local t1 dur
  t1="$(now_ms)"
  dur="$(( t1 - t0 ))"
  STEP_COUNT=$(( STEP_COUNT + 1 ))
  if [ -z "$pid" ]; then
    FAIL_COUNT=$(( FAIL_COUNT + 1 ))
    CHAOS_RC=1
    local msg="Process dead after $step"
    echo "${step}|DEAD|${msg}" >> "$FAILURES_FILE"
    echo "FAIL [$step] $msg (${dur}ms)" | tee -a "$SUMMARY_FILE"
    record_event "$step" "FAIL" "$dur" "" "$msg"
    capture_failure_screenshot "$step"
    # Restart app so subsequent steps still execute and reveal additional defects
    adb shell am start -W -n "$ACTIVITY" >/dev/null 2>&1 || true
    sleep 0.35
  else
    record_event "$step" "PASS" "$dur" "$pid" "alive"
  fi
}

echo "=== Cairn Fast Aggressive Emulator Chaos Suite ===" | tee "$SUMMARY_FILE"
echo "Package: $PKG | Monkey events: $MONKEY_EVENTS | APK: $APP_APK" | tee -a "$SUMMARY_FILE"

# 1. Ensure debug APK is installed
if ! adb shell pm path "$PKG" 2>/dev/null | grep -q "package:"; then
  echo "--- Installing debug APK for chaos suite ---" | tee -a "$SUMMARY_FILE"
  if [ -f "$APP_APK" ]; then
    adb install -r -t -g "$APP_APK" >> "$SUMMARY_FILE" 2>&1 || CHAOS_RC=1
  else
    echo "ERROR: APK missing at $APP_APK" | tee -a "$SUMMARY_FILE"
    echo "apk_install|MISSING|Debug APK not found at $APP_APK" >> "$FAILURES_FILE"
    exit 1
  fi
fi

adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null 2>&1 || true
adb shell am start -W -n "$ACTIVITY" > "$OUT_DIR/launch-timing.txt" 2>&1 || CHAOS_RC=1
check_step_alive "cold_launch" "$(now_ms)"

# 2. All 12 SanctuaryRoutes + adversarial deep-link payloads (verified individually!)
echo "--- All 12 SanctuaryRoutes + 8 adversarial deep-link payloads ---" | tee -a "$SUMMARY_FILE"
for ROUTE in \
  "today" "timeblocking" "growth" "insights" "reflect" "urge" \
  "settings" "reminders" "ai_hub" "plugins" "plugin_editor" "plugin_detail" \
  "" "nonexistent_route_xyz" "../../etc/passwd" "javascript:alert(1)" "<script>" \
  "plugin://nonexistent" "plugin://nonexistent/screen" "plugin://"; do
  T0="$(now_ms)"
  LABEL="route:${ROUTE:-empty}"
  adb shell am start -W -n "$ACTIVITY" --es extra_open_route "$ROUTE" >/dev/null 2>&1 || true
  check_step_alive "$LABEL" "$T0"
done

# 3. All 14 GrowthHub deep links (verified individually!)
echo "--- All 14 GrowthHub deep links ---" | tee -a "$SUMMARY_FILE"
for HUB in \
  "domains" "systems" "things_learned" "roadmap" "mindmap" "body" "studio" \
  "lab" "recall" "library" "exploration" "compounding" "virtues" "life_atlas"; do
  T0="$(now_ms)"
  adb shell am start -W -n "$ACTIVITY" --es extra_open_route "growth" --es extra_open_hub "$HUB" >/dev/null 2>&1 || true
  check_step_alive "hub:$HUB" "$T0"
done

# 4. Font scale sweep (0.85, 1.3, 1.5, 2.0)
echo "--- Font scale sweep (0.85, 1.3, 1.5, 2.0) ---" | tee -a "$SUMMARY_FILE"
for SCALE in "0.85" "1.3" "1.5" "2.0"; do
  T0="$(now_ms)"
  adb shell settings put system font_scale "$SCALE" >/dev/null 2>&1 || true
  adb shell am start -W -n "$ACTIVITY" --es extra_open_route "today" >/dev/null 2>&1 || true
  check_step_alive "font_scale:$SCALE" "$T0"
done
adb shell settings put system font_scale 1.0 >/dev/null 2>&1 || true

# 5. Orientation rotation (landscape, reverse-landscape, portrait)
echo "--- Orientation sweep ---" | tee -a "$SUMMARY_FILE"
adb shell settings put system accelerometer_rotation 0 >/dev/null 2>&1 || true
for ROT in "1" "3" "0"; do
  T0="$(now_ms)"
  adb shell settings put system user_rotation "$ROT" >/dev/null 2>&1 || true
  sleep 0.2
  check_step_alive "rotation:$ROT" "$T0"
done

# 6. Dark / Light UI mode toggles
echo "--- Dark / Light theme switch stress ---" | tee -a "$SUMMARY_FILE"
for MODE in "yes" "no"; do
  T0="$(now_ms)"
  adb shell cmd uimode night "$MODE" >/dev/null 2>&1 || true
  sleep 0.2
  check_step_alive "uimode_night:$MODE" "$T0"
done

# 7. Low-memory trim pressure + Background/Resume + Process-death survival
echo "--- Memory trim, pause/resume & process-death survival ---" | tee -a "$SUMMARY_FILE"
T0="$(now_ms)"
adb shell am send-trim-memory "$PKG" RUNNING_CRITICAL >/dev/null 2>&1 || true
adb shell am start -W -n "$ACTIVITY" --es extra_open_route "insights" >/dev/null 2>&1 || true
check_step_alive "trim_memory_critical" "$T0"

T0="$(now_ms)"
adb shell input keyevent 3 >/dev/null 2>&1 || true
sleep 0.25
adb shell am kill "$PKG" >/dev/null 2>&1 || true
sleep 0.2
adb shell am start -W -n "$ACTIVITY" --es extra_open_route "today" >/dev/null 2>&1 || true
check_step_alive "process_death_relaunch" "$T0"

# 8. Capture gfxinfo frame/jank metrics after route/theme/rotation sweep
adb shell dumpsys gfxinfo "$PKG" > "$OUT_DIR/gfxinfo.txt" 2>&1 || true

# 9. High-speed deterministic Android Monkey fuzzing (--throttle 5 = 5x faster!)
echo "--- Running Android Monkey ($MONKEY_EVENTS events, throttle 5ms, seed 20261220) ---" | tee -a "$SUMMARY_FILE"
T0="$(now_ms)"
adb shell monkey \
  -p "$PKG" \
  --pct-touch 50 \
  --pct-motion 20 \
  --pct-nav 15 \
  --pct-majornav 10 \
  --pct-appswitch 5 \
  --throttle 5 \
  --ignore-security-exceptions \
  -s 20261220 \
  -v "$MONKEY_EVENTS" > "$OUT_DIR/monkey.txt" 2>&1
MONKEY_RC=$?
MONKEY_DUR="$(( $(now_ms) - T0 ))"
echo "Monkey exit code: $MONKEY_RC (${MONKEY_DUR}ms)" | tee -a "$SUMMARY_FILE"
if [ "$MONKEY_RC" -ne 0 ]; then
  CHAOS_RC=1
  FAIL_COUNT=$(( FAIL_COUNT + 1 ))
  echo "monkey|EXIT_${MONKEY_RC}|Monkey exited with code ${MONKEY_RC}" >> "$FAILURES_FILE"
  record_event "monkey" "FAIL" "$MONKEY_DUR" "" "exit=${MONKEY_RC}"
elif grep -qE "CRASH:|ANR in |shortMsg=|// NOT RESPONDING" "$OUT_DIR/monkey.txt" 2>/dev/null; then
  CHAOS_RC=1
  FAIL_COUNT=$(( FAIL_COUNT + 1 ))
  echo "monkey|CRASH_OR_ANR|Monkey detected CRASH or ANR (see monkey.txt)" >> "$FAILURES_FILE"
  echo "CHAOS FAIL: Monkey detected CRASH or ANR (see monkey.txt & BUG_LOG.md)" | tee -a "$SUMMARY_FILE"
  record_event "monkey" "FAIL" "$MONKEY_DUR" "" "crash_or_anr"
else
  record_event "monkey" "PASS" "$MONKEY_DUR" "" "events=${MONKEY_EVENTS}"
fi

echo "Chaos summary: steps=$STEP_COUNT failures=$FAIL_COUNT rc=$CHAOS_RC" | tee -a "$SUMMARY_FILE"
exit "$CHAOS_RC"
