#!/usr/bin/env bash
set -uo pipefail

# Aggressive emulator exploration & chaos harness for Cairn (io.github.mobinis.cairn).
#
# Key guarantees (replaces shallow pidof-only checks):
# - Verifies real rendered UI destination, foreground package, non-blank content, and
#   absence of OS crash/ANR dialogs via `uiautomator dump` + verify_uiautomator_screen.py.
# - Captures screenshots for all 14 routes, key display states (font_scale 2.0, landscape,
#   dark mode, post-process-death), and failures under <output_dir>/screenshots/.
# - Never silently swallows required ADB command failures (`|| true`); records exact
#   exit code, command, device/API metadata, sequence ID, and repro command.
# - Runs strict deterministic Android Monkey WITHOUT `--ignore-security-exceptions`.
# - Checks logcat for newly emitted Cairn crashes, ANRs, and SecurityExceptions per phase.
#
# Usage: bash scripts/quality/run-aggressive-emulator-chaos.sh <output_dir> [monkey_events] [app_apk_path]

OUT_DIR="${1:-native/app/build/reports/cairn-emulator}"
MONKEY_EVENTS="${2:-2500}"
APP_APK="${3:-native/app/build/outputs/apk/debug/app-debug.apk}"
MONKEY_SEED="${MONKEY_SEED:-20261220}"
PKG="io.github.mobinis.cairn"
ACTIVITY="$PKG/com.selfcarehero.nativeapp.MainActivity"
REMOTE_DUMP="/data/local/tmp/cairn-ui-dump.xml"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
UI_VERIFIER="$SCRIPT_DIR/verify_uiautomator_screen.py"

EVENTS_FILE="$OUT_DIR/chaos-events.jsonl"
FAILURES_FILE="$OUT_DIR/chaos-failures.txt"
SUMMARY_FILE="$OUT_DIR/chaos-summary.txt"
META_FILE="$OUT_DIR/chaos-meta.json"
COVERAGE_FILE="$OUT_DIR/exploration-coverage.json"
CLEANUP_ERRORS_FILE="$OUT_DIR/cleanup-errors.txt"
INFRA_RECOVERED_FILE="$OUT_DIR/chaos-infra-recovered.txt"
SHOT_DIR="$OUT_DIR/screenshots"
DUMP_DIR="$OUT_DIR/ui-dumps"

mkdir -p "$OUT_DIR" "$SHOT_DIR" "$DUMP_DIR"
: > "$EVENTS_FILE"
: > "$FAILURES_FILE"
: > "$CLEANUP_ERRORS_FILE"
: > "$INFRA_RECOVERED_FILE"

if ! command -v adb >/dev/null 2>&1; then
  if [ "${REQUIRE_DEVICE:-0}" = "1" ]; then
    echo "adb_missing|INFRA|adb not installed while REQUIRE_DEVICE=1" >> "$FAILURES_FILE"
    echo "ERROR: adb not installed while REQUIRE_DEVICE=1" | tee "$SUMMARY_FILE"
    exit 1
  fi
  echo "SKIP_ENVIRONMENT: adb not installed" > "$SUMMARY_FILE"
  exit 0
fi

if ! adb devices 2>/dev/null | awk 'NR>1 && $2=="device" {found=1} END {exit !found}'; then
  if [ "${REQUIRE_DEVICE:-0}" = "1" ]; then
    echo "device_offline|INFRA|no online adb device/emulator found while REQUIRE_DEVICE=1" >> "$FAILURES_FILE"
    echo "ERROR: no online adb device/emulator found while REQUIRE_DEVICE=1" | tee "$SUMMARY_FILE"
    exit 1
  fi
  echo "SKIP_ENVIRONMENT: no online adb device/emulator found" > "$SUMMARY_FILE"
  exit 0
fi

CHAOS_RC=0
STEP_COUNT=0
PASS_COUNT=0
FAIL_COUNT=0
SEQ_ID=0
FAIL_SHOT_COUNT=0
MAX_FAIL_SHOTS=40
LAST_LOGCAT_LINES=0
APK_INSTALLED=0
EXPECTED_ROUTES_COUNT=14
EXPECTED_HUBS_COUNT=14
ROUTES_VISITED=0
ROUTES_PASSED=0
ROUTES_FAILED=0
HUBS_VISITED=0
HUBS_PASSED=0
HUBS_FAILED=0

DEVICE_MODEL="$(adb shell getprop ro.product.model 2>/dev/null | tr -d '\r' | head -n1)"
ANDROID_RELEASE="$(adb shell getprop ro.build.version.release 2>/dev/null | tr -d '\r' | head -n1)"
API_LEVEL="$(adb shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' | head -n1)"
COMMIT_SHA="${GITHUB_SHA:-unknown}"
APP_VERSION="unknown"

write_coverage() {
  local esc_sha esc_api esc_ver
  esc_sha="$(json_escape "$COMMIT_SHA")"
  esc_api="$(json_escape "${API_LEVEL:-unknown}")"
  esc_ver="$(json_escape "$APP_VERSION")"
  local apk_bool="false"
  [ "$APK_INSTALLED" -eq 1 ] && apk_bool="true"
  local aborted_bool="false"
  [ "${INFRA_ABORTED:-0}" -ne 0 ] && aborted_bool="true"
  local blocked_routes=$(( EXPECTED_ROUTES_COUNT - ROUTES_PASSED - ROUTES_FAILED ))
  [ "$blocked_routes" -lt 0 ] && blocked_routes=0
  local blocked_hubs=$(( EXPECTED_HUBS_COUNT - HUBS_PASSED - HUBS_FAILED ))
  [ "$blocked_hubs" -lt 0 ] && blocked_hubs=0
  cat > "$COVERAGE_FILE" <<EOF
{
  "schema_version": 1,
  "package": "$PKG",
  "commit_sha": "$esc_sha",
  "app_version": "$esc_ver",
  "api_level": "$esc_api",
  "monkey_seed": "$MONKEY_SEED",
  "monkey_events": $MONKEY_EVENTS,
  "apk_installed": $apk_bool,
  "expected_routes": $EXPECTED_ROUTES_COUNT,
  "visited_routes": $ROUTES_VISITED,
  "passed_routes": $ROUTES_PASSED,
  "failed_routes": $ROUTES_FAILED,
  "blocked_routes": $blocked_routes,
  "expected_hubs": $EXPECTED_HUBS_COUNT,
  "visited_hubs": $HUBS_VISITED,
  "passed_hubs": $HUBS_PASSED,
  "failed_hubs": $HUBS_FAILED,
  "blocked_hubs": $blocked_hubs,
  "steps_executed": $STEP_COUNT,
  "passed_steps": $PASS_COUNT,
  "failed_steps": $FAIL_COUNT,
  "infra_incidents": ${INFRA_INCIDENT_COUNT:-0},
  "infra_aborted": $aborted_bool,
  "complete": $([ "${INFRA_ABORTED:-0}" -eq 0 ] && [ "${APK_INSTALLED:-0}" -eq 1 ] && [ "${ROUTES_VISITED:-0}" -ge "${EXPECTED_ROUTES_COUNT:-14}" ] && [ "${HUBS_VISITED:-0}" -ge "${EXPECTED_HUBS_COUNT:-14}" ] && echo "true" || echo "false")
}
EOF
}

cleanup_device_settings() {
  local rc=0
  write_coverage || true
  adb shell settings put system font_scale 1.0 >/dev/null 2>&1 || {
    rc=$?
    echo "CLEANUP_FAILED:settings font_scale=1.0:rc=$rc" >> "$CLEANUP_ERRORS_FILE"
  }
  adb shell settings put system user_rotation 0 >/dev/null 2>&1 || {
    rc=$?
    echo "CLEANUP_FAILED:settings user_rotation=0:rc=$rc" >> "$CLEANUP_ERRORS_FILE"
  }
  adb shell cmd uimode night no >/dev/null 2>&1 || {
    rc=$?
    echo "CLEANUP_FAILED:uimode night=no:rc=$rc" >> "$CLEANUP_ERRORS_FILE"
  }
  adb shell wm size reset >/dev/null 2>&1 || {
    rc=$?
    echo "CLEANUP_FAILED:wm size reset:rc=$rc" >> "$CLEANUP_ERRORS_FILE"
  }
  adb shell wm density reset >/dev/null 2>&1 || {
    rc=$?
    echo "CLEANUP_FAILED:wm density reset:rc=$rc" >> "$CLEANUP_ERRORS_FILE"
  }
  adb shell rm -f "$REMOTE_DUMP" >/dev/null 2>&1 || {
    rc=$?
    echo "CLEANUP_FAILED:rm $REMOTE_DUMP:rc=$rc" >> "$CLEANUP_ERRORS_FILE"
  }
}
trap cleanup_device_settings EXIT

now_ms() {
  date +%s%3N 2>/dev/null || echo "$(( $(date +%s) * 1000 ))"
}

sanitize_name() {
  printf '%s' "$1" | tr -c 'A-Za-z0-9._-' '_' | sed 's/^_\+//; s/_\+$//'
}

json_escape() {
  local s="${1//\\/\\\\}"
  s="${s//\"/\\\"}"
  s="${s//$'\n'/ }"
  s="${s//$'\r'/ }"
  s="${s//$'\t'/ }"
  printf '%s' "$s"
}

STEP_SLEEP_SEC="${STEP_SLEEP_SEC:-0.35}"

write_meta() {
  local esc_model esc_rel esc_api esc_sha esc_ver esc_apk esc_cmd
  esc_model="$(json_escape "${DEVICE_MODEL:-unknown}")"
  esc_rel="$(json_escape "${ANDROID_RELEASE:-unknown}")"
  esc_api="$(json_escape "${API_LEVEL:-unknown}")"
  esc_sha="$(json_escape "$COMMIT_SHA")"
  esc_ver="$(json_escape "$APP_VERSION")"
  esc_apk="$(json_escape "$APP_APK")"
  esc_cmd="$(json_escape "MONKEY_SEED=$MONKEY_SEED bash scripts/quality/run-aggressive-emulator-chaos.sh $OUT_DIR $MONKEY_EVENTS $APP_APK")"
  cat > "$META_FILE" <<EOF
{
  "package": "$PKG",
  "activity": "$ACTIVITY",
  "commit_sha": "$esc_sha",
  "app_version": "$esc_ver",
  "api_level": "$esc_api",
  "android_release": "$esc_rel",
  "device_model": "$esc_model",
  "monkey_seed": "$MONKEY_SEED",
  "monkey_events": $MONKEY_EVENTS,
  "apk_path": "$esc_apk",
  "started_at_utc": "$(date -u +%Y-%m-%dT%H:%M:%SZ)",
  "repro_command": "$esc_cmd"
}
EOF
}

record_event() {
  local step="$1" status="$2" dur_ms="$3" pid="$4" detail="$5" cmd="${6:-}" shot="${7:-}" dump="${8:-}"
  SEQ_ID=$(( SEQ_ID + 1 ))
  printf '{"seq":%s,"step":"%s","status":"%s","duration_ms":%s,"pid":"%s","api_level":"%s","detail":"%s","command":"%s","screenshot":"%s","ui_dump":"%s"}\n' \
    "$SEQ_ID" \
    "$(json_escape "$step")" \
    "$status" \
    "$dur_ms" \
    "$(json_escape "$pid")" \
    "$(json_escape "${API_LEVEL:-unknown}")" \
    "$(json_escape "$detail")" \
    "$(json_escape "$cmd")" \
    "$(json_escape "$shot")" \
    "$(json_escape "$dump")" >> "$EVENTS_FILE"
}

record_failure() {
  local step="$1" kind="$2" detail="$3" dur_ms="$4" pid="${5:-}" cmd="${6:-}" shot="${7:-}" dump="${8:-}"
  FAIL_COUNT=$(( FAIL_COUNT + 1 ))
  CHAOS_RC=1
  local clean_detail
  clean_detail="$(printf '%s' "$detail" | tr '\n\r|' '   ')"
  echo "${step}|${kind}|${clean_detail} [api=${API_LEVEL:-?},sha=${COMMIT_SHA:0:8},seq=$((SEQ_ID + 1))]" >> "$FAILURES_FILE"
  echo "FAIL [$step] ($kind) $clean_detail (${dur_ms}ms)" | tee -a "$SUMMARY_FILE"
  record_event "$step" "FAIL" "$dur_ms" "$pid" "$clean_detail" "$cmd" "$shot" "$dump"
}

capture_screenshot() {
  local tag="$1"
  local safe_tag dest err_file rc
  safe_tag="$(sanitize_name "$tag")"
  dest="$SHOT_DIR/${safe_tag}.png"
  err_file="$OUT_DIR/.screencap.err"
  if adb exec-out screencap -p > "$dest" 2> "$err_file"; then
    if [ -s "$dest" ]; then
      rm -f "$err_file"
      printf '%s' "screenshots/${safe_tag}.png"
      return 0
    fi
    rm -f "$dest"
    echo "WARN: empty screenshot for $tag" | tee -a "$SUMMARY_FILE"
  else
    rc=$?
    rm -f "$dest"
    echo "WARN: screencap failed for $tag (rc=$rc): $(tr '\n' ' ' < "$err_file")" | tee -a "$SUMMARY_FILE"
  fi
  rm -f "$err_file"
  return 1
}

capture_failure_screenshot() {
  local tag="$1"
  if [ "$FAIL_SHOT_COUNT" -lt "$MAX_FAIL_SHOTS" ]; then
    FAIL_SHOT_COUNT=$(( FAIL_SHOT_COUNT + 1 ))
    capture_screenshot "fail-${tag}" || true
  fi
}

run_checked_adb() {
  local step="$1"
  shift
  local cmd_str="adb $*"
  local out_file="$OUT_DIR/.adb_step.out"
  local t0 t1 dur rc snippet
  t0="$(now_ms)"
  if adb "$@" > "$out_file" 2>&1; then
    rc=0
  else
    rc=$?
  fi
  t1="$(now_ms)"
  dur="$(( t1 - t0 ))"
  if [ "$rc" -ne 0 ]; then
    snippet="$(head -c 260 "$out_file" 2>/dev/null | tr '\n\r' '  ')"
    STEP_COUNT=$(( STEP_COUNT + 1 ))
    record_failure "$step" "CMD_FAILED" "cmd='${cmd_str}' rc=${rc} output='${snippet}'" "$dur" "" "$cmd_str" "" ""
  fi
  rm -f "$out_file"
  return "$rc"
}

check_logcat_delta() {
  local phase="$1"
  local log_tmp="$OUT_DIR/.logcat_phase.txt"
  if ! adb logcat -d -v threadtime > "$log_tmp" 2>&1; then
    record_failure "logcat:${phase}" "LOGCAT_FAILED" "adb logcat failed during phase ${phase}" "0" "" "adb logcat -d -v threadtime"
    rm -f "$log_tmp"
    return 1
  fi
  local total_lines
  total_lines="$(wc -l < "$log_tmp" | tr -d ' ')"
  if [ "$total_lines" -gt "$LAST_LOGCAT_LINES" ]; then
    local start_line=$(( LAST_LOGCAT_LINES + 1 ))
    local cairn_hit
    cairn_hit="$(sed -n "${start_line},${total_lines}p" "$log_tmp" | grep -E "ANR in ${PKG}|Process: ${PKG}|${PKG}.*SecurityException|com\.selfcarehero\.nativeapp.*(Exception|Error)" | head -n 2 | tr '\n\r|' '   ')"
    if [ -n "$cairn_hit" ]; then
      STEP_COUNT=$(( STEP_COUNT + 1 ))
      record_failure "logcat:${phase}" "LOGCAT_FATAL" "$cairn_hit" "0" "" "adb logcat -d -v threadtime (lines ${start_line}..${total_lines})"
    fi
  fi
  LAST_LOGCAT_LINES="$total_lines"
  rm -f "$log_tmp"
  return 0
}

INFRA_INCIDENT_COUNT=0
INFRA_RECOVERED_COUNT=0
INFRA_ABORTED=0
SEEN_INFRA_KEYS=""

capture_infra_diagnostics() {
  local incident_id="$1"
  local dump_path="$2"
  local shot_rel="$3"
  local inc_dir="$OUT_DIR/infra-incidents/incident-${incident_id}"
  mkdir -p "$inc_dir"
  [ -f "$dump_path" ] && cp "$dump_path" "$inc_dir/ui-dump.xml" 2>/dev/null || true
  if [ -n "$shot_rel" ] && [ -f "$OUT_DIR/$shot_rel" ]; then
    cp "$OUT_DIR/$shot_rel" "$inc_dir/screen.png" 2>/dev/null || true
  fi
  adb shell dumpsys window windows > "$inc_dir/windows.txt" 2>&1 || true
  adb shell dumpsys activity top > "$inc_dir/activity-top.txt" 2>&1 || true
  adb shell ps -A > "$inc_dir/processes.txt" 2>&1 || true
  adb shell dumpsys meminfo > "$inc_dir/meminfo.txt" 2>&1 || true
  adb logcat -d -t 400 -v threadtime > "$inc_dir/logcat-tail.txt" 2>&1 || true
  printf '%s' "infra-incidents/incident-${incident_id}"
}

attempt_infra_modal_recovery() {
  local owner_proc="$1"
  local dump_path="$2"
  local route_arg="$3"
  local hub_arg="$4"

  local coords=""
  coords="$(python3 "$UI_VERIFIER" --xml "$dump_path" \
    --find-button "Close app" \
    --find-button "Wait" \
    --find-button "OK" \
    --find-button "Don't allow" 2>/dev/null || true)"
  if [ -n "$coords" ]; then
    local tap_x="${coords%% *}"
    local tap_y="${coords##* }"
    adb shell input tap "$tap_x" "$tap_y" >/dev/null 2>&1 || true
    sleep 0.8
  else
    adb shell input keyevent 4 >/dev/null 2>&1 || true
    sleep 0.6
  fi

  case "$owner_proc" in
    com.google.android.apps.nexuslauncher|com.android.launcher*|org.lineageos.trebuchet)
      adb shell am force-stop "$owner_proc" >/dev/null 2>&1 || true
      sleep 1.0
      ;;
  esac

  if [ -n "$hub_arg" ]; then
    adb shell am start -W -n "$ACTIVITY" --es extra_open_route "growth" --es extra_open_hub "$hub_arg" >/dev/null 2>&1 || true
  elif [ -n "$route_arg" ]; then
    adb shell am start -W -n "$ACTIVITY" --es extra_open_route "$route_arg" >/dev/null 2>&1 || true
  else
    adb shell am start -W -n "$ACTIVITY" >/dev/null 2>&1 || true
  fi
  sleep 0.8
}

verify_screen_state() {
  local step="$1"
  local t0="$2"
  local route_arg="$3"
  local hub_arg="$4"
  local take_shot="$5"
  local repro_cmd="$6"

  if [ "$INFRA_ABORTED" -ne 0 ]; then
    return 1
  fi

  sleep "$STEP_SLEEP_SEC"
  local pid=""
  pid="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}')"
  if [ -z "$pid" ]; then
    sleep "$STEP_SLEEP_SEC"
    pid="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}')"
  fi

  local safe_tag dump_rel dump_path shot_rel=""
  safe_tag="$(sanitize_name "$step")"
  dump_rel="ui-dumps/${safe_tag}.xml"
  dump_path="$OUT_DIR/$dump_rel"

  if [ -z "$pid" ]; then
    local t1 dur
    t1="$(now_ms)"
    dur="$(( t1 - t0 ))"
    STEP_COUNT=$(( STEP_COUNT + 1 ))
    shot_rel="$(capture_failure_screenshot "$step" || true)"
    record_failure "$step" "DEAD" "Process $PKG dead after $step" "$dur" "" "$repro_cmd" "$shot_rel" ""
    # Attempt recovery launch so later checks can still run
    adb shell am start -W -n "$ACTIVITY" >/dev/null 2>&1 || true
    sleep 0.6
    return 1
  fi

  # Dump and verify UI hierarchy, polling briefly only while an in-flight
  # singleTop onNewIntent -> Compose NavHost transition settles (WRONG_DESTINATION).
  local dumped=0 verify_json="" verify_rc=1 verify_status="" max_polls=6 poll
  for poll in $(seq 1 "$max_polls"); do
    dumped=0
    local attempt
    for attempt in 1 2; do
      if adb shell uiautomator dump "$REMOTE_DUMP" >/dev/null 2>&1 && adb pull "$REMOTE_DUMP" "$dump_path" >/dev/null 2>&1; then
        if [ -s "$dump_path" ]; then
          dumped=1
          break
        fi
      fi
      sleep 0.35
    done

    if [ "$dumped" -ne 1 ]; then
      break
    fi

    local py_args=("$UI_VERIFIER" --xml "$dump_path" --require-package "$PKG" --min-text-nodes 1)
    if [ -n "$hub_arg" ]; then
      py_args+=(--hub "$hub_arg")
    elif [ -n "$route_arg" ]; then
      py_args+=(--route "$route_arg")
    fi

    verify_json="$(python3 "${py_args[@]}" 2>&1)"
    verify_rc=$?
    if [ "$verify_rc" -eq 0 ]; then
      break
    fi

    verify_status="$(python3 -c 'import json,sys
try:
    print(json.loads(sys.argv[1]).get("status",""))
except Exception:
    print("")
' "$verify_json")"
    if [ "$verify_status" != "WRONG_DESTINATION" ] || [ "$poll" -eq "$max_polls" ]; then
      break
    fi
    sleep 0.6
  done

  if [ "$dumped" -ne 1 ]; then
    local t1 dur
    t1="$(now_ms)"
    dur="$(( t1 - t0 ))"
    STEP_COUNT=$(( STEP_COUNT + 1 ))
    shot_rel="$(capture_failure_screenshot "$step" || true)"
    record_failure "$step" "DUMP_FAILED" "uiautomator dump failed or returned empty XML after $step" "$dur" "$pid" "$repro_cmd" "$shot_rel" ""
    return 1
  fi

  local t1 dur
  t1="$(now_ms)"
  dur="$(( t1 - t0 ))"

  if [ "$verify_rc" -ne 0 ]; then
    local parsed_meta verify_class is_cairn_defect is_infra_defect should_recover owner_proc dialog_txt
    parsed_meta="$(python3 -c 'import json,sys
try:
    d = json.loads(sys.argv[1])
except Exception:
    d = {}
print("\t".join([
    str(d.get("classification", "UI_CHECK_FAILED")),
    "1" if d.get("is_cairn_defect") else "0",
    "1" if d.get("is_infra_defect") else "0",
    "1" if d.get("should_recover_infra") else "0",
    str(d.get("owner_process", "unknown")).replace("\t", " "),
    str(d.get("dialog_text") or "").replace("\t", " ")[:180],
]))' "$verify_json")"
    IFS=$'\t' read -r verify_class is_cairn_defect is_infra_defect should_recover owner_proc dialog_txt <<< "$parsed_meta"

    # Real Cairn ANR/crash or genuine app UI failure remains a hard failure.
    if [ "$is_cairn_defect" = "1" ] || [ "$should_recover" != "1" ]; then
      STEP_COUNT=$(( STEP_COUNT + 1 ))
      shot_rel="$(capture_failure_screenshot "$step" || true)"
      record_failure "$step" "$verify_class" "$verify_json" "$dur" "$pid" "$repro_cmd" "$shot_rel" "$dump_rel"
      return 1
    fi

    # Non-Cairn OS / Launcher modal dialog blocking screen:
    # 1. Capture original evidence & system diagnostics ONCE.
    # 2. Attempt controlled recovery & verify Cairn renders cleanly before resuming.
    # 3. Abort remaining sweep cleanly if recovery fails so we do not file 45 duplicates.
    shot_rel="$(capture_failure_screenshot "infra-${step}" || true)"
    INFRA_INCIDENT_COUNT=$(( INFRA_INCIDENT_COUNT + 1 ))
    local inc_rel cairn_alive recovery_ok=0 rec_attempt
    inc_rel="$(capture_infra_diagnostics "$INFRA_INCIDENT_COUNT" "$dump_path" "$shot_rel")"
    cairn_alive="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}')"

    for rec_attempt in 1 2; do
      attempt_infra_modal_recovery "$owner_proc" "$dump_path" "$route_arg" "$hub_arg"
      if adb shell uiautomator dump "$REMOTE_DUMP" >/dev/null 2>&1 && adb pull "$REMOTE_DUMP" "$dump_path" >/dev/null 2>&1 && [ -s "$dump_path" ]; then
        local rec_args=("$UI_VERIFIER" --xml "$dump_path" --require-package "$PKG" --min-text-nodes 1)
        if [ -n "$hub_arg" ]; then
          rec_args+=(--hub "$hub_arg")
        elif [ -n "$route_arg" ]; then
          rec_args+=(--route "$route_arg")
        fi
        if verify_json="$(python3 "${rec_args[@]}" 2>&1)"; then
          recovery_ok=1
          break
        fi
      fi
    done

    local dedupe_key="${verify_class}:${owner_proc}"
    local inc_detail="classification=${verify_class} owner_process=${owner_proc} cairn_pid=${cairn_alive:-none} dialog='${dialog_txt}' recovery=$([ "$recovery_ok" -eq 1 ] && echo RECOVERED || echo FAILED) diag=${inc_rel}"
    if [[ "|${SEEN_INFRA_KEYS}|" != *"|${dedupe_key}|"* ]]; then
      SEEN_INFRA_KEYS="${SEEN_INFRA_KEYS}|${dedupe_key}"
      STEP_COUNT=$(( STEP_COUNT + 1 ))
      if [ "$recovery_ok" -eq 1 ]; then
        INFRA_RECOVERED_COUNT=$(( INFRA_RECOVERED_COUNT + 1 ))
        echo "infra:${verify_class}|INFRA_RECOVERED|${inc_detail} [api=${API_LEVEL:-?},sha=${COMMIT_SHA:0:8},seq=$((SEQ_ID + 1))]" >> "$INFRA_RECOVERED_FILE"
        echo "WARN [infra:${verify_class}] (INFRA_RECOVERED) ${inc_detail} (${dur}ms)" | tee -a "$SUMMARY_FILE"
        record_event "infra:${verify_class}" "WARN_INFRA_RECOVERED" "$dur" "${cairn_alive:-$pid}" "$inc_detail" "$repro_cmd" "$shot_rel" "$dump_rel"
      else
        record_failure "infra:${verify_class}" "INFRA_${verify_class}" "$inc_detail" "$dur" "${cairn_alive:-$pid}" "$repro_cmd" "$shot_rel" "$dump_rel"
      fi
    else
      echo "INFO: Suppressed duplicate ${dedupe_key} modal at step '${step}' (${inc_detail})" | tee -a "$SUMMARY_FILE"
    fi

    if [ "$recovery_ok" -ne 1 ]; then
      INFRA_ABORTED=1
      echo "INFRA_ABORT: Emulator blocked by unrecoverable ${verify_class} (${owner_proc}); aborting remaining exploration steps cleanly." | tee -a "$SUMMARY_FILE"
      return 1
    fi

    # Recovery succeeded and Cairn now renders cleanly on the target step.
    t1="$(now_ms)"
    dur="$(( t1 - t0 ))"
    STEP_COUNT=$(( STEP_COUNT + 1 ))
    if [ "$take_shot" = "1" ]; then
      shot_rel="$(capture_screenshot "$step" || true)"
    fi
    PASS_COUNT=$(( PASS_COUNT + 1 ))
    record_event "$step" "PASS" "$dur" "$pid" "recovered_after_${verify_class}: $verify_json" "$repro_cmd" "$shot_rel" "$dump_rel"
    return 0
  fi

  STEP_COUNT=$(( STEP_COUNT + 1 ))
  if [ "$take_shot" = "1" ]; then
    shot_rel="$(capture_screenshot "$step" || true)"
  fi
  PASS_COUNT=$(( PASS_COUNT + 1 ))
  record_event "$step" "PASS" "$dur" "$pid" "$verify_json" "$repro_cmd" "$shot_rel" "$dump_rel"
  return 0
}

echo "=== Cairn Aggressive Emulator Exploration & Chaos Suite ===" | tee "$SUMMARY_FILE"
echo "Package: $PKG | Device: ${DEVICE_MODEL:-unknown} (API ${API_LEVEL:-?}, Android ${ANDROID_RELEASE:-?}) | Monkey events: $MONKEY_EVENTS | Seed: $MONKEY_SEED" | tee -a "$SUMMARY_FILE"

# 1. Always install the downloaded debug APK so reused emulator state can never mask a stale build
echo "--- Installing debug APK for exploration suite (unconditional replace) ---" | tee -a "$SUMMARY_FILE"
if [ ! -f "$APP_APK" ]; then
  echo "ERROR: APK missing at $APP_APK" | tee -a "$SUMMARY_FILE"
  echo "apk_install|MISSING|Debug APK not found at $APP_APK" >> "$FAILURES_FILE"
  INFRA_ABORTED=1
  CHAOS_RC=1
  write_meta
  write_coverage
  exit 1
fi
if ! run_checked_adb "apk_install" install -r -t -g "$APP_APK"; then
  INFRA_ABORTED=1
  CHAOS_RC=1
  write_meta
  write_coverage
  exit 1
fi
PM_PATH_OUT="$(adb shell pm path "$PKG" 2>&1 | tr -d '\r')"
PM_PATH_RC=$?
if [ "$PM_PATH_RC" -ne 0 ] || ! printf '%s\n' "$PM_PATH_OUT" | grep -q '^package:'; then
  record_failure "apk_install_verify" "INFRA_APK_NOT_INSTALLED" "pm path failed or missing package after install (rc=${PM_PATH_RC}, out='${PM_PATH_OUT}')" "0" "" "adb shell pm path $PKG"
  INFRA_ABORTED=1
  CHAOS_RC=1
  write_meta
  write_coverage
  exit 1
fi
APK_INSTALLED=1

APP_VERSION="$(adb shell dumpsys package "$PKG" 2>/dev/null | awk -F= '/versionName=/ {print $2; exit}' | tr -d '\r' || echo "unknown")"
write_meta
write_coverage
adb logcat -c >/dev/null 2>&1 || echo "WARN: adb logcat -c failed" | tee -a "$SUMMARY_FILE"
LAST_LOGCAT_LINES=0

run_checked_adb "force_stop_initial" shell am force-stop "$PKG" || true
run_checked_adb "gfxinfo_reset" shell dumpsys gfxinfo "$PKG" reset || true

T0="$(now_ms)"
if adb shell am start -W -n "$ACTIVITY" > "$OUT_DIR/launch-timing.txt" 2>&1; then
  RC=0
else
  RC=$?
fi
if [ "$RC" -ne 0 ]; then
  STEP_COUNT=$(( STEP_COUNT + 1 ))
  record_failure "cold_launch_cmd" "CMD_FAILED" "am start failed with rc=${RC}: $(head -c 220 "$OUT_DIR/launch-timing.txt" | tr '\n\r' '  ')" "$(( $(now_ms) - T0 ))" "" "adb shell am start -W -n $ACTIVITY"
fi
verify_screen_state "cold_launch" "$T0" "today" "" "1" "adb shell am start -W -n $ACTIVITY"
check_logcat_delta "cold_launch"

# 2. All 14 SanctuaryRoutes — real UI destination assertion + screenshot for EVERY route
echo "--- Verifying all 14 SanctuaryRoutes via uiautomator dump + screenshots (shuffle=${SHUFFLE_ORDER:-0}, seed=${MONKEY_SEED}) ---" | tee -a "$SUMMARY_FILE"
ROUTE_LIST=(
  "today" "plan" "timeblocking" "learn" "you"
  "growth" "insights" "reflect" "urge" "settings" "reminders"
  "plugins" "plugin_editor" "plugin_detail"
)
if [ "${SHUFFLE_ORDER:-0}" = "1" ]; then
  mapfile -t ROUTE_LIST < <(python3 -c 'import random,sys; r=sys.argv[2:]; random.Random(int(sys.argv[1])).shuffle(r); print("\n".join(r))' "$MONKEY_SEED" "${ROUTE_LIST[@]}")
fi
for ROUTE in "${ROUTE_LIST[@]}"; do
  [ "$INFRA_ABORTED" -ne 0 ] && break
  T0="$(now_ms)"
  REPRO="adb shell am start -W -n $ACTIVITY --es extra_open_route $ROUTE"
  if run_checked_adb "launch_route:${ROUTE}" shell am start -W -n "$ACTIVITY" --es extra_open_route "$ROUTE"; then
    if verify_screen_state "route:${ROUTE}" "$T0" "$ROUTE" "" "1" "$REPRO"; then
      ROUTES_VISITED=$(( ROUTES_VISITED + 1 ))
      ROUTES_PASSED=$(( ROUTES_PASSED + 1 ))
    elif [ "$INFRA_ABORTED" -eq 0 ]; then
      ROUTES_VISITED=$(( ROUTES_VISITED + 1 ))
      ROUTES_FAILED=$(( ROUTES_FAILED + 1 ))
    fi
  else
    ROUTES_FAILED=$(( ROUTES_FAILED + 1 ))
  fi
done
check_logcat_delta "routes"

# 3. All 14 GrowthHub deep links — real hub title assertion via uiautomator dump
echo "--- Verifying all 14 GrowthHubs via uiautomator dump ---" | tee -a "$SUMMARY_FILE"
HUB_LIST=(
  "domains" "systems" "things_learned" "roadmap" "mindmap" "body" "studio"
  "lab" "recall" "library" "exploration" "compounding" "virtues" "life_atlas"
)
if [ "${SHUFFLE_ORDER:-0}" = "1" ]; then
  mapfile -t HUB_LIST < <(python3 -c 'import random,sys; h=sys.argv[2:]; random.Random(int(sys.argv[1]) + 17).shuffle(h); print("\n".join(h))' "$MONKEY_SEED" "${HUB_LIST[@]}")
fi
for HUB in "${HUB_LIST[@]}"; do
  [ "$INFRA_ABORTED" -ne 0 ] && break
  T0="$(now_ms)"
  REPRO="adb shell am start -W -n $ACTIVITY --es extra_open_route growth --es extra_open_hub $HUB"
  SHOT="0"
  case "$HUB" in
    life_atlas|body|mindmap|virtues) SHOT="1" ;;
  esac
  if run_checked_adb "launch_hub:${HUB}" shell am start -W -n "$ACTIVITY" --es extra_open_route "growth" --es extra_open_hub "$HUB"; then
    if verify_screen_state "hub:${HUB}" "$T0" "growth" "$HUB" "$SHOT" "$REPRO"; then
      HUBS_VISITED=$(( HUBS_VISITED + 1 ))
      HUBS_PASSED=$(( HUBS_PASSED + 1 ))
    elif [ "$INFRA_ABORTED" -eq 0 ]; then
      HUBS_VISITED=$(( HUBS_VISITED + 1 ))
      HUBS_FAILED=$(( HUBS_FAILED + 1 ))
    fi
  else
    HUBS_FAILED=$(( HUBS_FAILED + 1 ))
  fi
done
check_logcat_delta "growth_hubs"

# 4. Adversarial & retired deep-link payloads — reset cleanly to cold Home before each so we verify safe fallback!
echo "--- Verifying adversarial & retired deep-link payloads fall back safely ---" | tee -a "$SUMMARY_FILE"
shell_quote() {
  local escaped="${1//\'/\'\\\'\'}"
  printf "'%s'" "$escaped"
}

for PAYLOAD in \
  "" "ai_hub" "nonexistent_route_xyz" "../../etc/passwd" "javascript:alert(1)" "<script>" \
  "plugin://nonexistent" "plugin://nonexistent/screen" "plugin://"; do
  [ "$INFRA_ABORTED" -ne 0 ] && break
  LABEL="adversarial:${PAYLOAD:-empty}"
  QUOTED_PAYLOAD="$(shell_quote "$PAYLOAD")"
  T0="$(now_ms)"
  adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
  REPRO="adb shell \"am start -W -n $ACTIVITY --es extra_open_route $QUOTED_PAYLOAD\""
  if adb shell "am start -W -n $ACTIVITY --es extra_open_route $QUOTED_PAYLOAD" >/dev/null 2>&1; then
    RC=0
  else
    RC=$?
  fi
  if [ "$RC" -ne 0 ]; then
    STEP_COUNT=$(( STEP_COUNT + 1 ))
    record_failure "$LABEL" "CMD_FAILED" "am start failed with rc=${RC}" "$(( $(now_ms) - T0 ))" "" "$REPRO"
  else
    verify_screen_state "$LABEL" "$T0" "today" "" "0" "$REPRO"
  fi
done
check_logcat_delta "adversarial_deeplinks"

# 5. Font scale sweep (0.85, 1.3, 1.5, 2.0) — capture screenshot at 2.0
echo "--- Font scale sweep (0.85, 1.3, 1.5, 2.0) ---" | tee -a "$SUMMARY_FILE"
for SCALE in "0.85" "1.3" "1.5" "2.0"; do
  [ "$INFRA_ABORTED" -ne 0 ] && break
  T0="$(now_ms)"
  run_checked_adb "set_font_scale:${SCALE}" shell settings put system font_scale "$SCALE" || true
  run_checked_adb "launch_font_scale:${SCALE}" shell am start -W -n "$ACTIVITY" --es extra_open_route "today" || true
  SHOT="0"
  [ "$SCALE" = "2.0" ] && SHOT="1"
  verify_screen_state "font_scale:${SCALE}" "$T0" "today" "" "$SHOT" "adb shell settings put system font_scale $SCALE"
done
run_checked_adb "reset_font_scale" shell settings put system font_scale 1.0 || true
check_logcat_delta "font_scale"

# 6. Orientation rotation (landscape, reverse-landscape, portrait)
echo "--- Orientation sweep ---" | tee -a "$SUMMARY_FILE"
run_checked_adb "disable_auto_rotate" shell settings put system accelerometer_rotation 0 || true
for ROT in "1" "3" "0"; do
  [ "$INFRA_ABORTED" -ne 0 ] && break
  T0="$(now_ms)"
  run_checked_adb "set_rotation:${ROT}" shell settings put system user_rotation "$ROT" || true
  SHOT="0"
  [ "$ROT" = "1" ] && SHOT="1"
  verify_screen_state "rotation:${ROT}" "$T0" "today" "" "$SHOT" "adb shell settings put system user_rotation $ROT"
done
check_logcat_delta "rotation"

# 7. Dark / Light UI mode toggles
echo "--- Dark / Light theme switch stress ---" | tee -a "$SUMMARY_FILE"
for MODE in "yes" "no"; do
  [ "$INFRA_ABORTED" -ne 0 ] && break
  T0="$(now_ms)"
  run_checked_adb "set_uimode:${MODE}" shell cmd uimode night "$MODE" || true
  SHOT="0"
  [ "$MODE" = "yes" ] && SHOT="1"
  verify_screen_state "uimode_night:${MODE}" "$T0" "today" "" "$SHOT" "adb shell cmd uimode night $MODE"
done
check_logcat_delta "theme_mode"

# 8. Low-memory trim pressure + Process-death survival (verified with UI hierarchy!)
if [ "$INFRA_ABORTED" -eq 0 ]; then
  echo "--- Memory trim & process-death recovery ---" | tee -a "$SUMMARY_FILE"
  T0="$(now_ms)"
  run_checked_adb "trim_memory_cmd" shell am send-trim-memory "$PKG" RUNNING_CRITICAL || true
  run_checked_adb "trim_memory_launch" shell am start -W -n "$ACTIVITY" --es extra_open_route "insights" || true
  verify_screen_state "trim_memory_critical" "$T0" "insights" "" "0" "adb shell am send-trim-memory $PKG RUNNING_CRITICAL"
fi

if [ "$INFRA_ABORTED" -eq 0 ]; then
  T0="$(now_ms)"
  run_checked_adb "press_home" shell input keyevent 3 || true
  sleep 0.3
  run_checked_adb "kill_process" shell am kill "$PKG" || true
  sleep 0.3
  run_checked_adb "relaunch_after_kill" shell am start -W -n "$ACTIVITY" --es extra_open_route "today" || true
  verify_screen_state "process_death_relaunch" "$T0" "today" "" "1" "adb shell am kill $PKG && adb shell am start -W -n $ACTIVITY"
  check_logcat_delta "memory_and_process_death"
fi

# 9. Capture gfxinfo frame/jank metrics after sweep
if ! adb shell dumpsys gfxinfo "$PKG" > "$OUT_DIR/gfxinfo.txt" 2>&1; then
  echo "WARN: dumpsys gfxinfo failed" | tee -a "$SUMMARY_FILE"
fi

# 10. Strict deterministic Android Monkey (NO --ignore-security-exceptions!)
if [ "$INFRA_ABORTED" -eq 0 ]; then
  echo "--- Running STRICT Android Monkey ($MONKEY_EVENTS events, throttle 5ms, seed $MONKEY_SEED) ---" | tee -a "$SUMMARY_FILE"
  MONKEY_CMD="adb shell monkey -p $PKG --pct-touch 50 --pct-motion 20 --pct-nav 15 --pct-majornav 10 --pct-appswitch 5 --throttle 5 -s $MONKEY_SEED -v $MONKEY_EVENTS"
  T0="$(now_ms)"
  adb shell monkey \
    -p "$PKG" \
    --pct-touch 50 \
    --pct-motion 20 \
    --pct-nav 15 \
    --pct-majornav 10 \
    --pct-appswitch 5 \
    --throttle 5 \
    -s "$MONKEY_SEED" \
    -v "$MONKEY_EVENTS" > "$OUT_DIR/monkey.txt" 2>&1
  MONKEY_RC=$?
  MONKEY_DUR="$(( $(now_ms) - T0 ))"
  echo "Monkey exit code: $MONKEY_RC (${MONKEY_DUR}ms)" | tee -a "$SUMMARY_FILE"
  STEP_COUNT=$(( STEP_COUNT + 1 ))
  if [ "$MONKEY_RC" -ne 0 ]; then
    SHOT_REL="$(capture_failure_screenshot "monkey" || true)"
    record_failure "monkey" "EXIT_${MONKEY_RC}" "Monkey exited with code ${MONKEY_RC} (seed=${MONKEY_SEED})" "$MONKEY_DUR" "" "$MONKEY_CMD" "$SHOT_REL" ""
  elif grep -qE "CRASH:|ANR in |shortMsg=|// NOT RESPONDING|SecurityException" "$OUT_DIR/monkey.txt" 2>/dev/null; then
    HIT="$(grep -E "CRASH:|ANR in |shortMsg=|// NOT RESPONDING|SecurityException" "$OUT_DIR/monkey.txt" | head -n 2 | tr '\n\r|' '   ')"
    SHOT_REL="$(capture_failure_screenshot "monkey" || true)"
    record_failure "monkey" "CRASH_OR_SEC_EXCEPTION" "Monkey detected failure: ${HIT}" "$MONKEY_DUR" "" "$MONKEY_CMD" "$SHOT_REL" ""
  else
    PASS_COUNT=$(( PASS_COUNT + 1 ))
    record_event "monkey" "PASS" "$MONKEY_DUR" "" "events=${MONKEY_EVENTS} seed=${MONKEY_SEED}" "$MONKEY_CMD" "" ""
  fi
  check_logcat_delta "monkey"
else
  echo "Skipping Monkey because emulator exploration was aborted by unrecoverable infra incident." | tee -a "$SUMMARY_FILE"
fi

# 11. Viewport profile sweep (360dp narrow, 390dp common, 840dp tablet) + layout/a11y analysis
LAYOUT_A11Y_JSON="$OUT_DIR/layout-a11y-report.json"
LAYOUT_A11Y_MD="$OUT_DIR/LAYOUT_AND_A11Y.md"
LAYOUT_ANALYZER="$SCRIPT_DIR/analyze_ui_layout_and_a11y.py"
STATE_EXPLORER="$SCRIPT_DIR/state_aware_explorer.py"

if [ "$INFRA_ABORTED" -eq 0 ] && [ -f "$LAYOUT_ANALYZER" ]; then
  echo "--- Multi-viewport visual & TalkBack layout sweep (360dp, 390dp, 840dp) ---" | tee -a "$SUMMARY_FILE"
  for PROFILE_SPEC in \
    "phone_narrow_360:720x1600:320:720:1600" \
    "phone_common_390:1024x2216:420:1024:2216" \
    "tablet_expanded_840:1260x1920:240:1260:1920"; do
    [ "$INFRA_ABORTED" -ne 0 ] && break
    IFS=':' read -r P_ID P_SIZE P_DPI P_W P_H <<< "$PROFILE_SPEC"
    run_checked_adb "wm_size:${P_ID}" shell wm size "$P_SIZE" || true
    run_checked_adb "wm_density:${P_ID}" shell wm density "$P_DPI" || true
    # Monkey gestures can pull down the Quick Settings shade (com.android.systemui);
    # collapse it so layout profiling measures Cairn rather than SystemUI.
    adb shell cmd statusbar collapse >/dev/null 2>&1 || true
    T0="$(now_ms)"
    run_checked_adb "launch_profile:${P_ID}" shell am start -W -n "$ACTIVITY" --es extra_open_route "today" || true
    verify_screen_state "profile:${P_ID}" "$T0" "today" "" "1" "adb shell wm size $P_SIZE && adb shell wm density $P_DPI" || true
    P_DUMP="$DUMP_DIR/profile_${P_ID}.xml"
    if [ -f "$P_DUMP" ]; then
      python3 "$LAYOUT_ANALYZER" \
        --xml "$P_DUMP" \
        --route "today" \
        --device-profile "$P_ID" \
        --screen-width "$P_W" \
        --screen-height "$P_H" \
        --density-dpi "$P_DPI" \
        --screenshot "screenshots/profile_${P_ID}.png" \
        --app-version "$APP_VERSION" >> "$LAYOUT_A11Y_JSON.jsonl" 2>&1 || true
    fi
  done
  adb shell wm size reset >/dev/null 2>&1 || true
  adb shell wm density reset >/dev/null 2>&1 || true

  # Analyze captured route dumps against default pixel_6 profile
  for R_NAME in \
    "today" "plan" "timeblocking" "learn" "you" \
    "growth" "insights" "reflect" "urge" "settings" "reminders" \
    "plugins" "plugin_editor" "plugin_detail"; do
    R_DUMP="$DUMP_DIR/route_${R_NAME}.xml"
    if [ -f "$R_DUMP" ]; then
      python3 "$LAYOUT_ANALYZER" \
        --xml "$R_DUMP" \
        --route "$R_NAME" \
        --device-profile "pixel_6" \
        --screen-width 1080 \
        --screen-height 2400 \
        --density-dpi 420 \
        --screenshot "screenshots/route_${R_NAME}.png" \
        --app-version "$APP_VERSION" >> "$LAYOUT_A11Y_JSON.jsonl" 2>&1 || true
    fi
  done

  python3 - "$LAYOUT_A11Y_JSON.jsonl" "$LAYOUT_A11Y_JSON" "$LAYOUT_A11Y_MD" <<'PYEOF'
import json, sys
from pathlib import Path
src, out_json, out_md = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
entries = []
if src.is_file():
    for line in src.read_text(encoding="utf-8", errors="replace").splitlines():
        line = line.strip()
        if line.startswith("{"):
            try:
                entries.append(json.loads(line))
            except Exception:
                pass
defects = [d for e in entries for d in e.get("defects", [])]
payload = {
    "schema_version": 1,
    "screens_analyzed": len(entries),
    "defects_total": len(defects),
    "layout_defects": sum(1 for d in defects if d.get("category") == "layout"),
    "a11y_defects": sum(1 for d in defects if d.get("category") == "accessibility"),
    "needs_baseline_review": sum(1 for e in entries if (e.get("baseline") or {}).get("needs_review")),
    "coverage_gaps": [
        "API 36 emulator image not pinned in CI workflow",
        "Physical OEM battery/Doze & hardware BiometricPrompt require real devices",
        "Visual baselines require explicit human review; auto_approve=false",
    ],
    "results": entries,
}
out_json.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
lines = [
    "### Layout, Visual Baseline & Accessibility Report",
    f"- Screens analyzed: `{len(entries)}` | Total findings: `{len(defects)}` (layout=`{payload['layout_defects']}`, a11y=`{payload['a11y_defects']}`)",
    f"- Screenshots needing manual baseline review: `{payload['needs_baseline_review']}` (`auto_approve=false`)",
    "- **Coverage note:** Exposes layout/a11y gaps; never claims all bugs found.",
]
out_md.write_text("\n".join(lines) + "\n", encoding="utf-8")
PYEOF
fi

# 12. Deterministic state-aware exploration (safety-guarded: QA_FX_ only for destructive actions)
if [ "$INFRA_ABORTED" -eq 0 ] && [ -f "$STATE_EXPLORER" ]; then
  echo "--- Running deterministic state-aware UI explorer (seed=$MONKEY_SEED, 12 steps) ---" | tee -a "$SUMMARY_FILE"
  python3 "$STATE_EXPLORER" --seed "$MONKEY_SEED" --max-steps 12 --route "today" --out-dir "$OUT_DIR" >> "$SUMMARY_FILE" 2>&1 || true
fi

if [ "$ROUTES_VISITED" -lt "$EXPECTED_ROUTES_COUNT" ] || [ "$HUBS_VISITED" -lt "$EXPECTED_HUBS_COUNT" ] || [ "$APK_INSTALLED" -ne 1 ] || [ "$INFRA_ABORTED" -ne 0 ]; then
  echo "INCOMPLETE_COVERAGE: apk_installed=$APK_INSTALLED routes=$ROUTES_VISITED/$EXPECTED_ROUTES_COUNT hubs=$HUBS_VISITED/$EXPECTED_HUBS_COUNT aborted=$INFRA_ABORTED" | tee -a "$SUMMARY_FILE"
  CHAOS_RC=1
fi
write_coverage
echo "Chaos summary: steps=$STEP_COUNT passed=$PASS_COUNT failures=$FAIL_COUNT routes=$ROUTES_VISITED/$EXPECTED_ROUTES_COUNT(pass=$ROUTES_PASSED,fail=$ROUTES_FAILED) hubs=$HUBS_VISITED/$EXPECTED_HUBS_COUNT(pass=$HUBS_PASSED,fail=$HUBS_FAILED) infra_incidents=$INFRA_INCIDENT_COUNT infra_recovered=$INFRA_RECOVERED_COUNT aborted=$INFRA_ABORTED rc=$CHAOS_RC" | tee -a "$SUMMARY_FILE"
echo "Repro command: MONKEY_SEED=$MONKEY_SEED bash scripts/quality/run-aggressive-emulator-chaos.sh $OUT_DIR $MONKEY_EVENTS $APP_APK" | tee -a "$SUMMARY_FILE"
exit "$CHAOS_RC"
