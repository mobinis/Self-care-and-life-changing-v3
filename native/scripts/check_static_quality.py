#!/usr/bin/env python3
"""
Static QA & Security Gate for Cairn Native Android.

Enforces deterministic repository invariants without requiring JDK or Android SDK:
  1. Zero @Ignore / @Disabled annotations in Kotlin test or androidTest suites.
  2. Zero empty @Test bodies in Kotlin test or androidTest suites.
  3. Zero Thread.sleep(...) calls outside testutil/ helpers.
  4. Zero raw Color(0x...) / Color.White / Color.Black or FontWeight.Black in Compose ui/
     outside ui/theme/ and widgets/.
  5. Zero real WebView, GlobalScope, allowMainThreadQueries, or embedded API secret tokens
     in production Kotlin code under app/src/main/java.
  6. Zero raw timestamp entity IDs (`id = "...$now..."` or `System.currentTimeMillis()`)
     in production Kotlin code under app/src/main/java (use DateTimeUtils.nextUniqueId).
  7. Fail-closed release signing gate (`verifyReleaseSigning` guarding assembleRelease/bundleRelease)
     is present in app/build.gradle.kts (TD-02 / P3-GATE-03).
  8. Zero empty `catch (...) { }` blocks in production Kotlin code under app/src/main/java
     (log sanitized exception class name or record diagnostic event).
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

RAW_COLOR_RE = re.compile(r"\bColor\s*\(\s*0x|\bColor\.(?:White|Black)\b|\bFontWeight\.Black\b")
FORBIDDEN_MAIN_RE = re.compile(
    r"\bandroid\.webkit\b|\bWebView\s*\(|:\s*WebView\b|\bGlobalScope\b|\ballowMainThreadQueries\b"
)
SECRET_MAIN_RE = re.compile(r"AIza[0-9A-Za-z_\-]{25,}|sk-proj-[0-9A-Za-z_\-]{16,}|ghp_[0-9A-Za-z]{20,}")
SKIP_ANNOTATION_RE = re.compile(r"@(?:Ignore|Disabled)\b")
EMPTY_TEST_RE = re.compile(r"@Test\b[\s\S]{0,160}?\bfun\s+(?:`[^`]+`|\w+)\s*\([^)]*\)\s*\{\s*\}")
THREAD_SLEEP_RE = re.compile(r"\bThread\.sleep\s*\(")
RAW_TIMESTAMP_ID_RE = re.compile(r'\bid\s*=\s*"[^"]*(?:\$now(?:Ms)?\b|\$\{\s*System\.currentTimeMillis\s*\(\))')
EMPTY_CATCH_RE = re.compile(r"\bcatch\s*\([^)]*\)\s*\{\s*\}")


def strip_comments_and_strings(text: str) -> str:
    """Replaces comments with spaces and string literal contents with empty quotes, preserving newlines."""
    n = len(text)
    i = 0
    out: list[str] = []

    def skip_template_expr() -> None:
        nonlocal i
        depth = 1
        while i < n and depth > 0:
            ch = text[i]
            if ch == "{":
                depth += 1
                out.append(ch)
                i += 1
            elif ch == "}":
                depth -= 1
                out.append(ch)
                i += 1
            elif text[i : i + 3] == '"""':
                scan_string(triple=True)
            elif ch == '"':
                scan_string(triple=False)
            else:
                out.append("\n" if ch == "\n" else ch)
                i += 1

    def scan_string(triple: bool) -> None:
        nonlocal i
        quote = '"""' if triple else '"'
        i += len(quote)
        out.append('"')
        while i < n:
            if triple:
                if text[i : i + 3] == '"""':
                    while i < n and text[i] == '"':
                        i += 1
                    out.append('"')
                    return
                if text[i] == "$" and i + 1 < n and text[i + 1] == "{":
                    i += 2
                    out.append("${")
                    skip_template_expr()
                    continue
                if text[i] == "\n":
                    out.append("\n")
                i += 1
            else:
                ch = text[i]
                if ch == "\\" and i + 1 < n:
                    if text[i + 1] == "\n":
                        out.append("\n")
                    i += 2
                    continue
                if ch == '"':
                    i += 1
                    out.append('"')
                    return
                if ch == "$" and i + 1 < n and text[i + 1] == "{":
                    i += 2
                    out.append("${")
                    skip_template_expr()
                    continue
                if ch == "\n":
                    out.append("\n")
                    return
                i += 1
        out.append('"')

    while i < n:
        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if ch == "/" and nxt == "/":
            while i < n and text[i] != "\n":
                i += 1
            continue
        if ch == "/" and nxt == "*":
            depth = 1
            i += 2
            while i < n and depth > 0:
                if text[i] == "/" and i + 1 < n and text[i + 1] == "*":
                    depth += 1
                    i += 2
                elif text[i] == "*" and i + 1 < n and text[i + 1] == "/":
                    depth -= 1
                    i += 2
                else:
                    if text[i] == "\n":
                        out.append("\n")
                    i += 1
            continue
        if text[i : i + 3] == '"""':
            scan_string(triple=True)
            continue
        if ch == '"':
            scan_string(triple=False)
            continue
        out.append(ch)
        i += 1
    return "".join(out)


def scan_kotlin_tree(native_dir: Path) -> tuple[list[str], dict[str, int]]:
    errors: list[str] = []
    main_dir = native_dir / "app/src/main/java"
    test_dir = native_dir / "app/src/test/java"
    android_test_dir = native_dir / "app/src/androidTest/java"

    main_files = sorted(main_dir.rglob("*.kt")) if main_dir.is_dir() else []
    test_files = sorted(test_dir.rglob("*.kt")) if test_dir.is_dir() else []
    android_test_files = sorted(android_test_dir.rglob("*.kt")) if android_test_dir.is_dir() else []

    for path in main_files:
        raw = path.read_text(encoding="utf-8", errors="replace")
        code = strip_comments_and_strings(raw)
        norm = path.as_posix()

        for match in SECRET_MAIN_RE.finditer(raw):
            ln = raw[: match.start()].count("\n") + 1
            errors.append(f"{path}:{ln}: potential hardcoded secret literal in main source")

        for match in FORBIDDEN_MAIN_RE.finditer(code):
            ln = code[: match.start()].count("\n") + 1
            errors.append(f"{path}:{ln}: forbidden main-source symbol '{match.group(0).strip()}'")

        for match in RAW_TIMESTAMP_ID_RE.finditer(raw):
            ln = raw[: match.start()].count("\n") + 1
            errors.append(
                f"{path}:{ln}: raw timestamp entity ID (use DateTimeUtils.nextUniqueId instead)"
            )

        for match in EMPTY_CATCH_RE.finditer(code):
            ln = code[: match.start()].count("\n") + 1
            errors.append(
                f"{path}:{ln}: empty catch block in main source (log sanitized class name or record diagnostic event)"
            )

        if "/ui/" in norm and "/ui/theme/" not in norm:
            for match in RAW_COLOR_RE.finditer(code):
                ln = code[: match.start()].count("\n") + 1
                errors.append(
                    f"{path}:{ln}: raw Compose color or FontWeight.Black outside ui/theme/: '{match.group(0)}'"
                )

    for path in test_files + android_test_files:
        raw = path.read_text(encoding="utf-8", errors="replace")
        code = strip_comments_and_strings(raw)
        norm = path.as_posix()

        for match in SKIP_ANNOTATION_RE.finditer(code):
            ln = code[: match.start()].count("\n") + 1
            errors.append(f"{path}:{ln}: forbidden test skip annotation '{match.group(0)}'")

        for match in EMPTY_TEST_RE.finditer(code):
            ln = code[: match.start()].count("\n") + 1
            errors.append(f"{path}:{ln}: empty @Test function body")

        if "/testutil/" not in norm:
            for match in THREAD_SLEEP_RE.finditer(code):
                ln = code[: match.start()].count("\n") + 1
                errors.append(f"{path}:{ln}: raw Thread.sleep in test (use AsyncTestAwait)")

    app_gradle = native_dir / "app/build.gradle.kts"
    if app_gradle.is_file():
        gradle_text = app_gradle.read_text(encoding="utf-8", errors="replace")
        required_tokens = (
            "verifyReleaseSigning",
            "missingReleaseSigningFields",
            '"assembleRelease"',
            '"bundleRelease"',
        )
        for token in required_tokens:
            if token not in gradle_text:
                errors.append(
                    f"{app_gradle}: missing TD-02 release signing enforcement token '{token}'"
                )

    counts = {
        "main_files": len(main_files),
        "unit_test_files": len(test_files),
        "android_test_files": len(android_test_files),
    }
    return errors, counts


def main(argv: list[str] | None = None) -> int:
    default_native = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description="Static QA & security policy gate for Cairn Android.")
    parser.add_argument("--native-dir", default=str(default_native), help="Path to native/ directory")
    args = parser.parse_args(argv)

    native_dir = Path(args.native_dir).resolve()
    errors, counts = scan_kotlin_tree(native_dir)

    if errors:
        for err in errors:
            print(f"ERROR: {err}", file=sys.stderr)
        print(
            f"FAIL: {len(errors)} static quality violation(s) across "
            f"{counts['main_files']} main, {counts['unit_test_files']} test, "
            f"{counts['android_test_files']} androidTest file(s).",
            file=sys.stderr,
        )
        return 1

    print(
        f"OK: 0 static quality violations across {counts['main_files']} main, "
        f"{counts['unit_test_files']} unit test, and {counts['android_test_files']} androidTest file(s)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
