#!/usr/bin/env python3
"""Aggregates JVM JUnit XML, Android instrumentation XML, Monkey output, and Logcat crashes
into a single deduplicated BUG_LOG.md + bug-log.json for fix-one-by-one triage."""

from __future__ import annotations

import argparse
import datetime
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

CRASH_LINE_RE = re.compile(
    r"(FATAL EXCEPTION|AndroidRuntime|ANR in io\.github\.mobinis\.cairn|"
    r"NoSuchElementException|IndexOutOfBoundsException|ActivityNotFoundException|"
    r"NullPointerException|IllegalStateException|OutOfMemoryError|SecurityException|"
    r"DateTimeParseException|StackOverflowError)"
)
MONKEY_CRASH_RE = re.compile(r"(CRASH:.*|ANR in .*|shortMsg=.*|// NOT RESPONDING.*)")


def parse_junit_dir(root: Path | None, source_label: str) -> list[dict[str, Any]]:
    if not root or not root.is_dir():
        return []
    bugs: list[dict[str, Any]] = []
    for xml_path in sorted(root.rglob("TEST-*.xml")):
        try:
            tree = ET.parse(xml_path)
        except ET.ParseError as exc:
            bugs.append({
                "severity": "HIGH",
                "source": source_label,
                "signature": f"MALFORMED_XML:{xml_path.name}",
                "location": str(xml_path),
                "message": str(exc)[:400],
            })
            continue
        xroot = tree.getroot()
        suites = list(xroot.findall(".//testsuite")) if xroot.tag == "testsuites" else [xroot]
        for suite in suites:
            suite_name = suite.attrib.get("name", xml_path.stem)
            for case in suite.findall("testcase"):
                cls = case.attrib.get("classname", suite_name)
                meth = case.attrib.get("name", "unknown")
                for kind in ("failure", "error"):
                    node = case.find(kind)
                    if node is not None:
                        msg = (node.attrib.get("message") or node.text or kind).strip().replace("\n", " ")
                        bugs.append({
                            "severity": "HIGH" if kind == "error" else "MEDIUM",
                            "source": source_label,
                            "signature": f"{cls}#{meth}",
                            "location": f"{xml_path.name}",
                            "message": msg[:500],
                        })
    return bugs


def parse_log_file(path: Path | None, source_label: str, pattern: re.Pattern[str]) -> list[dict[str, Any]]:
    if not path or not path.is_file():
        return []
    bugs: list[dict[str, Any]] = []
    seen: set[str] = set()
    for line_no, raw in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), start=1):
        if pattern.search(raw):
            normalized = re.sub(r"\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d+\s+\d+\s+\d+\s+", "", raw).strip()
            sig = normalized[:120]
            if sig in seen:
                continue
            seen.add(sig)
            bugs.append({
                "severity": "CRITICAL" if ("FATAL EXCEPTION" in raw or "ANR in" in raw or "CRASH:" in raw) else "HIGH",
                "source": source_label,
                "signature": sig,
                "location": f"{path.name}:{line_no}",
                "message": normalized[:500],
            })
    return bugs


def render_markdown(report: dict[str, Any]) -> str:
    bugs = report["bugs"]
    lines = [
        "# Cairn Automated Bug Log",
        "",
        f"- **Generated (UTC):** `{report['generated_at_utc']}`",
        f"- **Status:** `{report['status']}`",
        f"- **Total Unique Findings:** `{len(bugs)}`",
        "",
    ]
    if not bugs:
        lines.append("No test failures, Monkey crashes, ANRs, or fatal exceptions were found in the supplied inputs.")
        return "\n".join(lines) + "\n"

    lines.append("| # | Severity | Source | Signature | Location | Details |")
    lines.append("|---:|---|---|---|---|---|")
    for idx, b in enumerate(bugs, start=1):
        msg = b["message"].replace("|", "\\|")
        sig = b["signature"].replace("|", "\\|")
        lines.append(f"| {idx} | **{b['severity']}** | `{b['source']}` | `{sig}` | `{b['location']}` | {msg} |")
    lines.append("")
    lines.append("## Fix-One-By-One Checklist")
    for idx, b in enumerate(bugs, start=1):
        lines.append(f"- [ ] **Bug #{idx} ({b['severity']}):** `{b['signature']}` — `{b['location']}`")
    return "\n".join(lines) + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Aggregate all Cairn QA results into a deduplicated bug log.")
    parser.add_argument("--jvm-xml-dir", default="", help="JVM test-results directory")
    parser.add_argument("--android-xml-dir", default="", help="connectedDebugAndroidTest results directory")
    parser.add_argument("--monkey-log", default="", help="Path to monkey.txt")
    parser.add_argument("--logcat-log", default="", help="Path to logcat.txt or crash-triage.txt")
    parser.add_argument("--output-dir", required=True, help="Output directory for BUG_LOG.md and bug-log.json")
    args = parser.parse_args(argv)

    out_dir = Path(args.output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    bugs: list[dict[str, Any]] = []
    if args.jvm_xml_dir:
        bugs.extend(parse_junit_dir(Path(args.jvm_xml_dir), "jvm_unit"))
    if args.android_xml_dir:
        bugs.extend(parse_junit_dir(Path(args.android_xml_dir), "android_emulator"))
    if args.monkey_log:
        bugs.extend(parse_log_file(Path(args.monkey_log), "monkey_chaos", MONKEY_CRASH_RE))
    if args.logcat_log:
        bugs.extend(parse_log_file(Path(args.logcat_log), "logcat", CRASH_LINE_RE))

    order = {"CRITICAL": 0, "HIGH": 1, "MEDIUM": 2, "LOW": 3}
    bugs.sort(key=lambda item: (order.get(item["severity"], 9), item["signature"]))

    report = {
        "schema_version": 1,
        "generated_at_utc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "status": "BUGS_FOUND" if bugs else "CLEAN",
        "total_unique_bugs": len(bugs),
        "bugs": bugs,
    }
    (out_dir / "bug-log.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    md = render_markdown(report)
    (out_dir / "BUG_LOG.md").write_text(md, encoding="utf-8")
    print(md)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
