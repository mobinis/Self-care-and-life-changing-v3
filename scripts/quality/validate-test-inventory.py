#!/usr/bin/env python3
"""Validates Cairn's real test inventory across Kotlin unit tests, androidTest, and TS tests.

Also enforces parity between raw @Test annotations and summarize_android_tests.discover_android_tests()
so CI --require-all-discovered cannot surprise us with a missed Kotlin signature.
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


def scan_ts_tests(root: Path) -> tuple[int, int]:
    if not root.is_dir():
        return 0, 0
    ts_files = sorted(root.rglob("*.test.ts"))
    cases = 0
    case_re = re.compile(r"(?m)^\s*(?:test|it)\s*\(")
    for path in ts_files:
        text = path.read_text(encoding="utf-8", errors="replace")
        cases += len(case_re.findall(text))
    return len(ts_files), cases


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Validate Cairn test counts and discovery parity.")
    parser.add_argument("--min-android-tests", type=int, default=80, help="Minimum androidTest @Test methods required")
    args = parser.parse_args(argv)

    unit_files, unit_tests, unit_errors = scan_kotlin_tests(UNIT_DIR)
    instr_files, instr_tests, instr_errors = scan_kotlin_tests(ANDROID_TEST_DIR)
    ts_files, ts_cases = scan_ts_tests(TS_TEST_DIR)

    discover_fn = load_discover_android_tests()
    discovered = discover_fn(ANDROID_TEST_DIR)
    discovered_count = len(discovered)

    all_errors = unit_errors + instr_errors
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
