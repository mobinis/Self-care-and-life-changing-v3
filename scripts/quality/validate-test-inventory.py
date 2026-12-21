#!/usr/bin/env python3
"""Validates Cairn's real test inventory across Kotlin unit tests, androidTest, and TS tests.

Enforces:
- Parity between raw @Test annotations and summarize_android_tests.discover_android_tests()
- Minimum unit and instrumentation test thresholds
- Zero @Ignore/@Disabled, Thread.sleep(, or unescaped-JSON string literal traps
- package.json `test` script covers all discovered src/**/*.test.{ts,tsx} files
"""

from __future__ import annotations

import argparse
import importlib.util
import json
import re
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
UNIT_DIR = REPO_ROOT / "native/app/src/test/java"
ANDROID_TEST_DIR = REPO_ROOT / "native/app/src/androidTest/java"
TS_TEST_DIR = REPO_ROOT / "src"
PACKAGE_JSON_PATH = REPO_ROOT / "package.json"
SUMMARIZER_PATH = REPO_ROOT / "native/scripts/summarize_android_tests.py"

TEST_ANNOTATION_RE = re.compile(r"(?m)^\s*@Test\b")
IGNORED_RE = re.compile(r"@(?:Ignore|Disabled)\b")
SLEEP_RE = re.compile(r"\bThread\.sleep\s*\(")
# Catch unescaped double-quoted JSON inside standard Kotlin string literals like "{"v":25}"
UNESCAPED_JSON_STR_RE = re.compile(r'assertEquals\(\s*"\{"[A-Za-z0-9_]+":')


def load_discover_android_tests():
    spec = importlib.util.spec_from_file_location("summarize_android_tests", SUMMARIZER_PATH)
    if spec is None or spec.loader is None:
        raise RuntimeError(f"Unable to load {SUMMARIZER_PATH}")
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod.discover_android_tests


def scan_kotlin_tests(root: Path) -> tuple[int, int, list[str]]:
    if not root.is_dir():
        return 0, 0, [f"Missing directory: {root.relative_to(REPO_ROOT)}"]
    kt_files = sorted(root.rglob("*.kt"))
    test_methods = 0
    errors: list[str] = []
    for path in kt_files:
        text = path.read_text(encoding="utf-8", errors="replace")
        rel = path.relative_to(REPO_ROOT)
        test_methods += len(TEST_ANNOTATION_RE.findall(text))
        if IGNORED_RE.search(text):
            errors.append(f"{rel}: contains forbidden @Ignore/@Disabled")
        if SLEEP_RE.search(text):
            errors.append(f"{rel}: contains forbidden Thread.sleep(")
        if UNESCAPED_JSON_STR_RE.search(text):
            errors.append(f"{rel}: likely unescaped quotes inside Kotlin string literal")
    return len(kt_files), test_methods, errors


def scan_ts_tests(root: Path) -> tuple[int, int, list[Path]]:
    if not root.is_dir():
        return 0, 0, []
    ts_files = sorted(set(root.rglob("*.test.ts")) | set(root.rglob("*.test.tsx")))
    cases = 0
    case_re = re.compile(r"(?m)^\s*(?:test|it)\s*\(")
    for path in ts_files:
        text = path.read_text(encoding="utf-8", errors="replace")
        cases += len(case_re.findall(text))
    return len(ts_files), cases, ts_files


def validate_package_test_coverage(ts_files: list[Path]) -> list[str]:
    if not PACKAGE_JSON_PATH.is_file():
        return ["Missing package.json"]
    try:
        pkg = json.loads(PACKAGE_JSON_PATH.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        return [f"Malformed package.json: {exc}"]
    test_cmd = str((pkg.get("scripts") or {}).get("test", ""))
    runner_path = REPO_ROOT / "scripts/quality/run-web-tests.mjs"
    if "scripts/quality/run-web-tests.mjs" in test_cmd:
        if not runner_path.is_file():
            return ["package.json references scripts/quality/run-web-tests.mjs, which is missing"]
        runner_text = runner_path.read_text(encoding="utf-8", errors="replace")
        if "src/**/*.test.ts" not in runner_text:
            return ["scripts/quality/run-web-tests.mjs does not discover src/**/*.test.ts*"]
        return []
    errors: list[str] = []
    for path in ts_files:
        rel = path.relative_to(REPO_ROOT).as_posix()
        parent_glob = f"{path.parent.relative_to(REPO_ROOT).as_posix()}/*.test.ts"
        if rel not in test_cmd and parent_glob not in test_cmd:
            errors.append(
                f"package.json scripts.test ('{test_cmd}') omits web test file '{rel}'"
            )
    return errors


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Validate Cairn test counts and discovery parity.")
    parser.add_argument("--min-unit-tests", type=int, default=1000, help="Minimum JVM @Test methods required")
    parser.add_argument("--min-android-tests", type=int, default=80, help="Minimum androidTest @Test methods required")
    args = parser.parse_args(argv)

    unit_files, unit_tests, unit_errors = scan_kotlin_tests(UNIT_DIR)
    instr_files, instr_tests, instr_errors = scan_kotlin_tests(ANDROID_TEST_DIR)
    ts_files, ts_cases, ts_paths = scan_ts_tests(TS_TEST_DIR)
    pkg_errors = validate_package_test_coverage(ts_paths)

    discover_fn = load_discover_android_tests()
    discovered = discover_fn(ANDROID_TEST_DIR)
    discovered_count = len(discovered)

    all_errors = unit_errors + instr_errors + pkg_errors
    if unit_tests < args.min_unit_tests:
        all_errors.append(
            f"Expected at least {args.min_unit_tests} JVM @Test methods, found {unit_tests}"
        )
    if instr_tests < args.min_android_tests:
        all_errors.append(
            f"Expected at least {args.min_android_tests} androidTest @Test methods, found {instr_tests}"
        )
    if discovered_count != instr_tests:
        all_errors.append(
            f"androidTest discovery mismatch: summarize_android_tests found {discovered_count} methods vs {instr_tests} @Test annotations"
        )

    summary = {
        "kotlin_unit_files": unit_files,
        "kotlin_unit_test_annotations": unit_tests,
        "android_test_files": instr_files,
        "android_test_annotations": instr_tests,
        "android_test_discovered_methods": discovered_count,
        "ts_test_files": ts_files,
        "ts_test_cases": ts_cases,
        "errors": all_errors,
    }
    print(json.dumps(summary, indent=2))
    if all_errors:
        for err in all_errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1
    print(
        f"OK: {unit_files} unit files ({unit_tests} @Test), "
        f"{instr_files} androidTest files ({instr_tests} @Test, {discovered_count} discovered), "
        f"{ts_files} TS test files ({ts_cases} cases)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
