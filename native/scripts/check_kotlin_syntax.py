#!/usr/bin/env python3
"""Zero-dependency Kotlin preflight syntax-trap checker for environments without JDK/kotlinc.

Catches errors that naive brace-counting misses:
  1. Collection builders (listOf/mapOf/setOf/arrayOf/...) containing top-level `->` instead of `to`.
  2. Template-aware delimiter mismatches across strings, triple-quoted strings, and nested `${...}`.
  3. Unterminated string literals.
  4. Accidental JS/TS fat-arrow `=>` tokens outside comments/strings.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

COLLECTION_CALL_RE = re.compile(
    r"\b(?:listOf|mutableListOf|mapOf|mutableMapOf|linkedMapOf|hashMapOf|setOf|mutableSetOf|arrayOf)\s*\("
)


def check_file(path: Path) -> list[str]:
    text = path.read_text(encoding="utf-8", errors="replace")
    n = len(text)
    i = 0
    line = 1
    stack: list[tuple[str, int]] = []
    errors: list[str] = []
    masked_chars: list[str] = []

    def lex_string(triple: bool) -> None:
        nonlocal i, line
        quote = '"""' if triple else '"'
        masked_chars.append("S")
        i += len(quote)
        while i < n:
            if triple:
                if text[i : i + 3] == '"""':
                    while i < n and text[i] == '"':
                        i += 1
                    return
                if text[i] == "$" and i + 1 < n and text[i + 1] == "{":
                    i += 2
                    masked_chars.append("${")
                    lex_code_block(end_brace=True)
                    masked_chars.append("}")
                    continue
                if text[i] == "\n":
                    line += 1
                    masked_chars.append("\n")
                i += 1
            else:
                ch = text[i]
                if ch == "\\" and i + 1 < n:
                    if text[i + 1] == "\n":
                        line += 1
                        masked_chars.append("\n")
                    i += 2
                    continue
                if ch == '"':
                    i += 1
                    return
                if ch == "$" and i + 1 < n and text[i + 1] == "{":
                    i += 2
                    masked_chars.append("${")
                    lex_code_block(end_brace=True)
                    masked_chars.append("}")
                    continue
                if ch == "\n":
                    errors.append(f"{path}:{line}: unterminated string literal")
                    masked_chars.append("\n")
                    return
                i += 1
        errors.append(f"{path}:{line}: EOF inside string literal")

    def lex_code_block(end_brace: bool) -> None:
        nonlocal i, line
        brace_depth = 1 if end_brace else 0
        while i < n:
            ch = text[i]
            nxt = text[i + 1] if i + 1 < n else ""
            if ch == "\n":
                line += 1
                masked_chars.append("\n")
                i += 1
                continue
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
                            line += 1
                            masked_chars.append("\n")
                        i += 1
                continue
            if text[i : i + 3] == '"""':
                lex_string(triple=True)
                continue
            if ch == '"':
                lex_string(triple=False)
                continue
            if ch == "'":
                masked_chars.append("C")
                i += 1
                while i < n and text[i] != "'":
                    if text[i] == "\\" and i + 1 < n:
                        i += 2
                    else:
                        i += 1
                if i < n:
                    i += 1
                continue
            if ch == "`":
                masked_chars.append("I")
                i += 1
                while i < n and text[i] != "`":
                    if text[i] == "\n":
                        line += 1
                        masked_chars.append("\n")
                    i += 1
                if i < n:
                    i += 1
                continue

            masked_chars.append(ch)
            if end_brace:
                if ch == "{":
                    brace_depth += 1
                    stack.append((ch, line))
                elif ch == "}":
                    brace_depth -= 1
                    if brace_depth == 0:
                        i += 1
                        return
                    if not stack or stack[-1][0] != "{":
                        errors.append(f"{path}:{line}: unexpected '}}' inside string template")
                    else:
                        stack.pop()
                elif ch in "([":
                    stack.append((ch, line))
                elif ch in ")]":
                    exp = "(" if ch == ")" else "["
                    if not stack or stack[-1][0] != exp:
                        errors.append(f"{path}:{line}: unexpected '{ch}'")
                    else:
                        stack.pop()
                i += 1
                continue

            if ch in "({[":
                stack.append((ch, line))
            elif ch in ")}]":
                exp = {")": "(", "}": "{", "]": "["}[ch]
                if not stack or stack[-1][0] != exp:
                    errors.append(f"{path}:{line}: unexpected '{ch}'")
                    return
                stack.pop()
            i += 1

        if end_brace:
            errors.append(f"{path}:{line}: unclosed '${{' string template")

    lex_code_block(end_brace=False)
    if stack:
        ch, ln = stack[-1]
        errors.append(f"{path}:{ln}: unclosed '{ch}'")

    masked = "".join(masked_chars)

    # Check accidental JS/TS fat arrow `=>`
    for ln, mline in enumerate(masked.splitlines(), start=1):
        if "=>" in mline:
            errors.append(f"{path}:{ln}: unexpected JS arrow '=>' in Kotlin source")

    # Check primitive-array .isNullOrEmpty() (Kotlin stdlib omits IntArray/LongArray/... isNullOrEmpty)
    prim_types = r"(?:Int|Long|Float|Double|Boolean|Byte|Short|Char)Array"
    prim_factories = r"(?:int|long|float|double|boolean|byte|short|char)ArrayOf|getAppWidgetIds"
    prim_vars: set[str] = set()
    for m in re.finditer(rf"\b(?:val|var)\s+([A-Za-z_]\w*)\s*:\s*{prim_types}\b\??", masked):
        prim_vars.add(m.group(1))
    for m in re.finditer(rf"\b(?:val|var)\s+([A-Za-z_]\w*)(?:\s*:\s*[^=]+)?\s*=\s*(?:[^;\n]*\.)?(?:{prim_factories})\s*\(", masked):
        prim_vars.add(m.group(1))
    for m in re.finditer(rf"\b(?:{prim_factories})\s*\([^)]*\)\s*\.\s*isNullOrEmpty\s*\(", masked):
        ln = masked[: m.start()].count("\n") + 1
        errors.append(f"{path}:{ln}: primitive array does not support .isNullOrEmpty() in Kotlin (use != null && isNotEmpty())")
    if prim_vars:
        var_pat = re.compile(r"\b(" + "|".join(re.escape(v) for v in sorted(prim_vars)) + r")\s*(?:\?\.)?\s*\.\s*isNullOrEmpty\s*\(")
        for m in var_pat.finditer(masked):
            ln = masked[: m.start()].count("\n") + 1
            errors.append(f"{path}:{ln}: primitive array '{m.group(1)}' does not support .isNullOrEmpty() in Kotlin (use != null && isNotEmpty())")

    # Check collection builders with top-level `->` instead of `to`
    for match in COLLECTION_CALL_RE.finditer(masked):
        start = match.end() - 1
        pdepth = 0
        j = start
        while j < len(masked):
            if masked[j] == "(":
                pdepth += 1
            elif masked[j] == ")":
                pdepth -= 1
                if pdepth == 0:
                    break
            j += 1
        block = masked[start + 1 : j]
        bd = 0
        pd = 0
        top_chars: list[str] = []
        for ch in block:
            if ch == "{":
                bd += 1
            elif ch == "}":
                bd -= 1
            elif ch == "(":
                pd += 1
            elif ch == ")":
                pd -= 1
            elif bd == 0 and pd == 0:
                top_chars.append(ch)
        top_str = "".join(top_chars)
        if "->" in top_str:
            ln = masked[: match.start()].count("\n") + 1
            errors.append(
                f"{path}:{ln}: collection builder contains '->' (did you mean 'to' for a Pair?)"
            )

    return errors


PACKAGE_RE = re.compile(r"^package\s+([\w.]+)", re.M)
TOP_LEVEL_DECL_RE = re.compile(
    r"^(?:public\s+|internal\s+|data\s+|sealed\s+|enum\s+|abstract\s+|open\s+|annotation\s+|value\s+)*(class|interface|object)\s+([A-Za-z_]\w*)\b"
)
TOP_LEVEL_PROP_RE = re.compile(
    r"^(?:public\s+|internal\s+|const\s+)*(val|var)\s+([A-Za-z_]\w*)\s*(?::|=)"
)


def extract_top_level_decls(path: Path, include_props: bool) -> tuple[str, list[tuple[str, int]]]:
    text = path.read_text(encoding="utf-8", errors="replace")
    pkg_match = PACKAGE_RE.search(text)
    pkg = pkg_match.group(1) if pkg_match else ""
    decls: list[tuple[str, int]] = []
    for ln, raw_line in enumerate(text.splitlines(), start=1):
        match = TOP_LEVEL_DECL_RE.match(raw_line)
        if match:
            decls.append((f"type:{match.group(2)}", ln))
            continue
        if include_props:
            pmatch = TOP_LEVEL_PROP_RE.match(raw_line)
            if pmatch:
                decls.append((f"prop:{pmatch.group(2)}", ln))
    return pkg, decls


def find_duplicate_decls(kt_files: list[Path]) -> list[str]:
    main_by_pkg_name: dict[tuple[str, str], list[tuple[Path, int]]] = {}
    test_by_pkg_name: dict[tuple[str, str], list[tuple[Path, int]]] = {}
    for kt in kt_files:
        norm = kt.as_posix()
        is_test = "/src/test/" in norm or "/src/androidTest/" in norm
        pkg, decls = extract_top_level_decls(kt, include_props=not is_test)
        bucket = test_by_pkg_name if is_test else main_by_pkg_name
        for name, ln in decls:
            bucket.setdefault((pkg, name), []).append((kt, ln))
    errors: list[str] = []
    for label, bucket in (("declaration", main_by_pkg_name), ("test declaration", test_by_pkg_name)):
        for (pkg, key), locs in sorted(bucket.items()):
            if len(locs) > 1:
                display_name = key.split(":", 1)[1]
                joined = ", ".join(f"{p}:{ln}" for p, ln in locs)
                errors.append(
                    f"duplicate top-level {label} '{pkg}.{display_name}' in: {joined}"
                )
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="Static Kotlin syntax-trap preflight")
    parser.add_argument(
        "paths",
        nargs="*",
        default=["native/app/src"],
        help="Directories or .kt files to scan (default: native/app/src)",
    )
    args = parser.parse_args()

    kt_files: list[Path] = []
    for raw in args.paths:
        p = Path(raw)
        if p.is_file() and p.suffix == ".kt":
            kt_files.append(p)
        elif p.is_dir():
            kt_files.extend(sorted(p.rglob("*.kt")))
        else:
            print(f"WARN: skipping missing/non-kt path: {p}", file=sys.stderr)

    all_errors: list[str] = []
    for kt in kt_files:
        all_errors.extend(check_file(kt))
    all_errors.extend(find_duplicate_decls(kt_files))

    if all_errors:
        for err in all_errors:
            print(f"ERROR: {err}", file=sys.stderr)
        print(
            f"FAIL: {len(all_errors)} syntax/duplicate trap(s) across {len(kt_files)} Kotlin file(s).",
            file=sys.stderr,
        )
        return 1

    print(f"OK: 0 syntax/duplicate traps across {len(kt_files)} Kotlin file(s).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
