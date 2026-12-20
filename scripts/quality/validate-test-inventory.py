#!/usr/bin/env python3
"""Validates Cairn's real test inventory across Kotlin unit tests, androidTest, and TS tests."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
UNIT_DIR = REPO_ROOT / "native/app/src/test/java"
ANDROID_TEST_DIR = REPO_ROOT / "native/app/src/androidTest/java"
TS_TEST_DIR = REPO_ROOT / "src/engines/__tests__"

TEST_ANNOTATION_RE = re.compile(r"(?m)^\s*@Test\b")
IGNORED_RE = re.compile(r"@(?:Ignore|Disabled)\b")
SLEEP_RE = re.compile(r"\bThread\.sleep\s*\(")
# Catch unescaped double-quoted JSON inside standard Kotlin string literals like "{"v":25}"
UNESCAPED_JSON_STR_RE = re.compile(r'assertEquals\(\s*"\{"[A-Za-z0-9_]+":')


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


def main() -> int:
    unit_files, unit_tests, unit_errors = scan_kotlin_tests(UNIT_DIR)
    instr_files, instr_tests, instr_errors = scan_kotlin_tests(ANDROID_TEST_DIR)
    ts_files, ts_cases = scan_ts_tests(TS_TEST_DIR)

    all_errors = unit_errors + instr_errors
    if instr_tests < 20:
        all_errors.append(
            f"Expected at least 20 androidTest @Test methods, found {instr_tests}"
        )

    summary = {
        "kotlin_unit_files": unit_files,
        "kotlin_unit_test_annotations": unit_tests,
        "android_test_files": instr_files,
        "android_test_annotations": instr_tests,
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
        f"{instr_files} androidTest files ({instr_tests} @Test), "
        f"{ts_files} TS test files ({ts_cases} cases)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
