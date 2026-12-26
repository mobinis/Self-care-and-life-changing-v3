#!/usr/bin/env bash
set -uo pipefail

# Mock-adb unit tests for scripts/quality/run-aggressive-emulator-chaos.sh.
# Verifies:
# 1. Exact original ADB exit codes are captured (not negated by `if !`).
# 2. APK installation is confirmed via `pm path` before reporting apk_installed=true.
# 3. Canonical 15-route / 14-hub expectations are enforced.
# 4. Incomplete/aborted runs exit non-zero and record infra_aborted=true + blocked counts.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HARNESS="$SCRIPT_DIR/run-aggressive-emulator-chaos.sh"
TMP_ROOT="$(mktemp -d)"
trap 'rm -rf "$TMP_ROOT"' EXIT

make_mock_adb() {
  local bin_dir="$1"
  mkdir -p "$bin_dir"
  cat > "$bin_dir/adb" <<'EOF'
#!/usr/bin/env bash
ARGS="$*"
case "$ARGS" in
  "devices")
    printf "List of devices attached\nemulator-5554\tdevice\n"
    exit 0
    ;;
  "shell getprop ro.product.model")
    echo "MockPixel"
    exit 0
    ;;
  "shell getprop ro.build.version.release")
    echo "12"
    exit 0
    ;;
  "shell getprop ro.build.version.sdk")
    echo "31"
    exit 0
    ;;
  install\ *)
    exit "${MOCK_INSTALL_RC:-0}"
    ;;
  "shell pm path io.github.mobinis.cairn")
    if [ "${MOCK_PM_PATH_FAIL:-0}" = "1" ]; then
      echo ""
      exit "${MOCK_PM_PATH_RC:-1}"
    fi
    echo "package:/data/app/io.github.mobinis.cairn/base.apk"
    exit 0
    ;;
  "shell dumpsys package io.github.mobinis.cairn")
    echo "    versionName=1.0.0-test"
    exit 0
    ;;
  "logcat -c")
    exit 0
    ;;
  "logcat -d -v threadtime")
    exit 0
    ;;
  shell\ am\ force-stop\ *)
    exit 0
    ;;
  shell\ dumpsys\ gfxinfo\ *)
    exit 0
    ;;
  shell\ am\ start\ -W\ -n\ *)
    if echo "$ARGS" | grep -q "extra_open_route"; then
      if [ "${MOCK_ADV_START_RC:-0}" != "0" ] && echo "$ARGS" | grep -q "nonexistent_route_xyz"; then
        echo "Error: mock adversarial launch failure" >&2
        exit "$MOCK_ADV_START_RC"
      fi
      exit 0
    fi
    if [ "${MOCK_COLD_START_RC:-0}" != "0" ]; then
      echo "Error: mock cold launch failure" >&2
      exit "$MOCK_COLD_START_RC"
    fi
    exit 0
    ;;
  shell\ pidof\ *)
    echo "4242"
    exit 0
    ;;
  shell\ uiautomator\ dump\ *)
    exit 0
    ;;
  pull\ *|shell\ cat\ /data/local/tmp/cairn-explore.xml)
    XML_OUT=$(cat <<'XML'
<hierarchy rotation="0">
  <node package="io.github.mobinis.cairn" text="Cairn" content-desc="" clickable="true" enabled="true" bounds="[40,140][440,280]" />
  <node package="io.github.mobinis.cairn" text="Small stones, steady days." content-desc="" clickable="false" enabled="true" bounds="[40,290][640,350]" />
  <node package="io.github.mobinis.cairn" text="Plan" content-desc="" clickable="false" enabled="true" bounds="[40,360][240,420]" />
  <node package="io.github.mobinis.cairn" text="Time Blocking" content-desc="" clickable="false" enabled="true" bounds="[40,430][360,490]" />
  <node package="io.github.mobinis.cairn" text="Learn" content-desc="" clickable="false" enabled="true" bounds="[40,500][240,560]" />
  <node package="io.github.mobinis.cairn" text="Vault" content-desc="" clickable="false" enabled="true" bounds="[40,565][240,625]" />
  <node package="io.github.mobinis.cairn" text="Inbox, notes, resources &amp; playbooks" content-desc="" clickable="false" enabled="true" bounds="[40,630][640,690]" />
  <node package="io.github.mobinis.cairn" text="You" content-desc="" clickable="false" enabled="true" bounds="[40,695][240,755]" />
  <node package="io.github.mobinis.cairn" text="Whole-Life Domains" content-desc="" clickable="false" enabled="true" bounds="[40,640][460,700]" />
  <node package="io.github.mobinis.cairn" text="Insights" content-desc="" clickable="false" enabled="true" bounds="[40,710][320,770]" />
  <node package="io.github.mobinis.cairn" text="Reflect &amp; Journal" content-desc="" clickable="false" enabled="true" bounds="[40,780][460,840]" />
  <node package="io.github.mobinis.cairn" text="Urge Surfing" content-desc="" clickable="false" enabled="true" bounds="[40,850][360,910]" />
  <node package="io.github.mobinis.cairn" text="Settings" content-desc="" clickable="false" enabled="true" bounds="[40,920][320,980]" />
  <node package="io.github.mobinis.cairn" text="Alarms &amp; Reminders" content-desc="" clickable="false" enabled="true" bounds="[40,990][460,1050]" />
  <node package="io.github.mobinis.cairn" text="Plugins &amp; Builder" content-desc="" clickable="false" enabled="true" bounds="[40,1060][460,1120]" />
  <node package="io.github.mobinis.cairn" text="Visual Builder" content-desc="" clickable="false" enabled="true" bounds="[40,1130][380,1190]" />
  <node package="io.github.mobinis.cairn" text="Plugin Runner" content-desc="" clickable="false" enabled="true" bounds="[40,1200][380,1260]" />
  <node package="io.github.mobinis.cairn" text="Life Systems" content-desc="" clickable="false" enabled="true" bounds="[40,1270][380,1330]" />
  <node package="io.github.mobinis.cairn" text="Things I Learned" content-desc="" clickable="false" enabled="true" bounds="[40,1340][420,1400]" />
  <node package="io.github.mobinis.cairn" text="Roadmap" content-desc="" clickable="false" enabled="true" bounds="[40,1410][360,1470]" />
  <node package="io.github.mobinis.cairn" text="Mind Map" content-desc="" clickable="false" enabled="true" bounds="[40,1480][360,1540]" />
  <node package="io.github.mobinis.cairn" text="Calisthenics &amp; Body" content-desc="" clickable="false" enabled="true" bounds="[40,1550][480,1610]" />
  <node package="io.github.mobinis.cairn" text="Transformation Studio" content-desc="" clickable="false" enabled="true" bounds="[40,1620][520,1680]" />
  <node package="io.github.mobinis.cairn" text="Progression Lab" content-desc="" clickable="false" enabled="true" bounds="[40,1690][420,1750]" />
  <node package="io.github.mobinis.cairn" text="Feynman Recall" content-desc="" clickable="false" enabled="true" bounds="[40,1760][420,1820]" />
  <node package="io.github.mobinis.cairn" text="Library" content-desc="" clickable="false" enabled="true" bounds="[40,1830][320,1890]" />
  <node package="io.github.mobinis.cairn" text="Explorations" content-desc="" clickable="false" enabled="true" bounds="[40,1900][380,1960]" />
  <node package="io.github.mobinis.cairn" text="Compounding" content-desc="" clickable="false" enabled="true" bounds="[40,1970][400,2030]" />
  <node package="io.github.mobinis.cairn" text="Franklin Virtues" content-desc="" clickable="false" enabled="true" bounds="[40,2040][440,2100]" />
  <node package="io.github.mobinis.cairn" text="Life Atlas" content-desc="" clickable="false" enabled="true" bounds="[40,2110][360,2170]" />
</hierarchy>
XML
    )
    if [[ "$ARGS" == pull* ]]; then
      DEST="$3"
      printf '%s\n' "$XML_OUT" > "$DEST"
    else
      printf '%s\n' "$XML_OUT"
    fi
    exit 0
    ;;
  exec-out\ screencap\ -p)
    CACHE_PNG="${MOCK_PNG_CACHE:-/tmp/cairn-mock-1080x2400.png}"
    if [ ! -s "$CACHE_PNG" ]; then
      python3 -c '
import struct, zlib, sys
w, h = 1080, 2400
dark = b"\x00" + bytes([22]) * w
light = b"\x00" + bytes([236]) * w
raw = b"".join(dark if (y // 120) % 2 == 0 else light for y in range(h))
def chunk(t, d):
    return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
open(sys.argv[1], "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 0, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 1)) + chunk(b"IEND", b""))
' "$CACHE_PNG"
    fi
    cat "$CACHE_PNG"
    exit 0
    ;;
  shell\ monkey\ *)
    echo "Events injected: 5"
    exit 0
    ;;
  *)
    exit 0
    ;;
esac
EOF
  chmod +x "$bin_dir/adb"
}

assert_contains() {
  local file="$1" needle="$2" label="$3"
  if ! grep -Fq "$needle" "$file"; then
    echo "FAIL [$label]: expected '$needle' in $file" >&2
    echo "--- file contents ---" >&2
    cat "$file" >&2
    exit 1
  fi
}

FAKE_APK="$TMP_ROOT/app-debug.apk"
echo "dummy-apk" > "$FAKE_APK"
MOCK_BIN="$TMP_ROOT/bin"
make_mock_adb "$MOCK_BIN"

# Case 1: Happy path — APK verified via pm path, 15/15 routes, 14/14 hubs, rc=0
OUT_OK="$TMP_ROOT/ok"
PATH="$MOCK_BIN:$PATH" STEP_SLEEP_SEC=0 RETRY_SLEEP_SEC=0 REQUIRE_DEVICE=1 \
  bash "$HARNESS" "$OUT_OK" 5 "$FAKE_APK" >"$TMP_ROOT/ok.stdout" 2>&1
RC_OK=$?
if [ "$RC_OK" -ne 0 ]; then
  echo "FAIL [happy_path]: expected rc=0, got $RC_OK" >&2
  cat "$TMP_ROOT/ok.stdout" >&2
  exit 1
fi
python3 - "$OUT_OK/exploration-coverage.json" <<'PY'
import json, sys
cov = json.load(open(sys.argv[1]))
assert cov["apk_installed"] is True, cov
assert cov["expected_routes"] == 15 and cov["visited_routes"] == 15 and cov["passed_routes"] == 15, cov
assert cov["expected_hubs"] == 14 and cov["visited_hubs"] == 14 and cov["passed_hubs"] == 14, cov
assert cov["blocked_routes"] == 0 and cov["blocked_hubs"] == 0, cov
assert cov["infra_aborted"] is False and cov["complete"] is True, cov
PY
echo "PASS [1/3] happy_path (15 routes, 14 hubs, pm path verified)"

# Case 2: pm path fails after install -> apk_installed=false, infra_aborted=true, rc=1, blocked=15/15
OUT_PM="$TMP_ROOT/pm_fail"
PATH="$MOCK_BIN:$PATH" STEP_SLEEP_SEC=0 RETRY_SLEEP_SEC=0 REQUIRE_DEVICE=1 MOCK_PM_PATH_FAIL=1 MOCK_PM_PATH_RC=9 \
  bash "$HARNESS" "$OUT_PM" 5 "$FAKE_APK" >"$TMP_ROOT/pm.stdout" 2>&1
RC_PM=$?
if [ "$RC_PM" -eq 0 ]; then
  echo "FAIL [pm_path_fail]: expected non-zero exit when pm path fails" >&2
  exit 1
fi
assert_contains "$OUT_PM/chaos-failures.txt" "INFRA_APK_NOT_INSTALLED" "pm_path_fail"
assert_contains "$OUT_PM/chaos-failures.txt" "rc=9" "pm_path_fail_rc"
python3 - "$OUT_PM/exploration-coverage.json" <<'PY'
import json, sys
cov = json.load(open(sys.argv[1]))
assert cov["apk_installed"] is False, cov
assert cov["infra_aborted"] is True and cov["complete"] is False, cov
assert cov["blocked_routes"] == 15 and cov["blocked_hubs"] == 14, cov
PY
echo "PASS [2/3] pm_path_fail (refuses apk_installed=true, marks infra_aborted=true)"

# Case 3: Original ADB return codes preserved for cold launch (rc=7) and adversarial payload (rc=42)
OUT_RC="$TMP_ROOT/adb_rc"
PATH="$MOCK_BIN:$PATH" STEP_SLEEP_SEC=0 RETRY_SLEEP_SEC=0 REQUIRE_DEVICE=1 MOCK_COLD_START_RC=7 MOCK_ADV_START_RC=42 \
  bash "$HARNESS" "$OUT_RC" 5 "$FAKE_APK" >"$TMP_ROOT/rc.stdout" 2>&1
RC_ADB=$?
if [ "$RC_ADB" -eq 0 ]; then
  echo "FAIL [adb_rc]: expected non-zero exit when am start returns 7 and 42" >&2
  exit 1
fi
assert_contains "$OUT_RC/chaos-failures.txt" "cold_launch_cmd|CMD_FAILED|am start failed with rc=7" "cold_launch_rc_7"
assert_contains "$OUT_RC/chaos-failures.txt" "adversarial:nonexistent_route_xyz|CMD_FAILED|am start failed with rc=42" "adversarial_rc_42"
echo "PASS [3/3] adb_rc_preserved (rc=7 cold launch, rc=42 adversarial payload)"

# Case 4: Early exit with missing adb must not crash EXIT trap with unbound INFRA_ABORTED
OUT_NO_ADB="$TMP_ROOT/no_adb"
NO_ADB_BIN="$TMP_ROOT/no_adb_bin"
mkdir -p "$NO_ADB_BIN"
for dir in /usr/bin /bin; do
  [ -d "$dir" ] || continue
  for bin in "$dir"/*; do
    name="$(basename "$bin")"
    [ "$name" = "adb" ] && continue
    [ -e "$NO_ADB_BIN/$name" ] || ln -s "$bin" "$NO_ADB_BIN/$name" 2>/dev/null || true
  done
done
PATH="$NO_ADB_BIN" REQUIRE_DEVICE=1 \
  /bin/bash "$HARNESS" "$OUT_NO_ADB" 5 "$FAKE_APK" >"$TMP_ROOT/no_adb.stdout" 2>&1
RC_NO_ADB=$?
if [ "$RC_NO_ADB" -eq 0 ]; then
  echo "FAIL [no_adb]: expected non-zero exit when adb is missing and REQUIRE_DEVICE=1" >&2
  exit 1
fi
if grep -q "unbound variable" "$TMP_ROOT/no_adb.stdout"; then
  echo "FAIL [no_adb]: EXIT trap crashed with unbound variable" >&2
  cat "$TMP_ROOT/no_adb.stdout" >&2
  exit 1
fi
assert_contains "$OUT_NO_ADB/chaos-failures.txt" "adb_missing|INFRA" "no_adb_failure"
echo "PASS [4/4] no_adb_early_exit (no unbound variable in EXIT trap)"

echo "[self-test] PASS: run-aggressive-emulator-chaos.test.sh (4/4 mock-adb checks passed)"
