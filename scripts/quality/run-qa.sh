#!/usr/bin/env bash
set -uo pipefail

# Honest tiered QA runner for Cairn.
# Tiers:
#   --tier 1   Fast Feedback (static QA gates + TypeScript lint + Web unit tests)
#   --tier 2   PR Gate (Tier 1 + Web production build + Android JVM unit tests / Lint / Debug APK)
#   --tier 3   Full / Release Gate (Tier 2 + connected Android emulator instrumentation; default)
#
# Reports explicit statuses: PASS, FAIL, SKIP_ENVIRONMENT.
# Never treats missing JDK/Android SDK/emulator/KVM as a passing test run.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
cd "$REPO_ROOT" || exit 2

TIER=3
while [ "$#" -gt 0 ]; do
  case "$1" in
    --tier)
      TIER="${2:-}"
      shift 2
      ;;
    --tier=*)
      TIER="${1#*=}"
      shift
      ;;
    -h|--help)
      echo "Usage: bash scripts/quality/run-qa.sh [--tier 1|2|3]"
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 2
      ;;
  esac
done

case "$TIER" in
  1|2|3) ;;
  *)
    echo "Invalid tier '$TIER'. Expected 1, 2, or 3." >&2
    exit 2
    ;;
esac

FAILURES=0
SKIPPED=0

record() {
  local label="$1"
  local status="$2"
  local detail="$3"
  printf "%-38s [%-16s] %s\n" "$label" "$status" "$detail"
  if [ "$status" = "FAIL" ]; then
    FAILURES=$((FAILURES + 1))
  elif [ "$status" = "SKIP_ENVIRONMENT" ]; then
    SKIPPED=$((SKIPPED + 1))
  fi
}

run_check() {
  local label="$1"
  shift
  if "$@" >/tmp/cairn_qa_step.log 2>&1; then
    record "$label" "PASS" "exit=0"
  else
    local rc=$?
    record "$label" "FAIL" "exit=$rc ($(tail -n 1 /tmp/cairn_qa_step.log 2>/dev/null || echo see log))"
  fi
}

echo "=== Cairn Unified QA Runner (Tier $TIER) ==="
echo "Repo root: $REPO_ROOT"
echo ""

# Tier 1: Static & Fast Unit Checks
run_check "Agent skills & workflow links" python3 .github/scripts/verify_agent_skills.py
run_check "Kotlin syntax trap checker" python3 native/scripts/check_kotlin_syntax.py native/app/src
run_check "Cairn static quality policy" python3 native/scripts/check_static_quality.py
run_check "Test inventory integrity" python3 scripts/quality/validate-test-inventory.py
run_check "Quality shell syntax (bash -n)" bash -n scripts/quality/*.sh
run_check "Bug Radar self-tests" python3 scripts/quality/generate-bug-report.py --self-test
run_check "Fast ADB runner self-tests" python3 scripts/quality/run-android-instrumentation-fast.py --self-test
run_check "APK identity verifier self-tests" python3 scripts/quality/verify_apk_build_identity.py --self-test
run_check "UIAutomator verifier self-tests" python3 scripts/quality/verify_uiautomator_screen.py --self-test
run_check "State explorer self-tests" python3 scripts/quality/state_aware_explorer.py --self-test
run_check "Layout/A11y analyzer self-tests" python3 scripts/quality/analyze_ui_layout_and_a11y.py --self-test
run_check "Chaos harness mock-adb tests" bash scripts/quality/run-aggressive-emulator-chaos.test.sh
if command -v node >/dev/null 2>&1; then
  run_check "GitHub Issue sync tests" node --test scripts/quality/sync-bugs-to-github-issues.test.js
fi

JS_PM=""
if command -v bun >/dev/null 2>&1; then
  JS_PM="bun"
elif command -v npm >/dev/null 2>&1; then
  JS_PM="npm"
fi

if [ -n "$JS_PM" ] && [ -f package.json ]; then
  run_check "Web TypeScript typecheck" "$JS_PM" run lint
  run_check "Web engine & UI unit tests" "$JS_PM" run test
else
  record "Web lint & unit tests" "SKIP_ENVIRONMENT" "bun/npm or package.json missing"
fi

# Tier 2: Web Build + Native JVM / Lint / Debug APK
if [ "$TIER" -ge 2 ]; then
  if [ -n "$JS_PM" ] && [ -f package.json ]; then
    run_check "Web production build" "$JS_PM" run build
  else
    record "Web production build" "SKIP_ENVIRONMENT" "bun/npm or package.json missing"
  fi

  HAS_JAVA=0
  HAS_SDK=0
  if command -v java >/dev/null 2>&1 || [ -n "${JAVA_HOME:-}" ]; then
    HAS_JAVA=1
  fi
  if [ -n "${ANDROID_HOME:-}" ] || [ -n "${ANDROID_SDK_ROOT:-}" ]; then
    HAS_SDK=1
  fi

  if [ "$HAS_JAVA" -eq 1 ] && [ "$HAS_SDK" -eq 1 ] && [ -x native/gradlew ]; then
    run_check "Android JVM unit tests" bash -c "cd native && ./gradlew :app:testDebugUnitTest --no-daemon --console=plain"
    run_check "Android Lint (debug)" bash -c "cd native && ./gradlew :app:lintDebug --no-daemon --console=plain"
    run_check "Android debug APK build" bash -c "cd native && ./gradlew :app:assembleDebug --no-daemon --console=plain"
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
    record "Android instrumentation suite" "SKIP_ENVIRONMENT" "No online adb device/emulator (use GitHub Actions workflow cairn-qa-emulator.yml)"
  fi
fi

rm -f /tmp/cairn_qa_step.log
echo ""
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
