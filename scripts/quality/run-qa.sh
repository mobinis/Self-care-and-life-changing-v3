#!/usr/bin/env bash
set -uo pipefail

# Honest tiered QA Lab v2 runner for Cairn.
# Tiers:
#   --tier 1   Fast Feedback (guardrails + static QA + QA Lab self-tests + Web lint/test)
#   --tier 2   PR Gate (Tier 1 + Web build + HTML QA report + Android JVM/Lint/APK if installed)
#   --tier 3   Full Gate (Tier 2 + connected Android emulator instrumentation; default)

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
cd "$REPO_ROOT" || exit 2

TIER=3
while [ "$#" -gt 0 ]; do
  case "$1" in
    --tier) TIER="${2:-}"; shift 2 ;;
    --tier=*) TIER="${1#*=}"; shift ;;
    -h|--help) echo "Usage: bash scripts/quality/run-qa.sh [--tier 1|2|3]"; exit 0 ;;
    *) echo "Unknown option: $1" >&2; exit 2 ;;
  esac
done

case "$TIER" in
  1|2|3) ;;
  *) echo "Invalid tier '$TIER'. Expected 1, 2, or 3." >&2; exit 2 ;;
esac

FAILURES=0
SKIPPED=0
REPORT_DIR="native/app/build/reports/qa-lab"
mkdir -p "$REPORT_DIR"

record() {
  local label="$1" status="$2" detail="$3"
  printf "%-40s [%-16s] %s\n" "$label" "$status" "$detail"
  [ "$status" = "FAIL" ] && FAILURES=$((FAILURES + 1))
  [ "$status" = "SKIP_ENVIRONMENT" ] && SKIPPED=$((SKIPPED + 1))
  return 0
}

run_check() {
  local label="$1"; shift
  if "$@" >/tmp/cairn_qa_step.log 2>&1; then
    record "$label" "PASS" "exit=0"
  else
    local rc=$?
    record "$label" "FAIL" "exit=$rc ($(tail -n 1 /tmp/cairn_qa_step.log 2>/dev/null || echo see log))"
  fi
}

echo "=== Cairn Unified QA Lab v2 Runner (Tier $TIER) ==="
echo "Repo root: $REPO_ROOT"
echo ""

# Tier 1: Guardrails, Change-Impact, Static QA & All Self-Tests
run_check "Agent skills & workflow links" python3 .github/scripts/verify_agent_skills.py
run_check "AI-agent guardrails (strict)" python3 scripts/quality/agent_guardrails.py --output-json "$REPORT_DIR/guardrails.json" --output-md "$REPORT_DIR/guardrails.md" --strict
run_check "Change-impact planner" python3 scripts/quality/change_impact_planner.py --output-json "$REPORT_DIR/change-impact.json" --output-md "$REPORT_DIR/change-impact.md"
run_check "Kotlin syntax trap checker" python3 native/scripts/check_kotlin_syntax.py native/app/src
run_check "Cairn static quality policy" python3 native/scripts/check_static_quality.py
run_check "Test inventory integrity" python3 scripts/quality/validate-test-inventory.py
run_check "Quality shell syntax (bash -n)" bash -n scripts/quality/*.sh native/scripts/*.sh
run_check "Guardrails self-tests" python3 scripts/quality/agent_guardrails.py --self-test
run_check "Change-impact self-tests" python3 scripts/quality/change_impact_planner.py --self-test
run_check "Visual QA Lab v2 self-tests" python3 scripts/quality/visual_qa_lab.py --self-test
run_check "HTML report builder self-tests" python3 scripts/quality/qa_lab_report_builder.py --self-test
run_check "QA fetcher self-tests" python3 scripts/quality/fetch_latest_qa_report.py --self-test
run_check "Bug Radar self-tests" python3 scripts/quality/generate-bug-report.py --self-test
run_check "Fast ADB runner self-tests" python3 scripts/quality/run-android-instrumentation-fast.py --self-test
run_check "APK identity verifier self-tests" python3 scripts/quality/verify_apk_build_identity.py --self-test
run_check "UIAutomator verifier self-tests" python3 scripts/quality/verify_uiautomator_screen.py --self-test
run_check "State explorer self-tests" python3 scripts/quality/state_aware_explorer.py --self-test
run_check "Layout/A11y analyzer self-tests" python3 scripts/quality/analyze_ui_layout_and_a11y.py --self-test
run_check "Chaos harness mock-adb tests" bash scripts/quality/run-aggressive-emulator-chaos.test.sh
if command -v node >/dev/null 2>&1; then
  run_check "GitHub Issue sync & sticky PR tests" node --test scripts/quality/sync-bugs-to-github-issues.test.js scripts/quality/upsert-pr-comment.test.js
fi

JS_PM=""
command -v bun >/dev/null 2>&1 && JS_PM="bun"
[ -z "$JS_PM" ] && command -v npm >/dev/null 2>&1 && JS_PM="npm"

if [ -n "$JS_PM" ] && [ -f package.json ]; then
  run_check "Web TypeScript typecheck" "$JS_PM" run lint
  run_check "Web engine & UI unit tests" "$JS_PM" run test
else
  record "Web lint & unit tests" "SKIP_ENVIRONMENT" "bun/npm or package.json missing"
fi

# Tier 2: Web Build + HTML QA Report + Native JVM / Lint / APK
if [ "$TIER" -ge 2 ]; then
  if [ -n "$JS_PM" ] && [ -f package.json ]; then
    run_check "Web production build" "$JS_PM" run build
  else
    record "Web production build" "SKIP_ENVIRONMENT" "bun/npm or package.json missing"
  fi

  run_check "Build local HTML QA Lab report" python3 scripts/quality/qa_lab_report_builder.py \
    --run-label "local-tier-${TIER}" \
    --guardrails-json "$REPORT_DIR/guardrails.json" \
    --change-impact-json "$REPORT_DIR/change-impact.json" \
    --output-html "$REPORT_DIR/qa-lab-report.html" \
    --output-pr-comment "$REPORT_DIR/pr-comment.md"

  HAS_JAVA=0; HAS_SDK=0
  (command -v java >/dev/null 2>&1 || [ -n "${JAVA_HOME:-}" ]) && HAS_JAVA=1
  ([ -n "${ANDROID_HOME:-}" ] || [ -n "${ANDROID_SDK_ROOT:-}" ]) && HAS_SDK=1

  if [ "$HAS_JAVA" -eq 1 ] && [ "$HAS_SDK" -eq 1 ] && [ -x native/gradlew ]; then
    run_check "Android JVM unit tests" bash -c "cd native && ./gradlew :app:testDebugUnitTest --no-daemon --max-workers=1 --console=plain"
    run_check "Android Lint (debug)" bash -c "cd native && ./gradlew :app:lintDebug --no-daemon --max-workers=1 --console=plain"
    run_check "Android debug APK build" bash -c "cd native && ./gradlew :app:assembleDebug --no-daemon --max-workers=1 --console=plain"
  else
    record "Android JVM unit tests" "SKIP_ENVIRONMENT" "JDK 17 and/or ANDROID_HOME not installed"
    record "Android Lint (debug)" "SKIP_ENVIRONMENT" "JDK 17 and/or ANDROID_HOME not installed"
    record "Android debug APK build" "SKIP_ENVIRONMENT" "JDK 17 and/or ANDROID_HOME not installed"
  fi
fi

# Tier 3: Connected Android Instrumentation / Emulator Checks
if [ "$TIER" -ge 3 ]; then
  if command -v adb >/dev/null 2>&1 && adb devices 2>/dev/null | awk 'NR>1 && $2=="device" {found=1} END {exit !found}'; then
    if [ "${HAS_JAVA:-0}" -eq 1 ] && [ "${HAS_SDK:-0}" -eq 1 ]; then
      run_check "Android instrumentation suite" bash -c "cd native && ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain"
    else
      record "Android instrumentation suite" "SKIP_ENVIRONMENT" "Device present but JDK/ANDROID_HOME missing"
    fi
  else
    record "Android instrumentation suite" "SKIP_ENVIRONMENT" "No online adb device/emulator (runs on GitHub Actions)"
  fi
fi

rm -f /tmp/cairn_qa_step.log
echo ""
echo "HTML QA Lab Report: $REPORT_DIR/qa-lab-report.html"
if [ "$FAILURES" -gt 0 ]; then
  echo "OVERALL: FAIL ($FAILURES failing check(s), $SKIPPED skipped environment check(s))"
  exit 1
fi
if [ "$SKIPPED" -gt 0 ]; then
  echo "OVERALL: PARTIAL (Tier $TIER runnable checks passed; $SKIPPED environment check(s) skipped and NOT verified)"
  exit 0
fi
echo "OVERALL: OK (all Tier $TIER checks passed)"
exit 0
