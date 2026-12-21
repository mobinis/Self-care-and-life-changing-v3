#!/usr/bin/env bash
set -uo pipefail

# Aggressive emulator stress & chaos harness for Cairn (io.github.mobinis.cairn).
# Runs INSIDE reactivecircus/android-emulator-runner@v2 while the emulator is live.
# Usage: bash scripts/quality/run-aggressive-emulator-chaos.sh <output_dir> [monkey_events]

OUT_DIR="${1:-native/app/build/reports/cairn-emulator}"
MONKEY_EVENTS="${2:-2500}"
PKG="io.github.mobinis.cairn"
mkdir -p "$OUT_DIR"

if ! command -v adb >/dev/null 2>&1; then
  echo "SKIP_ENVIRONMENT: adb not installed" > "$OUT_DIR/chaos-summary.txt"
  exit 0
fi

CHAOS_RC=0
echo "=== Cairn Aggressive Emulator Chaos Suite ===" | tee "$OUT_DIR/chaos-summary.txt"
echo "Package: $PKG | Monkey events: $MONKEY_EVENTS" | tee -a "$OUT_DIR/chaos-summary.txt"

# 1. Ensure debug APK is installed (connectedDebugAndroidTest uninstalls it on completion)
if ! adb shell pm path "$PKG" 2>/dev/null | grep -q "package:"; then
  echo "--- Reinstalling debug APK for chaos suite ---" | tee -a "$OUT_DIR/chaos-summary.txt"
  if [ -f "native/app/build/outputs/apk/debug/app-debug.apk" ]; then
    adb install -r -t "native/app/build/outputs/apk/debug/app-debug.apk" >> "$OUT_DIR/chaos-summary.txt" 2>&1 || CHAOS_RC=1
  else
    (cd native && ./gradlew :app:installDebug --no-daemon --max-workers=1 --console=plain) >> "$OUT_DIR/chaos-summary.txt" 2>&1 || CHAOS_RC=1
  fi
fi

adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
adb shell am start -W -n "$PKG/com.selfcarehero.nativeapp.MainActivity" > "$OUT_DIR/launch-timing.txt" 2>&1 || CHAOS_RC=1
sleep 2

# 2. All 12 real routes + malformed/adversarial deep-link fuzzing
echo "--- All 12 routes + adversarial deep-link fuzzing ---" | tee -a "$OUT_DIR/chaos-summary.txt"
for ROUTE in \
  "today" "timeblocking" "growth" "insights" "reflect" "urge" \
  "settings" "reminders" "ai_hub" "plugins" "plugin_editor" "plugin_detail" \
  "" "nonexistent_route_xyz" "../../etc/passwd" "javascript:alert(1)" "<script>" \
  "plugin://nonexistent" "plugin://nonexistent/screen" "plugin://"; do
  adb shell am start -W -n "$PKG/com.selfcarehero.nativeapp.MainActivity" --es extra_open_route "$ROUTE" >/dev/null 2>&1 || true
  sleep 1
done

# 3. All 14 GrowthHub deep links
echo "--- All 14 GrowthHub deep links ---" | tee -a "$OUT_DIR/chaos-summary.txt"
for HUB in \
  "domains" "systems" "things_learned" "roadmap" "mindmap" "body" "studio" \
  "lab" "recall" "library" "exploration" "compounding" "virtues" "life_atlas"; do
  adb shell am start -W -n "$PKG/com.selfcarehero.nativeapp.MainActivity" --es extra_open_route "growth" --es extra_open_hub "$HUB" >/dev/null 2>&1 || true
  sleep 1
done

# 4. Orientation, font_scale (0.85, 1.3, 1.5), and background/foreground stress
echo "--- Orientation, font_scale, and pause/resume stress ---" | tee -a "$OUT_DIR/chaos-summary.txt"
adb shell settings put system accelerometer_rotation 0 >/dev/null 2>&1 || true
for SCALE in "0.85" "1.3" "1.5"; do
  adb shell settings put system font_scale "$SCALE" >/dev/null 2>&1 || true
  adb shell am start -W -n "$PKG/com.selfcarehero.nativeapp.MainActivity" >/dev/null 2>&1 || true
  sleep 1
done
adb shell settings put system user_rotation 1 >/dev/null 2>&1 || true
sleep 1
adb shell input keyevent 3 >/dev/null 2>&1 || true
sleep 1
adb shell am start -W -n "$PKG/com.selfcarehero.nativeapp.MainActivity" >/dev/null 2>&1 || true
sleep 1
adb shell settings put system user_rotation 0 >/dev/null 2>&1 || true
adb shell settings put system font_scale 1.0 >/dev/null 2>&1 || true
sleep 1

# 5. Aggressive scoped Android Monkey fuzzing (touch, motion, nav, back, major nav)
echo "--- Running Android Monkey ($MONKEY_EVENTS events, seed 20261220) ---" | tee -a "$OUT_DIR/chaos-summary.txt"
adb shell monkey \
  -p "$PKG" \
  --pct-touch 50 \
  --pct-motion 20 \
  --pct-nav 15 \
  --pct-majornav 10 \
  --pct-appswitch 5 \
  --throttle 25 \
  --ignore-security-exceptions \
  -s 20261220 \
  -v "$MONKEY_EVENTS" > "$OUT_DIR/monkey.txt" 2>&1
MONKEY_RC=$?
echo "Monkey exit code: $MONKEY_RC" | tee -a "$OUT_DIR/chaos-summary.txt"
if [ "$MONKEY_RC" -ne 0 ]; then
  CHAOS_RC=1
fi

# Check Monkey output for explicit crash/ANR markers
if grep -qE "CRASH:|ANR in |shortMsg=|// NOT RESPONDING" "$OUT_DIR/monkey.txt" 2>/dev/null; then
  echo "CHAOS FAIL: Monkey detected CRASH or ANR (see monkey.txt & BUG_LOG.md)" | tee -a "$OUT_DIR/chaos-summary.txt"
  CHAOS_RC=1
fi

exit "$CHAOS_RC"
